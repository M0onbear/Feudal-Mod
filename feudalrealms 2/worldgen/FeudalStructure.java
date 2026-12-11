package com.feudalrealms.worldgen;

import com.feudalrealms.Planners;
import com.feudalrealms.territory.Settlement;
import com.mojang.serialization.Codec;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeCoords;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The single structure type behind every village, town, castle and castle town.
 * It is registered with a random_spread placement of spacing 1, so every chunk asks it
 * "is a settlement centred here?"; the answer comes from the territory/planner maths.
 */
public class FeudalStructure extends Structure {
    public static final Codec<FeudalStructure> CODEC = createCodec(FeudalStructure::new);

    private static final TagKey<Biome> DESERT = biomeTag("has_structure/village_desert");
    private static final TagKey<Biome> SAVANNA = biomeTag("has_structure/village_savanna");
    private static final TagKey<Biome> SNOWY = biomeTag("has_structure/village_snowy");
    private static final TagKey<Biome> TAIGA = biomeTag("has_structure/village_taiga");

    public FeudalStructure(Config config) {
        super(config);
    }

    private static TagKey<Biome> biomeTag(String path) {
        return TagKey.of(RegistryKeys.BIOME, new Identifier("minecraft", path));
    }

    @Override
    public StructureType<?> getType() {
        return ModStructures.SETTLEMENT;
    }

    @Override
    protected Optional<StructurePosition> getStructurePosition(Context ctx) {
        ChunkPos cp = ctx.chunkPos();
        Settlement s = Planners.get(ctx.seed()).siteInChunk(cp.x, cp.z);
        if (s == null) return Optional.empty();

        ChunkGenerator cg = ctx.chunkGenerator();
        HeightLimitView hv = ctx.world();
        NoiseConfig nc = ctx.noiseConfig();

        int surface = cg.getHeight(s.x(), s.z(), Heightmap.Type.WORLD_SURFACE_WG, hv, nc);
        int floor = cg.getHeight(s.x(), s.z(), Heightmap.Type.OCEAN_FLOOR_WG, hv, nc);
        if (surface > floor) return Optional.empty(); // underwater

        RegistryEntry<Biome> biome = ctx.biomeSource().getBiome(
                BiomeCoords.fromBlock(s.x()), BiomeCoords.fromBlock(surface), BiomeCoords.fromBlock(s.z()),
                nc.getMultiNoiseSampler());
        int pal = Palette.PLAINS;
        if (biome.isIn(DESERT)) pal = Palette.DESERT;
        else if (biome.isIn(SAVANNA)) pal = Palette.SAVANNA;
        else if (biome.isIn(SNOWY)) pal = Palette.SNOWY;
        else if (biome.isIn(TAIGA)) pal = Palette.TAIGA;
        final int palette = pal;

        Layouts.Ground ground = new CachedGround(cg, hv, nc);
        return Optional.of(new StructurePosition(new BlockPos(s.x(), surface, s.z()),
                collector -> Layouts.build(s, ground, palette, collector::addPiece)));
    }

    private static final class CachedGround implements Layouts.Ground {
        private final ChunkGenerator cg;
        private final HeightLimitView hv;
        private final NoiseConfig nc;
        private final Map<Long, int[]> cache = new HashMap<>();

        CachedGround(ChunkGenerator cg, HeightLimitView hv, NoiseConfig nc) {
            this.cg = cg;
            this.hv = hv;
            this.nc = nc;
        }

        private int[] at(int x, int z) {
            long key = ((long) x << 32) ^ (z & 0xffffffffL);
            return cache.computeIfAbsent(key, k -> new int[]{
                    cg.getHeight(x, z, Heightmap.Type.WORLD_SURFACE_WG, hv, nc),
                    cg.getHeight(x, z, Heightmap.Type.OCEAN_FLOOR_WG, hv, nc)});
        }

        @Override
        public int h(int x, int z) {
            return at(x, z)[0];
        }

        @Override
        public boolean wet(int x, int z) {
            int[] v = at(x, z);
            return v[0] > v[1];
        }
    }
}
