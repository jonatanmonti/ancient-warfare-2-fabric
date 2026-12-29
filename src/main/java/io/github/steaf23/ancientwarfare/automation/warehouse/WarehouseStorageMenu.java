package io.github.steaf23.ancientwarfare.automation.warehouse;

import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

public class WarehouseStorageMenu extends StoredItemsMenu {

	// Client ctor
	public WarehouseStorageMenu(int containerId, Inventory playerInv, BlockEntityScreenData screenData) {
		this(containerId, playerInv, (WarehouseStorageBlockEntity) null);
	}

	public WarehouseStorageMenu(int containerId, Inventory playerInv, @Nullable WarehouseStorageBlockEntity storage) {
		super(AWContainerMenus.WAREHOUSE_STORAGE, containerId, playerInv, storage, storage);
		addPlayerSlots(playerInv, 8, 158);
		addFilterSlots(WarehouseStorageBlockEntity.FILTER_COUNT, 8, 126, 18, 0);
	}
}
