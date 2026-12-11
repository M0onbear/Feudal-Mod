package com.feudalrealms.worldgen;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.WallTorchBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.util.math.Direction;

import java.util.Random;

/** Code-drawn building designs. All coordinates are local; the door faces local north (-z). */
final class Buildings {
    static final int HOUSE = 0, WELL = 1, FARM = 2, CHURCH = 3, SMITHY = 4, STALL = 5, WALL = 6,
            GATE = 7, TOWER = 8, KEEP = 9, ROAD = 10, PLAZA = 11, PLATFORM = 12, HALL = 13, TAVERN = 14;

    private static final BlockState AIR = Blocks.AIR.getDefaultState();
    private static final BlockState GLASS = Blocks.GLASS.getDefaultState();
    private static final BlockState LANTERN_HANGING = Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true);

    private Buildings() {}

    record Style(BlockState wall, BlockState pillar, BlockState floor, BlockState found,
                 Block roofStairs, Block roofSlab, Block door) {}

    static Style townStyle(Palette p) {
        return new Style(p.planks, p.log, p.planks, p.cobble, p.roofStairs, p.roofSlab, p.door);
    }

    static Style stoneStyle(Palette p) {
        return new Style(p.stone, p.cobble, p.planks, p.cobble,
                Blocks.COBBLESTONE_STAIRS, Blocks.COBBLESTONE_SLAB, p.door);
    }

    static void draw(int kind, Canvas c, int w, int d, int h, Palette p, long seed) {
        Random r = new Random(seed);
        switch (kind) {
            case HOUSE -> house(c, w, d, h, townStyle(p), r, r.nextInt(3) > 0, false);
            case TAVERN -> house(c, w, d, h, townStyle(p), r, true, true);
            case HALL -> house(c, w, d, h, stoneStyle(p), r, false, false);
            case CHURCH -> church(c, w, d, h, p, r);
            case WELL -> well(c, p, r);
            case FARM -> farm(c, w, d, p, r);
            case SMITHY -> smithy(c, w, d, p);
            case STALL -> stall(c, p, r);
            case WALL -> wall(c, w, p, r);
            case GATE -> gate(c, p);
            case TOWER -> tower(c, w, h, p);
            case KEEP -> keep(c, w, h, p);
            case ROAD -> road(c, w, d, p);
            case PLAZA -> plaza(c, w, d, p, r);
            case PLATFORM -> platform(c, w, d, p, r);
            default -> { }
        }
    }

    // ---------------------------------------------------------------- helpers

    private static BlockState stairs(Block b, Direction facing) {
        return b.getDefaultState().with(StairsBlock.FACING, facing);
    }

    private static void door(Canvas c, int x, int y, int z, Block door) {
        BlockState b = door.getDefaultState().with(DoorBlock.FACING, Direction.NORTH);
        c.set(x, y, z, b.with(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        c.set(x, y + 1, z, b.with(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    private static BlockState torch(Direction facing) {
        return Blocks.WALL_TORCH.getDefaultState().with(WallTorchBlock.FACING, facing);
    }

    private static void put(Canvas c, boolean ridgeX, int t, int across, int y, BlockState s) {
        if (ridgeX) c.set(t, y, across, s);
        else c.set(across, y, t, s);
    }

    /** Gable roof; ridge runs along x if ridgeX, else along z. */
    static void gable(Canvas c, boolean ridgeX, int len, int span, int y0, Style st) {
        Direction toHi = ridgeX ? Direction.SOUTH : Direction.EAST;
        Direction toLo = ridgeX ? Direction.NORTH : Direction.WEST;
        int lo = -1, hi = span;
        for (int i = 0; lo + i <= hi - i; i++) {
            int a = lo + i, b = hi - i, y = y0 + i;
            for (int t = -1; t <= len; t++) {
                if (a == b) {
                    put(c, ridgeX, t, a, y, st.roofSlab().getDefaultState());
                } else {
                    put(c, ridgeX, t, a, y, stairs(st.roofStairs(), toHi));
                    put(c, ridgeX, t, b, y, stairs(st.roofStairs(), toLo));
                }
            }
            for (int k = a + 1; k <= b - 1; k++) {
                put(c, ridgeX, 0, k, y, st.wall());
                put(c, ridgeX, len - 1, k, y, st.wall());
            }
        }
    }

    // ---------------------------------------------------------------- houses

    static void house(Canvas c, int w, int d, int wh, Style st, Random r, boolean chimney, boolean tavern) {
        boolean ridgeX = w >= d;
        int len = ridgeX ? w : d;
        int span = ridgeX ? d : w;
        int floors = wh >= 7 ? 2 : 1;

        c.clear(-1, -1, w, d, 1, wh + span / 2 + 5);
        c.foundation(0, 0, w - 1, d - 1, st.found(), 14);
        c.fill(0, 0, 0, w - 1, 0, d - 1, st.found());
        c.fill(1, 0, 1, w - 2, 0, d - 2, st.floor());
        c.hollow(0, 1, 0, w - 1, wh, d - 1, st.wall());

        int[][] corners = {{0, 0}, {w - 1, 0}, {0, d - 1}, {w - 1, d - 1}};
        for (int[] q : corners) c.fill(q[0], 1, q[1], q[0], wh, q[1], st.pillar());

        if (floors == 2) {
            c.fill(1, 4, 1, w - 2, 4, d - 2, st.floor());
            for (int x = 0; x < w; x++) { c.set(x, 4, 0, st.pillar()); c.set(x, 4, d - 1, st.pillar()); }
            for (int z = 0; z < d; z++) { c.set(0, 4, z, st.pillar()); c.set(w - 1, 4, z, st.pillar()); }
            BlockState ladder = Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.NORTH);
            for (int y = 1; y <= 5; y++) c.set(1, y, d - 2, ladder);
        }

        // windows
        int winH = wh == 6 ? 3 : 1;
        for (int fl = 0; fl < floors; fl++) {
            for (int k = 0; k < winH; k++) {
                int y = 2 + 4 * fl + k;
                for (int x = 2; x <= w - 3; x += 2) {
                    if (!(fl == 0 && x == w / 2)) c.set(x, y, 0, GLASS);
                    c.set(x, y, d - 1, GLASS);
                }
                for (int z = 2; z <= d - 3; z += 2) {
                    c.set(0, y, z, GLASS);
                    c.set(w - 1, y, z, GLASS);
                }
            }
        }

        door(c, w / 2, 1, 0, st.door());
        c.set(w / 2 - 1, 2, -1, torch(Direction.NORTH));
        c.set(w / 2 + 1, 2, -1, torch(Direction.NORTH));

        c.fill(0, wh + 1, 0, w - 1, wh + 1, d - 1, st.wall());
        gable(c, ridgeX, len, span, wh + 1, st);

        if (chimney) {
            int top = wh + 1 + (span + 2) / 2 + 1;
            for (int y = wh + 1; y <= top; y++) c.set(w - 2, y, d - 2, st.found());
        }

        // interior
        c.set(w / 2, wh, d / 2, LANTERN_HANGING);
        if (floors == 2) c.set(w / 2, 3, d / 2, LANTERN_HANGING);
        c.set(w - 2, 1, 1, Blocks.CRAFTING_TABLE.getDefaultState());
        c.set(w - 2, 1, 2, Blocks.FURNACE.getDefaultState());
        c.set(w - 2, 1, d - 2, Blocks.CHEST.getDefaultState());
        c.set(2, 1, 2, Blocks.RED_CARPET.getDefaultState());
        c.set(3, 1, 2, Blocks.RED_CARPET.getDefaultState());

        if (tavern) {
            for (int x = 3; x <= w - 3; x += 2) c.set(x, 1, d - 2, Blocks.BARREL.getDefaultState());
            c.set(3, 1, 3, Blocks.OAK_FENCE.getDefaultState());
            c.set(3, 2, 3, Blocks.OAK_PRESSURE_PLATE.getDefaultState());
            c.set(w - 4, 1, 3, Blocks.OAK_FENCE.getDefaultState());
            c.set(w - 4, 2, 3, Blocks.OAK_PRESSURE_PLATE.getDefaultState());
            c.set(1, 1, -1, Blocks.BARREL.getDefaultState());
            c.set(w - 2, 1, -1, Blocks.BARREL.getDefaultState());
        }
    }

    static void church(Canvas c, int w, int d, int wh, Palette p, Random r) {
        Style st = stoneStyle(p);
        house(c, w, d, wh, st, r, false, false);
        // belfry on the ridge (ridge runs along z because d > w)
        int mid = w / 2;
        int peak = wh + 1 + (w + 1) / 2;
        BlockState brick = p.stone;
        int[][] posts = {{mid - 1, 2}, {mid + 1, 2}, {mid - 1, 4}, {mid + 1, 4}};
        for (int[] q : posts) {
            for (int y = peak; y <= peak + 2; y++) c.set(q[0], y, q[1], brick);
        }
        for (int x = mid - 1; x <= mid + 1; x++)
            for (int z = 2; z <= 4; z++) c.set(x, peak + 3, z, Blocks.STONE_BRICK_SLAB.getDefaultState());
        c.set(mid, peak + 1, 3, Blocks.BELL.getDefaultState());
    }

    // ---------------------------------------------------------------- small buildings

    static void well(Canvas c, Palette p, Random r) {
        c.clear(-1, -1, 5, 5, 1, 6);
        c.foundation(0, 0, 4, 4, p.cobble, 12);
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++)
                c.set(x, 0, z, r.nextInt(3) == 0 ? p.plazaB : p.plazaA);
        for (int x = 1; x <= 3; x++)
            for (int z = 1; z <= 3; z++)
                if (!(x == 2 && z == 2)) c.set(x, 1, z, p.cobble);
        c.set(2, -1, 2, p.cobble);
        c.set(2, 0, 2, Blocks.WATER.getDefaultState());
        c.set(2, 1, 2, Blocks.WATER.getDefaultState());
        int[][] posts = {{1, 1}, {3, 1}, {1, 3}, {3, 3}};
        for (int[] q : posts) {
            c.set(q[0], 2, q[1], p.fence);
            c.set(q[0], 3, q[1], p.fence);
        }
        c.fill(1, 4, 1, 3, 4, 3, p.planks);
        c.set(2, 3, 2, LANTERN_HANGING);
    }

    static void farm(Canvas c, int w, int d, Palette p, Random r) {
        c.clear(-1, -1, w, d, 1, 4);
        c.foundation(0, 0, w - 1, d - 1, Blocks.DIRT.getDefaultState(), 10);
        BlockState farmland = Blocks.FARMLAND.getDefaultState().with(FarmlandBlock.MOISTURE, 7);
        Block[] crops = {Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES};
        Block crop = crops[r.nextInt(crops.length)];
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                boolean edge = x == 0 || z == 0 || x == w - 1 || z == d - 1;
                if (edge) {
                    c.set(x, 0, z, Blocks.COARSE_DIRT.getDefaultState());
                } else if (x == w / 2) {
                    c.set(x, 0, z, Blocks.WATER.getDefaultState());
                } else {
                    c.set(x, 0, z, farmland);
                    c.set(x, 1, z, crop.getDefaultState().with(CropBlock.AGE, 7));
                }
            }
        }
        c.set(0, 1, 0, p.fence);
        c.set(w - 1, 1, 0, p.fence);
        c.set(0, 1, d - 1, p.fence);
        c.set(w - 1, 1, d - 1, p.fence);
    }

    static void smithy(Canvas c, int w, int d, Palette p) {
        c.clear(-1, -1, w, d, 1, 9);
        c.foundation(0, 0, w - 1, d - 1, p.cobble, 12);
        c.fill(0, 0, 0, w - 1, 0, d - 1, p.cobble);
        c.fill(0, 1, d - 1, w - 1, 3, d - 1, p.cobble);
        c.fill(0, 1, 0, 0, 3, 0, p.log);
        c.fill(w - 1, 1, 0, w - 1, 3, 0, p.log);
        c.fill(0, 1, d - 1, 0, 3, d - 1, p.log);
        c.fill(w - 1, 1, d - 1, w - 1, 3, d - 1, p.log);
        c.fill(-1, 4, -1, w, 4, d, p.roofSlab.getDefaultState());
        c.set(2, 1, 2, Blocks.ANVIL.getDefaultState());
        c.set(w - 2, 1, d - 2, Blocks.BLAST_FURNACE.getDefaultState());
        c.set(w - 2, 1, 1, Blocks.SMITHING_TABLE.getDefaultState());
        c.set(1, 1, d - 2, Blocks.GRINDSTONE.getDefaultState());
        c.set(3, 1, d - 2, Blocks.LAVA_CAULDRON.getDefaultState());
        c.set(1, 1, 1, Blocks.CHEST.getDefaultState());
        c.set(3, 3, 2, LANTERN_HANGING);
        for (int y = 4; y <= 7; y++) c.set(w - 2, y, d - 2, p.cobble);
    }

    static void stall(Canvas c, Palette p, Random r) {
        c.clear(-1, -1, 3, 3, 1, 5);
        c.foundation(0, 0, 2, 2, p.cobble, 8);
        c.fill(0, 0, 0, 2, 0, 2, p.path);
        int[][] posts = {{0, 0}, {2, 0}, {0, 2}, {2, 2}};
        for (int[] q : posts) {
            c.set(q[0], 1, q[1], p.fence);
            c.set(q[0], 2, q[1], p.fence);
        }
        Block[] wools = {Blocks.RED_WOOL, Blocks.WHITE_WOOL, Blocks.YELLOW_WOOL, Blocks.BLUE_WOOL,
                Blocks.GREEN_WOOL, Blocks.ORANGE_WOOL};
        BlockState roof = wools[r.nextInt(wools.length)].getDefaultState();
        c.fill(0, 3, 0, 2, 3, 2, roof);
        Block[] goods = {Blocks.BARREL, Blocks.MELON, Blocks.PUMPKIN, Blocks.HAY_BLOCK};
        c.set(1, 1, 1, goods[r.nextInt(goods.length)].getDefaultState());
    }

    // ---------------------------------------------------------------- fortifications

    static void wall(Canvas c, int len, Palette p, Random r) {
        c.clear(-1, -1, len, 3, 1, 9);
        c.foundation(0, 0, len - 1, 2, p.stone, 24);
        c.fill(0, 0, 0, len - 1, 5, 2, p.stone);
        for (int x = 0; x < len; x++) {
            for (int y = 1; y <= 4; y++) {
                if (r.nextInt(7) == 0) c.set(x, y, 0, p.cobble);
                if (r.nextInt(7) == 0) c.set(x, y, 2, p.cobble);
            }
            if (x % 2 == 0) {
                c.set(x, 6, 0, p.stone);
                c.set(x, 6, 2, p.stone);
            }
        }
    }

    static void gate(Canvas c, Palette p) {
        int w = 9, d = 5;
        c.clear(-1, -1, w, d, 1, 12);
        c.foundation(0, 0, w - 1, d - 1, p.stone, 24);
        c.fill(0, 0, 0, w - 1, 8, d - 1, p.stone);
        c.fill(3, 1, 0, 5, 4, d - 1, AIR);
        c.fill(3, 0, 0, 5, 0, d - 1, p.plazaA);
        for (int x = 3; x <= 5; x++) {
            c.set(x, 3, 1, Blocks.IRON_BARS.getDefaultState());
            c.set(x, 4, 1, Blocks.IRON_BARS.getDefaultState());
        }
        c.set(4, 4, 3, LANTERN_HANGING);
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                boolean edge = x == 0 || z == 0 || x == w - 1 || z == d - 1;
                if (edge && (x + z) % 2 == 0) c.set(x, 9, z, p.stone);
            }
        }
    }

    static void tower(Canvas c, int w, int h, Palette p) {
        c.clear(-1, -1, w, w, 1, h + 4);
        c.foundation(0, 0, w - 1, w - 1, p.stone, 24);
        c.hollow(0, 0, 0, w - 1, h, w - 1, p.stone);
        int mid = w / 2;
        for (int y = 3; y <= h - 2; y += 4) {
            c.set(mid, y, 0, Blocks.IRON_BARS.getDefaultState());
            c.set(mid, y, w - 1, Blocks.IRON_BARS.getDefaultState());
            c.set(0, y, mid, Blocks.IRON_BARS.getDefaultState());
            c.set(w - 1, y, mid, Blocks.IRON_BARS.getDefaultState());
        }
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < w; z++) {
                boolean edge = x == 0 || z == 0 || x == w - 1 || z == w - 1;
                if (edge && (x + z) % 2 == 0) c.set(x, h + 1, z, p.stone);
            }
        }
    }

    static void keep(Canvas c, int k, int h, Palette p) {
        c.clear(-2, -2, k + 1, k + 1, 1, h + 8);
        c.foundation(0, 0, k - 1, k - 1, p.stone, 24);
        c.hollow(0, 0, 0, k - 1, h, k - 1, p.stone);
        for (int fy = 5; fy < h - 1; fy += 5) {
            c.fill(1, fy, 1, k - 2, fy, k - 2, p.planks);
        }
        BlockState ladder = Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.SOUTH);
        for (int y = 1; y <= h - 1; y++) c.set(1, y, 1, ladder);

        door(c, k / 2, 1, 0, p.door);
        c.set(k / 2 - 1, 2, -1, torch(Direction.NORTH));
        c.set(k / 2 + 1, 2, -1, torch(Direction.NORTH));

        for (int y : new int[]{3, 8, 12}) {
            if (y >= h - 1) continue;
            for (int x = 3; x <= k - 4; x += 3) {
                if (!(y == 3 && x == k / 2)) c.set(x, y, 0, Blocks.IRON_BARS.getDefaultState());
                c.set(x, y, k - 1, Blocks.IRON_BARS.getDefaultState());
            }
            for (int z = 3; z <= k - 4; z += 3) {
                c.set(0, y, z, Blocks.IRON_BARS.getDefaultState());
                c.set(k - 1, y, z, Blocks.IRON_BARS.getDefaultState());
            }
        }

        for (int z = 2; z <= k - 2; z++) c.set(k / 2, 1, z, Blocks.RED_CARPET.getDefaultState());
        for (int fy = 4; fy < h; fy += 5) c.set(k / 2, fy, k / 2, LANTERN_HANGING);
        c.set(k - 2, 1, k - 2, Blocks.CHEST.getDefaultState());
        if (h > 7) c.set(k - 2, 6, k - 2, Blocks.CHEST.getDefaultState());

        for (int x = 0; x < k; x++) {
            for (int z = 0; z < k; z++) {
                boolean edge = x == 0 || z == 0 || x == k - 1 || z == k - 1;
                if (edge && (x + z) % 2 == 0) c.set(x, h + 1, z, p.stone);
            }
        }
        int[][] turrets = {{0, 0}, {k - 3, 0}, {0, k - 3}, {k - 3, k - 3}};
        for (int[] q : turrets) {
            c.fill(q[0], h + 1, q[1], q[0] + 2, h + 3, q[1] + 2, p.stone);
            c.fill(q[0], h + 4, q[1], q[0] + 2, h + 4, q[1] + 2, p.roofSlab.getDefaultState());
        }
    }

    // ---------------------------------------------------------------- ground

    static void road(Canvas c, int w, int d, Palette p) {
        c.clear(0, 0, w - 1, d - 1, 1, 3);
        c.foundation(0, 0, w - 1, d - 1, Blocks.DIRT.getDefaultState(), 8);
        c.fill(0, 0, 0, w - 1, 0, d - 1, p.path);
    }

    static void plaza(Canvas c, int w, int d, Palette p, Random r) {
        c.clear(-1, -1, w, d, 1, 5);
        c.foundation(0, 0, w - 1, d - 1, p.cobble, 10);
        for (int x = 0; x < w; x++)
            for (int z = 0; z < d; z++)
                c.set(x, 0, z, r.nextInt(3) == 0 ? p.plazaB : p.plazaA);
    }

    static void platform(Canvas c, int w, int d, Palette p, Random r) {
        c.clear(-1, -1, w, d, 1, 16);
        c.foundation(0, 0, w - 1, d - 1, p.cobble, 26);
        for (int x = 0; x < w; x++)
            for (int z = 0; z < d; z++)
                c.set(x, 0, z, r.nextInt(3) == 0 ? p.plazaB : p.plazaA);
    }
}
