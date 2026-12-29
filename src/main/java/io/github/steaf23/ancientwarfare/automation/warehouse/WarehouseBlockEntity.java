package io.github.steaf23.ancientwarfare.automation.warehouse;

import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedArea;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedWorksiteBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.upgrade.StandardUpgrade;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages all the storages in its area as one big inventory, and does the work for the interfaces.
 */
public class WarehouseBlockEntity extends BoundedWorksiteBlockEntity implements ItemSource {

	private static final int MAX_WIDTH = 16;
	private static final int HEIGHT = 4;
	private static final int SEARCH_TIME = 20;
	private static final double ACTION_COST = 0.25;

	/** What the items are sorted by when a player looks at them. */
	public enum SortType implements StringRepresentable {
		NAME, QUANTITY, DAMAGE;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	private final List<WarehouseStorageBlockEntity> storages = new ArrayList<>();
	private final List<WarehouseInterfaceBlockEntity> interfaces = new ArrayList<>();
	private boolean needsSearch = true;
	private int changes = 0;
	private @Nullable Map<ItemKey, Integer> knownContents;

	private SortType sortType = SortType.NAME;
	private boolean descending = false;

	public WarehouseBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.WAREHOUSE_CONTROL, pos, state);
	}

	@Override
	public WorkType getWorkType() {
		return WorkType.CRAFTING;
	}

	@Override
	public int getMaxWidth() {
		return hasUpgrade(StandardUpgrade.SIZE_LARGE) ? MAX_WIDTH * 4 : hasUpgrade(StandardUpgrade.SIZE_MEDIUM) ? MAX_WIDTH * 2 : MAX_WIDTH;
	}

	@Override
	protected int getMinY() {
		return getBlockPos().getY();
	}

	@Override
	protected int getMaxY() {
		return getBlockPos().getY() + HEIGHT - 1;
	}

	// ---- The parts ----

	@Override
	protected void onBoundsChanged() {
		needsSearch = true;
		onContentsChanged();
	}

	/** Something in one of the parts changed. */
	void onContentsChanged() {
		changes++;
		knownContents = null;
	}

	@Override
	protected void updateWorksite(ServerLevel level) {
		if (level.getGameTime() % SEARCH_TIME == 0) {
			needsSearch = true;
		}
	}

	private void updateParts() {
		if (!needsSearch || !(level instanceof ServerLevel serverLevel)) {
			return;
		}
		needsSearch = false;
		List<WarehouseStorageBlockEntity> oldStorages = List.copyOf(storages);
		storages.clear();
		interfaces.clear();
		BoundedArea area = getBounds();
		// Signs are on the outside.
		BoundedArea around = new BoundedArea(area.min().offset(-1, 0, -1), area.max().offset(1, 0, 1));
		for (ChunkPos chunkPos : around.chunks()) {
			LevelChunk chunk = serverLevel.getChunkSource().getChunkNow(chunkPos.x(), chunkPos.z());
			if (chunk == null) {
				continue;
			}
			for (var blockEntity : List.copyOf(chunk.getBlockEntities().values())) {
				if (!(blockEntity instanceof WarehousePartBlockEntity part) || part.isRemoved() || !part.fitsIn(area)) {
					continue;
				}
				WarehouseBlockEntity owner = part.getWarehouse();
				if (owner != null && owner != this) {
					continue;
				}
				part.setWarehouse(this);
				if (part instanceof WarehouseStorageBlockEntity storage) {
					storages.add(storage);
				} else if (part instanceof WarehouseInterfaceBlockEntity door) {
					interfaces.add(door);
				}
			}
		}
		if (!oldStorages.equals(storages)) {
			onContentsChanged();
		}
	}

	private List<WarehouseStorageBlockEntity> getStorages() {
		updateParts();
		if (storages.removeIf(WarehouseStorageBlockEntity::isRemoved)) {
			onContentsChanged();
		}
		return storages;
	}

	private List<WarehouseInterfaceBlockEntity> getInterfaces() {
		updateParts();
		interfaces.removeIf(WarehouseInterfaceBlockEntity::isRemoved);
		return interfaces;
	}

	// ---- The items ----

	@Override
	public int getChanges() {
		getStorages();
		return changes;
	}

	@Override
	public Map<ItemKey, Integer> getContents() {
		List<WarehouseStorageBlockEntity> current = getStorages();
		if (knownContents == null) {
			Map<ItemKey, Integer> total = new LinkedHashMap<>();
			for (WarehouseStorageBlockEntity storage : current) {
				storage.getContents().forEach((item, count) -> total.merge(item, count, Integer::sum));
			}
			knownContents = total;
		}
		return knownContents;
	}

	@Override
	public int getCapacity() {
		return getStorages().stream().mapToInt(WarehouseStorageBlockEntity::getCapacity).sum();
	}

	public int count(ItemKey item) {
		return getContents().getOrDefault(item, 0);
	}

	public int getRoomFor(ItemStack stack) {
		return getStorages().stream().filter(storage -> storage.accepts(stack)).mapToInt(WarehouseStorageBlockEntity::getRoom).sum();
	}

	@Override
	public ItemStack insert(ItemStack stack) {
		ItemStack rest = stack.copy();
		ItemKey item = ItemKey.of(stack);
		for (boolean filtered : new boolean[]{true, false}) {
			for (WarehouseStorageBlockEntity storage : List.copyOf(getStorages())) {
				if (!rest.isEmpty() && storage.isFiltered() == filtered && storage.accepts(rest)) {
					rest.shrink(storage.insert(item, rest.getCount()));
				}
			}
		}
		return rest;
	}

	@Override
	public int extract(ItemKey item, int amount) {
		int left = amount;
		for (WarehouseStorageBlockEntity storage : List.copyOf(getStorages())) {
			if (left > 0) {
				left -= storage.extract(item, left);
			}
		}
		return amount - left;
	}

	// ---- The work ----

	@Override
	protected @Nullable Action nextAction(ServerLevel level) {
		return getInterfaces().stream().anyMatch(door -> door.hasRequests(this)) ? new Action(ACTION_COST, this::serveInterfaces) : null;
	}

	private boolean serveInterfaces() {
		List<WarehouseInterfaceBlockEntity> doors = List.copyOf(getInterfaces());
		return doors.stream().anyMatch(door -> door.empty(this)) || doors.stream().anyMatch(door -> door.fill(this));
	}

	// ---- Everything else ----

	public SortType getSortType() {
		return sortType;
	}

	public void cycleSortType() {
		sortType = SortType.values()[(sortType.ordinal() + 1) % SortType.values().length];
		setChanged();
	}

	public boolean isDescending() {
		return descending;
	}

	public void toggleDescending() {
		descending = !descending;
		setChanged();
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return new int[0];
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return false;
	}

	@Override
	protected @NonNull AbstractContainerMenu createMenu(int containerId, @NonNull Inventory inventory) {
		return new WarehouseMenu(containerId, inventory, this);
	}

	@Override
	public boolean stillValid(Player player) {
		return super.stillValid(player);
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		sortType = input.read("sort_type", StringRepresentable.fromEnum(SortType::values)).orElse(SortType.NAME);
		descending = input.getBooleanOr("descending", false);
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		output.store("sort_type", StringRepresentable.fromEnum(SortType::values), sortType);
		output.putBoolean("descending", descending);
	}
}
