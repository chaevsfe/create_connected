package com.hlysine.create_connected.content.inventoryaccessport;

import com.zurrtum.create.content.logistics.vault.ItemVaultBlockEntity;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

public class ConnectedInventoryBehaviour extends InvManipulationBehaviour {
    private BlockPos sourcePos;
    private Block sourceBlock;
    @Nullable
    private BlockEntity sourceBlockEntity;

    public ConnectedInventoryBehaviour(SmartBlockEntity be, InterfaceProvider target) {
        super(be, target);
    }

    @Override
    public void findNewCapability() {
        super.findNewCapability();
        sourceBlockEntity = null;
        if (super.getInventory() == null)
            return;
        sourcePos = getTarget().getConnectedPos();
        sourceBlock = getLevel().getBlockState(sourcePos).getBlock();
        sourceBlockEntity = getLevel().getBlockEntity(sourcePos);
    }

    @Override
    public boolean hasInventory() {
        return getInventory() != null;
    }

    @Override
    @Nullable
    public Container getInventory() {
        if (super.getInventory() != null && isSourceGone())
            findNewCapability();
        return super.getInventory();
    }

    private boolean isSourceGone() {
        if (sourceBlockEntity == null)
            return !getLevel().getBlockState(sourcePos).is(sourceBlock);
        if (sourceBlockEntity.isRemoved())
            return true;
        return sourceBlockEntity instanceof ItemVaultBlockEntity
                && getCapability(getLevel(), sourcePos, sourceBlockEntity, null) != super.getInventory();
    }
}
