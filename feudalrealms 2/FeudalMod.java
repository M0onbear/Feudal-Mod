package com.feudalrealms;

import com.feudalrealms.territory.TerritoryMap;
import com.feudalrealms.worldgen.ModStructures;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;

public class FeudalMod implements ModInitializer {
    public static final String MOD_ID = "feudalrealms";

    @Override
    public void onInitialize() {
        ModStructures.register(MOD_ID);

        CommandRegistrationCallback.EVENT.register(RealmCommand::register);
        ServerTickEvents.END_SERVER_TICK.register(BorderWatcher::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> BorderWatcher.forget(handler.player.getUuid()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeLong(server.getOverworld().getSeed());
            sender.sendPacket(Net.SEED, buf);
        });
    }

    /** Territory map for the server's overworld seed. */
    public static TerritoryMap mapFor(MinecraftServer server) {
        return Planners.get(server.getOverworld().getSeed()).map();
    }
}
