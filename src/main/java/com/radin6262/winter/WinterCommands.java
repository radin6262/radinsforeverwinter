package com.radin6262.winter;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Registers /radinsforeverwinter start and /radinsforeverwinter stop.
 */
@EventBusSubscriber(modid = RadinsForeverWinter.MODID)
public final class WinterCommands {
    private WinterCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("radinsforeverwinter")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("start").executes(ctx -> setWinter(ctx.getSource(), true)))
                        .then(Commands.literal("stop").executes(ctx -> setWinter(ctx.getSource(), false)))
        );
    }

    private static int setWinter(CommandSourceStack source, boolean enabled) {
        MinecraftServer server = source.getServer();
        WinterSavedData.get(server).setEnabled(enabled);
        // Apply the change now instead of waiting for the next server tick.
        WinterWeather.apply(server.overworld(), enabled);
        // If Tough As Nails is installed, give or remove infinite Climate Clemency.
        WinterToughAsNails.syncAll(server);
        // Tell all clients so the snow fog turns on or off.
        WinterNetwork.sendToAll(server);
        source.sendSuccess(() -> Component.translatable(enabled
                ? "commands.radinsforeverwinter.started"
                : "commands.radinsforeverwinter.stopped"), true);
        return 1;
    }
}
