package com.feudalrealms.worldgen;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;

/** Block palettes per biome family. */
final class Palette {
    final BlockState log, planks, cobble, stone, plazaA, plazaB, path, fence;
    final Block roofStairs, roofSlab, door;

    private Palette(Block log, Block planks, Block cobble, Block stone, Block plazaA, Block plazaB,
                    Block path, Block fence, Block roofStairs, Block roofSlab, Block door) {
        this.log = log.getDefaultState();
        this.planks = planks.getDefaultState();
        this.cobble = cobble.getDefaultState();
        this.stone = stone.getDefaultState();
        this.plazaA = plazaA.getDefaultState();
        this.plazaB = plazaB.getDefaultState();
        this.path = path.getDefaultState();
        this.fence = fence.getDefaultState();
        this.roofStairs = roofStairs;
        this.roofSlab = roofSlab;
        this.door = door;
    }

    static final int PLAINS = 0, DESERT = 1, SAVANNA = 2, SNOWY = 3, TAIGA = 4;

    private static final Palette[] ALL = {
        // plains
        new Palette(Blocks.OAK_LOG, Blocks.OAK_PLANKS, Blocks.COBBLESTONE, Blocks.STONE_BRICKS,
                Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.DIRT_PATH, Blocks.OAK_FENCE,
                Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.OAK_DOOR),
        // desert
        new Palette(Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE, Blocks.SANDSTONE,
                Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.ACACIA_FENCE,
                Blocks.SANDSTONE_STAIRS, Blocks.SANDSTONE_SLAB, Blocks.ACACIA_DOOR),
        // savanna
        new Palette(Blocks.ACACIA_LOG, Blocks.ACACIA_PLANKS, Blocks.COBBLESTONE, Blocks.STONE_BRICKS,
                Blocks.COBBLESTONE, Blocks.COARSE_DIRT, Blocks.COARSE_DIRT, Blocks.ACACIA_FENCE,
                Blocks.ACACIA_STAIRS, Blocks.ACACIA_SLAB, Blocks.ACACIA_DOOR),
        // snowy
        new Palette(Blocks.SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.COBBLESTONE, Blocks.STONE_BRICKS,
                Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.COARSE_DIRT, Blocks.SPRUCE_FENCE,
                Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_DOOR),
        // taiga
        new Palette(Blocks.SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_STONE_BRICKS,
                Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.DIRT_PATH, Blocks.SPRUCE_FENCE,
                Blocks.COBBLESTONE_STAIRS, Blocks.COBBLESTONE_SLAB, Blocks.SPRUCE_DOOR),
    };

    static Palette get(int i) {
        return ALL[Math.floorMod(i, ALL.length)];
    }
}
