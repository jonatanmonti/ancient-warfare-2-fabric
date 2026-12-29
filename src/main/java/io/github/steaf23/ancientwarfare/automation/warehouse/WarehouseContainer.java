package io.github.steaf23.ancientwarfare.automation.warehouse;

import net.minecraft.core.NonNullList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * What a warehouse looks like to npcs that only know slots. It should only be used for a moment.
 */
public class WarehouseContainer extends SimpleContainer {

	private static final int EMPTY_SLOTS = 10;

	private final WarehouseBlockEntity warehouse;

	private WarehouseContainer(WarehouseBlockEntity warehouse, List<ItemStack> stacks) {
		super(stacks.size() + EMPTY_SLOTS);
		this.warehouse = warehouse;
		NonNullList<ItemStack> items = getItems();
		for (int slot = 0; slot < stacks.size(); slot++) {
			items.set(slot, stacks.get(slot));
		}
	}

	public static WarehouseContainer of(WarehouseBlockEntity warehouse) {
		ItemStorage all = new ItemStorage(Integer.MAX_VALUE);
		warehouse.getContents().forEach(all::insert);
		return new WarehouseContainer(warehouse, all.toStacks());
	}

	@Override
	public int getMaxStackSize(ItemStack stack) {
		// Never more than what still fits in the storages.
		return Math.min(super.getMaxStackSize(stack), warehouse.getRoomFor(stack));
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		ItemStack stack = getItem(slot);
		if (stack.isEmpty() || count <= 0) {
			return ItemStack.EMPTY;
		}
		ItemKey item = ItemKey.of(stack);
		int taken = warehouse.extract(item, Math.min(count, stack.getCount()));
		super.removeItem(slot, taken);
		return taken > 0 ? item.toStack(taken) : ItemStack.EMPTY;
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		ItemStack present = getItem(slot);
		boolean same = ItemStack.isSameItemSameComponents(present, stack);
		if (!present.isEmpty()) {
			warehouse.extract(ItemKey.of(present), same ? Math.max(0, present.getCount() - stack.getCount()) : present.getCount());
		}
		int added = same ? stack.getCount() - present.getCount() : stack.getCount();
		if (added > 0) {
			warehouse.insert(stack.copyWithCount(added));
		}
		getItems().set(slot, stack);
		setChanged();
	}
}
