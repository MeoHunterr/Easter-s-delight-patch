package com.meohunter.eastersdelight.mixin.register;

import com.phantomwing.eastersdelight.recipe.ModRecipes;
import eu.pb4.polymer.core.api.utils.PolymerSyncedObject;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.crafting.RepairItemRecipe;
import net.minecraft.registry.Registries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ModRecipes.class)
public class ModRecipesMixin {
    @Inject(method = "registerRecipe", at = @At("RETURN"))
    private static <T extends Recipe<?>> void polymerifyRecipeSerializer(String name, RecipeSerializer<T> serializer, CallbackInfoReturnable<RecipeSerializer<T>> cir) {
        PolymerSyncedObject.setSyncedObject(Registries.RECIPE_SERIALIZER, cir.getReturnValue(), (obj, context) -> RepairItemRecipe.SERIALIZER);
    }
}
