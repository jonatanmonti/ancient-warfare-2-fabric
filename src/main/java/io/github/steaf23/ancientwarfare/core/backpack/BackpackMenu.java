package io.github.steaf23.ancientwarfare.core.backpack;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Looks like a chest to the client. The backpack itself can't be moved while it is open.
 */
public class BackpackMenu extends AbstractContainerMenu {

	private final ItemStack backpack;
	private final int size;

	public BackpackMenu(int id, Inventory inventory, ItemStack backpack, int rows) {
		super(switch (rows) {
			case 1 -> MenuType.GENERIC_9x1;
			case 2 -> MenuType.GENERIC_9x2;
			case 3 -> MenuType.GENERIC_9x3;
			default -> MenuType.GENERIC_9x4;
		}, id);
		this.backpack = backpack;
		size = rows * 9;
		BackpackContainer container = new BackpackContainer(backpack, rows);
		for (int slot = 0; slot < size; slot++) {
			addSlot(new Slot(container, slot, 8 + slot % 9 * 18, 18 + slot / 9 * 18, Slot.Section.CONTAINER) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return container.canPlaceItem(getContainerSlot(), stack);
				}
			});
		}
		addStandardInventorySlots(inventory, 8, 31 + rows * 18);
	}

	@Override
	public void clicked(int slot, int button, ContainerInput input, Player player) {
		boolean onBackpack = slot >= 0 && slot < slots.size() && slots.get(slot).getItem() == backpack;
		// The button is the number of the hotbar slot, or 40 for the off hand.
		boolean swapsBackpack = input == ContainerInput.SWAP && button >= 0 && player.getInventory().getItem(button) == backpack;
		if (onBackpack || swapsBackpack) {
			sendAllDataToRemote();
			return;
		}
		super.clicked(slot, button, input, player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		if (!(index < size ? moveItemStackTo(stack, size, slots.size(), true) : moveItemStackTo(stack, 0, size, false))) {
			return ItemStack.EMPTY;
		}
		slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
		return original;
	}

	@Override
	public boolean stillValid(Player player) {
		return !backpack.isEmpty() && (player.getMainHandItem() == backpack || player.getOffhandItem() == backpack);
	}
}
