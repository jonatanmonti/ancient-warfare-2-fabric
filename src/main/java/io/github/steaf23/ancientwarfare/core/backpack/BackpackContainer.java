package io.github.steaf23.ancientwarfare.core.backpack;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.jspecify.annotations.Nullable;

/**
 * The contents of a backpack. Every change is written to the backpack right away.
 * Don't keep one of these around: it doesn't see what others do with the same backpack.
 */
public class BackpackContainer extends SimpleContainer {

	private final ItemStack backpack;

	public BackpackContainer(ItemStack backpack, int rows) {
		super(rows * 9);
		this.backpack = backpack;
		backpack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(getItems());
	}

	/** Returns null when the stack is not a backpack. */
	public static @Nullable BackpackContainer of(ItemStack stack) {
		return stack.getItem() instanceof BackpackItem item ? new BackpackContainer(stack, item.getRows()) : null;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return stack.getItem().canFitInsideContainerItems();
	}

	@Override
	public void setChanged() {
		backpack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(getItems()));
		super.setChanged();
	}
}
