package com.feudalrealms.territory;

/**
 * Pure function from (world seed, x, z) to a nested feudal hierarchy.
 *
 * Each tier is a jittered grid of seed points; every position belongs to the nearest
 * seed (a Voronoi cell). Nesting is achieved by assigning each lower-tier seat to the
 * nearest seed of the next tier up, so a barony is never split between two counties.
 *
 * Nothing here is stored or depends on generated terrain, so any chunk can query it
 * independently during world generation.
 */
public final class TerritoryMap {
    private static final double JITTER_MIN = 0.15;
    private static final double JITTER_RANGE = 0.70;

    private final long worldSeed;

    public TerritoryMap(long worldSeed) {
        this.worldSeed = worldSeed;
    }

    public long worldSeed() {
        return worldSeed;
    }

    public Realm realmAt(int x, int z) {
        Cell barony = cellAt(Tier.BARONY, x, z);
        Cell county = cellAt(Tier.COUNTY, barony.seedX(), barony.seedZ());
        Cell duchy = cellAt(Tier.DUCHY, county.seedX(), county.seedZ());
        Cell kingdom = cellAt(Tier.KINGDOM, duchy.seedX(), duchy.seedZ());
        return new Realm(barony, county, duchy, kingdom);
    }

    /** Nearest seed of the given tier to (x, z). */
    public Cell cellAt(Tier tier, int x, int z) {
        int gx = Math.floorDiv(x, tier.cellSize);
        int gz = Math.floorDiv(z, tier.cellSize);
        Cell best = null;
        long bestDist = Long.MAX_VALUE;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Cell c = cell(tier, gx + dx, gz + dz);
                long ddx = (long) c.seedX() - x;
                long ddz = (long) c.seedZ() - z;
                long d = ddx * ddx + ddz * ddz;
                if (d < bestDist) {
                    bestDist = d;
                    best = c;
                }
            }
        }
        return best;
    }

    /** The seed point for a specific grid cell. */
    public Cell cell(Tier tier, int cx, int cz) {
        long h = hash(tier.ordinal(), cx, cz);
        double u = ((h >>> 11) & 0x1FFFFFFFFFFFFFL) / (double) (1L << 53);
        double v = (((mix(h)) >>> 11) & 0x1FFFFFFFFFFFFFL) / (double) (1L << 53);
        int sx = cx * tier.cellSize + (int) ((JITTER_MIN + JITTER_RANGE * u) * tier.cellSize);
        int sz = cz * tier.cellSize + (int) ((JITTER_MIN + JITTER_RANGE * v) * tier.cellSize);
        return new Cell(tier, cx, cz, sx, sz);
    }

    public String nameOf(Cell c) {
        return NameGenerator.territoryName(hash(c.tier().ordinal() + 17, c.cx(), c.cz()), c.tier());
    }

    public String rulerOf(Cell c) {
        return NameGenerator.rulerName(hash(c.tier().ordinal() + 91, c.cx(), c.cz()));
    }

    /** Gendered title, e.g. "Baron" or "Baroness". */
    public String rulerTitleOf(Cell c) {
        boolean female = NameGenerator.rulerIsFemale(hash(c.tier().ordinal() + 91, c.cx(), c.cz()));
        return female ? c.tier().femaleRulerTitle : c.tier().rulerTitle;
    }

    /** Stable per-territory hash for deriving anything else (settlement layout, etc). */
    public long hashOf(Cell c, int salt) {
        return hash(c.tier().ordinal() + salt, c.cx(), c.cz());
    }

    private long hash(int salt, int cx, int cz) {
        long a = mix(worldSeed ^ ((long) salt * 0x9E3779B97F4A7C15L));
        a = mix(a ^ ((long) cx * 0xC2B2AE3D27D4EB4FL));
        a = mix(a ^ ((long) cz * 0x165667B19E3779F9L));
        return a;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
