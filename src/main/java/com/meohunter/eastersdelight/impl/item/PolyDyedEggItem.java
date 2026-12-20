package com.meohunter.eastersdelight.impl.item;

import com.meohunter.eastersdelight.impl.EastersDelightPatch;
import com.phantomwing.eastersdelight.component.EggPattern;
import com.phantomwing.eastersdelight.component.ModDataComponents;
import eu.pb4.polymer.core.api.item.PolymerItem;
import eu.pb4.polymer.resourcepack.extras.api.ResourcePackExtras;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryView;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

public record PolyDyedEggItem(Item item) implements PolymerItem {
    private static final Identifier FALLBACK_MODEL =
            ResourcePackExtras.bridgeModel(Identifier.of(EastersDelightPatch.MOD_ID, "item/dyed_egg"));
    private static final Map<DyeColor, Identifier> BASE_MODELS = buildBaseModels();

    private static Map<DyeColor, Identifier> buildBaseModels() {
        EnumMap<DyeColor, Identifier> map = new EnumMap<>(DyeColor.class);
        for (DyeColor color : DyeColor.values()) {
            map.put(color, ResourcePackExtras.bridgeModel(
                    Identifier.of(EastersDelightPatch.MOD_ID, "item/" + color.asString() + "_dyed_egg")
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
        DyeColor baseColor = stack.get(DataComponentTypes.BASE_COLOR);
        if (baseColor == null) {
            return FALLBACK_MODEL;
        }

        EggPattern pattern = stack.get(ModDataComponents.EGG_PATTERN);
        DyeColor patternColor = stack.get(ModDataComponents.PATTERN_COLOR);
        if (pattern != null && patternColor != null && patternColor != baseColor) {
            return ResourcePackExtras.bridgeModel(Identifier.of(
                    EastersDelightPatch.MOD_ID,
                    "item/" + baseColor.asString() + "_dyed_egg_" + pattern.getName() + "_" + patternColor.asString()
            ));
        }

        return BASE_MODELS.getOrDefault(baseColor, FALLBACK_MODEL);
    }

    @Override
    public boolean isPolymerBlockInteraction(BlockState state, ServerPlayerEntity player, Hand hand, ItemStack stack, ServerWorld world, BlockHitResult blockHitResult, ActionResult actionResult) {
        return this.item instanceof BlockItem;
    }

    @Override
    public boolean isIgnoringBlockInteractionPlaySoundExceptedEntity(BlockState state, ServerPlayerEntity player, Hand hand, ItemStack stack, ServerWorld world, BlockHitResult blockHitResult) {
        return this.item instanceof BlockItem;
    }
}
