import com.fighterbot.go.Bot;
import com.fighterbot.go.Fight;
import com.fighterbot.go.Opponents;
import com.fighterbot.go.Pose;
import com.fighterbot.go.Progress;

import java.util.Random;

/** JVM test harness: random-match fuzzing + invariants + unit checks. */
public class LogicTest {

    static int failures = 0;
    static int checks = 0;

    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) {
            failures++;
            System.out.println("FAIL: " + msg);
        }
    }

    static class NullFx implements Fight.Effects {
        public void sfx(String id) {}
        public void sparks(float x, float y, int kind, float power) {}
        public void shake(float mag) {}
        public void hitstop(int frames) {}
        public void flash(float alpha) {}
        public void announce(String text, int kind) {}
        public void meterBurst(float x, float y) {}
        public void zoom(float amount) {}
    }

    public static void main(String[] args) {
        testProgress();
        testPose();
        testSingleExchange();
        testFuzzMatches();
        testMeterBounds();
        testTiming();
        System.out.println((failures == 0 ? "ALL PASS" : "FAILURES") + ": " + checks + " checks, " + failures + " failures");
        System.exit(failures == 0 ? 0 : 1);
    }

    static void testProgress() {
        Progress p = new Progress();
        check(p.serialize() != null, "serialize null");
        int cost0 = Progress.upgradeCost(0);
        check(cost0 == 250, "cost level0 == 250, got " + cost0);
        p.credits = 100000;
        for (int i = 0; i < 5; i++) check(p.buy(0), "buy power " + i);
        check(!p.buy(0), "buy beyond max should fail");
        check(Math.abs(p.powerStat() - 1.4f) < 1e-4f, "powerStat at max");
        Progress q = Progress.deserialize(p.serialize());
        check(q.credits == p.credits && q.upgrades[0] == 5 && q.ladderIndex == p.ladderIndex,
                "deserialize roundtrip");
        Progress r = Progress.deserialize("garbage|data");
        check(r.ladderIndex == 0, "garbage deserialize safe");
    }

    static void testPose() {
        Pose a = Pose.guardPose();
        Pose b = Pose.koPose();
        for (int i = 0; i < 60; i++) a.lerp(b, 0.1f);
        check(a.crouch > 0.7f, "lerp approaches target crouch: " + a.crouch);
        Pose s = Pose.strike(true, false);
        check(s.lElbow < 10f, "lead strike elbow nearly straight: " + s.lElbow);
        Pose u = Pose.strike(false, true);
        check(u.lShoulder < 0, "uppercut arm raised: " + u.lShoulder);
    }

    static void testSingleExchange() {
        Fight f = new Fight(new NullFx(), Opponents.get(3), new Progress(), 42L);
        check(f.player.hp == f.player.maxHp, "player full hp");
        check(f.rival.maxHp > 100f, "rival hp scale: " + f.rival.maxHp);
        check(f.player.x < f.rival.x, "player left of rival");
        // skip intro phase
        for (int i = 0; i < 120; i++) f.update(0, false, 1f);
        check(f.roundState == Fight.RS_FIGHT, "intro finished, state=" + f.roundState);
        // force a jab into range
        f.player.x = f.rival.x - 140;
        f.action(1);   // jab
        boolean landed = false;
        for (int i = 0; i < 60; i++) {
            f.update(0, false, 1f);
            if (f.rival.hp < f.rival.maxHp) { landed = true; break; }
        }
        check(landed, "jab in range lands on passive rival");
        check(f.player.combo >= 1, "combo counted");
        check(f.player.meter > 0, "meter gained");
    }

    static void testBlock() {
        Fight f = new Fight(new NullFx(), Opponents.get(1), new Progress(), 7L);
        for (int i = 0; i < 120; i++) f.update(0, false, 1f);
        f.rival.x = f.player.x + 120;
        // rival attacks: force AI punch by setting profile-level aggression high via proximity + rng is seeded; instead directly punch rival
        f.rival.state = Bot.ST_IDLE;
        f.rival.startPunch(Bot.HOOK);
        f.action(0);
        float before = f.player.hp;
        for (int i = 0; i < 40; i++) {
            f.update(0, true, 1f);   // player holds block
        }
        check(f.player.hp > before - 5f, "block heavily reduces damage (before " + before + " after " + f.player.hp + ")");
    }

    static void testFuzzMatches() {
        Random rng = new Random(1234);
        for (int match = 0; match < 30; match++) {
            Opponents.Rival rival = Opponents.get(rng.nextInt(Opponents.LADDER.length));
            Fight f = new Fight(new NullFx(), rival, new Progress(), rng.nextLong());
            int guard = 0;
            while (f.roundState != Fight.RS_MATCH_END && guard++ < 60 * 60 * 12) {
                int action = 0;
                float roll = rng.nextFloat();
                if (roll < 0.30f) action = 1;
                else if (roll < 0.45f) action = 2;
                else if (roll < 0.55f) action = 3;
                else if (roll < 0.60f) action = 4;
                else if (roll < 0.65f) action = 5;
                else if (roll < 0.70f) action = 6;
                int dir = rng.nextFloat() < 0.4f ? (rng.nextBoolean() ? -1 : 1) : 0;
                boolean block = rng.nextFloat() < 0.25f;
                f.update(dir, block, 1f);
                check(f.player.hp >= 0 && f.player.hp <= f.player.maxHp, "player hp in range " + f.player.hp);
                check(f.rival.hp >= 0 && f.rival.hp <= f.rival.maxHp, "rival hp in range " + f.rival.hp);
                check(f.player.meter >= 0 && f.player.meter <= 100.5f, "player meter in range " + f.player.meter);
                check(f.player.stamina >= 0 && f.player.stamina <= 100.5f, "player stamina in range " + f.player.stamina);
                check(Float.isFinite(f.player.x), "player x finite");
                check(f.player.x >= Fight.ARENA_L - 1 && f.player.x <= Fight.ARENA_R + 1, "player x in arena " + f.player.x);
            }
            check(f.roundState == Fight.RS_MATCH_END, "match " + match + " reached match end (guard=" + guard + ")");
            check(f.matchWinner == 1 || f.matchWinner == 2, "match winner set: " + f.matchWinner);
            check(f.playerRounds >= 2 || f.rivalRounds >= 2, "someone got 2 rounds");
        }
    }

    static void testMeterBounds() {
        Fight f = new Fight(new NullFx(), Opponents.get(2), new Progress(), 99L);
        f.player.gainMeter(500);
        check(f.player.meter <= 100f, "meter capped");
        f.player.gainMeter(-1000);
        check(f.player.meter >= 0f, "meter floored");
    }

    static void testTiming() {
        // frame-data sanity: jab faster than hook, both complete
        check(Bot.JAB.totalFrames() < Bot.HOOK.totalFrames(), "jab faster than hook");
        check(Bot.HOOK.dmg > Bot.JAB.dmg, "hook hits harder than jab");
        check(Bot.UPPER.dmg >= Bot.HOOK.dmg, "uppercut strongest normal");
    }
}
