package io.github.steaf23.ancientwarfare.automation.warehouse;

import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.sync.DataApplier;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import io.github.steaf23.ancientwarfare.worksite.menu.WorksiteMenu;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import org.jspecify.annotations.Nullable;

public class WarehouseMenu extends StoredItemsMenu {

	public static final int BUTTON_SORT_TYPE = 0;
	public static final int BUTTON_SORT_ORDER = 1;

	private final WarehouseBlockEntity warehouse;
	/** The energy, the sort type and the sort order. */
	private final ContainerData data;

	// Client ctor
	public WarehouseMenu(int containerId, Inventory playerInv, BlockEntityScreenData screenData) {
		this(containerId, playerInv, (WarehouseBlockEntity) playerInv.player.level().getBlockEntity(screenData.getPos()), true);
	}

	public WarehouseMenu(int containerId, Inventory playerInv, WarehouseBlockEntity warehouse) {
		this(containerId, playerInv, warehouse, false);
	}

	private WarehouseMenu(int containerId, Inventory playerInv, WarehouseBlockEntity warehouse, boolean client) {
		super(AWContainerMenus.WAREHOUSE_CONTROL, containerId, playerInv, client ? null : warehouse, null);
		this.warehouse = warehouse;
		this.data = client ? new SimpleContainerData(3) : new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case 0 -> (int) warehouse.getEnergy();
					case 1 -> warehouse.getSortType().ordinal();
					default -> warehouse.isDescending() ? 1 : 0;
				};
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return 3;
			}
		};
		addPlayerSlots(playerInv, 8, 142);
		addDataSlots(data);
	}

	public WarehouseBlockEntity getWarehouse() {
		return warehouse;
	}

	public int getEnergy() {
		return data.get(0);
	}

	public WarehouseBlockEntity.SortType getSortType() {
		return WarehouseBlockEntity.SortType.values()[data.get(1)];
	}

	public boolean isDescending() {
		return data.get(2) != 0;
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		switch (id) {
			case BUTTON_SORT_TYPE -> warehouse.cycleSortType();
			case BUTTON_SORT_ORDER -> warehouse.toggleDescending();
			default -> {
				return false;
			}
		}
		return true;
	}

	@Override
	public @Nullable DataApplier<?, ?> getDataApplier(String key) {
		return key.equals(WorksiteMenu.BOUNDS) ? WorksiteMenu.boundsApplier(warehouse) : super.getDataApplier(key);
	}
}
