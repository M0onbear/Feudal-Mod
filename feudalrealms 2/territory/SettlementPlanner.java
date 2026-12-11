package com.feudalrealms.territory;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Decides where settlements go, as a pure function of the world seed.
 *
 * Every barony has a seat (a castle, or a castle town if the barony is also the seat
 * of a county, duchy or kingdom), usually one walled town, and a few villages, all
 * kept inside the barony's own borders.
 */
public final class SettlementPlanner {
    private static final int MAX_CACHE = 4096;

    private final TerritoryMap map;
    private final ConcurrentHashMap<Cell, List<Settlement>> cache = new ConcurrentHashMap<>();

    public SettlementPlanner(long worldSeed) {
        this.map = new TerritoryMap(worldSeed);
    }

    public TerritoryMap map() {
        return map;
    }

    /** The settlement whose centre lies in this chunk, or null. */
    public Settlement siteInChunk(int chunkX, int chunkZ) {
        int size = Tier.BARONY.cellSize;
        int gx = Math.floorDiv(chunkX * 16 + 8, size);
        int gz = Math.floorDiv(chunkZ * 16 + 8, size);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Cell b = map.cell(Tier.BARONY, gx + dx, gz + dz);
                for (Settlement s : sitesOf(b)) {
                    if ((s.x() >> 4) == chunkX && (s.z() >> 4) == chunkZ) {
                        return s;
                    }
                }
            }
        }
        return null;
    }

    /** All settlements around a position, nearest first. */
    public List<Settlement> near(int x, int z, int cellRadius) {
        int size = Tier.BARONY.cellSize;
        int gx = Math.floorDiv(x, size);
        int gz = Math.floorDiv(z, size);
        List<Settlement> all = new ArrayList<>();
        for (int dx = -cellRadius; dx <= cellRadius; dx++) {
            for (int dz = -cellRadius; dz <= cellRadius; dz++) {
                all.addAll(sitesOf(map.cell(Tier.BARONY, gx + dx, gz + dz)));
            }
        }
        all.sort((a, b) -> Long.compare(dist2(a, x, z), dist2(b, x, z)));
        return all;
    }

    public static long dist2(Settlement s, int x, int z) {
        long dx = (long) s.x() - x;
        long dz = (long) s.z() - z;
        return dx * dx + dz * dz;
    }

    public List<Settlement> sitesOf(Cell barony) {
        List<Settlement> list = cache.get(barony);
        if (list == null) {
            list = compute(barony);
            if (cache.size() > MAX_CACHE) {
                cache.clear();
            }
            cache.put(barony, list);
        }
        return list;
    }

    private List<Settlement> compute(Cell b) {
        List<Settlement> out = new ArrayList<>();
        Random r = new Random(map.hashOf(b, 300));

        int rank = rankOf(b);
        Settlement.Kind seatKind = rank == 0 ? Settlement.Kind.CASTLE : Settlement.Kind.CASTLE_TOWN;
        out.add(new Settlement(seatKind, b.seedX(), b.seedZ(), rank, r.nextLong()));

        if (r.nextInt(100) < 70) {
            tryAdd(out, b, r, Settlement.Kind.TOWN, 150, 260);
        }
        int villages = 2 + r.nextInt(3);
        for (int i = 0; i < villages; i++) {
            tryAdd(out, b, r, Settlement.Kind.VILLAGE, 120, 290);
        }
        return out;
    }

    private void tryAdd(List<Settlement> out, Cell b, Random r, Settlement.Kind kind, int minDist, int maxDist) {
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = r.nextDouble() * Math.PI * 2;
            int dist = minDist + r.nextInt(maxDist - minDist + 1);
            int x = b.seedX() + (int) Math.round(Math.cos(angle) * dist);
            int z = b.seedZ() + (int) Math.round(Math.sin(angle) * dist);
            if (!map.cellAt(Tier.BARONY, x, z).equals(b)) {
                continue; // would fall in a neighbouring barony
            }
            boolean ok = true;
            for (Settlement o : out) {
                long dx = (long) o.x() - x;
                long dz = (long) o.z() - z;
                long need = o.kind() == Settlement.Kind.CASTLE_TOWN ? 150 : 110;
                if (dx * dx + dz * dz < need * need) {
                    ok = false;
                    break;
                }
            }
            if (ok) {
                out.add(new Settlement(kind, x, z, 0, r.nextLong()));
                return;
            }
        }
    }

    /** 0 = ordinary barony; 1/2/3 = also the seat of a county/duchy/kingdom. */
    private int rankOf(Cell b) {
        Realm re = map.realmAt(b.seedX(), b.seedZ());
        int rank = 0;
        if (isSeat(re.county(), b)) rank = 1;
        if (isSeat(re.duchy(), b)) rank = 2;
        if (isSeat(re.kingdom(), b)) rank = 3;
        return rank;
    }

    private boolean isSeat(Cell higher, Cell b) {
        return map.cellAt(Tier.BARONY, higher.seedX(), higher.seedZ()).equals(b);
    }
}
