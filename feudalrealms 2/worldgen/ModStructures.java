package com.feudalrealms.worldgen;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.structure.StructureType;

public final class ModStructures {
    public static StructureType<FeudalStructure> SETTLEMENT;

    private ModStructures() {}

    public static void register(String modId) {
        StructurePieceType pieceType = (context, nbt) -> new BuildingPiece(nbt);
        BuildingPiece.TYPE = Registry.register(Registries.STRUCTURE_PIECE, new Identifier(modId, "building"), pieceType);

        StructureType<FeudalStructure> structureType = () -> FeudalStructure.CODEC;
        SETTLEMENT = Registry.register(Registries.STRUCTURE_TYPE, new Identifier(modId, "settlement"), structureType);
    }
}
