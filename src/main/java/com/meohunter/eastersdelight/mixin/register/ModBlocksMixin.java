package com.meohunter.eastersdelight.mixin.register;

import com.meohunter.eastersdelight.impl.EastersDelightPatch;
import com.meohunter.eastersdelight.impl.block.PolyDyedEggBlock;
import com.meohunter.eastersdelight.impl.block.PolyEggBlock;
import com.phantomwing.eastersdelight.block.ModBlocks;
import com.phantomwing.eastersdelight.block.custom.BoiledEggBlock;
import com.phantomwing.eastersdelight.block.custom.DyedEggBlock;
import eu.pb4.factorytools.api.block.FactoryBlock;
import eu.pb4.factorytools.api.block.model.generic.BlockStateModelManager;
import eu.pb4.polymer.core.api.block.PolymerBlock;
import eu.pb4.polymer.virtualentity.api.BlockWithElementHolder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

@Mixin(ModBlocks.class)
public class ModBlocksMixin {
    @Inject(method = "registerBlock", at = @At("RETURN"))
    private static void polymerifyBlock(
            String name,
            AbstractBlock.Settings baseProps,
            Function<AbstractBlock.Settings, Block> function,
            CallbackInfoReturnable<Block> cir
    ) {
        Block block = cir.getReturnValue();
        FactoryBlock overlay;

        if (block instanceof DyedEggBlock) {
            overlay = PolyDyedEggBlock.INSTANCE;
        } else {
            Identifier blockId = Identifier.of(EastersDelightPatch.MOD_ID, name);
            BlockStateModelManager.addBlock(blockId, block);
            overlay = block instanceof BoiledEggBlock ? PolyEggBlock.BOILED_EGG : PolyEggBlock.EGG_PAINTER;
        }

        PolymerBlock.registerOverlay(block, overlay);
        BlockWithElementHolder.registerOverlay(block, overlay);
    }
}
