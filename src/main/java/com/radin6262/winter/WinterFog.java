package com.radin6262.winter;

import com.mojang.blaze3d.shaders.FogShape;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Draws dense snow fog on the client while the forever winter is on.
 * All values come from the mod config. This class loads on the client only.
 */
@EventBusSubscriber(modid = RadinsForeverWinter.MODID, value = Dist.CLIENT)
public final class WinterFog {
    private static volatile boolean winterEnabled = false;

    private WinterFog() {
    }

    public static void setEnabled(boolean enabled) {
        winterEnabled = enabled;
    }

    private static boolean isActive(FogType fogType) {
        if (!winterEnabled || !Config.FOG_ENABLED.getAsBoolean()) {
            return false;
        }
        // Keep water, lava and powder snow fog as they are.
        if (fogType != FogType.NONE) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        // Only in dimensions that have weather (the Overworld and similar).
        return minecraft.level != null
                && minecraft.level.dimensionType().hasSkyLight()
                && !minecraft.level.dimensionType().hasCeiling();
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (!isActive(event.getType())) {
            return;
        }
        float start = Config.FOG_START_DISTANCE.get().floatValue();
        float end = Math.max(Config.FOG_END_DISTANCE.get().floatValue(), start + 1.0F);
        event.setNearPlaneDistance(start);
        event.setFarPlaneDistance(end);
        event.setFogShape(FogShape.SPHERE);
        // Fog distance changes only apply when the event is cancelled.
        event.setCanceled(true);
    }

    // Leaving a world must not keep the fog on if the next server does not have this mod.
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        winterEnabled = false;
    }

    @SubscribeEvent
    public static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        if (!isActive(event.getCamera().getFluidInCamera())) {
            return;
        }
        event.setRed(Config.FOG_COLOR_RED.get() / 255.0F);
        event.setGreen(Config.FOG_COLOR_GREEN.get() / 255.0F);
        event.setBlue(Config.FOG_COLOR_BLUE.get() / 255.0F);
    }
}
