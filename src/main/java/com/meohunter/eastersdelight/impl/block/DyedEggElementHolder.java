package com.meohunter.eastersdelight.impl.block;

import com.phantomwing.eastersdelight.block.custom.AbstractEggBlock;
import eu.pb4.factorytools.api.virtualentity.BlockModel;
import eu.pb4.factorytools.api.virtualentity.ItemDisplayElementUtil;
import eu.pb4.polymer.virtualentity.api.attachment.BlockAwareAttachment;
import eu.pb4.polymer.virtualentity.api.attachment.HolderAttachment;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.util.math.Direction;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;

import java.util.EnumMap;
import java.util.Map;

/**
 * Virtual entity display holder for placed {@code DyedEggBlock}s.
 * Uses a single {@link ItemDisplayElement} configured identically to FactoryTools' {@code BlockStateModel}
 * so the 3D egg model sits flush on the ground and rotates identically to the original blockstate.
 */
public final class DyedEggElementHolder extends BlockModel {
    private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
    private static final Map<Direction, Quaternionfc> FACING_ROTATIONS = buildFacingRotations();

    private final ItemDisplayElement element;

    public DyedEggElementHolder(BlockState initialState) {
        this.element = ItemDisplayElementUtil.createSimple();
        this.element.setItemDisplayContext(ItemDisplayContext.NONE);
        this.element.setYaw(180.0f);
        this.element.setViewRange(3.0f);
        this.element.setTeleportDuration(0);

        applyState(initialState);
        this.addElement(this.element);
    }

    private static Map<Direction, Quaternionfc> buildFacingRotations() {
        EnumMap<Direction, Quaternionfc> map = new EnumMap<>(Direction.class);
        map.put(Direction.NORTH, new Quaternionf());
        map.put(Direction.EAST, new Quaternionf().rotateY(-90.0f * DEG_TO_RAD));
        map.put(Direction.SOUTH, new Quaternionf().rotateY(-180.0f * DEG_TO_RAD));
        map.put(Direction.WEST, new Quaternionf().rotateY(-270.0f * DEG_TO_RAD));
        return Map.copyOf(map);
    }

    @Override
    public void notifyUpdate(HolderAttachment.UpdateType updateType) {
        if (updateType == BlockAwareAttachment.BLOCK_STATE_UPDATE) {
            BlockState state = this.blockState();
            if (state != null) {
                applyState(state);
                this.element.tick();
            }
        }
        super.notifyUpdate(updateType);
    }

    private void applyState(BlockState state) {
        this.element.setItem(DyedEggAssets.createDisplayStack(state));
        Direction facing = state.get(AbstractEggBlock.FACING);
        this.element.setLeftRotation(FACING_ROTATIONS.getOrDefault(facing, FACING_ROTATIONS.get(Direction.NORTH)));
    }
}
