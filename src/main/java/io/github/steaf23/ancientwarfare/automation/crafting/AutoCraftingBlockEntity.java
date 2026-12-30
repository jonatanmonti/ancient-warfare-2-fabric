package io.github.steaf23.ancientwarfare.automation.crafting;

import io.github.steaf23.ancientwarfare.core.crafting.RecipeOptions;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.resources.Identifier;
import io.github.steaf23.ancientwarfare.core.crafting.EngineeringStationBlockEntity;
import io.github.steaf23.ancientwarfare.core.crafting.EngineeringStationBlockEntity.Craft;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.core.research.ResearchBook;
import io.github.steaf23.ancientwarfare.core.util.SidedContainer;
import io.github.steaf23.ancientwarfare.worksite.core.AbstractWorksiteBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.core.WorksiteUpgrade;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Crafts the same recipe over and over, as long as it has energy and ingredients. The items that show the recipe are never used up.
 */
public class AutoCraftingBlockEntity extends AbstractWorksiteBlockEntity {

	public static final int MATRIX_SIZE = EngineeringStationBlockEntity.MATRIX_SIZE;
	public static final int BOOK_SLOT = EngineeringStationBlockEntity.BOOK_SLOT;
	public static final int FIRST_STORAGE_SLOT = EngineeringStationBlockEntity.FIRST_STORAGE_SLOT;
	public static final int FIRST_OUTPUT_SLOT = EngineeringStationBlockEntity.SIZE;
	public static final int SIZE = FIRST_OUTPUT_SLOT + 9;

	private static final int[] STORAGE_SLOTS = IntStream.range(FIRST_STORAGE_SLOT, FIRST_OUTPUT_SLOT).toArray();
	private static final int[] OUTPUT_SLOTS = IntStream.range(FIRST_OUTPUT_SLOT, SIZE).toArray();

	private @Nullable Identifier chosenRecipe;

	public AutoCraftingBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.AUTO_CRAFTING, pos, state, SIZE);
	}

	@Override
	public WorkType getWorkType() {
		return WorkType.CRAFTING;
	}

	@Override
	public Set<? extends WorksiteUpgrade> possibleUpgrades() {
		return Set.of();
	}

	@Override
	protected @Nullable Action nextAction(ServerLevel level) {
		return getItems().subList(0, MATRIX_SIZE).stream().allMatch(ItemStack::isEmpty) ? null : new Action(1, () -> craft(level));
	}

	private Optional<Craft> findCraft(ServerLevel level) {
		// When there is not enough for the chosen recipe it waits, it does not make something else.
		return EngineeringStationBlockEntity.findOptions(level, getItems(), EngineeringStationBlockEntity.getResearch(level, getItem(BOOK_SLOT)), false).craft(chosenRecipe);
	}

	/** What the recipe can be, no matter if there is enough of everything. */
	public RecipeOptions getOptions(ServerLevel level) {
		List<ItemStack> stacks = new ArrayList<>(getItems().subList(0, MATRIX_SIZE + 1));
		// As if the storage had plenty of all of them, for recipes that need several of the same.
		for (int slot = 0; slot < MATRIX_SIZE; slot++) {
			stacks.add(stacks.get(slot).isEmpty() ? ItemStack.EMPTY : stacks.get(slot).copyWithCount(9999));
		}
		return EngineeringStationBlockEntity.findOptions(level, stacks, EngineeringStationBlockEntity.getResearch(level, getItem(BOOK_SLOT)), false);
	}

	public @Nullable Identifier getChosenRecipe() {
		return chosenRecipe;
	}

	public void setChosenRecipe(@Nullable Identifier recipe) {
		chosenRecipe = recipe;
		setChanged();
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		chosenRecipe = input.read("recipe", Identifier.CODEC).orElse(null);
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable("recipe", Identifier.CODEC, chosenRecipe);
	}

	private boolean craft(ServerLevel level) {
		Optional<Craft> craft = findCraft(level);
		SidedContainer output = new SidedContainer(this, Direction.DOWN);
		if (craft.isEmpty() || output.getRoomFor(craft.get().result()) < craft.get().result().getCount()) {
			return false;
		}
		int[] taken = craft.get().taken();
		for (int slot : STORAGE_SLOTS) {
			if (taken[slot] > 0) {
				removeItem(slot, taken[slot]);
			}
		}
		add(level, OUTPUT_SLOTS, craft.get().result());
		for (ItemStack remainder : craft.get().remainders()) {
			// What is needed again goes back to the ingredients, such as a bucket for milk.
			boolean reusable = getItems().subList(0, MATRIX_SIZE).stream().anyMatch(stack -> ItemStack.isSameItem(stack, remainder));
			add(level, reusable ? STORAGE_SLOTS : OUTPUT_SLOTS, remainder);
		}
		return true;
	}

	private void add(ServerLevel level, int[] slots, ItemStack stack) {
		ItemStack rest = stack.copy();
		for (boolean empty : new boolean[]{false, true}) {
			for (int slot : slots) {
				ItemStack present = getItem(slot);
				if (rest.isEmpty() || present.isEmpty() != empty || !empty && !ItemStack.isSameItemSameComponents(present, rest)) {
					continue;
				}
				int moved = Math.min(rest.getCount(), getMaxStackSize(rest) - present.getCount());
				if (moved > 0) {
					setItem(slot, rest.copyWithCount(present.getCount() + moved));
					rest.shrink(moved);
				}
			}
		}
		if (!rest.isEmpty()) {
			Block.popResource(level, getBlockPos().above(), rest);
		}
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot != BOOK_SLOT || ResearchBook.getResearcher(stack) != null;
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return side == Direction.DOWN ? OUTPUT_SLOTS : STORAGE_SLOTS;
	}

	@Override
	protected @NonNull AbstractContainerMenu createMenu(int containerId, @NonNull Inventory inventory) {
		return new AutoCraftingMenu(containerId, inventory, this);
	}
}
