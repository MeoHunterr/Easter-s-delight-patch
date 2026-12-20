package com.meohunter.eastersdelight.mixin.register;

import com.meohunter.eastersdelight.impl.item.PolyDyedEggItem;
import com.meohunter.eastersdelight.impl.item.PolyEggPatternItem;
import com.meohunter.eastersdelight.impl.item.PolySimpleItem;
import com.phantomwing.eastersdelight.item.ModItems;
import com.phantomwing.eastersdelight.item.custom.DyedEggItem;
import com.phantomwing.eastersdelight.item.custom.EggPatternItem;
import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

@Mixin(ModItems.class)
public class ModItemsMixin {
    @Inject(method = "registerWithTab", at = @At("RETURN"))
    private static void polymerifySimpleOrPatternItem(String name, Item.Settings props, Function<Item.Settings, Item> function, CallbackInfoReturnable<Item> cir) {
        registerOverlayForItem(cir.getReturnValue());
    }

    @Inject(method = "registerBlockWithTab(Lnet/minecraft/block/Block;Lnet/minecraft/item/Item$Settings;)Lnet/minecraft/item/Item;", at = @At("RETURN"))
    private static void polymerifyBlockItem(Block block, Item.Settings props, CallbackInfoReturnable<Item> cir) {
        registerOverlayForItem(cir.getReturnValue());
    }

    @Inject(method = "registerEggBlockWithTab", at = @At("RETURN"))
    private static void polymerifyEggBlockItem(Block block, CallbackInfoReturnable<Item> cir) {
        registerOverlayForItem(cir.getReturnValue());
    }

    @Inject(method = "registerDyedEggWithTab", at = @At("RETURN"))
    private static void polymerifyDyedEggItem(Block block, CallbackInfoReturnable<Item> cir) {
        registerOverlayForItem(cir.getReturnValue());
    }

    @Unique
    private static void registerOverlayForItem(Item item) {
        PolymerItem overlay;
        if (item instanceof DyedEggItem) {
            overlay = new PolyDyedEggItem(item);
        } else if (item instanceof EggPatternItem) {
            overlay = new PolyEggPatternItem(item);
        } else {
            overlay = new PolySimpleItem(item);
        }
        PolymerItem.registerOverlay(item, overlay);
    }
}
