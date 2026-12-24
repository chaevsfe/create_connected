package com.hlysine.create_connected.content.inventorybridge;

import com.zurrtum.create.catnip.data.Iterate;
import com.zurrtum.create.foundation.blockEntity.behaviour.filtering.ServerFilteringBehaviour;
import com.zurrtum.create.foundation.blockEntity.behaviour.filtering.ServerSidedFilteringBehaviour;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiFunction;

public class InventoryBridgeFilteringBehaviour extends ServerSidedFilteringBehaviour {

    public InventoryBridgeFilteringBehaviour(
            InventoryBridgeBlockEntity be,
            BiFunction<Direction, ServerFilteringBehaviour, ServerFilteringBehaviour> filterFactory
    ) {
        super(be, filterFactory, facing -> facing.getAxis() == be.getBlockState().getValue(InventoryBridgeBlock.AXIS));
    }

    private Direction currentSide(AxisDirection direction) {
        return Direction.fromAxisAndDirection(
                blockEntity.getBlockState().getValue(InventoryBridgeBlock.AXIS),
                direction
        );
    }

    @Override
    public void read(ValueInput view, boolean clientPacket) {
        view.childrenListOrEmpty("Filters").forEach(item -> item.read("Side", Direction.CODEC)
                .filter(side -> get(side) == null)
                .map(side -> get(currentSide(side.getAxisDirection())))
                .ifPresent(filter -> filter.read(item, clientPacket)));
        super.read(view, clientPacket);
    }

    void followAxis() {
        if (get(currentSide(AxisDirection.NEGATIVE)) != null)
            return;
        Map<AxisDirection, Setting> settings = new EnumMap<>(AxisDirection.class);
        for (Direction side : Iterate.directions) {
            if (get(side) != null)
                settings.put(side.getAxisDirection(), takeSetting(side));
        }
        updateFilterPresence();
        settings.forEach((direction, setting) -> setting.applyTo(get(currentSide(direction))));
    }

    void swap() {
        Setting negative = takeSetting(currentSide(AxisDirection.NEGATIVE));
        Setting positive = takeSetting(currentSide(AxisDirection.POSITIVE));
        negative.applyTo(get(currentSide(AxisDirection.POSITIVE)));
        positive.applyTo(get(currentSide(AxisDirection.NEGATIVE)));
    }

    private Setting takeSetting(Direction side) {
        ServerFilteringBehaviour filter = get(side);
        Setting setting = new Setting(filter.getFilter(), filter.count, filter.upTo);
        filter.setFilter(ItemStack.EMPTY);
        return setting;
    }

    private record Setting(ItemStack filter, int count, boolean upTo) {
        void applyTo(ServerFilteringBehaviour behaviour) {
            behaviour.setFilter(filter);
            behaviour.count = count;
            behaviour.upTo = upTo;
        }
    }
}
