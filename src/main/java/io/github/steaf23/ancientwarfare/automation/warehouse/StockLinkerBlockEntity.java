package io.github.steaf23.ancientwarfare.automation.warehouse;

import com.mojang.serialization.Codec;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedArea;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * Compares the contents of a warehouse, that can be far away, with its filters.
 */
public class StockLinkerBlockEntity extends StockViewerBlockEntity {

	public enum Comparison {
		EQUAL("="), MORE(">"), LESS("<"), AT_LEAST(">="), AT_MOST("<=");

		private final String symbol;

		Comparison(String symbol) {
			this.symbol = symbol;
		}

		public String symbol() {
			return symbol;
		}

		boolean test(int count, int amount) {
			return switch (this) {
				case EQUAL -> count == amount;
				case MORE -> count > amount;
				case LESS -> count < amount;
				case AT_LEAST -> count >= amount;
				case AT_MOST -> count <= amount;
			};
		}
	}

	private final Comparison[] comparisons = new Comparison[FILTER_COUNT];
	private @Nullable GlobalPos linked;

	public StockLinkerBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.WAREHOUSE_STOCK_LINKER, pos, state);
		Arrays.fill(comparisons, Comparison.EQUAL);
	}

	@Override
	public boolean fitsIn(BoundedArea area) {
		// Only belongs to the warehouse that it is linked to.
		return false;
	}

	@Override
	public @Nullable WarehouseBlockEntity getWarehouse() {
		return level != null && linked != null && level.dimension() == linked.dimension() && level.isLoaded(linked.pos())
				&& level.getBlockEntity(linked.pos()) instanceof WarehouseBlockEntity warehouse ? warehouse : null;
	}

	@Override
	protected void updateCounts(ServerLevel level) {
		// Keeps what it knows about a warehouse that is not loaded.
		if (linked == null || level.dimension() != linked.dimension() || level.isLoaded(linked.pos())) {
			super.updateCounts(level);
		}
		boolean lit = false;
		for (int i = 0; i < FILTER_COUNT && linked != null; i++) {
			lit |= !filters.getStack(i).isEmpty() && comparisons[i].test(getCount(i), filters.getAmount(i));
		}
		BlockState state = getBlockState();
		if (state.getValue(StockLinkerBlock.LIT) != lit) {
			level.setBlockAndUpdate(getBlockPos(), state.setValue(StockLinkerBlock.LIT, lit));
			StockLinkerBlock.updateNeighbors(level, getBlockPos(), state);
		}
	}

	public Comparison getComparison(int filter) {
		return comparisons[filter];
	}

	public void cycleComparison(int filter, boolean back) {
		comparisons[filter] = Comparison.values()[Math.floorMod(comparisons[filter].ordinal() + (back ? -1 : 1), Comparison.values().length)];
		onFiltersChanged();
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter components) {
		super.applyImplicitComponents(components);
		linked = components.get(AWComponents.LINKED_WAREHOUSE);
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		components.set(AWComponents.LINKED_WAREHOUSE, linked);
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		linked = input.read("warehouse", GlobalPos.CODEC).orElse(null);
		List<Integer> saved = input.read("comparisons", Codec.INT.listOf()).orElse(List.of());
		for (int i = 0; i < FILTER_COUNT; i++) {
			comparisons[i] = Comparison.values()[i < saved.size() ? Math.floorMod(saved.get(i), Comparison.values().length) : 0];
		}
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable("warehouse", GlobalPos.CODEC, linked);
		output.store("comparisons", Codec.INT.listOf(), Arrays.stream(comparisons).map(Enum::ordinal).toList());
	}
}
