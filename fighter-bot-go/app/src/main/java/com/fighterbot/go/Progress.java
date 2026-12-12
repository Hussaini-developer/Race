package com.fighterbot.go;

/**
 * Player progression: ladder progress, credits, upgrades. Pure logic with a
 * compact string serialization so it can be persisted anywhere.
 */
public class Progress {

    public static final String[] UPGRADE_NAMES = {"POWER", "ARMOR", "SERVOS", "REACTOR"};
    public static final String[] UPGRADE_DESC = {
            "+8% punch damage per level",
            "-7% damage taken per level",
            "+5% speed, cheaper actions",
            "+10% meter gain & special damage",
    };

    public int ladderIndex = 0;      // next rival to fight (0..5); 6 = champion
    public int wins = 0;
    public int losses = 0;
    public int credits = 150;
    public final int[] upgrades = new int[4];   // 0..5 each

    public static final int MAX_LEVEL = 5;

    public static int upgradeCost(int level) {
        return 250 * (int) Math.pow(2, level);
    }

    public boolean canBuy(int track) {
        return upgrades[track] < MAX_LEVEL && credits >= upgradeCost(upgrades[track]);
    }

    public boolean buy(int track) {
        if (!canBuy(track)) return false;
        credits -= upgradeCost(upgrades[track]);
        upgrades[track]++;
        return true;
    }

    /** Player combat stats derived from upgrades. */
    public float powerStat()  { return 1f + 0.08f * upgrades[0]; }
    public float armorStat()  { return 1f - 0.07f * upgrades[1]; }
    public float speedStat()  { return 1f + 0.05f * upgrades[2]; }
    public float reactorStat(){ return 1f + 0.10f * upgrades[3]; }
    /** Stamina cost multiplier from SERVOS. */
    public float costStat()   { return 1f - 0.05f * upgrades[2]; }

    public String serialize() {
        StringBuilder sb = new StringBuilder();
        sb.append(ladderIndex).append('|').append(wins).append('|').append(losses).append('|').append(credits);
        for (int u : upgrades) sb.append('|').append(u);
        return sb.toString();
    }

    public static Progress deserialize(String s) {
        Progress p = new Progress();
        if (s == null || s.isEmpty()) return p;
        try {
            String[] parts = s.split("\\|");
            p.ladderIndex = Integer.parseInt(parts[0]);
            p.wins = Integer.parseInt(parts[1]);
            p.losses = Integer.parseInt(parts[2]);
            p.credits = Integer.parseInt(parts[3]);
            for (int i = 0; i < 4 && 4 + i < parts.length; i++) {
                p.upgrades[i] = Integer.parseInt(parts[4 + i]);
            }
        } catch (Exception ignored) {
        }
        return p;
    }

    public boolean isChampion() {
        return ladderIndex >= Opponents.LADDER.length;
    }
}
