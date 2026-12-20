package com.meohunter.eastersdelight.mixin.register;

import com.phantomwing.eastersdelight.itemGroup.ModItemGroups;
import eu.pb4.polymer.core.api.item.PolymerCreativeModeTabUtils;
import net.minecraft.item.ItemGroup;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ModItemGroups.class)
public class ModItemGroupsMixin {
    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/registry/Registry;register(Lnet/minecraft/registry/Registry;Lnet/minecraft/util/Identifier;Ljava/lang/Object;)Ljava/lang/Object;"
            )
    )
    private static Object polymerifyItemGroup(Registry<?> registry, Identifier id, Object entry) {
        PolymerCreativeModeTabUtils.registerPolymerCreativeModeTab(id, (ItemGroup) entry);
        return entry;
    }
}
