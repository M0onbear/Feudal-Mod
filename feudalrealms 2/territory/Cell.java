package com.feudalrealms.territory;

/** One territory: a Voronoi cell identified by its grid cell and seed point (the seat). */
public record Cell(Tier tier, int cx, int cz, int seedX, int seedZ) {
    /** Stable identifier, unique per (tier, cx, cz). */
    public long key() {
        return ((long) tier.ordinal() << 60) ^ ((long) cx * 0x9E3779B1L) ^ ((long) cz << 30) ^ cz;
    }
}
