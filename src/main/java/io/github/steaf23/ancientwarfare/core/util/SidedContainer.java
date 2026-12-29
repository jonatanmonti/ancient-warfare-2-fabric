package io.github.steaf23.ancientwarfare.core.util;

import java.util.Arrays;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseContainer;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;
import java.util.stream.IntStream;

/**
 * An inventory, used from one of its sides.
 */
public record SidedContainer(Container container, Direction side) {

	public static @Nullable SidedContainer at(Level level, BlockPos pos, Direction side) {
		Container container = level.isLoaded(pos) ? HopperBlockEntity.getContainerAt(level, pos) : null;
		if (container instanceof WarehouseBlockEntity warehouse) {
			return new SidedContainer(WarehouseContainer.of(warehouse), side);
		}
		return container == null ? null : new SidedContainer(container, side);
	}

	public static SidedContainer of(Container container) {
		return new SidedContainer(container, Direction.UP);
	}

	private int[] slots() {
		return container instanceof WorldlyContainer worldly ? worldly.getSlotsForFace(side) : IntStream.range(0, container.getContainerSize()).toArray();
	}

	private boolean canTake(int slot, ItemStack stack) {
		return !(container instanceof WorldlyContainer worldly) || worldly.canTakeItemThroughFace(slot, stack, side);
	}

	private boolean canPlace(int slot, ItemStack stack) {
		return container.canPlaceItem(slot, stack) && (!(container instanceof WorldlyContainer worldly) || worldly.canPlaceItemThroughFace(slot, stack, side));
	}

	public int count(Predicate<ItemStack> filter) {
		int count = 0;
		for (int slot : slots()) {
			ItemStack stack = container.getItem(slot);
			if (!stack.isEmpty() && filter.test(stack)) {
				count += stack.getCount();
			}
		}
		return count;
	}

	/** Puts as much of the stack as possible in here, and returns the rest. */
	public ItemStack insert(ItemStack stack) {
		return insert(container, Arrays.stream(slots()).filter(slot -> canPlace(slot, stack)).toArray(), stack);
	}

	/** Puts as much of the stack as possible in these slots, and returns the rest. */
	public static ItemStack insert(Container container, int[] slots, ItemStack stack) {
		ItemStack rest = stack.copy();
		// First fill the stacks that are there already.
		for (boolean empty : new boolean[]{false, true}) {
			for (int slot : slots) {
				if (rest.isEmpty()) {
					return ItemStack.EMPTY;
				}
				ItemStack present = container.getItem(slot);
				if (present.isEmpty() != empty || (!empty && !ItemStack.isSameItemSameComponents(present, rest))) {
					continue;
				}
				int moved = Math.min(rest.getCount(), container.getMaxStackSize(rest) - present.getCount());
				if (moved > 0) {
					container.setItem(slot, rest.copyWithCount(present.getCount() + moved));
					rest.shrink(moved);
					container.setChanged();
				}
			}
		}
		return rest;
	}

	/** How many items like this still fit in here. */
	public int getRoomFor(ItemStack stack) {
		int room = 0;
		for (int slot : slots()) {
			ItemStack present = container.getItem(slot);
			if (canPlace(slot, stack) && (present.isEmpty() || ItemStack.isSameItemSameComponents(present, stack))) {
				room += Math.max(0, container.getMaxStackSize(stack) - present.getCount());
			}
		}
		return room;
	}

	/** Moves items to another inventory, and returns how many were moved. */
	public int moveTo(SidedContainer target, Predicate<ItemStack> filter, int max) {
		int moved = 0;
		for (int slot : slots()) {
			ItemStack stack = container.getItem(slot);
			if (moved >= max || stack.isEmpty() || !filter.test(stack) || !canTake(slot, stack)) {
				continue;
			}
			int wanted = Math.min(stack.getCount(), max - moved);
			int inserted = wanted - target.insert(stack.copyWithCount(wanted)).getCount();
			if (inserted > 0) {
				container.removeItem(slot, inserted);
				container.setChanged();
				moved += inserted;
			}
		}
		return moved;
	}
}
