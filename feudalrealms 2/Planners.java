package com.feudalrealms;

import com.feudalrealms.territory.SettlementPlanner;

/** Shared settlement planner for the current world seed. */
public final class Planners {
    private static volatile SettlementPlanner current;

    private Planners() {}

    public static SettlementPlanner get(long seed) {
        SettlementPlanner p = current;
        if (p == null || p.map().worldSeed() != seed) {
            synchronized (Planners.class) {
                p = current;
                if (p == null || p.map().worldSeed() != seed) {
                    p = new SettlementPlanner(seed);
                    current = p;
                }
            }
        }
        return p;
    }
}
