package com.meohunter.eastersdelight.impl.item;

import com.meohunter.eastersdelight.impl.EastersDelightPatch;
import com.phantomwing.eastersdelight.component.EggPattern;
import com.phantomwing.eastersdelight.component.ModDataComponents;
import eu.pb4.polymer.core.api.item.PolymerItem;
import eu.pb4.polymer.resourcepack.extras.api.ResourcePackExtras;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryView;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

public record PolyEggPatternItem(Item item) implements PolymerItem {
    private static final Map<EggPattern, Identifier> PATTERN_MODELS = buildPatternModels();
    private static final Identifier FALLBACK_MODEL =
            ResourcePackExtras.bridgeModel(Identifier.of(EastersDelightPatch.MOD_ID, "item/stripes_egg_pattern"));

    private static Map<EggPattern, Identifier> buildPatternModels() {
        EnumMap<EggPattern, Identifier> map = new EnumMap<>(EggPattern.class);
        for (EggPattern pattern : EggPattern.values()) {
            map.put(pattern, ResourcePackExtras.bridgeModel(
                    Identifier.of(EastersDelightPatch.MOD_ID, "item/" + pattern.getName() + "_egg_pattern")
            ));
        }
        return Map.copyOf(map);
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
        return Items.TRIAL_KEY;
    }

    @Override
    public @Nullable Identifier getPolymerItemModel(ItemStack stack, PacketContext context, RegistryView.WrapperLookup lookup) {
        EggPattern pattern = stack.get(ModDataComponents.EGG_PATTERN);
        if (pattern == null) {
            return FALLBACK_MODEL;
        }
        return PATTERN_MODELS.getOrDefault(pattern, FALLBACK_MODEL);
    }
}
