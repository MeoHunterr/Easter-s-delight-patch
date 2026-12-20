package com.meohunter.eastersdelight.impl.block;

import eu.pb4.factorytools.api.block.CustomBreakingParticleBlock;
import eu.pb4.factorytools.api.block.FactoryBlock;
import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import org.jetbrains.annotations.Nullable;

/**
 * Polymer overlay for {@code eastersdelight:dyed_egg}.
 * Renders all 22,528 combinations of facing, base color, pattern, and pattern color using a
 * {@link DyedEggElementHolder} backed by 12 {@code custom_model_data}-tinted item definitions.
 */
public final class PolyDyedEggBlock implements FactoryBlock, PolymerTexturedBlock, CustomBreakingParticleBlock {
    public static final PolyDyedEggBlock INSTANCE = new PolyDyedEggBlock();

    private PolyDyedEggBlock() {
    }

    @Override
    public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
        return PolyEggBlock.getEggClientState();
    }

    @Override
    public BlockState getPolymerBreakEventBlockState(BlockState state, PacketContext context) {
        return Blocks.TURTLE_EGG.getDefaultState();
    }

    @Override
    public boolean overridePlayerCollisionsWithPolymer(BlockView world, BlockPos pos, BlockState state, ServerPlayerEntity player) {
        return true;
    }

    @Override
    public @Nullable ElementHolder createElementHolder(ServerWorld world, BlockPos pos, BlockState initialBlockState) {
        return new DyedEggElementHolder(initialBlockState);
    }

    @Override
    public boolean tickElementHolder(ServerWorld world, BlockPos pos, BlockState initialBlockState) {
        return false;
    }

    @Override
    public ParticleEffect getBreakingParticle(BlockState state) {
        return DyedEggAssets.createBreakingParticle(state);
    }
}
