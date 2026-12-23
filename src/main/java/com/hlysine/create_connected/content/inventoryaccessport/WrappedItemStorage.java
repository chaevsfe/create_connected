package com.hlysine.create_connected.content.inventoryaccessport;

import com.hlysine.create_connected.registries.CCBlockEntityTypes;
import com.zurrtum.create.catnip.math.BlockFace;
import com.zurrtum.create.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;

public final class WrappedItemStorage {

    private WrappedItemStorage() {
    }

    public static void register() {
        if (!FabricLoader.getInstance().isModLoaded("fabric-transfer-api-v1"))
            return;
        ItemStorage.SIDED.registerForBlockEntity(
                (port, side) -> port.getItemStorage(), CCBlockEntityTypes.INVENTORY_ACCESS_PORT);
        ItemStorage.SIDED.registerForBlockEntity(
                (bridge, side) -> bridge.getItemStorage(), CCBlockEntityTypes.INVENTORY_BRIDGE);
    }

    @Nullable
    public static Storage<ItemVariant> behind(InvManipulationBehaviour side) {
        BlockFace face = side.getTarget().getOpposite();
        return ItemStorage.SIDED.find(side.getLevel(), face.getPos(), face.getFace());
    }
}
