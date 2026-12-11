package com.feudalrealms.territory;

/** Levels of the feudal hierarchy, lowest to highest. */
public enum Tier {
    BARONY(600, "Barony", "Baron", "Baroness"),
    COUNTY(2000, "County", "Count", "Countess"),
    DUCHY(6000, "Duchy", "Duke", "Duchess"),
    KINGDOM(20000, "Kingdom", "King", "Queen");

    /** Size in blocks of the jittered grid cell used to place this tier's seed points. */
    public final int cellSize;
    public final String title;
    public final String rulerTitle;
    public final String femaleRulerTitle;

    Tier(int cellSize, String title, String rulerTitle, String femaleRulerTitle) {
        this.cellSize = cellSize;
        this.title = title;
        this.rulerTitle = rulerTitle;
        this.femaleRulerTitle = femaleRulerTitle;
    }
}
