package com.feudalrealms.worldgen;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PlantBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.StructureWorldAccess;

/**
 * Draws blocks in a building's local coordinates. Local (0,0,0) is the building's
 * origin on the ground; the building is rotated by rot * 90 degrees clockwise about it.
 * Anything outside the chunk currently being generated is silently skipped.
 */
final class Canvas {
    private static final BlockState AIR = Blocks.AIR.getDefaultState();

    private final StructureWorldAccess world;
    private final BlockBox clip;
    private final int ox, oy, oz, rot;
    private final BlockRotation brot;

    Canvas(StructureWorldAccess world, BlockBox clip, int ox, int oy, int oz, int rot) {
        this.world = world;
        this.clip = clip;
        this.ox = ox;
        this.oy = oy;
        this.oz = oz;
        this.rot = rot;
        this.brot = switch (rot) {
            case 1 -> BlockRotation.CLOCKWISE_90;
            case 2 -> BlockRotation.CLOCKWISE_180;
            case 3 -> BlockRotation.COUNTERCLOCKWISE_90;
            default -> BlockRotation.NONE;
        };
    }

    /** Local -> world X offset for rotation r. */
    static int tx(int x, int z, int r) {
        return switch (r) {
            case 1 -> -z;
            case 2 -> -x;
            case 3 -> z;
            default -> x;
        };
    }

    /** Local -> world Z offset for rotation r. */
    static int tz(int x, int z, int r) {
        return switch (r) {
            case 1 -> x;
            case 2 -> -z;
            case 3 -> -x;
            default -> z;
        };
    }

    private BlockPos pos(int x, int y, int z) {
        return new BlockPos(ox + tx(x, z, rot), oy + y, oz + tz(x, z, rot));
    }

    private boolean writable(BlockPos p) {
        return clip.contains(p) && p.getY() >= world.getBottomY() && p.getY() < world.getTopY();
    }

    void set(int x, int y, int z, BlockState s) {
        BlockPos p = pos(x, y, z);
        if (!writable(p)) return;
        world.setBlockState(p, rot == 0 ? s : s.rotate(brot), 2);
    }

    BlockState get(int x, int y, int z) {
        BlockPos p = pos(x, y, z);
        if (!writable(p)) return AIR;
        return world.getBlockState(p);
    }

    void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++)
                    set(x, y, z, s);
    }

    /** Solid box with an air interior (walls, floor and ceiling are 1 thick). */
    void hollow(int x1, int y1, int z1, int x2, int y2, int z2, BlockState wall) {
        fill(x1, y1, z1, x2, y2, z2, wall);
        if (x2 - x1 >= 2 && y2 - y1 >= 2 && z2 - z1 >= 2) {
            fill(x1 + 1, y1 + 1, z1 + 1, x2 - 1, y2 - 1, z2 - 1, AIR);
        }
    }

    /** Clears a column region to air (removes trees, hills). */
    void clear(int x1, int z1, int x2, int z2, int y1, int y2) {
        fill(x1, y1, z1, x2, y2, z2, AIR);
    }

    /** Fills downward from y = -1 until solid ground, so buildings never float. */
    void foundation(int x1, int z1, int x2, int z2, BlockState s, int depth) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                for (int y = -1; y >= -depth; y--) {
                    BlockPos p = pos(x, y, z);
                    if (!writable(p)) break;
                    BlockState cur = world.getBlockState(p);
                    if (!replaceable(cur)) break;
                    set(x, y, z, s);
                }
            }
        }
    }

    static boolean replaceable(BlockState st) {
        return st.isAir()
                || !st.getFluidState().isEmpty()
                || st.isIn(BlockTags.LEAVES)
                || st.isIn(BlockTags.LOGS)
                || st.getBlock() instanceof PlantBlock;
    }
}
