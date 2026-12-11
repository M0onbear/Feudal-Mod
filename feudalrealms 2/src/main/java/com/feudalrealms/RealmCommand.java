package com.feudalrealms;

import com.feudalrealms.territory.Realm;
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
                .then(CommandManager.literal("at")
                        .then(CommandManager.argument("x", IntegerArgumentType.integer())
                                .then(CommandManager.argument("z", IntegerArgumentType.integer())
                                        .executes(ctx -> show(ctx,
                                                IntegerArgumentType.getInteger(ctx, "x"),
                                                IntegerArgumentType.getInteger(ctx, "z")))))));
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
