package com.radin6262.winter;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Extra snowfall around players while the forever winter is on:
 * snow layers stack up to several blocks deep, small plants are replaced by snow,
 * and sometimes powder snow appears instead of normal snow.
 */
@EventBusSubscriber(modid = RadinsForeverWinter.MODID)
public final class WinterSnowfall {
    // Random surface positions checked per player each tick.
    private static final int TRIES_PER_PLAYER = 24;
    // Radius in blocks around the player where snow falls.
    private static final int RADIUS = 48;
    // Chance to add a layer to an existing snow layer when it is checked.
    private static final float STACK_CHANCE = 0.6F;
    // Chance that new snow is powder snow instead.
    private static final float POWDER_SNOW_CHANCE = 0.05F;
    // Depth limit in full snow blocks (each block is 8 layers).
    private static final int MAX_FULL_SNOW_BLOCKS = 3;

    // Blocks that snow can replace. Datapacks can add more blocks to this tag.
    public static final TagKey<Block> SNOW_REPLACEABLE = BlockTags.create(
            ResourceLocation.fromNamespaceAndPath(RadinsForeverWinter.MODID, "snow_replaceable"));

    private WinterSnowfall() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (!WinterSavedData.get(server).isEnabled()) {
            return;
        }
        for (ServerLevel level : server.getAllLevels()) {
            if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling()) {
                continue;
            }
            if (!level.isRaining()) {
                continue;
            }
            for (ServerPlayer player : level.players()) {
                for (int i = 0; i < TRIES_PER_PLAYER; i++) {
                    trySnow(level, player);
                }
            }
        }
    }

    private static void trySnow(ServerLevel level, ServerPlayer player) {
        RandomSource random = level.getRandom();
        int dx = random.nextInt(RADIUS * 2 + 1) - RADIUS;
        int dz = random.nextInt(RADIUS * 2 + 1) - RADIUS;
        BlockPos column = player.blockPosition().offset(dx, 0, dz);
        if (!level.hasChunkAt(column)) {
            return;
        }
        applySnowAt(level, column);
    }

    // Applies one snowfall step at the surface of the given column.
    static void applySnowAt(ServerLevel level, BlockPos column) {
        RandomSource random = level.getRandom();
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        if (pos.getY() < level.getMinBuildHeight() || pos.getY() >= level.getMaxBuildHeight()) {
            return;
        }
        BlockState state = level.getBlockState(pos);

        // Existing snow layer at the surface: add layers to the top layer of the stack.
        if (state.is(Blocks.SNOW)) {
            addSnowStack(level, random, pos, state);
            return;
        }

        if (pos.getY() <= level.getMinBuildHeight()) {
            return;
        }
        BlockPos belowPos = pos.below();
        BlockState below = level.getBlockState(belowPos);

        // The surface position may be above a snow stack. Add to the top layer of that stack.
        if (state.isAir() && below.is(Blocks.SNOW)) {
            addSnowStack(level, random, belowPos, below);
            return;
        }

        // Replace small plants with snow.
        if (state.is(SNOW_REPLACEABLE)) {
            // Remove the upper half of a tall plant so it does not stay floating.
            if (level.getBlockState(pos.above()).is(SNOW_REPLACEABLE)) {
                level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
            }
            level.setBlockAndUpdate(pos, Blocks.SNOW.defaultBlockState());
            return;
        }

        if (!state.isAir()) {
            return;
        }
        if (level.getBrightness(LightLayer.BLOCK, pos) >= 10) {
            return;
        }

        // New snow. Sometimes powder snow forms instead.
        if (random.nextFloat() < POWDER_SNOW_CHANCE) {
            level.setBlockAndUpdate(pos, Blocks.POWDER_SNOW.defaultBlockState());
            return;
        }
        BlockState snow = Blocks.SNOW.defaultBlockState();
        if (snow.canSurvive(level, pos)) {
            level.setBlockAndUpdate(pos, snow);
        }
    }

    // Moves up to the top snow layer of a stack, then adds to it.
    private static void addSnowStack(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        for (int i = 0; i < MAX_FULL_SNOW_BLOCKS; i++) {
            if (state.getValue(SnowLayerBlock.LAYERS) == SnowLayerBlock.MAX_HEIGHT
                    && level.getBlockState(pos.above()).is(Blocks.SNOW)) {
                pos = pos.above();
                state = level.getBlockState(pos);
            } else {
                break;
            }
        }
        addSnowLayer(level, random, pos, state);
    }

    private static void addSnowLayer(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        int layers = state.getValue(SnowLayerBlock.LAYERS);
        if (layers < SnowLayerBlock.MAX_HEIGHT) {
            if (random.nextFloat() < STACK_CHANCE) {
                BlockState newState = state.setValue(SnowLayerBlock.LAYERS, layers + 1);
                Block.pushEntitiesUp(state, newState, level, pos);
                level.setBlockAndUpdate(pos, newState);
            }
            return;
        }

        // Full snow layer: start a new layer on top, up to the depth limit.
        if (countFullSnowBlocks(level, pos) >= MAX_FULL_SNOW_BLOCKS) {
            return;
        }
        BlockPos above = pos.above();
        if (above.getY() >= level.getMaxBuildHeight()) {
            return;
        }
        if (!level.getBlockState(above).isAir()) {
            return;
        }
        if (level.getBrightness(LightLayer.BLOCK, above) >= 10) {
            return;
        }
        level.setBlockAndUpdate(above, Blocks.SNOW.defaultBlockState());
    }

    // Counts how many full snow blocks are stacked at this position, down to a limit.
    private static int countFullSnowBlocks(ServerLevel level, BlockPos pos) {
        int count = 0;
        BlockPos current = pos;
        for (int i = 0; i < MAX_FULL_SNOW_BLOCKS; i++) {
            BlockState state = level.getBlockState(current);
            if (state.is(Blocks.SNOW) && state.getValue(SnowLayerBlock.LAYERS) == SnowLayerBlock.MAX_HEIGHT) {
                count++;
                current = current.below();
            } else {
                break;
            }
        }
        return count;
    }
}
