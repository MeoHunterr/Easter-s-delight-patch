package com.meohunter.eastersdelight.gametest;

import com.meohunter.eastersdelight.impl.block.DyedEggAssets;
import com.meohunter.eastersdelight.impl.block.DyedEggElementHolder;
import com.meohunter.eastersdelight.impl.gui.EggPainterGui;
import com.meohunter.eastersdelight.impl.item.PolyDyedEggItem;
import com.phantomwing.eastersdelight.block.ModBlocks;
import com.phantomwing.eastersdelight.block.custom.DyedEggBlock;
import com.phantomwing.eastersdelight.block.custom.EggPainterBlock;
import com.phantomwing.eastersdelight.component.EggPattern;
import com.phantomwing.eastersdelight.component.ModDataComponents;
import com.phantomwing.eastersdelight.item.ModItems;
import com.phantomwing.eastersdelight.recipe.ModRecipes;
import com.phantomwing.eastersdelight.screen.ModMenuTypes;
import com.phantomwing.eastersdelight.villager.ModVillagers;
import eu.pb4.polymer.core.api.block.PolymerBlock;
import eu.pb4.polymer.core.api.block.PolymerBlockUtils;
import eu.pb4.polymer.core.api.item.PolymerItem;
import eu.pb4.polymer.core.api.item.PolymerItemUtils;
import eu.pb4.polymer.core.api.other.PolymerComponent;
import eu.pb4.polymer.core.api.other.PolymerMenuUtils;
import eu.pb4.polymer.core.api.utils.PolymerSyncedObject;
import eu.pb4.polymer.resourcepack.extras.api.ResourcePackExtras;
import eu.pb4.polymer.virtualentity.api.attachment.BlockAwareAttachment;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import eu.pb4.polymer.virtualentity.api.elements.VirtualElement;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.gui.SimpleGui;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.entity.EntityTypes;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.loot.context.LootWorldContext;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeSet;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerProfession;
import net.minecraft.village.VillagerTrade;
import net.minecraft.world.GameMode;
import net.minecraft.world.poi.PointOfInterestType;
import net.minecraft.world.poi.PointOfInterestTypes;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Automated Fabric GameTests running on a real Minecraft 26.3 server with Easter's Delight,
 * Farmer's Delight Refabricated, Cloth Config, Polymer, FactoryTools, and SGUI loaded.
 */
public class EastersDelightGameTests {
    // GUI slot indices from EggPainterGui (GENERIC_9X3 virtual area = 0..26, player inventory = 27..62)
    private static final int GUI_EGG_SLOT = 2;
    private static final int GUI_EGG_GUIDE_SLOT = 3;
    private static final int GUI_BASE_COLOR_SLOT = 10;
    private static final int GUI_PATTERN_SLOT = 11;
    private static final int GUI_PATTERN_COLOR_SLOT = 12;
    private static final int GUI_STATUS_SLOT = 14;
    private static final int GUI_RESULT_SLOT = 16;
    private static final int GUI_BASE_COLOR_GUIDE_SLOT = 19;
    private static final int GUI_PATTERN_GUIDE_SLOT = 20;
    private static final int GUI_PATTERN_COLOR_GUIDE_SLOT = 21;
    private static final int PLAYER_INV_START = 27;

    private static final int RGB_MASK = 0xFFFFFF;

    // =========================================================================
    // 1. DyedEgg (Item & Block)
    // =========================================================================

    @GameTest(maxTicks = 40)
    public void dyedEggPlacePreservesStateAndElementHolder(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos floorPos = new BlockPos(2, 1, 2);
        BlockPos eggPos = floorPos.up();
        BlockPos absEggPos = context.getAbsolutePos(eggPos);
        context.setBlockState(floorPos, Blocks.STONE);

        // Plain egg placement
        BlockState plainState = ModBlocks.DYED_EGG.getDefaultState()
                .with(DyedEggBlock.FACING, Direction.EAST)
                .with(DyedEggBlock.BASE_COLOR, DyeColor.CYAN)
                .with(DyedEggBlock.PATTERNED, false);
        context.setBlockState(eggPos, plainState);

        BlockState placedPlain = world.getBlockState(absEggPos);
        context.assertEquals(DyeColor.CYAN, placedPlain.get(DyedEggBlock.BASE_COLOR), "Plain base color mismatch");
        context.assertFalse(placedPlain.get(DyedEggBlock.PATTERNED), "Plain egg must not be patterned");
        context.assertEquals(Direction.EAST, placedPlain.get(DyedEggBlock.FACING), "Plain egg facing mismatch");

        ItemDisplayElement plainDisplay = findEggDisplayElement(context, world, absEggPos);
        ItemStack plainDisplayStack = plainDisplay.getItem();
        context.assertEquals(ItemDisplayContext.NONE, plainDisplay.getItemDisplayContext(), "Display context must be NONE");
        context.assertEquals(180.0f, plainDisplay.getYaw(), "Display yaw must be 180");
        context.assertEquals(
                DyedEggAssets.PLAIN_MODEL_ID,
                plainDisplayStack.get(DataComponentTypes.ITEM_MODEL),
                "Plain egg display model ID mismatch"
        );
        CustomModelDataComponent plainCmd = plainDisplayStack.get(DataComponentTypes.CUSTOM_MODEL_DATA);
        context.assertTrue(plainCmd != null, "Plain egg display stack missing CUSTOM_MODEL_DATA");
        context.assertEquals(1, plainCmd.colors().size(), "Plain egg must have exactly 1 tint color");
        context.assertEquals(DyeColor.CYAN.getEntityColor() & RGB_MASK, plainCmd.colors().get(0), "Plain egg tint RGB mismatch");

        // Patterned egg placement (via item stack -> getStateForPlacement simulation)
        BlockPos patternedFloor = new BlockPos(4, 1, 2);
        BlockPos patternedPos = patternedFloor.up();
        BlockPos absPatternedPos = context.getAbsolutePos(patternedPos);
        context.setBlockState(patternedFloor, Blocks.STONE);

        BlockState patternedState = ModBlocks.DYED_EGG.getDefaultState()
                .with(DyedEggBlock.FACING, Direction.SOUTH)
                .with(DyedEggBlock.BASE_COLOR, DyeColor.RED)
                .with(DyedEggBlock.PATTERNED, true)
                .with(DyedEggBlock.EGG_PATTERN, EggPattern.HEART)
                .with(DyedEggBlock.PATTERN_COLOR, DyeColor.PINK);
        context.setBlockState(patternedPos, patternedState);

        BlockState placedPatterned = world.getBlockState(absPatternedPos);
        context.assertEquals(DyeColor.RED, placedPatterned.get(DyedEggBlock.BASE_COLOR), "Patterned base color mismatch");
        context.assertTrue(placedPatterned.get(DyedEggBlock.PATTERNED), "Patterned flag must be true");
        context.assertEquals(EggPattern.HEART, placedPatterned.get(DyedEggBlock.EGG_PATTERN), "Pattern enum mismatch");
        context.assertEquals(DyeColor.PINK, placedPatterned.get(DyedEggBlock.PATTERN_COLOR), "Pattern color mismatch");
        context.assertEquals(Direction.SOUTH, placedPatterned.get(DyedEggBlock.FACING), "Patterned facing mismatch");

        ItemDisplayElement patternedDisplay = findEggDisplayElement(context, world, absPatternedPos);
        ItemStack patternedStack = patternedDisplay.getItem();
        context.assertEquals(
                Identifier.of("eastersdelight-patch", "dyed_egg_3d/heart"),
                patternedStack.get(DataComponentTypes.ITEM_MODEL),
                "Patterned egg display model ID mismatch"
        );
        CustomModelDataComponent patternedCmd = patternedStack.get(DataComponentTypes.CUSTOM_MODEL_DATA);
        context.assertTrue(patternedCmd != null, "Patterned egg display stack missing CUSTOM_MODEL_DATA");
        context.assertEquals(2, patternedCmd.colors().size(), "Patterned egg must have exactly 2 tint colors");
        context.assertEquals(DyeColor.RED.getEntityColor() & RGB_MASK, patternedCmd.colors().get(0), "Base tint RGB mismatch");
        context.assertEquals(DyeColor.PINK.getEntityColor() & RGB_MASK, patternedCmd.colors().get(1), "Pattern tint RGB mismatch");

        context.complete();
    }

    @GameTest(maxTicks = 40)
    public void dyedEggBreakAndPickStackPreserveAllComponents(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos floorPos = new BlockPos(2, 1, 2);
        BlockPos eggPos = floorPos.up();
        BlockPos absEggPos = context.getAbsolutePos(eggPos);
        context.setBlockState(floorPos, Blocks.STONE);

        DyeColor[] baseColors = {DyeColor.RED, DyeColor.YELLOW, DyeColor.LIGHT_BLUE, DyeColor.LIME, DyeColor.PURPLE, DyeColor.BLACK};
        DyeColor[] patternColors = {DyeColor.WHITE, DyeColor.PINK, DyeColor.ORANGE, DyeColor.GREEN, DyeColor.CYAN, DyeColor.MAGENTA};
        EggPattern[] patterns = EggPattern.values();

        // Check every single EggPattern preserves 100% DataComponent on pick-block and drop
        for (int i = 0; i < patterns.length; i++) {
            DyeColor base = baseColors[i % baseColors.length];
            DyeColor patColor = patternColors[i % patternColors.length];
            EggPattern pattern = patterns[i];

            BlockState state = ModBlocks.DYED_EGG.getDefaultState()
                    .with(DyedEggBlock.FACING, Direction.fromHorizontalQuarterTurns(i % 4))
                    .with(DyedEggBlock.BASE_COLOR, base)
                    .with(DyedEggBlock.PATTERNED, true)
                    .with(DyedEggBlock.EGG_PATTERN, pattern)
                    .with(DyedEggBlock.PATTERN_COLOR, patColor);
            context.setBlockState(eggPos, state);

            // Pick-block
            ItemStack picked = state.getPickStack(world, absEggPos, true);
            assertEggStackMatches(context, picked, base, pattern, patColor, "pickStack[" + pattern + "]");

            // Dropped stacks
            List<ItemStack> drops = Block.getDroppedStacks(state, world, absEggPos, null);
            context.assertEquals(1, drops.size(), "Expected exactly 1 dropped item for " + pattern);
            assertEggStackMatches(context, drops.get(0), base, pattern, patColor, "getDroppedStacks[" + pattern + "]");

            // ElementHolder reflects updated state on every change
            ItemDisplayElement display = findEggDisplayElement(context, world, absEggPos);
            CustomModelDataComponent cmd = display.getItem().get(DataComponentTypes.CUSTOM_MODEL_DATA);
            context.assertTrue(cmd != null && cmd.colors().size() == 2, "ElementHolder CMD missing for " + pattern);
            context.assertEquals(base.getEntityColor() & RGB_MASK, cmd.colors().get(0), "ElementHolder base RGB mismatch for " + pattern);
            context.assertEquals(patColor.getEntityColor() & RGB_MASK, cmd.colors().get(1), "ElementHolder pattern RGB mismatch for " + pattern);
        }

        // Also test plain (unpatterned) non-white egg is NOT reset to white
        BlockState plainOrange = ModBlocks.DYED_EGG.getDefaultState()
                .with(DyedEggBlock.FACING, Direction.WEST)
                .with(DyedEggBlock.BASE_COLOR, DyeColor.ORANGE)
                .with(DyedEggBlock.PATTERNED, false);
        context.setBlockState(eggPos, plainOrange);

        ItemStack pickedPlain = plainOrange.getPickStack(world, absEggPos, true);
        assertEggStackMatches(context, pickedPlain, DyeColor.ORANGE, null, null, "pickStack[plain_orange]");

        List<ItemStack> plainDrops = Block.getDroppedStacks(plainOrange, world, absEggPos, null);
        context.assertEquals(1, plainDrops.size(), "Expected 1 drop for plain orange egg");
        assertEggStackMatches(context, plainDrops.get(0), DyeColor.ORANGE, null, null, "getDroppedStacks[plain_orange]");

        // Actually break the block in-world and check dropped ItemEntity preserves components
        world.breakBlock(absEggPos, true);
        List<ItemEntity> entities = world.getEntitiesByClass(
                ItemEntity.class,
                new Box(absEggPos).expand(1.5),
                e -> !e.getStack().isEmpty() && e.getStack().getItem() == ModItems.DYED_EGG
        );
        context.assertEquals(1, entities.size(), "Breaking dyed_egg block must drop exactly 1 dyed_egg entity");
        assertEggStackMatches(context, entities.get(0).getStack(), DyeColor.ORANGE, null, null, "world.breakBlock drop");

        context.complete();
    }

    @GameTest(maxTicks = 40)
    public void dyedEggPolymerItemModelDoesNotMutateOriginalStack(TestContext context) {
        PolyDyedEggItem overlay = new PolyDyedEggItem(ModItems.DYED_EGG);
        ItemStack stack = createDyedEgg(DyeColor.BLUE, EggPattern.CREEPER, DyeColor.LIME);
        ItemStack beforeCopy = stack.copy();

        PacketContext.runWithoutContext(() -> {
            Identifier model = overlay.getPolymerItemModel(stack, PacketContext.get(), context.getWorld().getRegistryManager());
            Identifier expected = ResourcePackExtras.bridgeModel(
                    Identifier.of("eastersdelight", "item/blue_dyed_egg_creeper_lime")
            );
            context.assertEquals(expected, model, "Patterned PolyDyedEggItem model mismatch");
            context.assertEquals(Items.TRIAL_KEY, overlay.getPolymerItem(stack, PacketContext.get()), "Polymer base item mismatch");

            // Original stack must remain completely untouched
            context.assertTrue(ItemStack.areItemsAndComponentsEqual(beforeCopy, stack), "Original ItemStack was mutated!");

            // Plain egg
            ItemStack plain = createDyedEgg(DyeColor.YELLOW, null, null);
            Identifier plainModel = overlay.getPolymerItemModel(plain, PacketContext.get(), context.getWorld().getRegistryManager());
            context.assertEquals(
                    ResourcePackExtras.bridgeModel(Identifier.of("eastersdelight", "item/yellow_dyed_egg")),
                    plainModel,
                    "Plain PolyDyedEggItem model mismatch"
            );

            // Missing base color falls back safely
            ItemStack bare = new ItemStack(ModItems.DYED_EGG);
            Identifier fallback = overlay.getPolymerItemModel(bare, PacketContext.get(), context.getWorld().getRegistryManager());
            context.assertEquals(
                    ResourcePackExtras.bridgeModel(Identifier.of("eastersdelight", "item/dyed_egg")),
                    fallback,
                    "Fallback PolyDyedEggItem model mismatch"
            );

            // Full PolymerItemUtils conversion
            ItemStack polymerStack = PolymerItemUtils.getPolymerItemStack(stack, PacketContext.get(), context.getWorld().getRegistryManager());
            context.assertEquals(Items.TRIAL_KEY, polymerStack.getItem(), "PolymerItemUtils must convert dyed_egg to vanilla item");
        });

        context.complete();
    }

    // =========================================================================
    // 2. Egg Painter GUI (SGUI/Polymer)
    // =========================================================================

    @GameTest(maxTicks = 40)
    public void eggPainterHappyPathPlainAndPatternedAndSameDye(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos painterPos = placeEggPainter(context);
        BlockPos absPos = context.getAbsolutePos(painterPos);
        ServerPlayerEntity player = createTestPlayer(context, absPos);

        // Verify raw MenuProvider is suppressed so vanilla clients never receive eastersdelight:egg_painter screen
        BlockState painterState = world.getBlockState(absPos);
        context.assertTrue(
                painterState.createScreenHandlerFactory(world, absPos) == null,
                "EggPainterBlock must not expose raw MenuProvider to vanilla clients"
        );

        // Open via EggPainterBlock#onUse
        ActionResult useResult = painterState.onUse(
                world,
                player,
                new BlockHitResult(Vec3d.ofCenter(absPos), Direction.UP, absPos, false)
        );
        context.assertEquals(ActionResult.CONSUME, useResult, "Using EggPainterBlock should return CONSUME");
        ScreenHandler handler = player.currentScreenHandler;
        context.assertTrue(handler != player.playerScreenHandler, "EggPainterGui must be open");
        EggPainterGui gui = getActiveGui(context, handler);

        // Load Boiled Egg (4) + Red Dye (4)
        handler.getSlot(GUI_EGG_SLOT).setStack(new ItemStack(ModItems.BOILED_EGG, 4));
        handler.getSlot(GUI_BASE_COLOR_SLOT).setStack(new ItemStack(Items.DYES.get(DyeColor.RED), 4));

        // Left-click result slot -> plain red dyed egg on cursor, ingredients 3/3
        clickGuiSlot(gui, GUI_RESULT_SLOT, 0, SlotActionType.PICKUP);
        ItemStack cursor = handler.getCursorStack();
        assertEggStackMatches(context, cursor, DyeColor.RED, null, null, "Plain red craft");
        context.assertEquals(1, cursor.getCount(), "Expected 1 egg on cursor");
        context.assertEquals(3, handler.getSlot(GUI_EGG_SLOT).getStack().getCount(), "Egg input should decrement to 3");
        context.assertEquals(3, handler.getSlot(GUI_BASE_COLOR_SLOT).getStack().getCount(), "Base dye should decrement to 3");
        handler.setCursorStack(ItemStack.EMPTY);

        // Add Stripes pattern (3) + Yellow dye (3) -> shift-click crafts all 3 into player inventory
        handler.getSlot(GUI_PATTERN_SLOT).setStack(createPatternItem(EggPattern.STRIPES, 3));
        handler.getSlot(GUI_PATTERN_COLOR_SLOT).setStack(new ItemStack(Items.DYES.get(DyeColor.YELLOW), 3));
        clickGuiSlot(gui, GUI_RESULT_SLOT, 0, SlotActionType.QUICK_MOVE);

        context.assertEquals(0, handler.getSlot(GUI_EGG_SLOT).getStack().getCount(), "All eggs should be consumed");
        context.assertEquals(0, handler.getSlot(GUI_BASE_COLOR_SLOT).getStack().getCount(), "All base dye should be consumed");
        context.assertEquals(0, handler.getSlot(GUI_PATTERN_SLOT).getStack().getCount(), "All patterns should be consumed");
        context.assertEquals(0, handler.getSlot(GUI_PATTERN_COLOR_SLOT).getStack().getCount(), "All pattern dye should be consumed");

        int patternedCount = countMatchingEggs(player, DyeColor.RED, EggPattern.STRIPES, DyeColor.YELLOW);
        context.assertEquals(3, patternedCount, "Shift-click must craft exactly 3 patterned eggs into inventory");

        // Same base dye and pattern dye -> output is unpatterned and does NOT consume pattern/pattern dye
        handler.getSlot(GUI_EGG_SLOT).setStack(new ItemStack(ModItems.BOILED_EGG, 2));
        handler.getSlot(GUI_BASE_COLOR_SLOT).setStack(new ItemStack(Items.DYES.get(DyeColor.RED), 2));
        handler.getSlot(GUI_PATTERN_SLOT).setStack(createPatternItem(EggPattern.HEART, 2));
        handler.getSlot(GUI_PATTERN_COLOR_SLOT).setStack(new ItemStack(Items.DYES.get(DyeColor.RED), 2));

        clickGuiSlot(gui, GUI_RESULT_SLOT, 0, SlotActionType.PICKUP);
        ItemStack sameDyeResult = handler.getCursorStack();
        assertEggStackMatches(context, sameDyeResult, DyeColor.RED, null, null, "Same-dye craft must omit pattern");
        context.assertEquals(1, handler.getSlot(GUI_EGG_SLOT).getStack().getCount(), "Egg count should be 1");
        context.assertEquals(1, handler.getSlot(GUI_BASE_COLOR_SLOT).getStack().getCount(), "Base dye count should be 1");
        context.assertEquals(2, handler.getSlot(GUI_PATTERN_SLOT).getStack().getCount(), "Pattern must NOT be consumed when dyes match");
        context.assertEquals(2, handler.getSlot(GUI_PATTERN_COLOR_SLOT).getStack().getCount(), "Pattern dye must NOT be consumed when dyes match");

        player.closeHandledScreen();
        context.complete();
    }

    @GameTest(maxTicks = 40)
    public void eggPainterCloseReturnsItemsAndDropsWhenInventoryFull(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos painterPos = placeEggPainter(context);
        BlockPos absPos = context.getAbsolutePos(painterPos);

        // Case A: Closing abruptly with empty inventory -> all 4 inputs + cursor return to player inventory
        ServerPlayerEntity playerA = createTestPlayer(context, absPos);
        EggPainterGui guiA = new EggPainterGui(playerA, world, absPos);
        context.assertTrue(guiA.open(), "guiA must open");
        ScreenHandler handlerA = playerA.currentScreenHandler;

        handlerA.getSlot(GUI_EGG_SLOT).setStack(new ItemStack(ModItems.BOILED_EGG, 5));
        handlerA.getSlot(GUI_BASE_COLOR_SLOT).setStack(new ItemStack(Items.DYES.get(DyeColor.BLUE), 4));
        handlerA.getSlot(GUI_PATTERN_SLOT).setStack(createPatternItem(EggPattern.DOTS, 3));
        handlerA.getSlot(GUI_PATTERN_COLOR_SLOT).setStack(new ItemStack(Items.DYES.get(DyeColor.WHITE), 2));
        handlerA.setCursorStack(new ItemStack(Items.EMERALD, 7));

        playerA.closeHandledScreen();
        context.assertFalse(guiA.isOpen(), "guiA must be closed");
        context.assertEquals(5, countItemInPlayer(playerA, ModItems.BOILED_EGG), "Boiled eggs lost on close!");
        context.assertEquals(4, countItemInPlayer(playerA, Items.DYES.get(DyeColor.BLUE)), "Base dye lost on close!");
        context.assertEquals(3, countItemInPlayer(playerA, ModItems.EGG_PATTERN), "Patterns lost on close!");
        context.assertEquals(2, countItemInPlayer(playerA, Items.DYES.get(DyeColor.WHITE)), "Pattern dye lost on close!");
        context.assertEquals(7, countItemInPlayer(playerA, Items.EMERALD), "Cursor stack lost on close!");

        // Case B: Closing abruptly with FULL inventory -> all 4 inputs drop on ground, ZERO loss, ZERO dupe
        ServerPlayerEntity playerB = createTestPlayer(context, absPos);
        for (int i = 0; i < 36; i++) {
            playerB.getInventory().setStack(i, new ItemStack(Items.COBBLESTONE, 64));
        }

        EggPainterGui guiB = new EggPainterGui(playerB, world, absPos);
        context.assertTrue(guiB.open(), "guiB must open");
        ScreenHandler handlerB = playerB.currentScreenHandler;

        handlerB.getSlot(GUI_EGG_SLOT).setStack(new ItemStack(ModItems.BOILED_EGG, 6));
        handlerB.getSlot(GUI_BASE_COLOR_SLOT).setStack(new ItemStack(Items.DYES.get(DyeColor.GREEN), 5));
        handlerB.getSlot(GUI_PATTERN_SLOT).setStack(createPatternItem(EggPattern.WAVES, 4));
        handlerB.getSlot(GUI_PATTERN_COLOR_SLOT).setStack(new ItemStack(Items.DYES.get(DyeColor.CYAN), 3));

        playerB.closeHandledScreen();
        context.assertFalse(guiB.isOpen(), "guiB must be closed");

        context.assertEquals(6, countTotalPlayerAndWorld(playerB, world, absPos, ModItems.BOILED_EGG), "Boiled eggs lost/duped when inv full!");
        context.assertEquals(5, countTotalPlayerAndWorld(playerB, world, absPos, Items.DYES.get(DyeColor.GREEN)), "Base dye lost/duped when inv full!");
        context.assertEquals(4, countTotalPlayerAndWorld(playerB, world, absPos, ModItems.EGG_PATTERN), "Patterns lost/duped when inv full!");
        context.assertEquals(3, countTotalPlayerAndWorld(playerB, world, absPos, Items.DYES.get(DyeColor.CYAN)), "Pattern dye lost/duped when inv full!");

        context.complete();
    }

    @GameTest(maxTicks = 40)
    public void eggPainterRejectsInvalidItemsAndPreventsDupes(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos painterPos = placeEggPainter(context);
        BlockPos absPos = context.getAbsolutePos(painterPos);
        ServerPlayerEntity player = createTestPlayer(context, absPos);

        EggPainterGui gui = new EggPainterGui(player, world, absPos);
        context.assertTrue(gui.open(), "GUI must open");
        ScreenHandler handler = player.currentScreenHandler;

        // 1. Reject wrong item types in every input slot
        ItemStack stone = new ItemStack(Items.COBBLESTONE, 8);
        ItemStack diamond = new ItemStack(Items.DIAMOND, 4);
        ItemStack stick = new ItemStack(Items.STICK, 16);

        context.assertFalse(handler.getSlot(GUI_EGG_SLOT).canInsert(stone), "Egg slot must reject cobblestone");
        context.assertFalse(handler.getSlot(GUI_EGG_SLOT).canInsert(new ItemStack(Items.DYES.get(DyeColor.RED))), "Egg slot must reject dye");
        context.assertFalse(handler.getSlot(GUI_BASE_COLOR_SLOT).canInsert(stone), "Base dye slot must reject cobblestone");
        context.assertFalse(handler.getSlot(GUI_BASE_COLOR_SLOT).canInsert(new ItemStack(ModItems.BOILED_EGG)), "Base dye slot must reject boiled egg");
        context.assertFalse(handler.getSlot(GUI_PATTERN_SLOT).canInsert(diamond), "Pattern slot must reject diamond");
        context.assertFalse(handler.getSlot(GUI_PATTERN_SLOT).canInsert(new ItemStack(Items.DYES.get(DyeColor.RED))), "Pattern slot must reject dye");
        context.assertFalse(handler.getSlot(GUI_PATTERN_COLOR_SLOT).canInsert(stick), "Pattern color slot must reject stick");

        // 2. Quick-moving wrong item from player inventory must return EMPTY and leave inputs empty
        int playerSlotIdx = PLAYER_INV_START;
        handler.getSlot(playerSlotIdx).setStack(stone.copy());
        ItemStack quickResult = gui.quickMove(playerSlotIdx);
        context.assertTrue(quickResult.isEmpty(), "quickMove of cobblestone must return EMPTY");
        context.assertTrue(handler.getSlot(GUI_EGG_SLOT).getStack().isEmpty(), "Egg slot must stay empty");
        context.assertTrue(handler.getSlot(GUI_BASE_COLOR_SLOT).getStack().isEmpty(), "Base dye slot must stay empty");
        context.assertTrue(handler.getSlot(GUI_PATTERN_SLOT).getStack().isEmpty(), "Pattern slot must stay empty");
        context.assertTrue(handler.getSlot(GUI_PATTERN_COLOR_SLOT).getStack().isEmpty(), "Pattern color slot must stay empty");
        context.assertEquals(8, handler.getSlot(playerSlotIdx).getStack().getCount(), "Cobblestone count unchanged");
        handler.getSlot(playerSlotIdx).setStack(ItemStack.EMPTY);

        // 3. Clicking / shift-clicking guide, status, and background slots must not yield any items
        int[] nonTakeableSlots = {0, 1, GUI_EGG_GUIDE_SLOT, GUI_STATUS_SLOT, GUI_BASE_COLOR_GUIDE_SLOT, GUI_PATTERN_GUIDE_SLOT, GUI_PATTERN_COLOR_GUIDE_SLOT, 26};
        for (int slotIdx : nonTakeableSlots) {
            clickGuiSlot(gui, slotIdx, 0, SlotActionType.PICKUP);
            clickGuiSlot(gui, slotIdx, 0, SlotActionType.QUICK_MOVE);
            context.assertTrue(handler.getCursorStack().isEmpty(), "Fake GUI slot " + slotIdx + " leaked item to cursor!");
        }
        context.assertEquals(0, countItemInPlayer(player, Items.STAINED_GLASS_PANES.get(DyeColor.GRAY)), "Filler glass pane leaked!");
        context.assertEquals(0, countItemInPlayer(player, Items.EGG), "Guide egg leaked!");
        context.assertEquals(0, countItemInPlayer(player, Items.PAPER), "Guide paper leaked!");

        // 4. Spam clicks on empty result slot -> no crash, no dupe
        for (int i = 0; i < 10; i++) {
            clickGuiSlot(gui, GUI_RESULT_SLOT, 0, SlotActionType.PICKUP);
            clickGuiSlot(gui, GUI_RESULT_SLOT, 1, SlotActionType.PICKUP);
            clickGuiSlot(gui, GUI_RESULT_SLOT, 0, SlotActionType.QUICK_MOVE);
        }
        context.assertTrue(handler.getCursorStack().isEmpty(), "Empty result click produced item!");
        context.assertEquals(0, countItemInPlayer(player, ModItems.DYED_EGG), "Empty result shift-click produced item!");

        // 5. Clicking result with incompatible cursor item must NOT consume inputs or overwrite cursor
        handler.getSlot(GUI_EGG_SLOT).setStack(new ItemStack(ModItems.BOILED_EGG, 3));
        handler.getSlot(GUI_BASE_COLOR_SLOT).setStack(new ItemStack(Items.DYES.get(DyeColor.PURPLE), 3));
        handler.setCursorStack(new ItemStack(Items.STONE, 5));
        clickGuiSlot(gui, GUI_RESULT_SLOT, 0, SlotActionType.PICKUP);
        context.assertEquals(Items.STONE, handler.getCursorStack().getItem(), "Cursor stone was overwritten!");
        context.assertEquals(5, handler.getCursorStack().getCount(), "Cursor stone count changed!");
        context.assertEquals(3, handler.getSlot(GUI_EGG_SLOT).getStack().getCount(), "Egg consumed despite incompatible cursor!");

        // 6. Spam 20 shift-clicks with only 3 inputs -> must craft EXACTLY 3 eggs, never more
        handler.setCursorStack(ItemStack.EMPTY);
        for (int i = 0; i < 20; i++) {
            clickGuiSlot(gui, GUI_RESULT_SLOT, 0, SlotActionType.QUICK_MOVE);
        }
        context.assertEquals(3, countItemInPlayer(player, ModItems.DYED_EGG), "Dupe detected under rapid shift-click!");
        context.assertEquals(0, handler.getSlot(GUI_EGG_SLOT).getStack().getCount(), "Remaining eggs mismatch");
        context.assertEquals(0, handler.getSlot(GUI_BASE_COLOR_SLOT).getStack().getCount(), "Remaining dyes mismatch");

        // 7. Double onRemoved() must NOT duplicate returned items
        handler.getSlot(GUI_EGG_SLOT).setStack(new ItemStack(ModItems.BOILED_EGG, 2));
        gui.onRemoved();
        gui.onRemoved();
        context.assertEquals(2, countItemInPlayer(player, ModItems.BOILED_EGG), "Double onRemoved() duplicated items!");

        player.closeHandledScreen();
        context.complete();
    }

    @GameTest(maxTicks = 40)
    public void eggPainterBreakBlockWhileOpenClosesSafelyAndReturnsItems(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos painterPos = placeEggPainter(context);
        BlockPos absPos = context.getAbsolutePos(painterPos);
        ServerPlayerEntity player = createTestPlayer(context, absPos);

        EggPainterGui gui = new EggPainterGui(player, world, absPos);
        context.assertTrue(gui.open(), "GUI must open");
        ScreenHandler handler = player.currentScreenHandler;

        handler.getSlot(GUI_EGG_SLOT).setStack(new ItemStack(ModItems.BOILED_EGG, 4));
        handler.getSlot(GUI_BASE_COLOR_SLOT).setStack(new ItemStack(Items.DYES.get(DyeColor.LIME), 4));
        handler.getSlot(GUI_PATTERN_SLOT).setStack(createPatternItem(EggPattern.BLOCKS, 4));
        handler.getSlot(GUI_PATTERN_COLOR_SLOT).setStack(new ItemStack(Items.DYES.get(DyeColor.BLACK), 4));

        context.assertTrue(gui.stillValid(), "GUI should be valid while block exists");
        context.assertTrue(handler.canUse(player), "ScreenHandler.canUse should be true while block exists");

        // Break the Egg Painter block while GUI is still open
        world.breakBlock(absPos, false);
        context.assertFalse(gui.stillValid(), "GUI must become invalid after block is broken");
        context.assertFalse(handler.canUse(player), "ScreenHandler.canUse must become false after block is broken");

        // Simulate ServerPlayerEntity#tick() validity enforcement
        if (!player.currentScreenHandler.canUse(player)) {
            player.closeHandledScreen();
        }

        context.runAtTick(2, () -> {
            context.assertFalse(gui.isOpen(), "GUI must be closed after breaking Egg Painter block");
            context.assertEquals(4, countTotalPlayerAndWorld(player, world, absPos, ModItems.BOILED_EGG), "Boiled eggs lost after breaking block!");
            context.assertEquals(4, countTotalPlayerAndWorld(player, world, absPos, Items.DYES.get(DyeColor.LIME)), "Base dye lost after breaking block!");
            context.assertEquals(4, countTotalPlayerAndWorld(player, world, absPos, ModItems.EGG_PATTERN), "Patterns lost after breaking block!");
            context.assertEquals(4, countTotalPlayerAndWorld(player, world, absPos, Items.DYES.get(DyeColor.BLACK)), "Pattern dye lost after breaking block!");
            context.complete();
        });
    }

    // =========================================================================
    // 3. Egg Bunny Villager & Registry Polymer Safety
    // =========================================================================

    @GameTest(maxTicks = 40)
    public void eggBunnyProfessionPoiAndTradesAreValidAndPolymerized(TestContext context) {
        ServerWorld world = context.getWorld();

        // Profession & POI exist and are registered
        context.assertTrue(ModVillagers.EGG_BUNNY_POI != null, "EGG_BUNNY_POI must not be null");
        context.assertTrue(ModVillagers.EGG_BUNNY_PROFESSION != null, "EGG_BUNNY_PROFESSION must not be null");
        context.assertTrue(ModVillagers.EGG_BUNNY_PROFESSION.id() != null, "EGG_BUNNY_PROFESSION id/displayName must not be null");
        context.assertTrue(
                Registries.POINT_OF_INTEREST_TYPE.getId(ModVillagers.EGG_BUNNY_POI) != null,
                "EGG_BUNNY_POI must be registered in POINT_OF_INTEREST_TYPE"
        );
        context.assertTrue(
                Registries.VILLAGER_PROFESSION.getId(ModVillagers.EGG_BUNNY_PROFESSION) != null,
                "EGG_BUNNY_PROFESSION must be registered in VILLAGER_PROFESSION"
        );

        // Work sound is vanilla
        Identifier workSoundId = Registries.SOUND_EVENT.getId(ModVillagers.EGG_BUNNY_PROFESSION.workSound());
        context.assertTrue(workSoundId != null && "minecraft".equals(workSoundId.getNamespace()),
                "EGG_BUNNY_PROFESSION workSound must be vanilla, got: " + workSoundId);

        PacketContext.runWithoutContext(() -> {
            PacketContext pktCtx = PacketContext.get();

            // POI & Profession PolymerSyncedObject resolve to vanilla CARTOGRAPHER
            PolymerSyncedObject<PointOfInterestType> poiSync =
                    PolymerSyncedObject.getSyncedObject(Registries.POINT_OF_INTEREST_TYPE, ModVillagers.EGG_BUNNY_POI);
            context.assertTrue(poiSync != null, "EGG_BUNNY_POI must have a PolymerSyncedObject!");
            PointOfInterestType clientPoi = poiSync.getPolymerReplacement(ModVillagers.EGG_BUNNY_POI, pktCtx);
            context.assertEquals(
                    Registries.POINT_OF_INTEREST_TYPE.get(PointOfInterestTypes.CARTOGRAPHER),
                    clientPoi,
                    "EGG_BUNNY_POI must sync as vanilla CARTOGRAPHER POI"
            );

            PolymerSyncedObject<VillagerProfession> profSync =
                    PolymerSyncedObject.getSyncedObject(Registries.VILLAGER_PROFESSION, ModVillagers.EGG_BUNNY_PROFESSION);
            context.assertTrue(profSync != null, "EGG_BUNNY_PROFESSION must have a PolymerSyncedObject!");
            VillagerProfession clientProf = profSync.getPolymerReplacement(ModVillagers.EGG_BUNNY_PROFESSION, pktCtx);
            context.assertEquals(
                    Registries.VILLAGER_PROFESSION.get(VillagerProfession.CARTOGRAPHER),
                    clientProf,
                    "EGG_BUNNY_PROFESSION must sync as vanilla CARTOGRAPHER profession"
            );

            // Custom DataComponents, RecipeSerializer, MenuType are Polymerized
            context.assertTrue(PolymerComponent.isPolymerComponent(ModDataComponents.EGG_PATTERN),
                    "ModDataComponents.EGG_PATTERN must be registered with PolymerComponent");
            context.assertTrue(PolymerComponent.isPolymerComponent(ModDataComponents.PATTERN_COLOR),
                    "ModDataComponents.PATTERN_COLOR must be registered with PolymerComponent");
            context.assertTrue(PolymerSyncedObject.getSyncedObject(Registries.RECIPE_SERIALIZER, ModRecipes.DYE_EGG_RECIPE) != null,
                    "ModRecipes.DYE_EGG_RECIPE must have a PolymerSyncedObject");
            context.assertTrue(PolymerMenuUtils.isPolymerType(ModMenuTypes.EGG_PAINTER),
                    "ModMenuTypes.EGG_PAINTER must be registered with PolymerMenuUtils");

            // All Easter's Delight blocks have PolymerBlock overlay & map to vanilla BlockState
            for (Block block : List.of(ModBlocks.EGG_PAINTER, ModBlocks.BOILED_EGG, ModBlocks.BOILED_BROWN_EGG, ModBlocks.BOILED_BLUE_EGG, ModBlocks.DYED_EGG)) {
                PolymerSyncedObject<Block> blockSync = PolymerSyncedObject.getSyncedObject(Registries.BLOCK, block);
                context.assertTrue(blockSync instanceof PolymerBlock, "Block missing PolymerBlock overlay: " + Registries.BLOCK.getId(block));
                BlockState clientState = PolymerBlockUtils.getPolymerBlockState(block.getDefaultState(), pktCtx);
                Identifier clientBlockId = Registries.BLOCK.getId(clientState.getBlock());
                context.assertEquals("minecraft", clientBlockId.getNamespace(),
                        "Block " + Registries.BLOCK.getId(block) + " mapped to non-vanilla client block: " + clientBlockId);
            }

            // All Easter's Delight items have PolymerItem overlay & map to vanilla Item
            for (Item item : List.of(
                    ModItems.EGG_PAINTER, ModItems.BOILED_EGG, ModItems.BOILED_BROWN_EGG, ModItems.BOILED_BLUE_EGG,
                    ModItems.EGG_SLICE, ModItems.CHOCOLATE_EGG, ModItems.BUNNY_COOKIE, ModItems.EGG_PATTERN, ModItems.DYED_EGG
            )) {
                PolymerSyncedObject<Item> itemSync = PolymerSyncedObject.getSyncedObject(Registries.ITEM, item);
                context.assertTrue(itemSync instanceof PolymerItem, "Item missing PolymerItem overlay: " + Registries.ITEM.getId(item));
                ItemStack converted = PolymerItemUtils.getPolymerItemStack(new ItemStack(item), pktCtx, world.getRegistryManager());
                Identifier clientItemId = Registries.ITEM.getId(converted.getItem());
                context.assertEquals("minecraft", clientItemId.getNamespace(),
                        "Item " + Registries.ITEM.getId(item) + " mapped to non-vanilla client item: " + clientItemId);
            }

            // Verify all 5 TradeSet levels & every single VillagerTrade offer
            VillagerEntity villager = context.spawnMob(EntityTypes.VILLAGER, new BlockPos(2, 2, 2));
            Registry<TradeSet> tradeSetRegistry = world.getRegistryManager().getOrThrow(RegistryKeys.TRADE_SET);
            LootWorldContext lootWorldContext = new LootWorldContext.Builder(world)
                    .add(LootContextParameters.ORIGIN, Vec3d.ofCenter(context.getAbsolutePos(BlockPos.ORIGIN)))
                    .add(LootContextParameters.THIS_ENTITY, villager)
                    .add(LootContextParameters.ADDITIONAL_COST_COMPONENT_ALLOWED, Unit.INSTANCE)
                    .build(LootContextTypes.VILLAGER_TRADE);
            LootContext lootContext = new LootContext.Builder(lootWorldContext).build(Optional.empty());

            int totalTradesChecked = 0;
            for (int level = 1; level <= 5; level++) {
                final int lvl = level;
                RegistryKey<TradeSet> tradeSetKey = ModVillagers.EGG_BUNNY_PROFESSION.getTradeSetAtLevel(lvl);
                context.assertTrue(tradeSetKey != null, "Missing TradeSet key for Egg Bunny level " + lvl);
                TradeSet tradeSet = tradeSetRegistry.get(tradeSetKey);
                context.assertTrue(tradeSet != null, "TradeSet not loaded for level " + lvl + ": " + tradeSetKey.getValue());
                context.assertTrue(tradeSet.trades().size() > 0, "TradeSet is empty for level " + lvl + ": " + tradeSetKey.getValue());

                for (RegistryEntry<VillagerTrade> entry : tradeSet.trades()) {
                    VillagerTrade trade = entry.value();
                    TradeOffer offer = trade.createOffer(lootContext);
                    context.assertTrue(offer != null, "VillagerTrade produced null TradeOffer at level " + lvl);

                    assertTradeItemSafeForVanilla(context, offer.getFirstBuyItem(), pktCtx, "level " + lvl + " firstBuy");
                    offer.getSecondBuyItem().ifPresent(second ->
                            assertTradeItemSafeForVanilla(context, second, pktCtx, "level " + lvl + " secondBuy"));
                    assertStackSafeForVanilla(context, offer.getSellItem(), pktCtx, "level " + lvl + " sellItem");
                    totalTradesChecked++;
                }
            }
            context.assertTrue(totalTradesChecked >= 20, "Expected at least 20 Egg Bunny trades across 5 levels, got " + totalTradesChecked);
        });

        context.complete();
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private static EggPainterGui getActiveGui(TestContext context, ScreenHandler handler) {
        context.assertTrue(
                handler instanceof eu.pb4.sgui.api.containerwrappers.SlotBasedWrapperMenu wrapper
                        && wrapper.getBackingGui() instanceof EggPainterGui,
                "Active screen handler must be backed by EggPainterGui, got: " + handler.getClass().getName()
        );
        return (EggPainterGui) ((eu.pb4.sgui.api.containerwrappers.SlotBasedWrapperMenu) handler).getBackingGui();
    }

    /**
     * Routes clicks through SGUI's exact {@code ServerGamePacketListenerImplMixin} click hooks
     * ({@code onAnyClick} + {@code click}) so {@link EggPainterGui}'s callbacks execute identically
     * to a real vanilla client sending {@code ClickSlotC2SPacket}.
     */
    private static void clickGuiSlot(SimpleGui gui, int slot, int button, SlotActionType action) {
        ClickType clickType = ClickType.toClickType(action, button, slot);
        boolean ignore = gui.onAnyClick(slot, clickType, action);
        if (ignore && !gui.getLockPlayerInventory() && (slot >= gui.getSize() || slot < 0 || gui.getCustomSlot(slot) != null)) {
            return;
        }
        gui.click(slot, clickType, action);
    }

    private static BlockPos placeEggPainter(TestContext context) {
        BlockPos floorPos = new BlockPos(3, 1, 3);
        BlockPos painterPos = floorPos.up();
        context.setBlockState(floorPos, Blocks.STONE);
        context.setBlockState(painterPos, ModBlocks.EGG_PAINTER.getDefaultState().with(EggPainterBlock.FACING, Direction.NORTH));
        return painterPos;
    }

    @SuppressWarnings("removal")
    private static ServerPlayerEntity createTestPlayer(TestContext context, BlockPos nearPos) {
        ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();
        player.interactionManager.changeGameMode(GameMode.SURVIVAL);
        player.setPosition(nearPos.getX() + 0.5, nearPos.getY(), nearPos.getZ() + 1.5);
        player.getInventory().clear();
        return player;
    }

    private static ItemDisplayElement findEggDisplayElement(TestContext context, ServerWorld world, BlockPos absPos) {
        BlockAwareAttachment attachment = BlockAwareAttachment.get(world, absPos);
        context.assertTrue(attachment != null, "No BlockAwareAttachment found at " + absPos);
        context.assertTrue(attachment.holder() instanceof DyedEggElementHolder,
                "Expected DyedEggElementHolder at " + absPos + ", got " + attachment.holder().getClass().getName());
        for (VirtualElement el : attachment.holder().getElements()) {
            if (el instanceof ItemDisplayElement ide) {
                return ide;
            }
        }
        throw context.createError(absPos, "No ItemDisplayElement found inside DyedEggElementHolder");
    }

    private static ItemStack createDyedEgg(DyeColor baseColor, EggPattern pattern, DyeColor patternColor) {
        ItemStack stack = new ItemStack(ModItems.DYED_EGG);
        if (baseColor != null) {
            stack.set(DataComponentTypes.BASE_COLOR, baseColor);
        }
        if (pattern != null) {
            stack.set(ModDataComponents.EGG_PATTERN, pattern);
        }
        if (patternColor != null) {
            stack.set(ModDataComponents.PATTERN_COLOR, patternColor);
        }
        return stack;
    }

    private static ItemStack createPatternItem(EggPattern pattern, int count) {
        ItemStack stack = new ItemStack(ModItems.EGG_PATTERN, count);
        stack.set(ModDataComponents.EGG_PATTERN, pattern);
        return stack;
    }

    private static void assertEggStackMatches(
            TestContext context,
            ItemStack stack,
            DyeColor expectedBase,
            EggPattern expectedPattern,
            DyeColor expectedPatternColor,
            String label
    ) {
        context.assertEquals(ModItems.DYED_EGG, stack.getItem(), label + ": expected DYED_EGG item");
        context.assertTrue(Objects.equals(expectedBase, stack.get(DataComponentTypes.BASE_COLOR)),
                label + ": BASE_COLOR mismatch (expected=" + expectedBase + ", actual=" + stack.get(DataComponentTypes.BASE_COLOR) + ")");
        context.assertTrue(Objects.equals(expectedPattern, stack.get(ModDataComponents.EGG_PATTERN)),
                label + ": EGG_PATTERN mismatch (expected=" + expectedPattern + ", actual=" + stack.get(ModDataComponents.EGG_PATTERN) + ")");
        context.assertTrue(Objects.equals(expectedPatternColor, stack.get(ModDataComponents.PATTERN_COLOR)),
                label + ": PATTERN_COLOR mismatch (expected=" + expectedPatternColor + ", actual=" + stack.get(ModDataComponents.PATTERN_COLOR) + ")");
    }

    private static void assertTradeItemSafeForVanilla(TestContext context, TradedItem tradedItem, PacketContext pktCtx, String label) {
        Item item = tradedItem.item().value();
        assertItemAndComponentsSafeForVanilla(context, item, new ItemStack(item, tradedItem.count()), pktCtx, label);
    }

    private static void assertStackSafeForVanilla(TestContext context, ItemStack stack, PacketContext pktCtx, String label) {
        assertItemAndComponentsSafeForVanilla(context, stack.getItem(), stack, pktCtx, label);
    }

    private static void assertItemAndComponentsSafeForVanilla(TestContext context, Item item, ItemStack stack, PacketContext pktCtx, String label) {
        Identifier itemId = Registries.ITEM.getId(item);
        context.assertTrue(itemId != null, label + ": unregistered item");
        if (!"minecraft".equals(itemId.getNamespace())) {
            context.assertTrue(
                    PolymerItemUtils.isPolymerServerItem(stack, pktCtx),
                    label + ": non-vanilla item is NOT Polymerized (would disconnect vanilla client): " + itemId
            );
        }
        for (ComponentType<?> componentType : stack.getComponents().getTypes()) {
            Identifier compId = Registries.DATA_COMPONENT_TYPE.getId(componentType);
            if (compId != null && !"minecraft".equals(compId.getNamespace())) {
                context.assertTrue(
                        PolymerComponent.isPolymerComponent(componentType),
                        label + ": non-vanilla DataComponent is NOT Polymerized: " + compId
                );
            }
        }
    }

    private static int countItemInPlayer(ServerPlayerEntity player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (s.getItem() == item) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static int countMatchingEggs(ServerPlayerEntity player, DyeColor base, EggPattern pattern, DyeColor patternColor) {
        int total = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (s.getItem() == ModItems.DYED_EGG
                    && s.get(DataComponentTypes.BASE_COLOR) == base
                    && s.get(ModDataComponents.EGG_PATTERN) == pattern
                    && s.get(ModDataComponents.PATTERN_COLOR) == patternColor) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static int countTotalPlayerAndWorld(ServerPlayerEntity player, ServerWorld world, BlockPos center, Item item) {
        int total = countItemInPlayer(player, item);
        List<ItemEntity> drops = world.getEntitiesByClass(
                ItemEntity.class,
                new Box(center).expand(4.0),
                e -> !e.getStack().isEmpty() && e.getStack().getItem() == item
        );
        for (ItemEntity drop : drops) {
            total += drop.getStack().getCount();
        }
        return total;
    }
}
