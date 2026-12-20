package com.meohunter.eastersdelight.mixin.register;

import com.phantomwing.eastersdelight.villager.ModVillagers;
import eu.pb4.polymer.core.api.entity.PolymerVillagerProfession;
import eu.pb4.polymer.core.api.utils.PolymerSyncedObject;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.village.VillagerProfession;
import net.minecraft.world.poi.PointOfInterestType;
import net.minecraft.world.poi.PointOfInterestTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ModVillagers.class)
public class ModVillagersMixin {
    @Inject(method = "registerPOI", at = @At("RETURN"))
    private static void polymerifyPoi(
            String name,
            Block block,
            CallbackInfoReturnable<PointOfInterestType> cir
    ) {
        PointOfInterestType poi = cir.getReturnValue();
        PolymerSyncedObject.setSyncedObject(
                Registries.POINT_OF_INTEREST_TYPE,
                poi,
                (obj, context) -> Registries.POINT_OF_INTEREST_TYPE.get(PointOfInterestTypes.CARTOGRAPHER)
        );
    }

    @Inject(method = "registerProfession", at = @At("RETURN"))
    private static void polymerifyProfession(
            String name,
            RegistryKey<PointOfInterestType> poiKey,
            CallbackInfoReturnable<VillagerProfession> cir
    ) {
        VillagerProfession profession = cir.getReturnValue();
        PolymerVillagerProfession overlay = (obj, context) -> Registries.VILLAGER_PROFESSION.get(VillagerProfession.CARTOGRAPHER);
        PolymerSyncedObject.setSyncedObject(Registries.VILLAGER_PROFESSION, profession, overlay);
    }
}
