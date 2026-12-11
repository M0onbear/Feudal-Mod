package com.feudalrealms.worldgen;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureAccessor;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/** One building (or wall segment, road piece...) of a settlement. */
public class BuildingPiece extends StructurePiece {
    public static StructurePieceType TYPE;

    private final int kind, ox, oy, oz, rot, w, d, h, pal;
    private final long seed;

    public BuildingPiece(int kind, int ox, int oy, int oz, int rot, int w, int d, int h, int pal, long seed) {
        super(TYPE, 0, box(ox, oy, oz, rot, w, d, h));
        this.kind = kind;
        this.ox = ox;
        this.oy = oy;
        this.oz = oz;
        this.rot = rot;
        this.w = w;
        this.d = d;
        this.h = h;
        this.pal = pal;
        this.seed = seed;
    }

    public BuildingPiece(NbtCompound nbt) {
        super(TYPE, nbt);
        this.kind = nbt.getInt("k");
        this.ox = nbt.getInt("ox");
        this.oy = nbt.getInt("oy");
        this.oz = nbt.getInt("oz");
        this.rot = nbt.getInt("rot");
        this.w = nbt.getInt("w");
        this.d = nbt.getInt("d");
        this.h = nbt.getInt("h");
        this.pal = nbt.getInt("pal");
        this.seed = nbt.getLong("seed");
    }

    private static BlockBox box(int ox, int oy, int oz, int rot, int w, int d, int h) {
        int[] xs = {-3, w + 2};
        int[] zs = {-3, d + 2};
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (int x : xs) {
            for (int z : zs) {
                int wx = ox + Canvas.tx(x, z, rot);
                int wz = oz + Canvas.tz(x, z, rot);
                minX = Math.min(minX, wx);
                maxX = Math.max(maxX, wx);
                minZ = Math.min(minZ, wz);
                maxZ = Math.max(maxZ, wz);
            }
        }
        return new BlockBox(minX, oy - 28, minZ, maxX, oy + h + 18, maxZ);
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putInt("k", kind);
        nbt.putInt("ox", ox);
        nbt.putInt("oy", oy);
        nbt.putInt("oz", oz);
        nbt.putInt("rot", rot);
        nbt.putInt("w", w);
        nbt.putInt("d", d);
        nbt.putInt("h", h);
        nbt.putInt("pal", pal);
        nbt.putLong("seed", seed);
    }

    @Override
    public void generate(StructureWorldAccess world, StructureAccessor structureAccessor,
                         ChunkGenerator chunkGenerator, Random random, BlockBox chunkBox,
                         ChunkPos chunkPos, BlockPos pivot) {
        Canvas canvas = new Canvas(world, chunkBox, ox, oy, oz, rot);
        Buildings.draw(kind, canvas, w, d, h, Palette.get(pal), seed);
    }
}
