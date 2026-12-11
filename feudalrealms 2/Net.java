package com.feudalrealms;

import net.minecraft.util.Identifier;

public final class Net {
    /** Server -> client: the world seed, so the client can compute territories for the minimap. */
    public static final Identifier SEED = new Identifier(FeudalMod.MOD_ID, "seed");

    private Net() {}
}
