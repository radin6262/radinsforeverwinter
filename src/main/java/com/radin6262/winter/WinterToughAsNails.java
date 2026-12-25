package com.radin6262.winter;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Optional compatibility with Tough As Nails.
 * While the forever winter is stopped, every player gets infinite Climate Clemency
 * so Tough As Nails does not freeze them. When the winter starts again, the
 * infinite effect is removed. Uses only the effect registry, so Tough As Nails
 * is not a hard dependency.
 */
@EventBusSubscriber(modid = RadinsForeverWinter.MODID)
public final class WinterToughAsNails {
    private static final String MOD_ID = "toughasnails";
    private static final ResourceLocation CLIMATE_CLEMENCY_ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "climate_clemency");

    private WinterToughAsNails() {
    }

    // Returns the Climate Clemency effect, or null when Tough As Nails is not installed.
    private static Holder<MobEffect> getClemency() {
        if (!ModList.get().isLoaded(MOD_ID)) {
            return null;
        }
        return BuiltInRegistries.MOB_EFFECT.getHolder(CLIMATE_CLEMENCY_ID).orElse(null);
    }

    // Gives one player the infinite effect, or removes it, to match the winter state.
    private static void syncPlayer(ServerPlayer player, boolean winterEnabled, Holder<MobEffect> clemency) {
        if (winterEnabled) {
            // Keep a shorter effect from Tough As Nails (for example the new world effect).
            MobEffectInstance active = player.getEffect(clemency);
            if (active != null && active.isInfiniteDuration()) {
                player.removeEffect(clemency);
            }
        } else {
            player.addEffect(new MobEffectInstance(clemency, MobEffectInstance.INFINITE_DURATION, 0, false, false, true));
        }
    }

    // Matches one player's Climate Clemency to the saved winter state.
    public static void syncPlayer(ServerPlayer player) {
        Holder<MobEffect> clemency = getClemency();
        if (clemency != null) {
            syncPlayer(player, WinterSavedData.get(player.server).isEnabled(), clemency);
        }
    }

    // Matches every online player's Climate Clemency to the saved winter state.
    public static void syncAll(MinecraftServer server) {
        Holder<MobEffect> clemency = getClemency();
        if (clemency == null) {
            return;
        }
        boolean winterEnabled = WinterSavedData.get(server).isEnabled();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            syncPlayer(player, winterEnabled, clemency);
        }
    }

    // Login: a player who joins while stopped gets the effect, and a player who was
    // offline when the winter started loses the infinite effect from an earlier stop.
    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncPlayer(player);
        }
    }

    // Death removes all effects, so give the effect back after respawn while stopped.
    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncPlayer(player);
        }
    }
}
