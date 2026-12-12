package com.fighterbot.go;

/**
 * Fighter entity: kinematics, combat state machine, stamina/meter, and
 * procedural animation. Pure Java (no Android imports) so the combat logic
 * is JVM-testable.
 */
public class Bot {

    public static final int ST_IDLE = 0;
    public static final int ST_WALK = 1;
    public static final int ST_DASH = 2;
    public static final int ST_PUNCH = 3;
    public static final int ST_BLOCK = 4;
    public static final int ST_HIT = 5;
    public static final int ST_KO = 6;
    public static final int ST_CHARGE = 7;   // special windup
    public static final int ST_SPECIAL = 8;  // scripted overdrive rush
    public static final int ST_VICTORY = 9;

    /** Punch archetype. */
    public static class Punch {
        public final int windup, active, recovery;
        public final float dmg, reach, radius, knockback, staminaCost, meterGain;
        public final boolean uppercut;
        public final String sfx;

        public Punch(int windup, int active, int recovery, float dmg, float reach,
                     float radius, float knockback, float staminaCost, float meterGain,
                     boolean uppercut, String sfx) {
            this.windup = windup; this.active = active; this.recovery = recovery;
            this.dmg = dmg; this.reach = reach; this.radius = radius;
            this.knockback = knockback; this.staminaCost = staminaCost;
            this.meterGain = meterGain; this.uppercut = uppercut; this.sfx = sfx;
        }

        public int totalFrames() { return windup + active + recovery; }
    }

    public static final Punch JAB = new Punch(8, 3, 11, 5.5f, 148, 26, 3.0f, 7, 6, false, "jab");
    public static final Punch HOOK = new Punch(15, 4, 19, 12f, 165, 34, 8.0f, 15, 11, false, "heavy");
    public static final Punch UPPER = new Punch(18, 4, 22, 14f, 130, 36, 10.0f, 18, 13, true, "heavy");
    public static final Punch SPEC_HIT = new Punch(0, 3, 0, 11f, 175, 40, 6.0f, 0, 0, false, "special");

    public String name;
    public int primary, secondary, accent;   // ARGB colors
    public int eye;

    public float x, vx;
    public int facing = 1;                   // 1 = faces right (toward +x)
    public float maxHp = 100;
    public float hp = 100;
    public float stamina = 100;
    public float meter = 0;                  // 0..100
    public float power = 1.0f;               // damage multiplier
    public float armor = 1.0f;               // damage-taken divisor
    public float speed = 1.0f;               // move/action speed multiplier
    public float reactor = 1.0f;             // meter gain multiplier

    public int state = ST_IDLE;
    public int timer = 0;                    // frames in current state
    public Punch punch;                      // current punch
    public boolean hasHit;                   // landed during active phase
    public int specialStage = 0;             // 0..2 during SPECIAL
    public int specialTimer = 0;
    public int combo = 0;
    public int comboTimer = 0;
    public float knockbackVx;
    public int flashTimer;                   // white hit-flash
    public int downCount;                    // KO fall progress 0..1 in frames
    public int blockFrames;                  // how long block has been held

    public final Pose pose = Pose.guardPose();
    public final Pose target = Pose.guardPose();
    private float animTime;

    public boolean isAttacking() {
        return state == ST_PUNCH || state == ST_SPECIAL;
    }

    public boolean isBlocking() {
        return state == ST_BLOCK;
    }

    public boolean isDown() {
        return state == ST_KO;
    }

    public boolean canAct() {
        return state == ST_IDLE || state == ST_WALK || state == ST_DASH;
    }

    public boolean exhausted() {
        return stamina < 15;
    }

    public void reset(float startX, int facingDir, int[] colors, String botName,
                      float powerStat, float armorStat, float speedStat, float reactorStat) {
        x = startX; facing = facingDir;
        primary = colors[0]; secondary = colors[1]; accent = colors[2]; eye = colors[3];
        name = botName;
        power = powerStat; armor = armorStat; speed = speedStat; reactor = reactorStat;
        hp = maxHp; stamina = 100; meter = 0;
        state = ST_IDLE; timer = 0; combo = 0; comboTimer = 0;
        knockbackVx = 0; flashTimer = 0; downCount = 0; specialStage = 0;
        punch = null; hasHit = false;
        pose.set(Pose.guardPose());
        target.set(Pose.guardPose());
        animTime = 0;
    }

    public void walk(int dir, boolean forward) {
        if (!canAct()) return;
        state = ST_WALK;
        float base = forward ? 4.4f : 3.4f;
        vx = dir * base * speed * (exhausted() ? 0.45f : 1f);
        facing = dir != 0 ? dir : facing;
    }

    public void dash(int dir) {
        if (!canAct() || exhausted()) return;
        state = ST_DASH;
        timer = 0;
        vx = dir * 11f * speed;
        facing = dir;
    }

    public boolean startPunch(Punch p) {
        boolean cancelWindow = state == ST_PUNCH && punch != null
                && timer > punch.windup + punch.active + punch.recovery * 0.35f;
        if (!cancelWindow && !canAct()) return false;
        if (stamina < p.staminaCost || exhausted()) return false;
        state = ST_PUNCH;
        timer = 0;
        punch = p;
        hasHit = false;
        stamina -= p.staminaCost;
        return true;
    }

    public void setBlocking(boolean on) {
        if (on && canAct() && !exhausted()) {
            if (state != ST_BLOCK) blockFrames = 0;
            state = ST_BLOCK;
        } else if (!on && state == ST_BLOCK) {
            state = ST_IDLE;
        }
    }

    public int blockHeldFrames() {
        return blockFrames;
    }

    public boolean canSpecial() {
        return meter >= 100 && canAct() && !exhausted();
    }

    public void startSpecial() {
        state = ST_CHARGE;
        timer = 0;
        meter = 0;
    }

    /** Called each frame by the fight. Returns punch phase this frame, or -1. */
    public static final int PH_NONE = -1, PH_WINDUP = 0, PH_ACTIVE = 1, PH_RECOVER = 2;

    public int update(boolean opponentDown, float arenaLeft, float arenaRight) {
        animTime += 1;
        if (flashTimer > 0) flashTimer--;
        if (comboTimer > 0) { comboTimer--; if (comboTimer == 0) combo = 0; }
        stamina = Math.min(100, stamina + (state == ST_BLOCK ? 0.12f : 0.42f));
        if (meter > 0 && state != ST_CHARGE) meter = Math.max(0, meter - 0.005f);

        // knockback momentum
        x += knockbackVx;
        knockbackVx *= 0.86f;
        if (Math.abs(knockbackVx) < 0.05f) knockbackVx = 0;

        // movement momentum
        if (state == ST_WALK || state == ST_DASH) {
            x += vx;
            if (state == ST_DASH) {
                timer++;
                vx *= 0.92f;
                if (timer > 12) state = ST_IDLE;
            }
        }
        x = clamp(x, arenaLeft, arenaRight);

        int phase = PH_NONE;
        switch (state) {
            case ST_WALK:
                if (Math.abs(vx) < 0.1f) state = ST_IDLE;
                break;
            case ST_PUNCH:
                timer++;
                if (timer <= punch.windup) phase = PH_WINDUP;
                else if (timer <= punch.windup + punch.active) phase = PH_ACTIVE;
                else phase = PH_RECOVER;
                if (timer >= punch.totalFrames()) {
                    state = ST_IDLE;
                    punch = null;
                }
                break;
            case ST_CHARGE:
                timer++;
                if (timer >= 34) {
                    state = ST_SPECIAL;
                    timer = 0;
                    specialStage = 0;
                    specialTimer = 0;
                }
                break;
            case ST_SPECIAL:
                timer++;
                specialTimer++;
                // scripted: each stage = 18f with active at 8..11
                int local = specialTimer % 18;
                if (specialTimer % 18 == 0 && specialTimer > 0) specialStage++;
                if (specialStage > 2) {
                    state = ST_IDLE;
                    specialStage = 0;
                } else {
                    phase = (local >= 8 && local <= 11) ? PH_ACTIVE : PH_WINDUP;
                }
                break;
            case ST_HIT:
                timer++;
                if (timer >= 14) state = ST_IDLE;
                break;
            case ST_BLOCK:
                blockFrames++;
                break; // exits via setBlocking(false)
            case ST_KO:
                timer++;
                downCount = Math.min(30, downCount + 1);
                break;
            case ST_VICTORY:
                timer++;
                break;
        }

        computePose();
        return phase;
    }

    /** Apply incoming damage. Returns actual damage dealt. */
    public float takeHit(float rawDmg, boolean blocked, boolean parried, float kbDir, float kbForce) {
        if (parried) {
            state = ST_HIT; timer = 20; knockbackVx = kbDir * 2.5f;
            return 0;
        }
        float dmg = blocked ? rawDmg * 0.18f : rawDmg;
        dmg = dmg / armor;
        hp = Math.max(0, hp - dmg);
        flashTimer = 6;
        if (!blocked) {
            knockbackVx = kbDir * kbForce;
            if (hp <= 0) {
                state = ST_KO; timer = 0; downCount = 0;
            } else {
                state = ST_HIT; timer = 0;
                combo = 0;
            }
        } else {
            stamina = Math.max(0, stamina - 9);
            knockbackVx = kbDir * kbForce * 0.35f;
        }
        return dmg;
    }

    public void gainMeter(float amount) {
        meter = Math.max(0, Math.min(100, meter + amount * reactor));
    }

    /** Fist world position during active frames (for hit detection + rendering). */
    public float fistX() {
        float reach = punch != null ? punch.reach : 100;
        if (state == ST_SPECIAL) reach = SPEC_HIT.reach;
        return x + facing * reach * strikeProgress();
    }

    public float fistY() {
        if (state == ST_SPECIAL) return 505;
        if (punch == null) return 505;
        if (punch.uppercut) return 545 - 45 * strikeProgress();
        if (punch.dmg <= 8) return 490;   // jab targets the head
        return 560;                        // hook digs at the body
    }

    public float strikeProgress() {
        if (state == ST_PUNCH && punch != null) {
            int t = timer;
            if (t <= punch.windup) {
                float f = t / (float) punch.windup;
                return f * f * 0.18f;      // slight telegraph extension
            } else if (t <= punch.windup + punch.active) {
                float f = (t - punch.windup) / (float) punch.active;
                return 0.18f + 0.82f * f;  // snap out
            } else {
                float f = (t - punch.windup - punch.active) / (float) punch.recovery;
                return 1 - f * f;          // retract
            }
        }
        if (state == ST_SPECIAL) {
            int local = specialTimer % 18;
            if (local >= 8 && local <= 11) return (local - 8) / 3f;
            return 0.2f;
        }
        return 0;
    }

    /** Head hurt-circle center. */
    public float headX() { return x + facing * 6; }
    public float headY() { return 478; }
    /** Torso hurt-circle center. */
    public float bodyX() { return x; }
    public float bodyY() { return 585; }

    private void computePose() {
        float idle = (float) Math.sin(animTime * 0.09) * 4;
        Pose base = Pose.guardPose();
        base.bounce = idle * 0.6f;
        float speedF = 1f; // pose lerp factor
        switch (state) {
            case ST_IDLE: {
                float exh = exhausted() ? 1 : 0;
                base.bounce = idle;
                if (exh > 0) base.set(blend(Pose.guardPose(), Pose.tiredPose(), 0.75f));
                break;
            }
            case ST_WALK: {
                float sw = (float) Math.sin(animTime * 0.28);
                base.bounce = Math.abs(sw) * 5;
                base.lHip = sw * 16; base.lKnee = 10 + Math.max(0, -sw) * 18;
                base.rHip = -sw * 16; base.rKnee = 10 + Math.max(0, sw) * 18;
                base.crouch = 0.12f + Math.abs(sw) * 0.03f;
                break;
            }
            case ST_DASH:
                base = Pose.chargePose();
                base.torsoLean = 22;
                base.guard = 0.6f;
                break;
            case ST_PUNCH: {
                int ph = phaseOf();
                if (ph == PH_WINDUP) base = Pose.windup(punch != null && !punch.uppercut);
                else if (ph == PH_ACTIVE) base = Pose.strike(punch != null && punch.windup <= 10, punch != null && punch.uppercut);
                else base = Pose.guardPose();
                break;
            }
            case ST_SPECIAL: {
                int local = specialTimer % 18;
                if (local >= 8) base = Pose.strike(local % 2 == 0, specialStage == 2);
                else base = Pose.windup(specialStage % 2 == 0);
                break;
            }
            case ST_CHARGE:
                base = Pose.chargePose();
                base.bounce = (float) Math.sin(animTime * 0.6) * 3;
                break;
            case ST_BLOCK:
                base = Pose.blockPose();
                break;
            case ST_HIT:
                base = Pose.hitReact(timer < 8);
                break;
            case ST_KO: {
                Pose ko = Pose.koPose();
                base = blend(Pose.hitReact(true), ko, downCount / 30f);
                break;
            }
            case ST_VICTORY: {
                float sw = (float) Math.sin(animTime * 0.15);
                base = Pose.chargePose();
                base.torsoLean = -8;
                base.lShoulder = -30 - sw * 30; base.lElbow = 20;
                base.rShoulder = -30 + sw * 30; base.rElbow = 20;
                base.coreGlow = 1;
                break;
            }
        }
        speedF = 0.22f + 0.5f * speed;
        if (state == ST_PUNCH && phaseOf() == PH_ACTIVE) speedF = 0.85f;
        if (state == ST_HIT) speedF = 0.75f;
        if (state == ST_KO) speedF = 0.10f;
        pose.lerp(base, speedF);
    }

    private int phaseOf() {
        if (punch == null) return PH_NONE;
        if (timer <= punch.windup) return PH_WINDUP;
        if (timer <= punch.windup + punch.active) return PH_ACTIVE;
        return PH_RECOVER;
    }

    private static Pose blend(Pose a, Pose b, float f) {
        Pose p = new Pose();
        p.set(a);
        p.lerp(b, f);
        return p;
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
