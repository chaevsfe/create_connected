package com.hlysine.create_connected.content.kineticbattery;

import com.hlysine.create_connected.registries.CCBlocks;
import com.zurrtum.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class KineticBatteryInteractionPoint extends AllArmInteractionPointTypes.DepositOnlyArmInteractionPoint {

    private ItemStack returnedBattery = ItemStack.EMPTY;

    public KineticBatteryInteractionPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
        super(type, level, pos, state);
    }

    public int countSpace(ArmBlockEntity armBlockEntity, ItemStack stack, int limit) {
        ItemStack input = stack.copyWithCount(limit);
        KineticBatteryBlock.tryInsert(cachedState, level, pos, input, false, true);
        return limit - input.getCount();
    }

    public int insert(ArmBlockEntity armBlockEntity, ItemStack stack, int limit) {
        ItemStack input = stack.copyWithCount(limit);
        KineticBatteryBlock.InsertResult res =
                KineticBatteryBlock.tryInsert(cachedState, level, pos, input, false, false);
        returnedBattery = res.leftover();
        return limit - input.getCount();
    }

    public ItemStack takeDropItem() {
        ItemStack result = returnedBattery;
        returnedBattery = ItemStack.EMPTY;
        return result;
    }

    public void dropItemIfNeeded() {
        if (!returnedBattery.isEmpty())
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), returnedBattery);
        returnedBattery = ItemStack.EMPTY;
    }

    @Override
    public ItemStack insert(ArmBlockEntity armBlockEntity, ItemStack stack, boolean simulate) {
        ItemStack input = stack.copy();
        KineticBatteryBlock.InsertResult res =
                KineticBatteryBlock.tryInsert(cachedState, level, pos, input, false, simulate);
        ItemStack remainder = res.leftover();
        if (input.isEmpty()) {
            return remainder;
        } else {
            if (!simulate)
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), remainder);
            return input;
        }
    }

    public static class Type extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(CCBlocks.KINETIC_BATTERY);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new KineticBatteryInteractionPoint(this, level, pos, state);
        }
    }
}
