package com.meohunter.eastersdelight;

import com.meohunter.eastersdelight.impl.block.DyedEggAssets;
import com.meohunter.eastersdelight.impl.block.PolyDyedEggBlock;
import com.meohunter.eastersdelight.impl.block.PolyEggBlock;
import com.meohunter.eastersdelight.impl.item.PolyDyedEggItem;
import com.meohunter.eastersdelight.impl.item.PolyEggPatternItem;
import com.phantomwing.eastersdelight.component.EggPattern;
import eu.pb4.polymer.resourcepack.api.ResourcePackBuilder;
import eu.pb4.polymer.resourcepack.extras.api.format.item.ItemAsset;
import eu.pb4.polymer.resourcepack.extras.api.format.item.model.BasicItemModel;
import eu.pb4.polymer.resourcepack.extras.api.format.item.tint.CustomModelDataTintSource;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Fast JUnit 5 unit tests for pure patch invariants that do not require booting a dedicated server.
 * End-to-end tests with real Mixins, registries, ServerWorld, SGUI, and Villagers live in
 * {@code src/gametest}.
 */
class DyedEggAssetsTest {

    @Test
    void resourcePackRegistersPlainAndAllPatterned3dDefinitionsPlusOverrides() {
        Map<String, Object> addedAssets = new LinkedHashMap<>();
        List<Consumer<ResourcePackBuilder>> preFinishTasks = new ArrayList<>();

        ResourcePackBuilder proxy = createCapturingBuilder(addedAssets, preFinishTasks);
        DyedEggAssets.registerResourcePack(proxy);

        // Plain 3D item definition
        String plainPath = "assets/eastersdelight-patch/items/dyed_egg_3d/plain.json";
        assertTrue(addedAssets.containsKey(plainPath), "Missing plain 3D egg item definition: " + plainPath);
        assertInstanceOf(ItemAsset.class, addedAssets.get(plainPath));
        ItemAsset plainAsset = (ItemAsset) addedAssets.get(plainPath);
        BasicItemModel plainModel = assertInstanceOf(BasicItemModel.class, plainAsset.model());
        assertEquals(Identifier.of("eastersdelight", "block/dyed_egg"), plainModel.model());
        assertEquals(1, plainModel.tints().size(), "Plain 3D egg must have 1 tint source (base color)");
        assertEquals(0, assertInstanceOf(CustomModelDataTintSource.class, plainModel.tints().get(0)).index());

        // All 11 patterned 3D item definitions
        EggPattern[] patterns = EggPattern.values();
        assertEquals(11, patterns.length, "Expected 11 EggPattern variants in Easter's Delight 1.3.1");
        for (EggPattern pattern : patterns) {
            String path = "assets/eastersdelight-patch/items/dyed_egg_3d/" + pattern.getName() + ".json";
            assertTrue(addedAssets.containsKey(path), "Missing patterned 3D egg definition for " + pattern);
            ItemAsset asset = assertInstanceOf(ItemAsset.class, addedAssets.get(path));
            BasicItemModel model = assertInstanceOf(BasicItemModel.class, asset.model());
            assertEquals(Identifier.of("eastersdelight", "block/dyed_egg_" + pattern.getName()), model.model());
            assertEquals(2, model.tints().size(), "Patterned 3D egg must have 2 tint sources (base + pattern)");
            assertEquals(0, assertInstanceOf(CustomModelDataTintSource.class, model.tints().get(0)).index());
            assertEquals(1, assertInstanceOf(CustomModelDataTintSource.class, model.tints().get(1)).index());
        }

        // Exact count: 1 plain + 11 patterned = 12
        assertEquals(12, addedAssets.size(), "Expected exactly 12 3D dyed egg item definitions");

        // Pre-finish tasks must override modded-component item definitions for vanilla clients
        assertFalse(preFinishTasks.isEmpty(), "Expected pre-finish task to override dyed_egg & egg_pattern item defs");
        Map<String, Object> preFinishAssets = new LinkedHashMap<>();
        ResourcePackBuilder preFinishProxy = createCapturingBuilder(preFinishAssets, new ArrayList<>());
        for (Consumer<ResourcePackBuilder> task : preFinishTasks) {
            task.accept(preFinishProxy);
        }

        assertTrue(preFinishAssets.containsKey("assets/eastersdelight/items/dyed_egg.json"),
                "Pre-finish task must override assets/eastersdelight/items/dyed_egg.json");
        assertTrue(preFinishAssets.containsKey("assets/eastersdelight/items/egg_pattern.json"),
                "Pre-finish task must override assets/eastersdelight/items/egg_pattern.json");
    }

    @Test
    void plainModelIdMatchesExpectedNamespaceAndPath() {
        assertEquals(
                Identifier.of("eastersdelight-patch", "dyed_egg_3d/plain"),
                DyedEggAssets.PLAIN_MODEL_ID
        );
    }

    @Test
    void polymerOverlaysAreRecordsWithNoMutableInstanceFields() {
        assertTrue(PolyDyedEggItem.class.isRecord(), "PolyDyedEggItem should be an immutable record");
        assertTrue(PolyEggPatternItem.class.isRecord(), "PolyEggPatternItem should be an immutable record");
        assertTrue(PolyEggBlock.class.isRecord(), "PolyEggBlock should be an immutable record");
        assertEquals(0, PolyDyedEggBlock.class.getDeclaredFields().length - 1,
                "PolyDyedEggBlock should only hold its single INSTANCE constant");
        assertTrue(java.lang.reflect.Modifier.isFinal(PolyDyedEggBlock.class.getModifiers()),
                "PolyDyedEggBlock should be final");
    }

    @Test
    void eggPatternNamesAreUniqueAndResourceSafe() {
        List<String> names = new ArrayList<>();
        for (EggPattern pattern : EggPattern.values()) {
            String name = pattern.getName();
            assertNotNull(name);
            assertFalse(name.isBlank());
            assertTrue(Identifier.isPathValid(name), "Pattern name is not a valid Identifier path: " + name);
            assertFalse(names.contains(name), "Duplicate EggPattern name: " + name);
            names.add(name);
        }
    }

    private static ResourcePackBuilder createCapturingBuilder(
            Map<String, Object> addedAssets,
            List<Consumer<ResourcePackBuilder>> preFinishTasks
    ) {
        return (ResourcePackBuilder) Proxy.newProxyInstance(
                ResourcePackBuilder.class.getClassLoader(),
                new Class<?>[]{ResourcePackBuilder.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("addData".equals(name) && args != null && args.length == 2) {
                        addedAssets.put((String) args[0], args[1]);
                        return true;
                    }
                    if ("addPreFinishTask".equals(name) && args != null && args.length == 1) {
                        @SuppressWarnings("unchecked")
                        Consumer<ResourcePackBuilder> task = (Consumer<ResourcePackBuilder>) args[0];
                        preFinishTasks.add(task);
                        return null;
                    }
                    Class<?> ret = method.getReturnType();
                    if (ret == boolean.class) return false;
                    if (ret == int.class) return 0;
                    if (ret == byte[].class) return "".getBytes(StandardCharsets.UTF_8);
                    return null;
                }
        );
    }
}
