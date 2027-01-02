package io.github.steaf23.ancientwarfare.automation.warehouse;

import io.github.steaf23.ancientwarfare.core.util.OwnedBlockEntity;
import net.minecraft.core.HolderGetter;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityMenuProvider;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ScreenData;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedArea;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;

import java.util.Arrays;

/**
 * Shows how many of a few kinds of items there are in the warehouse that it hangs in, or on.
 */
public class StockViewerBlockEntity extends WarehousePartBlockEntity implements BlockEntityMenuProvider, FilterHolder, OwnedBlockEntity {

	public static final int FILTER_COUNT = 4;
	private static final int UPDATE_TIME = 10;

	protected final Filters filters = new Filters(FILTER_COUNT);
	private int[] counts = new int[FILTER_COUNT];

	public StockViewerBlockEntity(BlockPos pos, BlockState state) {
		this(AWBlockEntities.WAREHOUSE_STOCK_VIEWER, pos, state);
	}

	protected StockViewerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public boolean fitsIn(BoundedArea area) {
		// On the outside of a wall is good too.
		return super.fitsIn(new BoundedArea(area.min().offset(-1, 0, -1), area.max().offset(1, 0, 1)));
	}

	@Override
	public boolean isLocked() {
		return true;
	}

	public int getCount(int filter) {
		return counts[filter];
	}

	void serverTick(ServerLevel level) {
		if ((level.getGameTime() + getBlockPos().asLong()) % UPDATE_TIME == 0) {
			updateCounts(level);
		}
	}

	protected void updateCounts(ServerLevel level) {
		WarehouseBlockEntity warehouse = getWarehouse();
		int[] current = new int[FILTER_COUNT];
		for (int i = 0; i < FILTER_COUNT && warehouse != null; i++) {
			current[i] = filters.getStack(i).isEmpty() ? 0 : warehouse.count(ItemKey.of(filters.getStack(i)));
		}
		if (!Arrays.equals(current, counts)) {
			counts = current;
			sync();
		}
	}

	protected void sync() {
		setChanged();
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public Filters getFilters() {
		return filters;
	}

	@Override
	public void onFiltersChanged() {
		if (level instanceof ServerLevel serverLevel) {
			updateCounts(serverLevel);
			sync();
		}
	}

	public boolean stillValid(Player player) {
		return Container.stillValidBlockEntity(this, player);
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable(getBlockState().getBlock().getDescriptionId());
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new StockSignMenu(containerId, inventory, this);
	}

	@Override
	public BlockEntityScreenData getScreenOpeningData(ServerPlayer player) {
		return new BlockEntityScreenData(this, new ScreenData());
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		filters.load(input);
		counts = input.getIntArray("counts").filter(saved -> saved.length == FILTER_COUNT).orElseGet(() -> new int[FILTER_COUNT]);
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		filters.save(output);
		output.putIntArray("counts", counts);
	}
}
