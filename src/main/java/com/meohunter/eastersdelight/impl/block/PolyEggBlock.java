package com.meohunter.eastersdelight.impl.block;

import eu.pb4.factorytools.api.block.FactoryBlock;
import eu.pb4.factorytools.api.block.model.generic.BSMMParticleBlock;
import eu.pb4.factorytools.api.block.model.generic.BlockStateModel;
import eu.pb4.factorytools.api.virtualentity.BlockModel;
import eu.pb4.polymer.blocks.api.BlockModelType;
import eu.pb4.polymer.blocks.api.PolymerBlockResourceUtils;
import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * Polymer overlay for non-tinted Easter's Delight blocks ({@code boiled_egg}, {@code boiled_brown_egg},
 * {@code boiled_blue_egg}, and {@code egg_painter}).
 *
 * <p>Uses invisible resource-pack-backed vanilla blockstates whose hitboxes closely match each block:
 * <ul>
 *     <li>Eggs: empty {@code TRIPWIRE} with {@code overridePlayerCollisions = true} so client and server
 *     player collisions match (no rubber-banding when walking over eggs) while keeping an 8px clickable box.</li>
 *     <li>Egg Painter: empty {@code DAYLIGHT_DETECTOR} (exact 6/16 height matching {@code EggPainterBlock}).</li>
 * </ul>
 */
public record PolyEggBlock(
        Supplier<BlockState> clientStateSupplier,
        boolean overridePlayerCollisions,
        BlockState breakEventState,
        BiFunction<BlockState, BlockPos, BlockModel> modelFunction
) implements FactoryBlock, PolymerTexturedBlock, BSMMParticleBlock {
    private static volatile BlockState eggClientState = Blocks.BARRIER.getDefaultState();
    private static volatile BlockState painterClientState = Blocks.BARRIER.getDefaultState();

    public static final PolyEggBlock BOILED_EGG = new PolyEggBlock(
            PolyEggBlock::getEggClientState,
            true,
            Blocks.TURTLE_EGG.getDefaultState(),
            BlockStateModel::midRange
    );

    public static final PolyEggBlock EGG_PAINTER = new PolyEggBlock(
            PolyEggBlock::getPainterClientState,
            true,
            Blocks.OAK_PLANKS.getDefaultState(),
            BlockStateModel::longRange
    );

    /**
     * Requests invisible client blockstates from Polymer. Must be called during mod initialization
     * before players join.
     */
    public static void initClientStates() {
        BlockState tripwire = PolymerBlockResourceUtils.requestEmpty(BlockModelType.TRIPWIRE);
        eggClientState = tripwire != null ? tripwire : Blocks.BARRIER.getDefaultState();

        BlockState detector = PolymerBlockResourceUtils.requestEmpty(BlockModelType.DAYLIGHT_DETECTOR);
        painterClientState = detector != null ? detector : Blocks.BARRIER.getDefaultState();
    }

    public static BlockState getEggClientState() {
        return eggClientState;
    }

    public static BlockState getPainterClientState() {
        return painterClientState;
    }

    @Override
    public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
        return this.clientStateSupplier.get();
    }

    @Override
    public BlockState getPolymerBreakEventBlockState(BlockState state, PacketContext context) {
        return this.breakEventState;
    }

    @Override
    public boolean overridePlayerCollisionsWithPolymer(BlockView world, BlockPos pos, BlockState state, ServerPlayerEntity player) {
        return this.overridePlayerCollisions;
    }

    @Override
    public @Nullable ElementHolder createElementHolder(ServerWorld world, BlockPos pos, BlockState initialBlockState) {
        return this.modelFunction.apply(initialBlockState, pos);
    }

    @Override
    public boolean tickElementHolder(ServerWorld world, BlockPos pos, BlockState initialBlockState) {
        return false;
    }
}
