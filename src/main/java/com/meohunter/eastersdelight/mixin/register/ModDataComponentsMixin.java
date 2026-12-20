package com.meohunter.eastersdelight.mixin.register;

import com.phantomwing.eastersdelight.component.ModDataComponents;
import eu.pb4.polymer.core.api.other.PolymerComponent;
import net.minecraft.component.ComponentType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.UnaryOperator;

@Mixin(ModDataComponents.class)
public class ModDataComponentsMixin {
    @Inject(method = "register(Ljava/lang/String;Ljava/util/function/UnaryOperator;)Lnet/minecraft/component/ComponentType;", at = @At("RETURN"))
    private static <T> void polymerifyComponent(String name, UnaryOperator<ComponentType.Builder<T>> builderOperator, CallbackInfoReturnable<ComponentType<T>> cir) {
        PolymerComponent.registerDataComponent(cir.getReturnValue());
    }
}
