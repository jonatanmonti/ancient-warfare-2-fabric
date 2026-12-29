package io.github.steaf23.ancientwarfare.core.menu;

import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class MenuHelper {

	@FunctionalInterface
	public interface Mover {
		boolean move(ItemStack stack, int start, int end, boolean backwards);
	}

	/**
	 * Shift clicking a slot, in a menu where the slots of the block come first and those of the player come after it.
	 *
	 * @param lastSlotsFirst whether items of the player go to the last slots of the block when they can.
	 */
	public static ItemStack quickMove(Slot slot, int index, int blockSlots, int allSlots, Mover mover, boolean lastSlotsFirst) {
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		boolean moved = index < blockSlots ? mover.move(stack, blockSlots, allSlots, true) : mover.move(stack, 0, blockSlots, lastSlotsFirst);
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return original;
	}
}
