package io.github.steaf23.ancientwarfare.automation.warehouse;

import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.MenuHelper;
import io.github.steaf23.ancientwarfare.core.menu.sync.DataApplier;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public class WarehouseInterfaceMenu extends FilterMenu {

	private static final int SIZE = WarehouseInterfaceBlockEntity.SIZE;

	private final Container container;

	// Client ctor
	public WarehouseInterfaceMenu(int containerId, Inventory playerInv, BlockEntityScreenData screenData) {
		this(containerId, playerInv, new SimpleContainer(SIZE), null);
	}

	public WarehouseInterfaceMenu(int containerId, Inventory playerInv, WarehouseInterfaceBlockEntity door) {
		this(containerId, playerInv, door, door);
	}

	private WarehouseInterfaceMenu(int containerId, Inventory playerInv, Container container, @Nullable FilterHolder holder) {
		super(AWContainerMenus.WAREHOUSE_INTERFACE, containerId, playerInv, holder, true);
		this.container = container;
		for (int i = 0; i < SIZE; i++) {
			addSlot(new Slot(container, i, 8 + i * 18, 61, Slot.Section.CONTAINER));
		}
		addStandardInventorySlots(playerInv, 8, 96);
		addFilterSlots(SIZE, 8, 29, 18, 0);
	}

	@Override
	public @Nullable DataApplier<?, ?> getDataApplier(String key) {
		return null;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return MenuHelper.quickMove(slots.get(index), index, SIZE, slots.size() - SIZE, this::moveItemStackTo, false);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}
}
