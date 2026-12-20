package com.meohunter.eastersdelight.mixin.block;

import com.meohunter.eastersdelight.impl.gui.EggPainterGui;
import com.phantomwing.eastersdelight.block.custom.EggPainterBlock;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EggPainterBlock.class)
public class EggPainterBlockMixin {
    @Inject(method = "createScreenHandlerFactory", at = @At("HEAD"), cancellable = true)
    private void disableRawMenuProvider(
            BlockState state,
            World world,
            BlockPos pos,
            CallbackInfoReturnable<NamedScreenHandlerFactory> cir
    ) {
        cir.setReturnValue(null);
    }

    @Inject(method = "onUse", at = @At("HEAD"), cancellable = true)
    private void openPolymerGui(
            BlockState state,
            World world,
            BlockPos pos,
            PlayerEntity player,
            BlockHitResult hit,
            CallbackInfoReturnable<ActionResult> cir
    ) {
        if (world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer) {
            new EggPainterGui(serverPlayer, serverWorld, pos).open();
            cir.setReturnValue(ActionResult.CONSUME);
        }
    }
}
