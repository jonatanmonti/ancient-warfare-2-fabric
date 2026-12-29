package io.github.steaf23.ancientwarfare.automation.warehouse;

import io.github.steaf23.ancientwarfare.core.crafting.EngineeringStationMenu;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;

public class WarehouseCraftingMenu extends EngineeringStationMenu {

	// Client ctor
	public WarehouseCraftingMenu(int containerId, Inventory playerInv, BlockEntityScreenData screenData) {
		super(AWContainerMenus.WAREHOUSE_CRAFTING, containerId, playerInv, new SimpleContainer(WarehouseCraftingBlockEntity.SIZE), null, 0);
	}

	public WarehouseCraftingMenu(int containerId, Inventory playerInv, WarehouseCraftingBlockEntity table) {
		super(AWContainerMenus.WAREHOUSE_CRAFTING, containerId, playerInv, table, table, 0);
	}
}
