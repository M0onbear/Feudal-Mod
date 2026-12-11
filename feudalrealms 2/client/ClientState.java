package com.feudalrealms.client;

import com.feudalrealms.territory.SettlementPlanner;
import com.feudalrealms.territory.TerritoryMap;

public final class ClientState {
    public static final int[] ZOOMS = {1, 2, 4};

    public static volatile boolean enabled = false;
    public static volatile boolean borders = true;
    public static volatile int zoom = 1;
    public static volatile SettlementPlanner planner;

    private ClientState() {}

    public static TerritoryMap map() {
        SettlementPlanner p = planner;
        return p == null ? null : p.map();
    }
}
