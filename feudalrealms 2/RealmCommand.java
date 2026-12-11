package com.feudalrealms;

import com.feudalrealms.territory.Realm;
import com.feudalrealms.territory.Settlement;
import com.feudalrealms.territory.SettlementPlanner;
import java.util.List;
import com.feudalrealms.territory.TerritoryMap;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

final class RealmCommand {
    private RealmCommand() {}

    static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                         CommandRegistryAccess registryAccess,
                         CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(CommandManager.literal("realm")
                .then(CommandManager.literal("here").executes(ctx -> {
                    BlockPos p = BlockPos.ofFloored(ctx.getSource().getPosition());
                    return show(ctx, p.getX(), p.getZ());
                }))
                .then(CommandManager.literal("sites").executes(ctx -> {
                    BlockPos p = BlockPos.ofFloored(ctx.getSource().getPosition());
                    return sites(ctx, p.getX(), p.getZ());
                }))
                .then(CommandManager.literal("at")
                        .then(CommandManager.argument("x", IntegerArgumentType.integer())
                                .then(CommandManager.argument("z", IntegerArgumentType.integer())
                                        .executes(ctx -> show(ctx,
                                                IntegerArgumentType.getInteger(ctx, "x"),
                                                IntegerArgumentType.getInteger(ctx, "z")))))));
    }

    private static int sites(CommandContext<ServerCommandSource> ctx, int x, int z) {
        SettlementPlanner planner = Planners.get(ctx.getSource().getServer().getOverworld().getSeed());
        List<Settlement> near = planner.near(x, z, 2);
        ctx.getSource().sendFeedback(() -> Text.literal("Nearest settlements:"), false);
        for (int i = 0; i < Math.min(8, near.size()); i++) {
            Settlement s = near.get(i);
            long dist = Math.round(Math.sqrt(SettlementPlanner.dist2(s, x, z)));
            ctx.getSource().sendFeedback(() -> Text.literal("  " + s.kind().label + " at " + s.x() + ", " + s.z()
                    + " (" + dist + " blocks away)"), false);
        }
        return 1;
    }

    private static int show(CommandContext<ServerCommandSource> ctx, int x, int z) {
        TerritoryMap map = FeudalMod.mapFor(ctx.getSource().getServer());
        Realm realm = map.realmAt(x, z);
        ctx.getSource().sendFeedback(() -> Text.literal("Realm at " + x + ", " + z + ":"), false);
        for (String line : RealmText.chain(map, realm)) {
            ctx.getSource().sendFeedback(() -> Text.literal("  " + line), false);
        }
        return 1;
    }
}
