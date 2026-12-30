package io.github.steaf23.ancientwarfare.automation.warehouse;

import io.github.steaf23.ancientwarfare.core.crafting.RecipeOptions;
import net.minecraft.resources.Identifier;
import io.github.steaf23.ancientwarfare.core.crafting.CraftingStation;
import io.github.steaf23.ancientwarfare.core.crafting.EngineeringStationBlockEntity;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityMenuProvider;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ScreenData;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.core.research.PlayerResearch;
import io.github.steaf23.ancientwarfare.core.research.ResearchBook;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A crafting table on top of a warehouse, that takes the ingredients from it.
 */
public class WarehouseCraftingBlockEntity extends BaseContainerBlockEntity implements BlockEntityMenuProvider, CraftingStation {

	/** The ingredients and the research book. */
	public static final int SIZE = EngineeringStationBlockEntity.BOOK_SLOT + 1;

	private NonNullList<ItemStack> stacks = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private int changes = 0;
	private @Nullable Identifier chosenRecipe;
	/** What was in the warehouse when the last recipe was found. */
	private List<ItemKey> stock = List.of();

	public WarehouseCraftingBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.WAREHOUSE_CRAFTING, pos, state);
	}

	private @Nullable WarehouseBlockEntity getWarehouse() {
		return level != null && level.getBlockEntity(getBlockPos().below()) instanceof WarehouseBlockEntity warehouse ? warehouse : null;
	}

	@Override
	public int getChanges() {
		WarehouseBlockEntity warehouse = getWarehouse();
		return 31 * changes + (warehouse == null ? 0 : 1 + warehouse.getChanges());
	}

	@Override
	public PlayerResearch getResearch(ServerLevel level) {
		return EngineeringStationBlockEntity.getResearch(level, stacks.get(EngineeringStationBlockEntity.BOOK_SLOT));
	}

	@Override
	public RecipeOptions findOptions(ServerLevel level) {
		WarehouseBlockEntity warehouse = getWarehouse();
		List<ItemStack> all = new ArrayList<>(stacks);
		stock = warehouse == null ? List.of() : List.copyOf(warehouse.getContents().keySet());
		for (ItemKey item : stock) {
			all.add(item.toStack(warehouse.count(item)));
		}
		return EngineeringStationBlockEntity.findOptions(level, all, getResearch(level), true).affordable();
	}

	@Override
	public @Nullable Identifier getChosenRecipe() {
		return chosenRecipe;
	}

	@Override
	public void setChosenRecipe(@Nullable Identifier recipe) {
		chosenRecipe = recipe;
		setChanged();
	}

	@Override
	public void consume(EngineeringStationBlockEntity.Craft craft, Player player) {
		WarehouseBlockEntity warehouse = getWarehouse();
		int[] taken = craft.taken();
		for (int slot = 0; slot < taken.length; slot++) {
			if (taken[slot] > 0 && slot < SIZE) {
				removeItem(slot, taken[slot]);
			} else if (taken[slot] > 0 && warehouse != null) {
				warehouse.extract(stock.get(slot - SIZE), taken[slot]);
			}
		}
		for (ItemStack remainder : craft.remainders()) {
			ItemStack left = warehouse == null ? remainder.copy() : warehouse.insert(remainder);
			if (!left.isEmpty()) {
				player.getInventory().placeItemBackInInventory(left, Prediction.SERVER_ONLY);
			}
		}
		setChanged();
	}

	@Override
	public void setChanged() {
		super.setChanged();
		changes++;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot != EngineeringStationBlockEntity.BOOK_SLOT || ResearchBook.getResearcher(stack) != null;
	}

	@Override
	public @NonNull BlockEntityScreenData getScreenOpeningData(@NonNull ServerPlayer player) {
		return new BlockEntityScreenData(this, new ScreenData());
	}

	@Override
	protected @NonNull AbstractContainerMenu createMenu(int containerId, @NonNull Inventory inventory) {
		return new WarehouseCraftingMenu(containerId, inventory, this);
	}

	@Override
	protected @NonNull Component getDefaultName() {
		return Component.translatable(getBlockState().getBlock().getDescriptionId());
	}

	@Override
	protected @NonNull NonNullList<ItemStack> getItems() {
		return stacks;
	}

	@Override
	protected void setItems(@NonNull NonNullList<ItemStack> items) {
		stacks = items;
	}

	@Override
	public int getContainerSize() {
		return SIZE;
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, stacks);
		output.storeNullable("recipe", Identifier.CODEC, chosenRecipe);
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		stacks = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, stacks);
		chosenRecipe = input.read("recipe", Identifier.CODEC).orElse(null);
	}
}
