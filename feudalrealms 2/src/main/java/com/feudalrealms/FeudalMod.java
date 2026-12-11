package com.feudalrealms;

import com.feudalrealms.territory.TerritoryMap;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;

public class FeudalMod implements ModInitializer {
    public static final String MOD_ID = "feudalrealms";

    private static TerritoryMap cached;

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register(RealmCommand::register);
        ServerTickEvents.END_SERVER_TICK.register(BorderWatcher::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> BorderWatcher.forget(handler.player.getUuid()));
    }

    /** Territory map for the server's overworld seed (rebuilt if the seed changes). */
    public static synchronized TerritoryMap mapFor(MinecraftServer server) {
        long seed = server.getOverworld().getSeed();
        if (cached == null || cached.worldSeed() != seed) {
            cached = new TerritoryMap(seed);
        }
        return cached;
    }
}
