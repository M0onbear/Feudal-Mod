package com.feudalrealms.worldgen;

import com.feudalrealms.territory.Settlement;
import net.minecraft.structure.StructurePiece;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

/** Plans where every building of a settlement goes. Pure layout logic, no world access except heights. */
final class Layouts {
    interface Ground {
        /** First free Y above the terrain surface. */
        int h(int x, int z);

        /** True if there is water above the terrain here. */
        boolean wet(int x, int z);
    }

    private static final int NO_Y = Integer.MIN_VALUE;

    private final Consumer<StructurePiece> out;
    private final Ground g;
    private final int pal;
    private final Random r;
    private final List<int[]> rects = new ArrayList<>();

    private Layouts(Consumer<StructurePiece> out, Ground g, int pal, Random r) {
        this.out = out;
        this.g = g;
        this.pal = pal;
        this.r = r;
    }

    static void build(Settlement s, Ground g, int pal, Consumer<StructurePiece> out) {
        Layouts l = new Layouts(out, g, pal, new Random(s.hash()));
        switch (s.kind()) {
            case VILLAGE -> l.village(s.x(), s.z());
            case TOWN -> l.town(s.x(), s.z(), 32);
            case CASTLE -> l.castle(s.x(), s.z(), s.rank(), true);
            case CASTLE_TOWN -> l.castleTown(s.x(), s.z(), s.rank());
        }
    }

    // ------------------------------------------------------------ placement primitives

    /** Place a piece centred on (cx, cz) at an explicit ground level, with no collision checks. */
    private void put(int kind, int cx, int cz, int rot, int w, int d, int h, int y) {
        int ox = cx - Canvas.tx(w / 2, d / 2, rot);
        int oz = cz - Canvas.tz(w / 2, d / 2, rot);
        out.accept(new BuildingPiece(kind, ox, y, oz, rot, w, d, h, pal, r.nextLong()));
    }

    private void putG(int kind, int cx, int cz, int rot, int w, int d, int h) {
        put(kind, cx, cz, rot, w, d, h, g.h(cx, cz) - 1);
    }

    private void reserve(int minX, int minZ, int maxX, int maxZ) {
        rects.add(new int[]{minX, minZ, maxX, maxZ});
    }

    /** Place on the terrain if the spot is dry and free; returns whether it was placed. */
    private boolean tryPlace(int kind, int cx, int cz, int rot, int w, int d, int h) {
        if (g.wet(cx, cz)) return false;
        int rw = (rot & 1) == 0 ? w : d;
        int rd = (rot & 1) == 0 ? d : w;
        int minX = cx - rw / 2, minZ = cz - rd / 2;
        int maxX = minX + rw - 1, maxZ = minZ + rd - 1;
        for (int[] q : rects) {
            if (minX - 1 <= q[2] && maxX + 1 >= q[0] && minZ - 1 <= q[3] && maxZ + 1 >= q[1]) return false;
        }
        reserve(minX, minZ, maxX, maxZ);
        putG(kind, cx, cz, rot, w, d, h);
        return true;
    }

    private void road(int cx, int cz, int rot) {
        putG(Buildings.ROAD, cx, cz, rot, 8, 3, 3);
    }

    /** A straight run of wall along an axis between a and b (inclusive), cut into short pieces that follow the terrain. */
    private void wallRun(int fixed, boolean alongX, int a, int b, int flatY) {
        int len = b - a + 1;
        if (len <= 0) return;
        int n = (len + 7) / 8;
        for (int i = 0; i < n; i++) {
            int s = a + len * i / n;
            int e = a + len * (i + 1) / n - 1;
            int segLen = e - s + 1;
            if (segLen <= 0) continue;
            int c = s + segLen / 2;
            int cx = alongX ? c : fixed;
            int cz = alongX ? fixed : c;
            int y = flatY != NO_Y ? flatY : g.h(cx, cz) - 1;
            put(Buildings.WALL, cx, cz, alongX ? 0 : 1, segLen, 3, 7, y);
        }
    }

    // ------------------------------------------------------------ village

    private int rot(int dx, int dz) {
        // rotation that makes a door (facing local north) point along (dx, dz)
        if (Math.abs(dx) > Math.abs(dz)) return dx > 0 ? 1 : 3;
        return dz > 0 ? 2 : 0;
    }

    private void houseAt(int cx, int cz, int rot, boolean tall) {
        int w = 5 + r.nextInt(3);
        int d = 5 + r.nextInt(3);
        tryPlace(Buildings.HOUSE, cx, cz, rot, w, d, tall ? 7 : 3);
    }

    private void village(int sx, int sz) {
        reserve(sx - 38, sz - 1, sx + 38, sz + 1);
        for (int i = -4; i <= 4; i++) road(sx + i * 8, sz, 0);

        putG(Buildings.WELL, sx, sz + 7, 0, 5, 5, 4);
        reserve(sx - 3, sz + 5, sx + 3, sz + 9);

        if (r.nextInt(2) == 0) tryPlace(Buildings.CHURCH, sx, sz - 11, 2, 7, 11, 6);
        tryPlace(Buildings.SMITHY, sx + 13, sz + 9, 0, 7, 5, 4);

        int[] north = {-26, -13, 0, 13, 26};
        for (int x : north) if (r.nextInt(5) != 0) houseAt(sx + x, sz - 8, 2, false);
        int[] south = {-26, -13, 13, 26};
        for (int x : south) if (r.nextInt(5) != 0) houseAt(sx + x, sz + 9, 0, false);

        int[][] farms = {{-21, -21}, {21, -21}, {-21, 22}, {21, 22}};
        for (int[] f : farms) if (r.nextInt(5) < 3) tryPlace(Buildings.FARM, sx + f[0], sz + f[1], 0, 9, 9, 2);

        if (r.nextBoolean()) tryPlace(Buildings.STALL, sx - 8, sz + 7, r.nextInt(4), 3, 3, 4);
        if (r.nextBoolean()) tryPlace(Buildings.STALL, sx + 8, sz + 7, r.nextInt(4), 3, 3, 4);
    }

    // ------------------------------------------------------------ town

    private void town(int cx, int cz, int H) {
        reserve(cx - H, cz - 1, cx + H, cz + 1);
        reserve(cx - 1, cz - H, cx + 1, cz + H);
        reserve(cx - 6, cz - 6, cx + 6, cz + 6);
        // keep houses clear of the wall bands
        reserve(cx - H - 2, cz - H - 1, cx + H + 2, cz - H + 1);
        reserve(cx - H - 2, cz + H - 1, cx + H + 2, cz + H + 1);
        reserve(cx - H - 1, cz - H - 2, cx - H + 1, cz + H + 2);
        reserve(cx + H - 1, cz - H - 2, cx + H + 1, cz + H + 2);

        for (int i = -4; i <= 4; i++) {
            road(cx + i * 8, cz, 0);
            road(cx, cz + i * 8, 1);
        }
        int py = g.h(cx, cz) - 1;
        put(Buildings.PLAZA, cx, cz, 0, 11, 11, 3, py);
        put(Buildings.WELL, cx, cz, 0, 5, 5, 4, py);

        // walls: each side has a gate in the middle
        for (int side = 0; side < 4; side++) {
            boolean alongX = side < 2;
            int fixed = switch (side) {
                case 0 -> cz - H;
                case 1 -> cz + H;
                case 2 -> cx - H;
                default -> cx + H;
            };
            int centre = alongX ? cx : cz;
            wallRun(fixed, alongX, centre - H + 3, centre - 5, NO_Y);
            wallRun(fixed, alongX, centre + 5, centre + H - 3, NO_Y);
            int gx = alongX ? cx : fixed;
            int gz = alongX ? fixed : cz;
            put(Buildings.GATE, gx, gz, alongX ? 0 : 1, 9, 5, 9, g.h(gx, gz) - 1);
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                int tx = cx + sx * H, tz = cz + sz * H;
                put(Buildings.TOWER, tx, tz, 0, 5, 5, 11, g.h(tx, tz) - 1);
            }
        }

        // special buildings
        if (r.nextInt(10) < 6) tryPlace(Buildings.CHURCH, cx - 17, cz - 23, 2, 7, 13, 6);
        int[][] tavernSlots = {{15, 8, 0}, {-15, 8, 0}, {15, -8, 2}, {-15, -8, 2}};
        for (int[] s : tavernSlots) if (tryPlace(Buildings.TAVERN, cx + s[0], cz + s[1], s[2], 11, 8, 7)) break;
        int[][] smithSlots = {{-26, 8, 0}, {26, 8, 0}, {26, -8, 2}, {-26, -8, 2}};
        for (int[] s : smithSlots) if (tryPlace(Buildings.SMITHY, cx + s[0], cz + s[1], s[2], 7, 5, 4)) break;

        // houses along the streets
        int[] rowX = {-15, 15, -26, 26};
        for (int x : rowX) {
            for (int z : new int[]{-8, 8}) {
                if (r.nextInt(100) < 85) houseAt(cx + x, cz + z, z > 0 ? 0 : 2, r.nextInt(3) == 0);
            }
        }
        int[] rowZ = {17, 26};
        for (int x : new int[]{-8, 8}) {
            for (int z : rowZ) {
                for (int sign = -1; sign <= 1; sign += 2) {
                    if (r.nextInt(100) < 85) houseAt(cx + x, cz + sign * z, x > 0 ? 3 : 1, r.nextInt(3) == 0);
                }
            }
        }
        int[][] stalls = {{-8, -8}, {8, -8}, {-8, 8}, {8, 8}};
        for (int[] s : stalls) if (r.nextInt(5) < 3) tryPlace(Buildings.STALL, cx + s[0], cz + s[1], r.nextInt(4), 3, 3, 4);
    }

    // ------------------------------------------------------------ castle

    private int castle(int sx, int sz, int rank) {
        int H = 16 + 3 * rank;
        int y0 = (g.h(sx, sz) + g.h(sx - H, sz) + g.h(sx + H, sz) + g.h(sx, sz - H) + g.h(sx, sz + H)) / 5 - 1;

        put(Buildings.PLATFORM, sx, sz, 0, 2 * H + 5, 2 * H + 5, 4, y0);

        wallRun(sz - H, true, sx - H + 3, sx + H - 3, y0);
        wallRun(sz + H, true, sx - H + 3, sx - 5, y0);
        wallRun(sz + H, true, sx + 5, sx + H - 3, y0);
        wallRun(sx - H, false, sz - H + 3, sz + H - 3, y0);
        wallRun(sx + H, false, sz - H + 3, sz + H - 3, y0);
        put(Buildings.GATE, sx, sz + H, 0, 9, 5, 9, y0);

        int t = rank >= 2 ? 7 : 5;
        for (int a = -1; a <= 1; a += 2) {
            for (int b = -1; b <= 1; b += 2) {
                put(Buildings.TOWER, sx + a * H, sz + b * H, 0, t, t, 12 + 2 * rank, y0);
            }
        }

        int k = 11 + 2 * rank;
        int kz = sz - (H - 3 - k / 2 - 1);
        put(Buildings.KEEP, sx, kz, 2, k, k, 13 + rank, y0);

        put(Buildings.HALL, sx - (H - 6), sz + 4, 1, 11, 6, 3, y0);
        put(Buildings.SMITHY, sx + (H - 5), sz + 4, 3, 7, 5, 4, y0);
        put(Buildings.WELL, sx, sz + H / 2 + 2, 0, 5, 5, 4, y0);
        if (rank >= 1) put(Buildings.HALL, sx + (H - 6), sz - 8, 3, 11, 6, 3, y0);
        return H;
    }

    private void castle(int sx, int sz, int rank, boolean withRoad) {
        int H = castle(sx, sz, rank);
        if (withRoad) {
            for (int i = 0; i < 3; i++) road(sx, sz + H + 4 + i * 8, 1);
        }
    }

    private void castleTown(int sx, int sz, int rank) {
        int H = castle(sx, sz, Math.max(1, rank));
        road(sx, sz + H + 4, 1);
        town(sx, sz + H + 38, 30);
    }
}
