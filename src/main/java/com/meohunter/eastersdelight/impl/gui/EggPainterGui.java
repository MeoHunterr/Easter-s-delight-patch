package com.meohunter.eastersdelight.impl.gui;

import com.phantomwing.eastersdelight.EastersDelight;
import com.phantomwing.eastersdelight.block.ModBlocks;
import com.phantomwing.eastersdelight.component.EggPattern;
import com.phantomwing.eastersdelight.component.ModDataComponents;
import com.phantomwing.eastersdelight.item.ModItems;
import com.phantomwing.eastersdelight.tags.ModTags;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.elements.GuiElement;
import eu.pb4.sgui.api.elements.GuiElementBuilder;
import eu.pb4.sgui.api.gui.SimpleGui;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.DyeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldEvents;

import java.util.function.Predicate;

/**
 * Server-side SGUI replacement for {@code EggPainterMenu} / {@code EggPainterScreen}.
 * Preserves 100% of Easter's Delight's egg painting logic, ingredient consumption rules,
 * smithing sound event (1044), and item return on close for vanilla clients.
 *
 * <pre>
 * Row 0: [ . ][ . ][ E ][ e ][ . ][ . ][ . ][ . ][ . ]
 * Row 1: [ . ][ D ][ P ][ C ][ . ][ > ][ . ][ R ][ . ]
 * Row 2: [ . ][ d ][ p ][ c ][ . ][ . ][ . ][ . ][ . ]
 * </pre>
 */
public final class EggPainterGui extends SimpleGui {
    private static final int INPUT_EGG = 0;
    private static final int INPUT_BASE_COLOR = 1;
    private static final int INPUT_PATTERN = 2;
    private static final int INPUT_PATTERN_COLOR = 3;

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

    private static final int MAX_SHIFT_CRAFT = 64;

    private static final Text TITLE = Text.translatable(EastersDelight.MOD_ID + ".container.egg_painter");
    private static final Text MISSING_EGG_TOOLTIP = Text.translatable(EastersDelight.MOD_ID + ".container.egg_painter.missing_egg_tooltip")
            .formatted(Formatting.GRAY);
    private static final Text MISSING_BASE_COLOR_TOOLTIP = Text.translatable(EastersDelight.MOD_ID + ".container.egg_painter.missing_base_color_tooltip")
            .formatted(Formatting.GRAY);
    private static final Text MISSING_PATTERN_TOOLTIP = Text.translatable(EastersDelight.MOD_ID + ".container.egg_painter.missing_pattern_tooltip")
            .formatted(Formatting.GRAY);
    private static final Text MISSING_PATTERN_COLOR_TOOLTIP = Text.translatable(EastersDelight.MOD_ID + ".container.egg_painter.missing_pattern_color_tooltip")
            .formatted(Formatting.GRAY);

    private final ServerWorld world;
    private final BlockPos pos;
    private final SimpleInventory inputInventory;
    private boolean updatingResult;

    public EggPainterGui(ServerPlayerEntity player, ServerWorld world, BlockPos pos) {
        super(ScreenHandlerType.GENERIC_9X3, player, false);
        this.world = world;
        this.pos = pos.toImmutable();
        this.inputInventory = new SimpleInventory(4) {
            @Override
            public void markDirty() {
                super.markDirty();
                EggPainterGui.this.updateResult();
            }
        };

        this.setTitle(TITLE);
        this.fillBackground();
        this.setupSlots();
        this.updateResult();
    }

    private void fillBackground() {
        GuiElement filler = new GuiElementBuilder(Items.STAINED_GLASS_PANES.get(DyeColor.GRAY))
                .setName(Text.empty())
                .hideTooltip()
                .build();
        for (int i = 0; i < this.getSize(); i++) {
            this.setSlot(i, filler);
        }
    }

    private void setupSlots() {
        this.setSlot(GUI_EGG_SLOT, createInputSlot(INPUT_EGG, stack -> stack.isIn(ModTags.Items.PAINTABLE_EGGS)));
        this.setSlot(GUI_BASE_COLOR_SLOT, createInputSlot(INPUT_BASE_COLOR, stack -> stack.getItem() instanceof DyeItem));
        this.setSlot(GUI_PATTERN_SLOT, createInputSlot(INPUT_PATTERN, stack -> stack.getItem() == ModItems.EGG_PATTERN));
        this.setSlot(GUI_PATTERN_COLOR_SLOT, createInputSlot(INPUT_PATTERN_COLOR, stack -> stack.getItem() instanceof DyeItem));

        this.setSlot(GUI_EGG_GUIDE_SLOT, guideIcon(Items.EGG, MISSING_EGG_TOOLTIP));
        this.setSlot(GUI_BASE_COLOR_GUIDE_SLOT, guideIcon(Items.DYES.get(DyeColor.LIGHT_BLUE), MISSING_BASE_COLOR_TOOLTIP));
        this.setSlot(GUI_PATTERN_GUIDE_SLOT, guideIcon(Items.PAPER, MISSING_PATTERN_TOOLTIP));
        this.setSlot(GUI_PATTERN_COLOR_GUIDE_SLOT, guideIcon(Items.DYES.get(DyeColor.PINK), MISSING_PATTERN_COLOR_TOOLTIP));
    }

    private Slot createInputSlot(int index, Predicate<ItemStack> filter) {
        return new Slot(this.inputInventory, index, 0, 0) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return filter.test(stack);
            }

            @Override
            public void markDirty() {
                super.markDirty();
                EggPainterGui.this.updateResult();
            }
        };
    }

    private static GuiElement guideIcon(Item icon, Text tooltip) {
        return new GuiElementBuilder(icon)
                .setName(tooltip)
                .build();
    }

    private void updateResult() {
        if (this.updatingResult) {
            return;
        }
        this.updatingResult = true;
        try {
            if (!hasRequiredInputs()) {
                this.setSlot(GUI_STATUS_SLOT, new GuiElementBuilder(Items.STAINED_GLASS_PANES.get(DyeColor.LIGHT_GRAY))
                        .setName(Text.literal("→").formatted(Formatting.DARK_GRAY))
                        .build());
                this.setSlot(GUI_RESULT_SLOT, new GuiElementBuilder(Items.AIR).build());
                return;
            }

            ItemStack result = createOutputStack();
            if (!result.isItemEnabled(this.world.getEnabledFeatures())) {
                this.setSlot(GUI_STATUS_SLOT, new GuiElementBuilder(Items.STAINED_GLASS_PANES.get(DyeColor.RED))
                        .setName(Text.literal("✕").formatted(Formatting.RED))
                        .build());
                this.setSlot(GUI_RESULT_SLOT, new GuiElementBuilder(Items.AIR).build());
                return;
            }

            boolean samePatternDye = hasSamePatternAndBaseDye();
            GuiElementBuilder status = new GuiElementBuilder(
                    Items.STAINED_GLASS_PANES.get(samePatternDye ? DyeColor.ORANGE : DyeColor.LIME)
            ).setName(Text.literal("→").formatted(samePatternDye ? Formatting.GOLD : Formatting.GREEN));
            if (samePatternDye) {
                status.addLoreLine(MISSING_PATTERN_COLOR_TOOLTIP);
            }
            this.setSlot(GUI_STATUS_SLOT, status.build());

            this.setSlot(GUI_RESULT_SLOT, GuiElementBuilder.from(result)
                    .setCallback(this::handleResultClick)
                    .build());
        } finally {
            this.updatingResult = false;
        }
    }

    private void handleResultClick(int index, ClickType clickType, SlotActionType actionType, eu.pb4.sgui.api.gui.SlotBasedGui gui) {
        if (!hasRequiredInputs()) {
            this.updateResult();
            return;
        }

        if (clickType.shift) {
            int crafted = 0;
            while (crafted < MAX_SHIFT_CRAFT && hasRequiredInputs()) {
                ItemStack candidate = createOutputStack();
                if (!candidate.isItemEnabled(this.world.getEnabledFeatures())) {
                    break;
                }
                if (!this.player.getInventory().insertStack(candidate)) {
                    break;
                }
                consumeIngredients();
                candidate.onCraftByPlayer(this.player, 1);
                crafted++;
            }
            if (crafted > 0) {
                this.world.syncWorldEvent(WorldEvents.SMITHING_TABLE_USED, this.pos, 0);
            }
            this.updateResult();
            return;
        }

        if (!clickType.isLeft && !clickType.isRight) {
            return;
        }

        ItemStack result = createOutputStack();
        if (!result.isItemEnabled(this.world.getEnabledFeatures())) {
            this.updateResult();
            return;
        }

        ItemStack cursor = this.player.currentScreenHandler.getCursorStack();
        if (cursor.isEmpty()) {
            this.player.currentScreenHandler.setCursorStack(result);
            consumeIngredients();
            result.onCraftByPlayer(this.player, result.getCount());
            this.world.syncWorldEvent(WorldEvents.SMITHING_TABLE_USED, this.pos, 0);
            this.updateResult();
        } else if (ItemStack.areItemsAndComponentsEqual(cursor, result) && cursor.getCount() < cursor.getMaxCount()) {
            cursor.increment(1);
            this.player.currentScreenHandler.setCursorStack(cursor);
            consumeIngredients();
            result.onCraftByPlayer(this.player, 1);
            this.world.syncWorldEvent(WorldEvents.SMITHING_TABLE_USED, this.pos, 0);
            this.updateResult();
        }
    }

    private ItemStack createOutputStack() {
        ItemStack result = new ItemStack(ModItems.DYED_EGG);

        ItemStack baseDyeStack = this.inputInventory.getStack(INPUT_BASE_COLOR);
        DyeColor baseColor = baseDyeStack.get(DataComponentTypes.DYE);
        if (baseColor != null) {
            result.set(DataComponentTypes.BASE_COLOR, baseColor);
        }

        if (hasPatternInputs()) {
            EggPattern pattern = this.inputInventory.getStack(INPUT_PATTERN).get(ModDataComponents.EGG_PATTERN);
            if (pattern != null) {
                result.set(ModDataComponents.EGG_PATTERN, pattern);
            }

            DyeColor patternColor = this.inputInventory.getStack(INPUT_PATTERN_COLOR).get(DataComponentTypes.DYE);
            if (patternColor != null) {
                result.set(ModDataComponents.PATTERN_COLOR, patternColor);
            }
        }

        return result;
    }

    private void consumeIngredients() {
        boolean consumePattern = hasPatternInputs();
        shrinkInput(INPUT_EGG);
        shrinkInput(INPUT_BASE_COLOR);
        if (consumePattern) {
            shrinkInput(INPUT_PATTERN);
            shrinkInput(INPUT_PATTERN_COLOR);
        }
    }

    private void shrinkInput(int index) {
        ItemStack stack = this.inputInventory.getStack(index);
        if (!stack.isEmpty()) {
            stack.decrement(1);
            this.inputInventory.setStack(index, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
    }

    private boolean hasRequiredInputs() {
        return !this.inputInventory.getStack(INPUT_EGG).isEmpty()
                && !this.inputInventory.getStack(INPUT_BASE_COLOR).isEmpty();
    }

    private boolean hasPatternInputs() {
        ItemStack pattern = this.inputInventory.getStack(INPUT_PATTERN);
        ItemStack patternColor = this.inputInventory.getStack(INPUT_PATTERN_COLOR);
        ItemStack baseColor = this.inputInventory.getStack(INPUT_BASE_COLOR);
        return !pattern.isEmpty()
                && !patternColor.isEmpty()
                && patternColor.getItem() != baseColor.getItem();
    }

    private boolean hasSamePatternAndBaseDye() {
        ItemStack pattern = this.inputInventory.getStack(INPUT_PATTERN);
        ItemStack patternColor = this.inputInventory.getStack(INPUT_PATTERN_COLOR);
        ItemStack baseColor = this.inputInventory.getStack(INPUT_BASE_COLOR);
        return !pattern.isEmpty()
                && !patternColor.isEmpty()
                && !baseColor.isEmpty()
                && patternColor.getItem() == baseColor.getItem();
    }

    @Override
    public ItemStack quickMove(int index) {
        int virtualSize = this.getVirtualSize();
        Slot slot = this.getSlotRedirectOrPlayer(index);
        if (slot == null || !slot.hasStack()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();

        if (index < virtualSize) {
            if (!isInputGuiSlot(index)) {
                return ItemStack.EMPTY;
            }
            if (!this.insertItem(stack, virtualSize, virtualSize + 36, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            int targetSlot = findQuickMoveTarget(stack);
            if (targetSlot < 0 || !this.insertItem(stack, targetSlot, targetSlot + 1, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
        } else {
            slot.markDirty();
        }
        this.updateResult();
        return original;
    }

    private static boolean isInputGuiSlot(int index) {
        return index == GUI_EGG_SLOT
                || index == GUI_BASE_COLOR_SLOT
                || index == GUI_PATTERN_SLOT
                || index == GUI_PATTERN_COLOR_SLOT;
    }

    private int findQuickMoveTarget(ItemStack stack) {
        if (stack.isIn(ModTags.Items.PAINTABLE_EGGS)) {
            return GUI_EGG_SLOT;
        }
        if (stack.getItem() == ModItems.EGG_PATTERN) {
            return GUI_PATTERN_SLOT;
        }
        if (stack.getItem() instanceof DyeItem) {
            ItemStack baseDye = this.inputInventory.getStack(INPUT_BASE_COLOR);
            if (baseDye.isEmpty() || baseDye.getItem() == stack.getItem()) {
                return GUI_BASE_COLOR_SLOT;
            }
            return GUI_PATTERN_COLOR_SLOT;
        }
        return -1;
    }

    @Override
    public boolean stillValid() {
        return this.world.getBlockState(this.pos).getBlock() == ModBlocks.EGG_PAINTER
                && this.player.canInteractWithBlockAt(this.pos, 4.0);
    }

    @Override
    public void onRemoved() {
        for (int i = 0; i < this.inputInventory.size(); i++) {
            ItemStack stack = this.inputInventory.getStack(i);
            if (!stack.isEmpty()) {
                this.player.giveOrDropStack(stack.copyAndEmpty());
            }
        }
        this.inputInventory.clear();
        super.onRemoved();
    }
}
