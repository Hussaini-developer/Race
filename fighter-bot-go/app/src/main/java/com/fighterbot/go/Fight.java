package com.fighterbot.go;

/**
 * Match orchestration: rounds, hit detection, AI execution, combo/meter logic.
 * Pure Java; all audio/particle/screen effects are reported through Effects.
 */
public class Fight {

    public interface Effects {
        void sfx(String id);
        void sparks(float x, float y, int kind, float power);
        void shake(float mag);
        void hitstop(int frames);
        void flash(float alpha);
        void announce(String text, int kind);   // kind: 0 round, 1 fight, 2 ko, 3 info
        void meterBurst(float x, float y);
        void zoom(float amount);
    }

    public static final int ARENA_L = 260, ARENA_R = 1340, MIN_GAP = 100;
    public static final int ROUND_FRAMES = 60 * 60;   // 60 seconds

    public static final int RS_INTRO = 0;      // round card showing
    public static final int RS_FIGHT = 1;
    public static final int RS_SLOWMO = 2;     // KO slow motion
    public static final int RS_ROUND_END = 3;
    public static final int RS_MATCH_END = 4;

    public final Bot player = new Bot();
    public final Bot rival = new Bot();
    public final AiController ai;

    public int round = 1;
    public int playerRounds, rivalRounds;
    public int roundState = RS_INTRO;
    public int stateTimer = 0;
    public int clock = ROUND_FRAMES;
    public int winner = 0;          // 1 player, 2 rival, 3 draw (round-level)
    public int matchWinner = 0;     // set when RS_MATCH_END
    public int hitstop = 0;
    public float slowFactor = 1f;

    private final Effects fx;
    private int playerAction;                  // one-shot action queue

    public Fight(Effects fx, Opponents.Rival profile, Progress progress, long seed) {
        this.fx = fx;
        int[] pc = {0xFF1FA8A0, 0xFF0E5E5A, 0xFF6BFFF2, 0xFF5CFFE9};
        player.reset(560, 1, pc, "VANDAL",
                progress.powerStat(), progress.armorStat(), progress.speedStat(), progress.reactorStat());
        player.maxHp = 100;
        player.hp = 100;
        int[] rc = profile.colors;
        rival.reset(1040, -1, rc, profile.name,
                profile.power, profile.armor, profile.speed, profile.reactor);
        rival.maxHp = 100 * profile.hpScale;
        rival.hp = rival.maxHp;
        ai = new AiController(profile, seed);
        fx.announce("ROUND 1", 0);
    }

    /** Queue a one-shot player action: 1 jab, 2 hook, 3 upper, 4 special, 5 dash-left, 6 dash-right. */
    public void action(int a) {
        if (a > 0) playerAction = a;
    }

    public void update(int moveDir, boolean blockHeld, float dtScale) {
        if (hitstop > 0) {
            hitstop--;
            return;
        }

        switch (roundState) {
            case RS_INTRO:
                stateTimer++;
                playerAction = 0;
                if (stateTimer == 1) fx.sfx("bell");
                if (stateTimer > 110) {
                    roundState = RS_FIGHT;
                    stateTimer = 0;
                    fx.announce("FIGHT!", 1);
                }
                idleBots();
                return;
            case RS_SLOWMO:
                stateTimer++;
                slowFactor = 0.3f;
                fx.zoom(1.22f);
                stepCombat(moveDir, blockHeld, dtScale * slowFactor);
                if (stateTimer > 90) {
                    slowFactor = 1f;
                    endRound();
                }
                return;
            case RS_ROUND_END:
                stateTimer++;
                idleBots();
                if (stateTimer > 130) {
                    if (playerRounds >= 2 || rivalRounds >= 2) {
                        matchWinner = playerRounds >= 2 ? 1 : 2;
                        roundState = RS_MATCH_END;
                        stateTimer = 0;
                        fx.sfx(matchWinner == 1 ? "win" : "lose");
                        if (matchWinner == 1) {
                            player.state = Bot.ST_VICTORY;
                        }
                    } else {
                        startNextRound();
                    }
                }
                return;
            case RS_MATCH_END:
                stateTimer++;
                return;
        }

        // RS_FIGHT
        clock--;
        if (clock <= 0) {
            timeOver();
            return;
        }
        stepCombat(moveDir, blockHeld, dtScale);
    }

    private void idleBots() {
        player.update(rival.isDown(), ARENA_L, ARENA_R);
        rival.update(player.isDown(), ARENA_L, ARENA_R);
        faceEachOther();
    }

    private void faceEachOther() {
        if (!player.isDown()) player.facing = rival.x >= player.x ? 1 : -1;
        if (!rival.isDown()) rival.facing = player.x >= rival.x ? 1 : -1;
    }

    private void stepCombat(int moveDir, boolean blockHeld, float scale) {
        if (scale <= 0) return;
        boolean slow = scale < 1f;

        if (player.isDown() || rival.isDown()) {
            // let KO anim play
            player.update(rival.isDown(), ARENA_L, ARENA_R);
            rival.update(player.isDown(), ARENA_L, ARENA_R);
            if (player.isDown() != rival.isDown() && roundState == RS_FIGHT) {
                roundState = RS_SLOWMO;
                stateTimer = 0;
                fx.sfx("ko");
                fx.shake(26);
                fx.flash(0.55f);
                fx.announce("K.O.!", 2);
            } else if (player.isDown() && rival.isDown() && roundState == RS_FIGHT) {
                roundState = RS_SLOWMO;
                stateTimer = 0;
                fx.sfx("ko");
                fx.announce("DOUBLE K.O.!", 2);
            }
            return;
        }

        // ----- player intent -----
        if (playerAction > 0) {
            int a = playerAction;
            playerAction = 0;
            switch (a) {
                case 1: tryPunch(player, Bot.JAB); break;
                case 2: tryPunch(player, Bot.HOOK); break;
                case 3: tryPunch(player, Bot.UPPER); break;
                case 4:
                    if (player.canSpecial()) {
                        player.startSpecial();
                        fx.sfx("charge");
                        fx.meterBurst(player.x, 560);
                    }
                    break;
                case 5: player.dash(-1); break;
                case 6: player.dash(1); break;
            }
        }
        if (player.canAct() || player.isBlocking()) {
            if (moveDir != 0 && !blockHeld) {
                player.walk(moveDir, moveDir == player.facing);
            } else {
                player.vx = 0;
                if (player.state == Bot.ST_WALK) player.state = Bot.ST_IDLE;
            }
            player.setBlocking(blockHeld && !player.exhausted());
        }

        // ----- AI intent -----
        float dist = Math.abs(player.x - rival.x);
        int intent = ai.think(new AiController.Inputs() {
            public float myX() { return rival.x; }
            public float oppX() { return player.x; }
            public boolean oppAttacking() {
                return player.isAttacking() && player.strikeProgress() < 0.9f;
            }
            public boolean oppBlocking() { return player.isBlocking(); }
            public boolean oppDown() { return player.isDown(); }
            public boolean iDown() { return rival.isDown(); }
            public float myStamina() { return rival.stamina; }
            public boolean meterFull() { return rival.meter >= 100; }
            public float dist() { return dist; }
        }, dist);

        switch (intent) {
            case 1: rival.walk(rival.facing, true); break;
            case 2: rival.walk(-rival.facing, false); break;
            case 3: tryPunch(rival, Bot.JAB); break;
            case 4: tryPunch(rival, Bot.HOOK); break;
            case 5: tryPunch(rival, Bot.UPPER); break;
            case 6: rival.setBlocking(true); break;
            case 7:
                if (rival.canSpecial()) {
                    rival.startSpecial();
                    fx.sfx("charge");
                    fx.meterBurst(rival.x, 560);
                }
                break;
            case 8: rival.dash(rival.facing); break;
            default:
                if (rival.state == Bot.ST_BLOCK) rival.setBlocking(false);
                break;
        }
        if (intent != 6 && rival.state == Bot.ST_BLOCK && !rival.isAttacking()) {
            // AI releases block after a beat
            if ((player.comboTimer & 7) == 0) rival.setBlocking(false);
        }

        faceEachOther();

        // ----- simulate -----
        int pPhase = player.update(rival.isDown(), ARENA_L, ARENA_R);
        int rPhase = rival.update(player.isDown(), ARENA_L, ARENA_R);
        separate();

        if (pPhase == Bot.PH_WINDUP && player.timer == 1 && !slow) fx.sfx("whoosh");
        if (rPhase == Bot.PH_WINDUP && rival.timer == 1 && !slow) fx.sfx("whoosh");

        resolveHits(player, rival, pPhase, 1);
        resolveHits(rival, player, rPhase, 2);

        // special rush movement: pull target close
        if (player.state == Bot.ST_SPECIAL) {
            float target = rival.x - player.facing * 150;
            player.x += (target - player.x) * 0.2f;
        }
        if (rival.state == Bot.ST_SPECIAL) {
            float target = player.x - rival.facing * 150;
            rival.x += (target - rival.x) * 0.2f;
        }
    }

    private void tryPunch(Bot b, Bot.Punch p) {
        b.startPunch(p);
    }

    private void separate() {
        float dx = rival.x - player.x;
        float gap = Math.abs(dx);
        if (gap < MIN_GAP && !player.isDown() && !rival.isDown()) {
            float push = (MIN_GAP - gap) / 2f;
            float dir = dx >= 0 ? 1 : -1;
            player.x -= push * dir;
            rival.x += push * dir;
            player.x = clamp(player.x, ARENA_L, ARENA_R);
            rival.x = clamp(rival.x, ARENA_L, ARENA_R);
        }
    }

    private void resolveHits(Bot atk, Bot def, int phase, int who) {
        if (phase != Bot.PH_ACTIVE) return;

        if (atk.state == Bot.ST_SPECIAL) {
            int stageHit = atk.specialTimer % 18;
            if (stageHit == 9 && atkSpecialStageLanded[who - 1] != atk.specialStage) {
                atkSpecialStageLanded[who - 1] = atk.specialStage;
                landHit(atk, def, Bot.SPEC_HIT.dmg * (atk == player ? 1f + atk.reactor * 0.15f : 1f),
                        false, false, 1.4f, "special");
            }
            return;
        }

        if (atk.punch == null || atk.hasHit) return;

        // fist vs hurtboxes
        float fx0 = atk.fistX(), fy0 = atk.fistY();
        float r = atk.punch.radius;
        boolean head = Math.abs(fy0 - def.headY()) < 60;
        float tx = head ? def.headX() : def.bodyX();
        float ty = head ? def.headY() : def.bodyY();
        float tr = head ? 42 : 55;
        float dx = fx0 - tx, dy = fy0 - ty;
        boolean hit = dx * dx + dy * dy < (r + tr) * (r + tr);
        if (!hit) return;
        atk.hasHit = true;

        boolean parried = def.isBlocking() && def.blockHeldFrames() <= 9;
        boolean blocked = def.isBlocking() && !parried;
        float dmg = atk.punch.dmg * atk.power;
        if (head) dmg *= 1.12f;
        String sfx = blocked ? "block" : (head ? "hit_high" : atk.punch.sfx);

        float dealt = landHit(atk, def, dmg, blocked, parried, atk.punch.knockback, sfx);

        if (!blocked && !parried) {
            fx.sparks(def.headX() + (head ? 0 : 0), head ? def.headY() : def.bodyY(),
                    atk.punch.uppercut ? 2 : (atk.punch.dmg > 8 ? 1 : 0), atk.punch.dmg > 8 ? 1.4f : 0.8f);
            fx.hitstop(atk.punch.dmg > 8 ? 7 : 4);
            fx.shake(atk.punch.dmg > 8 ? 14 : 7);
        } else if (blocked) {
            fx.sparks((atk.x + def.x) / 2f, 560, 3, 0.7f);
            fx.hitstop(3);
            fx.shake(4);
        } else if (parried) {
            fx.sparks(def.x + def.facing * 60, 560, 4, 1.2f);
            fx.flash(0.25f);
            fx.hitstop(10);
            fx.shake(8);
            atk.gainMeter(-8);
            def.gainMeter(14);
        }
    }

    private final int[] atkSpecialStageLanded = new int[2];

    private float landHit(Bot atk, Bot def, float dmg, boolean blocked, boolean parried, float kb, String sfx) {
        float dir = Math.signum(def.x - atk.x);
        float dealt = def.takeHit(dmg, blocked, parried, dir, kb);
        if (!parried) {
            if (!blocked) {
                atk.combo++;
                atk.comboTimer = 75;
                atk.gainMeter(dealt * 1.1f);
                def.gainMeter(dealt * 0.55f);
            }
        }
        fx.sfx(sfx);
        return dealt;
    }

    public int playerCombo() {
        return player.comboTimer > 0 ? player.combo : 0;
    }

    private void timeOver() {
        float ph = player.hp / player.maxHp;
        float rh = rival.hp / rival.maxHp;
        if (Math.abs(ph - rh) < 0.05f) {
            winner = 3;
            fx.announce("DRAW", 3);
        } else {
            winner = ph > rh ? 1 : 2;
            fx.announce(winner == 1 ? "YOU TAKE THE ROUND" : "ROUND LOST", 3);
        }
        grantRound(winner);
        roundState = RS_ROUND_END;
        stateTimer = 0;
        fx.sfx("bell");
    }

    private void endRound() {
        Bot loser = player.isDown() ? player : rival;
        winner = player.isDown() && rival.isDown() ? 3 : (player.isDown() ? 2 : 1);
        grantRound(winner);
        roundState = RS_ROUND_END;
        stateTimer = 0;
    }

    private void grantRound(int w) {
        if (w == 1) playerRounds++;
        else if (w == 2) rivalRounds++;
    }

    private void startNextRound() {
        round++;
        clock = ROUND_FRAMES;
        roundState = RS_INTRO;
        stateTimer = 0;
        winner = 0;
        float ph = player.hp / player.maxHp;
        float rh = rival.hp / rival.maxHp;
        player.reset(player.x, player.facing, new int[]{player.primary, player.secondary, player.accent, player.eye},
                player.name, player.power, player.armor, player.speed, player.reactor);
        rival.reset(rival.x, rival.facing, new int[]{rival.primary, rival.secondary, rival.accent, rival.eye},
                rival.name, rival.power, rival.armor, rival.speed, rival.reactor);
        player.maxHp = 100; rival.maxHp = 100 * ai.profile.hpScale;
        player.hp = 100 * ph; rival.hp = rival.maxHp * rh;
        player.meter *= 0.5f; rival.meter *= 0.5f;
        atkSpecialStageLanded[0] = 0;
        atkSpecialStageLanded[1] = 0;
        fx.zoom(1f);
        fx.announce("ROUND " + round, 0);
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
