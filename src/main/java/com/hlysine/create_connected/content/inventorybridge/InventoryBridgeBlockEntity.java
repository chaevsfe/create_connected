package com.hlysine.create_connected.content.inventorybridge;

import com.hlysine.create_connected.content.inventoryaccessport.ConnectedInventoryBehaviour;
import com.hlysine.create_connected.content.inventoryaccessport.SeenVersion;
import com.hlysine.create_connected.content.inventoryaccessport.StorageAwareHandler;
import com.hlysine.create_connected.content.inventoryaccessport.WrappedItemHandler;
import com.hlysine.create_connected.content.inventoryaccessport.WrappedItemStorage;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.api.contraption.transformable.TransformableBlockEntity;
import com.zurrtum.create.api.packager.InventoryIdentifier;
import com.zurrtum.create.catnip.math.BlockFace;
import com.zurrtum.create.content.contraptions.StructureTransform;
import com.zurrtum.create.content.logistics.packager.IdentifiedInventory;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.filtering.ServerFilteringBehaviour;
import com.zurrtum.create.foundation.blockEntity.behaviour.inventory.CapManipulationBehaviourBase;
import com.zurrtum.create.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import com.zurrtum.create.foundation.blockEntity.behaviour.inventory.VersionedInventory;
import com.zurrtum.create.infrastructure.transfer.InventoryWrapper;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

import static com.hlysine.create_connected.content.inventorybridge.InventoryBridgeBlock.ATTACHED_NEGATIVE;
import static com.hlysine.create_connected.content.inventorybridge.InventoryBridgeBlock.ATTACHED_POSITIVE;

public class InventoryBridgeBlockEntity extends SmartBlockEntity implements TransformableBlockEntity {
    private final InventoryBridgeHandler itemCapability = new InventoryBridgeHandler();
    private InvManipulationBehaviour negativeInventory;
    private InvManipulationBehaviour positiveInventory;

    InventoryBridgeFilteringBehaviour filters;
    public ServerFilteringBehaviour negativeFilter;
    public ServerFilteringBehaviour positiveFilter;

    private boolean powered;

    public InventoryBridgeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        powered = false;
    }

    @Override
    public void initialize() {
        super.initialize();
        updateConnectedInventory();
    }

    @Override
    public void tick() {
        super.tick();
        negativeInventory.tick();
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        CapManipulationBehaviourBase.InterfaceProvider towardBlockFacing1 =
                (w, p, s) -> new BlockFace(p, InventoryBridgeBlock.getNegativeTarget(s));
        CapManipulationBehaviourBase.InterfaceProvider towardBlockFacing2 =
                (w, p, s) -> new BlockFace(p, InventoryBridgeBlock.getPositiveTarget(s));
        behaviours.add(negativeInventory = new ConnectedInventoryBehaviour(this, towardBlockFacing1));
        behaviours.add(positiveInventory = new ConnectedInventoryBehaviour(this, towardBlockFacing2));
        behaviours.add(filters = new InventoryBridgeFilteringBehaviour(
                this,
                (facing, filter) -> {
                    if (facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE) {
                        negativeFilter = filter;
                    } else {
                        positiveFilter = filter;
                    }
                    return filter;
                }
        ));
    }

    @Override
    public void setBlockState(BlockState state) {
        super.setBlockState(state);
        if (state.hasProperty(InventoryBridgeBlock.AXIS))
            filters.followAxis();
    }

    @Override
    public void transform(BlockEntity be, StructureTransform transform) {
        Axis axis = getBlockState().getValue(InventoryBridgeBlock.AXIS);
        for (Axis previousAxis : Axis.VALUES) {
            Direction side = Direction.fromAxisAndDirection(previousAxis, AxisDirection.NEGATIVE);
            if (transform.rotateFacing(transform.mirrorFacing(side)) == Direction.fromAxisAndDirection(axis, AxisDirection.POSITIVE))
                filters.swap();
        }
    }

    public Container getItemCapability() {
        itemCapability.lastRead = null;
        return itemCapability;
    }

    @Nullable
    public Storage<ItemVariant> getItemStorage() {
        return itemCapability.preventRecursion(this::combineStorages, null);
    }

    @Nullable
    private Storage<ItemVariant> combineStorages() {
        boolean negative = getNegativeHandler() != null;
        boolean positive = getPositiveHandler() != null;
        List<Storage<ItemVariant>> storages = new ArrayList<>(2);
        if (negative)
            addStorage(storages, negativeInventory,
                    positive ? stack -> allowsCombined(stack, 0, 1) : this::allowsNegativeOnly);
        if (positive)
            addStorage(storages, positiveInventory,
                    negative ? stack -> allowsCombined(stack, 1, 1) : this::allowsPositiveOnly);
        return storages.isEmpty() ? null : new CombinedStorage<>(storages);
    }

    private static void addStorage(
            List<Storage<ItemVariant>> storages,
            InvManipulationBehaviour side,
            Predicate<ItemStack> filter
    ) {
        Storage<ItemVariant> storage = WrappedItemStorage.behind(side);
        if (storage == null)
            return;
        storages.add(new FilteringStorage<>(storage) {
            @Override
            protected boolean canInsert(ItemVariant resource) {
                return filter.test(resource.toStack());
            }

            @Override
            protected boolean canExtract(ItemVariant resource) {
                return filter.test(resource.toStack());
            }
        });
    }

    public boolean isAttachedNegative() {
        return !powered && negativeInventory.hasInventory()
                && !(negativeInventory.getInventory() instanceof WrappedItemHandler);
    }

    public boolean isAttachedPositive() {
        return !powered && positiveInventory.hasInventory()
                && !(positiveInventory.getInventory() instanceof WrappedItemHandler);
    }

    @Nullable
    public BlockState getNegativeAttachedBlock() {
        if (!isAttachedNegative())
            return null;
        return level.getBlockState(negativeInventory.getTarget().getConnectedPos());
    }

    @Nullable
    public BlockState getPositiveAttachedBlock() {
        if (!isAttachedPositive())
            return null;
        return level.getBlockState(positiveInventory.getTarget().getConnectedPos());
    }

    public void updateConnectedInventory() {
        negativeInventory.findNewCapability();
        positiveInventory.findNewCapability();
        boolean previouslyPowered = powered;
        powered = level.hasNeighborSignal(worldPosition);
        if (powered != previouslyPowered) {
            notifyUpdate();
        }
        BlockState state = level.getBlockState(worldPosition);
        if (!state.is(getBlockState().getBlock()))
            return;
        boolean attachedNegative = isAttachedNegative();
        boolean attachedPositive = isAttachedPositive();
        if (attachedNegative != state.getValue(ATTACHED_NEGATIVE)
                || attachedPositive != state.getValue(ATTACHED_POSITIVE)) {
            level.setBlockAndUpdate(worldPosition, state
                    .setValue(ATTACHED_NEGATIVE, attachedNegative)
                    .setValue(ATTACHED_POSITIVE, attachedPositive));
        }
    }

    @Nullable
    public InventoryIdentifier getInventoryId() {
        Container negative = getNegativeHandler();
        Container positive = getPositiveHandler();
        if (negative == null && positive == null)
            return null;
        if (negative != null && positive != null)
            return null;
        if (!negativeFilter.getFilter().isEmpty() || !positiveFilter.getFilter().isEmpty())
            return null;
        IdentifiedInventory inv = negative != null
                ? negativeInventory.getIdentifiedInventory()
                : positiveInventory.getIdentifiedInventory();
        return inv == null ? null : inv.identifier();
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        powered = view.getBooleanOr("Powered", false);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putBoolean("Powered", powered);
    }

    @Nullable
    private Container getNegativeHandler() {
        if (powered)
            return null;
        Container handler = negativeInventory.getInventory();
        if (handler instanceof WrappedItemHandler)
            return null;
        return handler;
    }

    @Nullable
    private Container getPositiveHandler() {
        if (powered)
            return null;
        Container handler = positiveInventory.getInventory();
        if (handler instanceof WrappedItemHandler)
            return null;
        return handler;
    }

    private boolean allowsNegativeOnly(ItemStack stack) {
        boolean negative = negativeFilter.test(stack);
        boolean positive = positiveFilter.test(stack);
        if (!negative)
            return false;
        return !positive || positiveFilter.getFilter().isEmpty() || !negativeFilter.getFilter().isEmpty();
    }

    private boolean allowsPositiveOnly(ItemStack stack) {
        boolean negative = negativeFilter.test(stack);
        boolean positive = positiveFilter.test(stack);
        if (!positive)
            return false;
        return !negative || negativeFilter.getFilter().isEmpty() || !positiveFilter.getFilter().isEmpty();
    }

    private boolean allowsCombined(ItemStack stack, int slot, int negativeSize) {
        boolean negative = negativeFilter.test(stack);
        boolean positive = positiveFilter.test(stack);
        if (!negative && !positive)
            return false;
        if (negative && !positive && slot >= negativeSize)
            return false;
        if (positive && !negative && slot < negativeSize)
            return false;
        boolean negativeFilterEmpty = negativeFilter.getFilter().isEmpty();
        boolean positiveFilterEmpty = positiveFilter.getFilter().isEmpty();
        if (!negativeFilterEmpty || !positiveFilterEmpty) {
            if (slot >= negativeSize && negative && positiveFilterEmpty)
                return false;
            if (slot < negativeSize && positive && negativeFilterEmpty)
                return false;
        }
        return true;
    }

    private class InventoryBridgeHandler extends StorageAwareHandler implements VersionedInventory {

        private final int id = idGenerator.getAndIncrement();
        private final SeenVersion seenNegative = new SeenVersion();
        private final SeenVersion seenPositive = new SeenVersion();
        @Nullable
        private ItemStack seenNegativeFilter;
        @Nullable
        private ItemStack seenPositiveFilter;
        private int version;
        @Nullable
        private Container lastRead;

        @Override
        @Nullable
        protected Container findStorage() {
            if (!isStorage(getNegativeHandler()) && !isStorage(getPositiveHandler()))
                return null;
            Storage<ItemVariant> storage = combineStorages();
            return storage == null ? null : InventoryWrapper.of(storage);
        }

        @Override
        public int getId() {
            return id;
        }

        @Override
        public int getVersion() {
            if (isRecursing())
                return untrackedVersion();
            return preventRecursion(() -> {
                Container handler1 = getNegativeHandler();
                Container handler2 = getPositiveHandler();
                if (!SeenVersion.isTrackable(handler1) || !SeenVersion.isTrackable(handler2))
                    return untrackedVersion();
                boolean changed = seenNegative.update(handler1);
                changed |= seenPositive.update(handler2);
                changed |= updateSeenFilters();
                if (changed)
                    version++;
                return version;
            }, 0);
        }

        private boolean updateSeenFilters() {
            ItemStack negative = negativeFilter.getFilter();
            ItemStack positive = positiveFilter.getFilter();
            if (seenNegativeFilter != null && seenPositiveFilter != null
                    && ItemStack.matches(seenNegativeFilter, negative)
                    && ItemStack.matches(seenPositiveFilter, positive))
                return false;
            seenNegativeFilter = negative.copy();
            seenPositiveFilter = positive.copy();
            return true;
        }

        private int untrackedVersion() {
            seenNegative.forget();
            seenPositive.forget();
            seenNegativeFilter = null;
            seenPositiveFilter = null;
            return ++version;
        }

        @Override
        public int getContainerSize() {
            return preventRecursion(() -> {
                Container handler1 = getNegativeHandler();
                Container handler2 = getPositiveHandler();
                if (handler1 == null && handler2 == null)
                    return 0;
                if (handler1 == null)
                    return handler2.getContainerSize();
                if (handler2 == null)
                    return handler1.getContainerSize();
                return handler1.getContainerSize() + handler2.getContainerSize();
            }, 0);
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0, size = getContainerSize(); i < size; i++) {
                if (!getItem(i).isEmpty())
                    return false;
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            return preventRecursion(() -> {
                Container handler1 = getNegativeHandler();
                Container handler2 = getPositiveHandler();
                if (handler1 == null && handler2 == null)
                    return ItemStack.EMPTY;
                if (handler1 == null) {
                    ItemStack stack = readSlot(handler2, slot);
                    return allowsPositiveOnly(stack) ? stack : ItemStack.EMPTY;
                }
                if (handler2 == null) {
                    ItemStack stack = readSlot(handler1, slot);
                    return allowsNegativeOnly(stack) ? stack : ItemStack.EMPTY;
                }
                int size1 = handler1.getContainerSize();
                lastRead = slot < size1 ? handler1 : handler2;
                ItemStack stack = slot < size1 ? readSlot(handler1, slot) : readSlot(handler2, slot - size1);
                return allowsCombined(stack, slot, size1) ? stack : ItemStack.EMPTY;
            }, ItemStack.EMPTY);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            return preventRecursion(() -> {
                Container handler1 = getNegativeHandler();
                Container handler2 = getPositiveHandler();
                if (handler1 == null && handler2 == null)
                    return ItemStack.EMPTY;
                if (handler1 == null) {
                    return allowsPositiveOnly(handler2.getItem(slot)) ? handler2.removeItem(slot, amount)
                            : ItemStack.EMPTY;
                }
                if (handler2 == null) {
                    return allowsNegativeOnly(handler1.getItem(slot)) ? handler1.removeItem(slot, amount)
                            : ItemStack.EMPTY;
                }
                int size1 = handler1.getContainerSize();
                ItemStack stack = slot < size1 ? handler1.getItem(slot) : handler2.getItem(slot - size1);
                if (!allowsCombined(stack, slot, size1))
                    return ItemStack.EMPTY;
                return slot < size1 ? handler1.removeItem(slot, amount) : handler2.removeItem(slot - size1, amount);
            }, ItemStack.EMPTY);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return preventRecursion(() -> {
                Container handler1 = getNegativeHandler();
                Container handler2 = getPositiveHandler();
                if (handler1 == null && handler2 == null)
                    return ItemStack.EMPTY;
                if (handler1 == null)
                    return handler2.removeItemNoUpdate(slot);
                if (handler2 == null)
                    return handler1.removeItemNoUpdate(slot);
                int size1 = handler1.getContainerSize();
                return slot < size1 ? handler1.removeItemNoUpdate(slot) : handler2.removeItemNoUpdate(slot - size1);
            }, ItemStack.EMPTY);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            preventRecursion(() -> {
                Container handler1 = getNegativeHandler();
                Container handler2 = getPositiveHandler();
                if (handler1 == null && handler2 == null)
                    return null;
                if (handler1 == null) {
                    writeSlot(handler2, slot, stack);
                    renewComposter(positiveInventory);
                    return null;
                }
                if (handler2 == null) {
                    writeSlot(handler1, slot, stack);
                    renewComposter(negativeInventory);
                    return null;
                }
                int size1 = handler1.getContainerSize();
                if (slot < size1) {
                    writeSlot(handler1, slot, stack);
                    renewComposter(negativeInventory);
                } else {
                    writeSlot(handler2, slot - size1, stack);
                    renewComposter(positiveInventory);
                }
                return null;
            }, null);
        }

        @Override
        public int getMaxStackSize() {
            return getLimit(Container::getMaxStackSize);
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return getLimit(handler -> handler.getMaxStackSize(stack));
        }

        private int getLimit(ToIntFunction<Container> limit) {
            return preventRecursion(() -> {
                Container handler1 = getNegativeHandler();
                Container handler2 = getPositiveHandler();
                if (handler1 == null && handler2 == null)
                    return 0;
                if (handler1 == null)
                    return limit.applyAsInt(handler2);
                if (handler2 == null || lastRead == handler1)
                    return limit.applyAsInt(handler1);
                if (lastRead == handler2)
                    return limit.applyAsInt(handler2);
                return Math.min(limit.applyAsInt(handler1), limit.applyAsInt(handler2));
            }, 0);
        }

        @Override
        public int insertExist(ItemStack stack, int maxAmount) {
            Container handler1 = getNegativeHandler();
            Container handler2 = getPositiveHandler();
            if (handler1 == null || handler2 == null || isStorage(handler1) || isStorage(handler2)
                    || handler1.getMaxStackSize(stack) == handler2.getMaxStackSize(stack))
                return super.insertExist(stack, maxAmount);
            int remaining = maxAmount;
            for (int i = 0, size = getContainerSize(); i < size && remaining > 0; i++) {
                ItemStack present = getItem(i);
                if (present.isEmpty() || !matches(present, stack) || !canPlaceItem(i, stack))
                    continue;
                int space = Math.min(getMaxStackSize(stack), present.getMaxStackSize()) - present.getCount();
                if (space <= 0)
                    continue;
                int added = Math.min(remaining, space);
                present.grow(added);
                remaining -= added;
            }
            int inserted = remaining == 0 ? 0 : insert(stack, remaining);
            if (inserted == 0 && remaining < maxAmount)
                setChanged();
            return maxAmount - remaining + inserted;
        }

        @Override
        public void setChanged() {
            preventRecursion(() -> {
                Container handler1 = getNegativeHandler();
                Container handler2 = getPositiveHandler();
                if (handler1 != null)
                    markChanged(handler1);
                if (handler2 != null)
                    markChanged(handler2);
                return null;
            }, null);
        }

        @Override
        public boolean stillValid(Player player) {
            return Container.stillValidBlockEntity(InventoryBridgeBlockEntity.this, player);
        }

        @Override
        public void clearContent() {
            preventRecursion(() -> {
                Container handler1 = getNegativeHandler();
                Container handler2 = getPositiveHandler();
                if (handler1 != null)
                    handler1.clearContent();
                if (handler2 != null)
                    handler2.clearContent();
                return null;
            }, null);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return preventRecursion(() -> {
                Container handler1 = getNegativeHandler();
                Container handler2 = getPositiveHandler();
                if (handler1 == null && handler2 == null)
                    return false;
                if (handler1 == null) {
                    ItemStack present = handler2.getItem(slot);
                    return allowsPositiveOnly(stack) && (present.isEmpty() || allowsPositiveOnly(present))
                            && accepts(handler2, slot, stack, InventoryBridgeBlock.getPositiveTarget(getBlockState()));
                }
                if (handler2 == null) {
                    ItemStack present = handler1.getItem(slot);
                    return allowsNegativeOnly(stack) && (present.isEmpty() || allowsNegativeOnly(present))
                            && accepts(handler1, slot, stack, InventoryBridgeBlock.getNegativeTarget(getBlockState()));
                }
                int size1 = handler1.getContainerSize();
                if (!allowsCombined(stack, slot, size1))
                    return false;
                ItemStack present = slot < size1 ? handler1.getItem(slot) : handler2.getItem(slot - size1);
                if (!present.isEmpty() && !allowsCombined(present, slot, size1))
                    return false;
                return slot < size1
                        ? accepts(handler1, slot, stack, InventoryBridgeBlock.getNegativeTarget(getBlockState()))
                        : accepts(handler2, slot - size1, stack, InventoryBridgeBlock.getPositiveTarget(getBlockState()));
            }, false);
        }
    }
}
