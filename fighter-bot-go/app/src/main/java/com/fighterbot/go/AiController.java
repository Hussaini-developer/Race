package com.fighterbot.go;

/**
 * Pure-logic AI controller. Produces intents each think-tick; the fight
 * executes them against the player bot.
 */
public class AiController {

    public interface Inputs {
        float myX();
        float oppX();
        boolean oppAttacking();      // opponent in windup/active
        boolean oppBlocking();
        boolean oppDown();
        boolean iDown();
        float myStamina();
        boolean meterFull();
        float dist();
    }

    public final Opponents.Rival profile;
    private int thinkTimer;
    private int plan;            // 0 idle, 1 advance, 2 retreat, 3 jab, 4 hook, 5 upper, 6 block, 7 special, 8 dash-in
    private int planTimer;
    private int comboLeft;
    private final java.util.Random rng;

    public AiController(Opponents.Rival profile, long seed) {
        this.profile = profile;
        this.rng = new java.util.Random(seed);
        plan = 0;
        planTimer = 0;
    }

    /** Advance decision making. Returns chosen intent or 0 for none. */
    public int think(Inputs in, float dist) {
        if (in.iDown() || in.oppDown()) return 0;

        thinkTimer--;
        planTimer--;

        // reactive block: enemy punch incoming
        if (in.oppAttacking() && dist < 190 && rng.nextFloat() < profile.blockSkill) {
            return in.oppAttacking() && rng.nextFloat() < 0.75f ? 6 : 0;
        }

        if (planTimer > 0) return plan;

        thinkTimer = Math.max(4, profile.reactionFrames);

        float roll = rng.nextFloat();
        boolean inRange = dist < 175;
        boolean closeRange = dist < 120;

        if (profile.usesSpecial && in.meterFull() && roll < 0.5f && inRange) {
            plan = 7; planTimer = 4; return plan;
        }

        if (!inRange) {
            if (roll < profile.aggression + 0.25f) {
                plan = rng.nextFloat() < 0.3f ? 8 : 1;   // dash or advance
            } else if (roll < 0.85f) {
                plan = 1;
            } else {
                plan = 2;   // reposition
            }
        } else if (inRange && in.myStamina() > 30) {
            if (comboLeft > 0) {
                comboLeft--;
                plan = pickPunch(closeRange);
            } else if (roll < profile.aggression) {
                comboLeft = Math.max(0, profile.comboLen - 1);
                plan = pickPunch(closeRange);
            } else if (roll < profile.aggression + 0.15f) {
                plan = 2;    // back off after pressure
            } else if (roll < profile.aggression + 0.3f) {
                plan = 6;    // guard moment
            } else {
                plan = 1;    // circle
            }
        } else {
            // exhausted: retreat and recover
            plan = 2;
        }

        planTimer = plan >= 3 ? 10 : 14 + rng.nextInt(16);
        return plan;
    }

    private int pickPunch(boolean closeRange) {
        float r = rng.nextFloat();
        if (closeRange && r < 0.3f) return 5;            // uppercut
        if (r < 0.55f) return 3;                          // jab
        return 4;                                         // hook
    }
}
