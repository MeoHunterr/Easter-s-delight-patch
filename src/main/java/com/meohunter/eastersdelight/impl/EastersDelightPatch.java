package com.meohunter.eastersdelight.impl;

import com.meohunter.eastersdelight.impl.block.DyedEggAssets;
import com.meohunter.eastersdelight.impl.block.PolyEggBlock;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import eu.pb4.polymer.resourcepack.extras.api.ResourcePackExtras;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;

public class EastersDelightPatch implements ModInitializer {
    public static final String MOD_ID = "eastersdelight";
    public static final String PATCH_MOD_ID = "eastersdelight-patch";

    @Override
    public void onInitialize() {
        PolyEggBlock.initClientStates();

        PolymerResourcePackUtils.addModAssets(MOD_ID);
        PolymerResourcePackUtils.addModAssets(PATCH_MOD_ID);
        PolymerResourcePackUtils.RESOURCE_PACK_CREATION_EVENT.register(DyedEggAssets::registerResourcePack);

        ResourcePackExtras.forDefault().addBridgedModelsFolder(Identifier.of(MOD_ID, "block"));
        ResourcePackExtras.forDefault().addBridgedModelsFolder(Identifier.of(MOD_ID, "item"));
    }
}
