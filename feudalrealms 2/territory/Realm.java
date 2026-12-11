package com.feudalrealms.territory;

/** The full chain of lords above a position. */
public record Realm(Cell barony, Cell county, Cell duchy, Cell kingdom) {
    public Cell get(Tier t) {
        return switch (t) {
            case BARONY -> barony;
            case COUNTY -> county;
            case DUCHY -> duchy;
            case KINGDOM -> kingdom;
        };
    }
}
