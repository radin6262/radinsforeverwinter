package com.radin6262.winter;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.ClimateSettingsBuilder;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;

/**
 * Sets the listed biomes to freezing temperatures with precipitation.
 * NeoForge syncs the modified climate settings to clients, so vanilla clients also render snow.
 */
public record ForeverWinterBiomeModifier(HolderSet<Biome> biomes) implements BiomeModifier {
    public static final MapCodec<ForeverWinterBiomeModifier> CODEC = RecordCodecBuilder.mapCodec(builder ->
            builder.group(
                    Biome.LIST_CODEC.fieldOf("biomes").forGetter(ForeverWinterBiomeModifier::biomes)
            ).apply(builder, ForeverWinterBiomeModifier::new));

    @Override
    public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        if (phase == Phase.MODIFY && this.biomes.contains(biome)) {
            ClimateSettingsBuilder climate = builder.getClimateSettings();
            climate.setHasPrecipitation(true);
            climate.setTemperature(-1.0F);
            climate.setTemperatureModifier(Biome.TemperatureModifier.NONE);
        }
    }

    @Override
    public MapCodec<? extends BiomeModifier> codec() {
        return CODEC;
    }
}
