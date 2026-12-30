package io.github.steaf23.ancientwarfare.vehicle;

import io.github.steaf23.ancientwarfare.core.menu.sync.DataApplier;
import io.github.steaf23.ancientwarfare.core.menu.EntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import io.github.steaf23.ancientwarfare.core.menu.MenuHelper;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;

/** What is in a vehicle. Of the storage only some rows are there at a time, the buttons scroll them. */
public class VehicleMenu extends ExtendedContainerMenu {
	public static final int PACK_BUTTON = 0;
	/** The buttons after this one scroll the storage to a row. */
	private static final int SCROLL_BUTTON = 1;
	public static final int COLUMNS = 9;
	public static final int STORAGE_ROWS = 3;
	public static final int SECTION_Y = 32;
	public static final int STORAGE_Y = 84;
	public static final int[] SECTION_X = {8, 66, 124};

	private final WarVehicle vehicle;
	private final int vehicleSlots;
	private final ContainerData scroll = new SimpleContainerData(1);

	public VehicleMenu(int containerId, Inventory inventory, EntityScreenData data) {
		this(containerId, inventory, (WarVehicle) inventory.player.level().getEntity(data.getUniqueId()));
	}

	public VehicleMenu(int containerId, Inventory inventory, WarVehicle vehicle) {
		super(AWContainerMenus.VEHICLE, containerId, inventory);
		this.vehicle = vehicle;
		VehicleType type = vehicle.vehicleType();
		if (type.weapon.usesAmmo()) {
			addSection(vehicle.ammoItems(), VehicleType.AMMO_SLOTS, SECTION_X[0], stack -> stack.getItem() instanceof VehicleItems.AmmoItem item && item.ammo.isFor(type.weapon), 64);
		}
		addSection(vehicle.upgradeItems(), type.upgradeSlots, SECTION_X[1], stack -> stack.getItem() instanceof VehicleItems.UpgradeItem item && type.accepts(item.upgrade), 1);
		addSection(vehicle.armorItems(), type.armorSlots, SECTION_X[2], stack -> stack.getItem() instanceof VehicleItems.ArmorItem, 1);
		int storageRows = hasStorage() ? STORAGE_ROWS : 0;
		for (int i = 0; i < storageRows * COLUMNS; i++) {
			addSlot(new StorageSlot(vehicle.storageItems(), i, 8 + i % COLUMNS * 18, STORAGE_Y + i / COLUMNS * 18));
		}
		vehicleSlots = slots.size();
		addStandardInventorySlots(inventory, 8, playerInventoryY());
		addDataSlots(scroll);
	}

	private void addSection(Container container, int size, int x, Predicate<ItemStack> allowed, int maxStack) {
		for (int i = 0; i < size; i++) {
			addSlot(new Slot(container, i, x + i % 3 * 18, SECTION_Y + i / 3 * 18, Slot.Section.CONTAINER) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return allowed.test(stack);
				}

				@Override
				public int getMaxStackSize() {
					return maxStack;
				}
			});
		}
	}

	/** Shows another slot of the storage after scrolling. */
	private class StorageSlot extends Slot {
		private StorageSlot(Container container, int index, int x, int y) {
			super(container, index, x, y, Section.CONTAINER);
		}

		private int row() {
			return scroll.get(0) * COLUMNS + getContainerSlot();
		}

		@Override
		public ItemStack getItem() {
			return container.getItem(row());
		}

		@Override
		public void set(ItemStack stack) {
			container.setItem(row(), stack);
			setChanged();
		}

		@Override
		public ItemStack remove(int amount) {
			return container.removeItem(row(), amount);
		}
	}

	public WarVehicle getVehicle() {
		return vehicle;
	}

	public boolean hasStorage() {
		return vehicle.vehicleType().storageSlots > 0;
	}

	public int playerInventoryY() {
		return hasStorage() ? STORAGE_Y + STORAGE_ROWS * 18 + 14 : STORAGE_Y;
	}

	public int scrolledRow() {
		return scroll.get(0);
	}

	public int maxScroll() {
		return Math.max(0, vehicle.vehicleType().storageSlots / COLUMNS - STORAGE_ROWS);
	}

	/** The button to scroll to a row. */
	public static int scrollButton(int row) {
		return SCROLL_BUTTON + row;
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (button == PACK_BUTTON) {
			if (!vehicle.level().isClientSide()) {
				if (player instanceof ServerPlayer serverPlayer) {
					serverPlayer.closeContainer();
				}
				vehicle.pack();
			}
			return true;
		}
		int row = button - SCROLL_BUTTON;
		if (row < 0 || row > maxScroll()) {
			return false;
		}
		scroll.set(0, row);
		return true;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return MenuHelper.quickMove(slots.get(index), index, vehicleSlots, slots.size(), this::moveItemStackTo, false);
	}

	@Override
	public boolean stillValid(Player player) {
		return vehicle.isUsableBy(player);
	}

	@Override
	public @Nullable DataApplier<? extends ExtendedContainerMenu, ?> getDataApplier(String name) {
		return null;
	}
}
