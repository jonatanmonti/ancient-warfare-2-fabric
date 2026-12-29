package io.github.steaf23.ancientwarfare.automation.warehouse;

import io.github.steaf23.ancientwarfare.core.menu.BlockEntityMenuProvider;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ScreenData;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;

import java.util.Map;

/**
 * Where a warehouse keeps its items. With filters it only takes those items, and gets them before the storages without filters.
 */
public class WarehouseStorageBlockEntity extends WarehousePartBlockEntity implements BlockEntityMenuProvider, FilterHolder, ItemSource {

	public static final int FILTER_COUNT = 9;

	private ItemStorage storage;
	private final Filters filters = new Filters(FILTER_COUNT);
	private int changes = 0;

	public WarehouseStorageBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.WAREHOUSE_STORAGE, pos, state);
		storage = new ItemStorage(getCapacity(state));
	}

	private static int getCapacity(BlockState state) {
		return state.getBlock() instanceof WarehouseStorageBlock block ? block.getCapacity() : 0;
	}

	public boolean isFiltered() {
		return !filters.isEmpty();
	}

	/** Whether new items of this kind can go in here, when there is room. */
	public boolean accepts(ItemStack stack) {
		return !isFiltered() || filters.find(stack) >= 0;
	}

	public boolean contains(ItemKey item) {
		return storage.count(item) > 0;
	}

	public int getRoom() {
		return storage.getRoom();
	}

	public int insert(ItemKey item, int amount) {
		int inserted = storage.insert(item, amount);
		if (inserted > 0) {
			onChanged();
		}
		return inserted;
	}

	@Override
	public int extract(ItemKey item, int amount) {
		int extracted = storage.extract(item, amount);
		if (extracted > 0) {
			onChanged();
		}
		return extracted;
	}

	private void onChanged() {
		changes++;
		setChanged();
		notifyWarehouse();
	}

	@Override
	public ItemStack insert(ItemStack stack) {
		return stack.copyWithCount(stack.getCount() - (accepts(stack) ? insert(ItemKey.of(stack), stack.getCount()) : 0));
	}

	@Override
	public Map<ItemKey, Integer> getContents() {
		return storage.getItems();
	}

	@Override
	public int getCapacity() {
		return storage.getCapacity();
	}

	@Override
	public int getChanges() {
		return changes;
	}

	@Override
	public Filters getFilters() {
		return filters;
	}

	@Override
	public void onFiltersChanged() {
		onChanged();
	}

	@Override
	public boolean stillValid(Player player) {
		return net.minecraft.world.Container.stillValidBlockEntity(this, player);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null) {
			for (ItemStack stack : storage.toStacks()) {
				Block.popResource(level, pos, stack);
			}
			storage = new ItemStorage(0);
		}
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable(getBlockState().getBlock().getDescriptionId());
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new WarehouseStorageMenu(containerId, inventory, this);
	}

	@Override
	public BlockEntityScreenData getScreenOpeningData(ServerPlayer player) {
		return new BlockEntityScreenData(this, new ScreenData());
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		storage = input.read("storage", ItemStorage.codec(getCapacity(getBlockState()))).orElseGet(() -> new ItemStorage(getCapacity(getBlockState())));
		filters.load(input);
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		output.store("storage", ItemStorage.codec(getCapacity(getBlockState())), storage);
		filters.save(output);
	}
}
