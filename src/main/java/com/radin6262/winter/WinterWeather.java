package com.radin6262.winter;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * When the forever snow is on, keeps it raining in every overworld-like dimension.
 * Every overworld biome is below freezing, so the rain falls as snow.
 * When it is off, keeps the weather clear so no snow or rain falls.
 */
@EventBusSubscriber(modid = RadinsForeverWinter.MODID)
public final class WinterWeather {
    public static final int FOREVER_RAIN_TIME = 24000;
    public static final int FOREVER_CLEAR_TIME = 1000000;

    private WinterWeather() {
    }

    // Sets the weather for one level to match the winter state.
    public static void apply(ServerLevel level, boolean enabled) {
        if (enabled) {
            // Clear time 0, long rain/thunder time, raining, no thunder.
            // This runs before the weather cycle, so the rain never stops and sleeping cannot clear it.
            level.setWeatherParameters(0, FOREVER_RAIN_TIME, true, false);
        } else {
            // Long clear time, not raining, no thunder. The weather cycle cannot start rain while stopped.
            level.setWeatherParameters(FOREVER_CLEAR_TIME, 0, false, false);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Pre event) {
        MinecraftServer server = event.getServer();
        boolean enabled = WinterSavedData.get(server).isEnabled();
        for (ServerLevel level : server.getAllLevels()) {
            if (level.dimensionType().hasSkyLight() && !level.dimensionType().hasCeiling()) {
                apply(level, enabled);
            }
        }
    }
}
