package com.fighterbot.go;

/** Ladder data: the six rival bots and their stat/behavior profiles. */
public class Opponents {

    public static class Rival {
        public final String name, title;
        public final int[] colors;      // primary, secondary, accent, eye
        public final float power, armor, speed, reactor;
        public final float aggression;  // 0..1 attack frequency
        public final int reactionFrames;
        public final float blockSkill;  // 0..1 chance to block player punches
        public final int comboLen;
        public final boolean usesSpecial;
        public final float hpScale;
        public final int reward;

        public Rival(String name, String title, int[] colors,
                     float power, float armor, float speed, float reactor,
                     float aggression, int reactionFrames, float blockSkill,
                     int comboLen, boolean usesSpecial, float hpScale, int reward) {
            this.name = name; this.title = title; this.colors = colors;
            this.power = power; this.armor = armor; this.speed = speed; this.reactor = reactor;
            this.aggression = aggression; this.reactionFrames = reactionFrames;
            this.blockSkill = blockSkill; this.comboLen = comboLen;
            this.usesSpecial = usesSpecial; this.hpScale = hpScale; this.reward = reward;
        }
    }

    public static final Rival[] LADDER = {
        new Rival("SCRAPPY-01", "Junkyard Brawler",
            new int[]{0xFFB45A2B, 0xFF7A3A18, 0xFFFFC46B, 0xFFFFD54A},
            0.9f, 0.9f, 0.85f, 0.8f, 0.35f, 26, 0.10f, 1, false, 0.85f, 220),
        new Rival("PISTON", "Assembly-Line Slugger",
            new int[]{0xFF2E6FD8, 0xFF1A3F8A, 0xFF7FD0FF, 0xFF9BE8FF},
            1.0f, 1.0f, 1.0f, 1.0f, 0.5f, 20, 0.22f, 2, false, 1.0f, 320),
        new Rival("VOLTIC", "Live-Wire Fencer",
            new int[]{0xFF9ACD32, 0xFF4E7014, 0xFFE8FF6B, 0xFFD6FF3B},
            0.95f, 1.0f, 1.35f, 1.1f, 0.62f, 14, 0.32f, 3, true, 1.05f, 460),
        new Rival("KRAKEN", "Deep-Sea Demolisher",
            new int[]{0xFF7B4FD8, 0xFF3D2470, 0xFFC09BFF, 0xFFB08CFF},
            1.2f, 1.15f, 0.9f, 1.0f, 0.55f, 18, 0.45f, 2, true, 1.25f, 640),
        new Rival("NEON REAPER", "Back-Alley Executioner",
            new int[]{0xFFD8264A, 0xFF701225, 0xFFFF6B9B, 0xFFFF3355},
            1.25f, 1.05f, 1.25f, 1.3f, 0.78f, 11, 0.52f, 4, true, 1.2f, 900),
        new Rival("OMEGA PRIME", "The Undefeated Champion",
            new int[]{0xFFE8E4D8, 0xFF9A8F5A, 0xFFFFD24A, 0xFFFFE97A},
            1.4f, 1.25f, 1.2f, 1.5f, 0.85f, 8, 0.62f, 5, true, 1.45f, 1500),
    };

    public static Rival get(int index) {
        return LADDER[Math.max(0, Math.min(LADDER.length - 1, index))];
    }
}
