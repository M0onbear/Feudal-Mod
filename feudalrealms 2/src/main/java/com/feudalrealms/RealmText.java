package com.feudalrealms;

import com.feudalrealms.territory.Cell;
import com.feudalrealms.territory.Realm;
import com.feudalrealms.territory.Tier;
import com.feudalrealms.territory.TerritoryMap;

/** Formatting helpers shared by the command and the border notifications. */
final class RealmText {
    private RealmText() {}

    static String line(TerritoryMap map, Cell c) {
        return c.tier().title + " of " + map.nameOf(c)
                + " - " + map.rulerTitleOf(c) + " " + map.rulerOf(c)
                + " (seat at " + c.seedX() + ", " + c.seedZ() + ")";
    }

    static String[] chain(TerritoryMap map, Realm r) {
        Tier[] order = {Tier.BARONY, Tier.COUNTY, Tier.DUCHY, Tier.KINGDOM};
        String[] out = new String[order.length];
        for (int i = 0; i < order.length; i++) {
            out[i] = line(map, r.get(order[i]));
        }
        return out;
    }
}
