package com.fighterbot.go;

/**
 * Pure skeletal pose for a fighting bot. No Android imports so it can be
 * unit-tested on the JVM. All angles in degrees; all offsets in virtual units.
 *
 * Convention: 0 deg points along the facing direction (forward), positive
 * angles rotate downward (clockwise when facing right).
 */
public class Pose {
    public float torsoLean;   // torso rotation
    public float crouch;      // 0..1, lowers hips and bends knees
    public float headTilt;    // head rotation
    public float lShoulder, lElbow;   // lead arm (closer to opponent)
    public float rShoulder, rElbow;   // rear arm
    public float lHip, lKnee, rHip, rKnee;
    public float guard;       // 0..1 fists-up blend
    public float coreGlow;    // 0..1 chest core brightness
    public float bounce;      // idle bob offset

    public Pose set(Pose o) {
        torsoLean = o.torsoLean; crouch = o.crouch; headTilt = o.headTilt;
        lShoulder = o.lShoulder; lElbow = o.lElbow;
        rShoulder = o.rShoulder; rElbow = o.rElbow;
        lHip = o.lHip; lKnee = o.lKnee; rHip = o.rHip; rKnee = o.rKnee;
        guard = o.guard; coreGlow = o.coreGlow; bounce = o.bounce;
        return this;
    }

    public Pose lerp(Pose target, float f) {
        torsoLean += (target.torsoLean - torsoLean) * f;
        crouch += (target.crouch - crouch) * f;
        headTilt += (target.headTilt - headTilt) * f;
        lShoulder += (target.lShoulder - lShoulder) * f;
        lElbow += (target.lElbow - lElbow) * f;
        rShoulder += (target.rShoulder - rShoulder) * f;
        rElbow += (target.rElbow - rElbow) * f;
        lHip += (target.lHip - lHip) * f;
        lKnee += (target.lKnee - lKnee) * f;
        rHip += (target.rHip - rHip) * f;
        rKnee += (target.rKnee - rKnee) * f;
        guard += (target.guard - guard) * f;
        coreGlow += (target.coreGlow - coreGlow) * f;
        bounce += (target.bounce - bounce) * f;
        return this;
    }

    /** Classic boxing idle guard. */
    public static Pose guardPose() {
        Pose p = new Pose();
        p.torsoLean = 6; p.crouch = 0.10f; p.headTilt = -4;
        p.lShoulder = 42; p.lElbow = 118;
        p.rShoulder = 30; p.rElbow = 132;
        p.lHip = 8; p.lKnee = 10; p.rHip = -8; p.rKnee = 12;
        p.guard = 1; p.coreGlow = 0.65f;
        return p;
    }

    /** Fists chambered, weight back — punch windup. */
    public static Pose windup(boolean lead) {
        Pose p = guardPose();
        p.torsoLean = -8; p.crouch = 0.14f;
        if (lead) { p.lShoulder = 62; p.lElbow = 150; }
        else { p.rShoulder = 55; p.rElbow = 158; p.torsoLean = -14; }
        p.coreGlow = 0.85f;
        return p;
    }

    /** Full extension strike. */
    public static Pose strike(boolean lead, boolean uppercut) {
        Pose p = new Pose();
        if (uppercut) {
            p.torsoLean = 14; p.crouch = 0.22f; p.headTilt = -8;
            p.lShoulder = -52; p.lElbow = 38;
            p.rShoulder = 30; p.rElbow = 132;
        } else if (lead) {
            p.torsoLean = 16; p.crouch = 0.12f;
            p.lShoulder = 0; p.lElbow = 2;
            p.rShoulder = 34; p.rElbow = 138;
        } else {
            p.torsoLean = 24; p.crouch = 0.16f;
            p.lShoulder = 44; p.lElbow = 120;
            p.rShoulder = -4; p.rElbow = 4;
        }
        p.lHip = 14; p.lKnee = 8; p.rHip = -16; p.rKnee = 20;
        p.guard = 0; p.coreGlow = 1;
        return p;
    }

    /** Recoil after taking a hit. */
    public static Pose hitReact(boolean head) {
        Pose p = guardPose();
        p.torsoLean = head ? -20 : -12;
        p.headTilt = head ? 18 : 6;
        p.crouch = head ? 0.12f : 0.18f;
        p.lShoulder = 58; p.lElbow = 140;
        p.rShoulder = 52; p.rElbow = 146;
        p.guard = 0.4f; p.coreGlow = 0.5f;
        return p;
    }

    /** Guard up, arms tight. */
    public static Pose blockPose() {
        Pose p = guardPose();
        p.torsoLean = 2; p.crouch = 0.16f; p.headTilt = 4;
        p.lShoulder = 76; p.lElbow = 142;
        p.rShoulder = 70; p.rElbow = 150;
        p.guard = 1; p.coreGlow = 0.45f;
        return p;
    }

    /** Exhausted, arms low, heaving. */
    public static Pose tiredPose() {
        Pose p = new Pose();
        p.torsoLean = 26; p.crouch = 0.24f; p.headTilt = 12;
        p.lShoulder = 78; p.lElbow = 36;
        p.rShoulder = 72; p.rElbow = 30;
        p.lHip = 10; p.lKnee = 18; p.rHip = -10; p.rKnee = 20;
        p.guard = 0; p.coreGlow = 0.3f;
        return p;
    }

    /** Charging the overdrive blast. */
    public static Pose chargePose() {
        Pose p = guardPose();
        p.torsoLean = -10; p.crouch = 0.2f;
        p.lShoulder = 20; p.lElbow = 160;
        p.rShoulder = 14; p.rElbow = 166;
        p.coreGlow = 1;
        return p;
    }

    /** Downed / KO sprawl. */
    public static Pose koPose() {
        Pose p = new Pose();
        p.torsoLean = -58; p.crouch = 0.85f; p.headTilt = 30;
        p.lShoulder = 120; p.lElbow = 10;
        p.rShoulder = 104; p.rElbow = 20;
        p.lHip = 60; p.lKnee = 50; p.rHip = 40; p.rKnee = 70;
        p.guard = 0; p.coreGlow = 0.05f;
        return p;
    }
}
