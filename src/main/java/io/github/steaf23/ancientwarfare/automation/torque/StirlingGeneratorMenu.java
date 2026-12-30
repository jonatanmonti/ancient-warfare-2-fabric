package io.github.steaf23.ancientwarfare.automation.torque;

import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import io.github.steaf23.ancientwarfare.core.menu.MenuHelper;
import io.github.steaf23.ancientwarfare.core.menu.sync.DataApplier;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

public class StirlingGeneratorMenu extends ExtendedContainerMenu {

	private static final int DATA_SIZE = 3;

	private final Container container;
	private final ContainerData data;

	// Client ctor
	public StirlingGeneratorMenu(int containerId, Inventory playerInv, BlockEntityScreenData screenData) {
		this(containerId, playerInv, new SimpleContainer(1), new SimpleContainerData(DATA_SIZE));
	}

	public StirlingGeneratorMenu(int containerId, Inventory playerInv, StirlingGeneratorBlockEntity generator) {
		this(containerId, playerInv, generator, new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case 0 -> generator.getBurnTime();
					case 1 -> generator.getTotalBurnTime();
					default -> (int) generator.getTotalEnergy();
				};
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return DATA_SIZE;
			}
		});
	}

	private StirlingGeneratorMenu(int containerId, Inventory playerInv, Container container, ContainerData data) {
		super(AWContainerMenus.STIRLING_GENERATOR, containerId, playerInv);
		this.container = container;
		this.data = data;
		addSlot(new Slot(container, 0, 80, 40, Slot.Section.FUEL) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return StirlingGeneratorBlockEntity.isFuel(stack);
			}
		});
		addStandardInventorySlots(playerInv, 8, 72);
		addDataSlots(data);
	}

	/** How much of the fuel is left, from 0 to 1. */
	public float getFuelLeft() {
		return data.get(1) == 0 ? 0 : (float) data.get(0) / data.get(1);
	}

	public int getEnergy() {
		return data.get(2);
	}

	@Override
	public @Nullable DataApplier<?, ?> getDataApplier(String key) {
		return null;
	}

	@Override
	public @NotNull ItemStack quickMoveStack(Player player, int index) {
		return MenuHelper.quickMove(slots.get(index), index, 1, slots.size(), this::moveItemStackTo, false);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}
}
