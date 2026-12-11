package com.feudalrealms;

import com.feudalrealms.territory.Realm;
import com.feudalrealms.territory.Tier;
import com.feudalrealms.territory.TerritoryMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tells players when they cross into a new barony / county / duchy / kingdom. */
final class BorderWatcher {
    private static final Map<UUID, Realm> LAST = new HashMap<>();

    private BorderWatcher() {}

    static void forget(UUID id) {
        LAST.remove(id);
    }

    static void tick(MinecraftServer server) {
        if (server.getTicks() % 20 != 0) return;
        TerritoryMap map = FeudalMod.mapFor(server);

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (player.getWorld().getRegistryKey() != World.OVERWORLD) continue;

            Realm now = map.realmAt(player.getBlockX(), player.getBlockZ());
            Realm prev = LAST.put(player.getUuid(), now);
            if (prev != null && prev.barony().equals(now.barony())) continue;

            // Action bar: always the barony.
            player.sendMessage(Text.literal("Entering the " + Tier.BARONY.title + " of "
                    + map.nameOf(now.barony())).formatted(Formatting.GOLD), true);

            // Chat: full chain whenever a higher tier changes (and on first arrival).
            if (prev == null || !prev.county().equals(now.county())) {
                for (String line : RealmText.chain(map, now)) {
                    player.sendMessage(Text.literal(line).formatted(Formatting.GRAY), false);
                }
            }
        }
    }
}
