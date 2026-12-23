package com.hlysine.create_connected.content.inventoryaccessport;

import com.zurrtum.create.infrastructure.transfer.InventoryWrapper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

public abstract class StorageAwareHandler implements WrappedItemHandler {

    private final ThreadLocal<Boolean> recursionGuard = ThreadLocal.withInitial(() -> false);
    @Nullable
    private Container lentFrom;
    private ItemStack lent = ItemStack.EMPTY;
    private int lentSlot;
    private int lentCount;

    @Nullable
    protected abstract Container findStorage();

    @Nullable
    public Container getStorage() {
        return preventRecursion(this::findStorage, null);
    }

    public static boolean isStorage(@Nullable Container handler) {
        return handler instanceof InventoryWrapper<?, ?> || handler instanceof InventoryWrapper.Filter;
    }

    protected boolean isRecursing() {
        return recursionGuard.get();
    }

    public <T> T preventRecursion(Supplier<T> value, T defaultValue) {
        if (recursionGuard.get())
            return defaultValue;
        recursionGuard.set(true);
        try {
            return value.get();
        } finally {
            recursionGuard.set(false);
        }
    }

    protected ItemStack readSlot(Container handler, int slot) {
        ItemStack stack = handler.getItem(slot);
        if (!isStorage(handler))
            return stack;
        if (stack.isEmpty() || handler.count(stack) == 0)
            return ItemStack.EMPTY;
        lentFrom = handler;
        lent = stack;
        lentSlot = slot;
        lentCount = stack.getCount();
        return stack;
    }

    protected void writeSlot(Container handler, int slot, ItemStack stack) {
        if (!isStorage(handler)) {
            handler.setItem(slot, stack);
            return;
        }
        lentFrom = null;
        handler.removeItem(slot, handler.getItem(slot).getCount());
        if (!stack.isEmpty())
            handler.insert(stack, stack.getCount());
    }

    protected void markChanged(Container handler) {
        if (handler == lentFrom) {
            lentFrom = null;
            if (lent.getCount() < lentCount)
                handler.removeItem(lentSlot, lentCount - lent.getCount());
        }
        handler.setChanged();
    }

    @Override
    public int count(ItemStack stack, int maxAmount) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.count(stack, maxAmount) : storage.count(stack, maxAmount);
    }

    @Override
    public ItemStack count(Predicate<ItemStack> predicate) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.count(predicate) : storage.count(predicate);
    }

    @Override
    public ItemStack count(Predicate<ItemStack> predicate, int maxAmount) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.count(predicate, maxAmount)
                : storage.count(predicate, maxAmount);
    }

    @Override
    public ItemStack preciseCount(Predicate<ItemStack> predicate, int maxAmount) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.preciseCount(predicate, maxAmount)
                : storage.preciseCount(predicate, maxAmount);
    }

    @Override
    public int countAll(Predicate<ItemStack> predicate, int maxAmount) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.countAll(predicate, maxAmount)
                : storage.countAll(predicate, maxAmount);
    }

    @Override
    public ItemStack countAny() {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.countAny() : storage.countAny();
    }

    @Override
    public ItemStack countAny(int maxAmount) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.countAny(maxAmount) : storage.countAny(maxAmount);
    }

    @Override
    public int countSpace(ItemStack stack, int maxAmount) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.countSpace(stack, maxAmount)
                : storage.countSpace(stack, maxAmount);
    }

    @Override
    public int countSpace(ItemStack stack, int maxAmount, int start, int end) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.countSpace(stack, maxAmount, start, end)
                : storage.countSpace(stack, maxAmount, start, end);
    }

    @Override
    public boolean countSpace(List<ItemStack> stacks) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.countSpace(stacks) : storage.countSpace(stacks);
    }

    @Override
    public boolean countSpace(List<ItemStack> stacks, int start, int end) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.countSpace(stacks, start, end)
                : storage.countSpace(stacks, start, end);
    }

    @Override
    public int extract(ItemStack stack, int maxAmount) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.extract(stack, maxAmount) : storage.extract(stack, maxAmount);
    }

    @Override
    public ItemStack extract(Predicate<ItemStack> predicate) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.extract(predicate) : storage.extract(predicate);
    }

    @Override
    public ItemStack extract(Predicate<ItemStack> predicate, int maxAmount) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.extract(predicate, maxAmount)
                : storage.extract(predicate, maxAmount);
    }

    @Override
    public List<ItemStack> extract(List<ItemStack> stacks) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.extract(stacks) : storage.extract(stacks);
    }

    @Override
    public int extractAll(Predicate<ItemStack> predicate, int maxAmount) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.extractAll(predicate, maxAmount)
                : storage.extractAll(predicate, maxAmount);
    }

    @Override
    public ItemStack extractAny() {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.extractAny() : storage.extractAny();
    }

    @Override
    public ItemStack extractAny(int maxAmount) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.extractAny(maxAmount) : storage.extractAny(maxAmount);
    }

    @Override
    public ItemStack extractAnyMax() {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.extractAnyMax() : storage.extractAnyMax();
    }

    @Override
    public ItemStack extractMax(Predicate<ItemStack> predicate) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.extractMax(predicate) : storage.extractMax(predicate);
    }

    @Override
    public int insert(ItemStack stack, int maxAmount) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.insert(stack, maxAmount) : storage.insert(stack, maxAmount);
    }

    @Override
    public int insert(ItemStack stack, int maxAmount, int start, int end) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.insert(stack, maxAmount, start, end)
                : storage.insert(stack, maxAmount, start, end);
    }

    @Override
    public List<ItemStack> insert(List<ItemStack> stacks) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.insert(stacks) : storage.insert(stacks);
    }

    @Override
    public List<ItemStack> insert(List<ItemStack> stacks, int start, int end) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.insert(stacks, start, end)
                : storage.insert(stacks, start, end);
    }

    @Override
    public int insertExist(ItemStack stack, int maxAmount) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.insertExist(stack, maxAmount)
                : storage.insertExist(stack, maxAmount);
    }

    @Override
    public boolean preciseExtract(ItemStack stack) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.preciseExtract(stack) : storage.preciseExtract(stack);
    }

    @Override
    public ItemStack preciseExtract(Predicate<ItemStack> predicate, int maxAmount) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.preciseExtract(predicate, maxAmount)
                : storage.preciseExtract(predicate, maxAmount);
    }

    @Override
    public boolean preciseInsert(ItemStack stack, int maxAmount) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.preciseInsert(stack, maxAmount)
                : storage.preciseInsert(stack, maxAmount);
    }

    @Override
    public boolean preciseInsert(List<ItemStack> stacks) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.preciseInsert(stacks) : storage.preciseInsert(stacks);
    }

    @Override
    public boolean update(Predicate<ItemStack> predicate, Function<ItemStack, ItemStack> update) {
        Container storage = getStorage();
        return storage == null ? WrappedItemHandler.super.update(predicate, update) : storage.update(predicate, update);
    }
}
