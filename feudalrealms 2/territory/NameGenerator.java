package com.feudalrealms.territory;

import java.util.Random;

/** Deterministic names for territories and their rulers. */
public final class NameGenerator {
    private static final String[] START = {
        "Ash", "Oak", "Elm", "Stone", "Raven", "Wolf", "Iron", "Green", "Black", "White",
        "Red", "High", "Low", "North", "South", "East", "West", "Silver", "Gold", "Storm",
        "Frost", "Thorn", "Briar", "Hollow", "Mist", "Crow", "Hart", "Fair", "Dun", "Kings"
    };
    private static final String[] END = {
        "ford", "wick", "ton", "bury", "haven", "moor", "vale", "wood", "field", "crest",
        "gate", "hold", "stead", "marsh", "dale", "bridge", "mere", "cliff", "watch", "shire"
    };
    private static final String[] KINGDOM_START = {
        "Aur", "Bel", "Cal", "Dor", "El", "Fen", "Gal", "Hel", "Ith", "Kor",
        "Lor", "Mar", "Nor", "Ost", "Per", "Ran", "Sel", "Tar", "Val", "Wes"
    };
    private static final String[] KINGDOM_END = {
        "ia", "land", "mark", "reach", "heim", "onia", "dor", "ria", "gard", "vania"
    };
    private static final String[] MALE = {
        "Aldric", "Bertram", "Cedric", "Edmund", "Godfrey", "Hugh", "Osric", "Roland",
        "Stephen", "Theobald", "Walter", "Warin", "Alaric", "Leofric", "Baldwin", "Gervase"
    };
    private static final String[] FEMALE = {
        "Matilda", "Eleanor", "Isolde", "Adela", "Godiva", "Rowena", "Edith", "Maud",
        "Alys", "Beatrice", "Cecily", "Emma", "Joan", "Margery", "Sybil", "Agnes"
    };

    private NameGenerator() {}

    public static String territoryName(long hash, Tier tier) {
        Random r = new Random(hash);
        if (tier == Tier.KINGDOM) {
            return KINGDOM_START[r.nextInt(KINGDOM_START.length)] + KINGDOM_END[r.nextInt(KINGDOM_END.length)];
        }
        return START[r.nextInt(START.length)] + END[r.nextInt(END.length)];
    }

    /** Roughly one ruler in four is a woman. */
    public static boolean rulerIsFemale(long hash) {
        return new Random(hash ^ 0x7A3F1L).nextInt(4) == 0;
    }

    public static String rulerName(long hash) {
        Random r = new Random(hash ^ 0x5DEECE66DL);
        String[] pool = rulerIsFemale(hash) ? FEMALE : MALE;
        return pool[r.nextInt(pool.length)];
    }
}
