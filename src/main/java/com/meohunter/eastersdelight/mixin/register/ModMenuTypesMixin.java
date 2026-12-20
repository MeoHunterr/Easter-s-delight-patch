package com.meohunter.eastersdelight.mixin.register;

import com.phantomwing.eastersdelight.screen.ModMenuTypes;
import eu.pb4.polymer.core.api.other.PolymerMenuUtils;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ModMenuTypes.class)
public class ModMenuTypesMixin {
    @Inject(method = "registerMenuType", at = @At("RETURN"))
    private static <T extends ScreenHandler> void polymerifyMenuType(
            String name,
            ScreenHandlerType.Factory<T> factory,
            CallbackInfoReturnable<ScreenHandlerType<T>> cir
    ) {
        PolymerMenuUtils.registerType(cir.getReturnValue());
    }
}
