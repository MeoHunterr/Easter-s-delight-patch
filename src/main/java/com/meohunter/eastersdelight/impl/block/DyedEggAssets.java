package com.meohunter.eastersdelight.impl.block;

import com.meohunter.eastersdelight.impl.EastersDelightPatch;
import com.phantomwing.eastersdelight.block.custom.DyedEggBlock;
import com.phantomwing.eastersdelight.component.EggPattern;
import eu.pb4.polymer.resourcepack.api.ResourcePackBuilder;
import eu.pb4.polymer.resourcepack.extras.api.format.item.ItemAsset;
import eu.pb4.polymer.resourcepack.extras.api.format.item.model.BasicItemModel;
import eu.pb4.polymer.resourcepack.extras.api.format.item.tint.CustomModelDataTintSource;
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SimpleItemStackView;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Identifier;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Resource-pack item definitions and tinted ItemStack builders for 3D placed {@link DyedEggBlock}s.
 * Generates 12 item assets (1 plain + 11 patterned) using {@code custom_model_data} tints so all
 * 22,528 DyedEggBlock states render accurately on vanilla clients without duplicating block models.
 */
public final class DyedEggAssets {
    private static final int DEFAULT_WHITE_RGB = 0xFFFFFF;
    private static final int RGB_MASK = 0xFFFFFF;

    public static final Identifier PLAIN_MODEL_ID =
            Identifier.of(EastersDelightPatch.PATCH_MOD_ID, "dyed_egg_3d/plain");

    private static final Map<EggPattern, Identifier> PATTERN_MODEL_IDS = buildPatternModelIds();

    private DyedEggAssets() {
    }

    private static Map<EggPattern, Identifier> buildPatternModelIds() {
        EnumMap<EggPattern, Identifier> map = new EnumMap<>(EggPattern.class);
        for (EggPattern pattern : EggPattern.values()) {
            map.put(pattern, Identifier.of(EastersDelightPatch.PATCH_MOD_ID, "dyed_egg_3d/" + pattern.getName()));
        }
        return Map.copyOf(map);
    }

    public static void registerResourcePack(ResourcePackBuilder builder) {
        ItemAsset plainAsset = new ItemAsset(
                new BasicItemModel(
                        Identifier.of(EastersDelightPatch.MOD_ID, "block/dyed_egg"),
                        List.of(new CustomModelDataTintSource(0, DEFAULT_WHITE_RGB))
                )
        );
        builder.addData(itemAssetPath(PLAIN_MODEL_ID), plainAsset);

        for (EggPattern pattern : EggPattern.values()) {
            Identifier id = PATTERN_MODEL_IDS.get(pattern);
            ItemAsset patternedAsset = new ItemAsset(
                    new BasicItemModel(
                            Identifier.of(EastersDelightPatch.MOD_ID, "block/dyed_egg_" + pattern.getName()),
                            List.of(
                                    new CustomModelDataTintSource(0, DEFAULT_WHITE_RGB),
                                    new CustomModelDataTintSource(1, DEFAULT_WHITE_RGB)
                            )
                    )
            );
            builder.addData(itemAssetPath(id), patternedAsset);
        }

        // Override Easter's Delight's dynamic item definitions, which reference modded data components
        // (eastersdelight:egg_pattern / pattern_color) that vanilla clients reject while parsing the pack.
        // Actual dynamic models are selected server-side via PolyDyedEggItem / PolyEggPatternItem.
        builder.addPreFinishTask(pack -> {
            pack.addData(
                    itemAssetPath(Identifier.of(EastersDelightPatch.MOD_ID, "dyed_egg")),
                    new ItemAsset(new BasicItemModel(Identifier.of(EastersDelightPatch.MOD_ID, "item/dyed_egg")))
            );
            pack.addData(
                    itemAssetPath(Identifier.of(EastersDelightPatch.MOD_ID, "egg_pattern")),
                    new ItemAsset(new BasicItemModel(Identifier.of(EastersDelightPatch.MOD_ID, "item/stripes_egg_pattern")))
            );
        });
    }

    private static String itemAssetPath(Identifier id) {
        return "assets/" + id.getNamespace() + "/items/" + id.getPath() + ".json";
    }

    public static ItemStack createDisplayStack(BlockState state) {
        DyeColor baseColor = state.get(DyedEggBlock.BASE_COLOR);
        boolean patterned = state.get(DyedEggBlock.PATTERNED);

        int baseRgb = baseColor.getEntityColor() & RGB_MASK;
        ItemStack stack = new ItemStack(Items.TRIAL_KEY);

        if (patterned) {
            EggPattern pattern = state.get(DyedEggBlock.EGG_PATTERN);
            DyeColor patternColor = state.get(DyedEggBlock.PATTERN_COLOR);
            int patternRgb = patternColor.getEntityColor() & RGB_MASK;

            stack.set(DataComponentTypes.ITEM_MODEL, PATTERN_MODEL_IDS.getOrDefault(pattern, PLAIN_MODEL_ID));
            stack.set(DataComponentTypes.CUSTOM_MODEL_DATA,
                    new CustomModelDataComponent(List.of(), List.of(), List.of(), List.of(baseRgb, patternRgb)));
        } else {
            stack.set(DataComponentTypes.ITEM_MODEL, PLAIN_MODEL_ID);
            stack.set(DataComponentTypes.CUSTOM_MODEL_DATA,
                    new CustomModelDataComponent(List.of(), List.of(), List.of(), List.of(baseRgb)));
        }

        return stack;
    }

    public static ParticleEffect createBreakingParticle(BlockState state) {
        return new ItemStackParticleEffect(
                ParticleTypes.ITEM,
                SimpleItemStackView.fromItemStack(createDisplayStack(state))
        );
    }
}
