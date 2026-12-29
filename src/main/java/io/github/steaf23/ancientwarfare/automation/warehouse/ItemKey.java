package io.github.steaf23.ancientwarfare.automation.warehouse;

import net.minecraft.world.item.ItemStack;

/** A kind of item, including its components. The amount doesn't matter. */
public final class ItemKey {

	private final ItemStack stack;
	private final int hash;

	private ItemKey(ItemStack stack) {
		this.stack = stack;
		this.hash = ItemStack.hashItemAndComponents(stack);
	}

	public static ItemKey of(ItemStack stack) {
		return new ItemKey(stack.copyWithCount(1));
	}

	public ItemStack toStack(int count) {
		return stack.copyWithCount(count);
	}

	public int getMaxStackSize() {
		return stack.getMaxStackSize();
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof ItemKey key && ItemStack.isSameItemSameComponents(stack, key.stack);
	}

	@Override
	public int hashCode() {
		return hash;
	}
}
