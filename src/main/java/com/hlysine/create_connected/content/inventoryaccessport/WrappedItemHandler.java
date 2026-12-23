package com.hlysine.create_connected.content.inventoryaccessport;

import com.zurrtum.create.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ComposterBlock;

public interface WrappedItemHandler extends Container {

    default boolean accepts(Container handler, int slot, ItemStack stack, Direction side) {
        return handler.canPlaceItem(slot, stack) && (!(handler instanceof WorldlyContainer sided)
                || sided.canPlaceItemThroughFace(slot, stack, side.getOpposite()));
    }

    default void renewComposter(InvManipulationBehaviour side) {
        Level level = side.getLevel();
        if (level.getBlockState(side.getTarget().getConnectedPos()).getBlock() instanceof ComposterBlock)
            level.scheduleTick(side.getPos(), side.blockEntity.getBlockState().getBlock(), 1);
    }
}
