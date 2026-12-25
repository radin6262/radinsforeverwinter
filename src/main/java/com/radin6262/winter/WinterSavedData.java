package com.radin6262.winter;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Stores whether the forever snow is on. Saved with the world, so the state survives a restart.
 */
public final class WinterSavedData extends SavedData {
    private static final String DATA_NAME = "radinsforeverwinter_winter";
    private static final String ENABLED_TAG = "Enabled";
    private static final SavedData.Factory<WinterSavedData> FACTORY = new SavedData.Factory<>(WinterSavedData::new, WinterSavedData::load);

    private boolean enabled = true;

    public static WinterSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    private static WinterSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        WinterSavedData data = new WinterSavedData();
        if (tag.contains(ENABLED_TAG)) {
            data.enabled = tag.getBoolean(ENABLED_TAG);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean(ENABLED_TAG, this.enabled);
        return tag;
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        this.setDirty();
    }
}
