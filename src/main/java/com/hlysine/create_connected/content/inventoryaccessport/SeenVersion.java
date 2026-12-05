package com.hlysine.create_connected.content.inventoryaccessport;

import com.zurrtum.create.foundation.blockEntity.behaviour.inventory.VersionedInventory;
import net.minecraft.world.Container;
import org.jspecify.annotations.Nullable;

public final class SeenVersion {
    private static final Object UNSEEN = new Object();

    private Object target = UNSEEN;
    private int id;
    private int version;

    public static boolean isTrackable(@Nullable Container container) {
        return container == null || container instanceof VersionedInventory;
    }

    public boolean update(@Nullable Container container) {
        int currentId = -1;
        int currentVersion = -1;
        if (container instanceof VersionedInventory versioned) {
            currentId = versioned.getId();
            currentVersion = versioned.getVersion();
        }
        if (target == container && id == currentId && version == currentVersion)
            return false;
        target = container;
        id = currentId;
        version = currentVersion;
        return true;
    }

    public void forget() {
        target = UNSEEN;
    }
}
