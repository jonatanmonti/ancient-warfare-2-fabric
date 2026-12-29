package io.github.steaf23.ancientwarfare.automation.warehouse;

import io.github.steaf23.ancientwarfare.core.menu.BlockEntityMenuProvider;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ImplementedContainer;
import io.github.steaf23.ancientwarfare.core.menu.ScreenData;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.core.util.SidedContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;

/**
 * The door of a warehouse. The warehouse keeps the amounts of its filters in here, and takes everything else out.
 */
public class WarehouseInterfaceBlockEntity extends WarehousePartBlockEntity implements ImplementedContainer, BlockEntityMenuProvider, FilterHolder {

	public static final int SIZE = 9;

	private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private final Filters filters = new Filters(SIZE);

	public WarehouseInterfaceBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.WAREHOUSE_INTERFACE, pos, state);
	}

	/** How many of the items in this slot don't belong here. */
	private int getSurplus(int slot) {
		ItemStack stack = getItem(slot);
		if (stack.isEmpty()) {
			return 0;
		}
		return Math.clamp(countLike(stack) - filters.getTotalAmount(stack), 0, stack.getCount());
	}

	/** How many items are missing for this filter. */
	private int getShortage(int filter) {
		ItemStack stack = filters.getStack(filter);
		// Several filters for the same item count as one.
		if (stack.isEmpty() || filters.find(stack) != filter) {
			return 0;
		}
		return Math.max(0, filters.getTotalAmount(stack) - countLike(stack));
	}

	private int countLike(ItemStack stack) {
		return SidedContainer.of(this).count(other -> ItemStack.isSameItemSameComponents(other, stack));
	}

	/** Whether the warehouse has to bring something, or take something away. */
	public boolean hasRequests(WarehouseBlockEntity warehouse) {
		for (int i = 0; i < SIZE; i++) {
			if (getSurplus(i) > 0 && warehouse.getRoomFor(getItem(i)) > 0 || getShortage(i) > 0 && warehouse.count(ItemKey.of(filters.getStack(i))) > 0) {
				return true;
			}
		}
		return false;
	}

	/** Takes one stack out of here. */
	public boolean empty(WarehouseBlockEntity warehouse) {
		for (int slot = 0; slot < SIZE; slot++) {
			int surplus = getSurplus(slot);
			if (surplus > 0) {
				int moved = surplus - warehouse.insert(getItem(slot).copyWithCount(surplus)).getCount();
				if (moved > 0) {
					removeItem(slot, moved);
					return true;
				}
			}
		}
		return false;
	}

	/** Brings one stack in here. */
	public boolean fill(WarehouseBlockEntity warehouse) {
		for (int filter = 0; filter < SIZE; filter++) {
			ItemStack stack = filters.getStack(filter);
			int wanted = Math.min(getShortage(filter), stack.getMaxStackSize());
			SidedContainer container = SidedContainer.of(this);
			wanted = wanted <= 0 ? 0 : Math.min(wanted, container.getRoomFor(stack));
			if (wanted > 0) {
				int taken = warehouse.extract(ItemKey.of(stack), wanted);
				if (taken > 0) {
					container.insert(stack.copyWithCount(taken));
					return true;
				}
			}
		}
		return false;
	}

	@Override
	public Filters getFilters() {
		return filters;
	}

	@Override
	public void onFiltersChanged() {
		setChanged();
	}

	@Override
	public NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	public void setChanged() {
		super.setChanged();
	}

	@Override
	public boolean stillValid(Player player) {
		return Container.stillValidBlockEntity(this, player);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null) {
			Containers.dropContents(level, pos, this);
		}
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable(getBlockState().getBlock().getDescriptionId());
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new WarehouseInterfaceMenu(containerId, inventory, this);
	}

	@Override
	public BlockEntityScreenData getScreenOpeningData(ServerPlayer player) {
		return new BlockEntityScreenData(this, new ScreenData());
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		items.clear();
		ContainerHelper.loadAllItems(input, items);
		filters.load(input);
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		filters.save(output);
	}
}
