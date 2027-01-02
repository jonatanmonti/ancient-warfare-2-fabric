package io.github.steaf23.ancientwarfare.core.crafting;

import io.github.steaf23.ancientwarfare.core.AWConfig;
import net.minecraft.resources.Identifier;
import java.util.Comparator;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityMenuProvider;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ScreenData;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.core.research.CountedIngredient;
import io.github.steaf23.ancientwarfare.core.research.PlayerResearch;
import io.github.steaf23.ancientwarfare.core.research.ResearchBook;
import io.github.steaf23.ancientwarfare.core.research.ResearchData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.Prediction;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/**
 * A crafting table that keeps its items, takes ingredients from its own storage first, and knows the recipes that the owner of its
 * research book unlocked.
 */
public class EngineeringStationBlockEntity extends BaseContainerBlockEntity implements BlockEntityMenuProvider, WorldlyContainer, CraftingStation {

	public static final int GRID_SIZE = 3;
	public static final int MATRIX_SIZE = GRID_SIZE * GRID_SIZE;
	public static final int BOOK_SLOT = MATRIX_SIZE;
	public static final int FIRST_STORAGE_SLOT = BOOK_SLOT + 1;
	public static final int SIZE = FIRST_STORAGE_SLOT + 18;

	private static final int[] STORAGE_SLOTS = IntStream.range(FIRST_STORAGE_SLOT, SIZE).toArray();

	private NonNullList<ItemStack> stacks = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private int changes = 0;
	private @Nullable Identifier chosenRecipe;

	public EngineeringStationBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.ENGINEERING_STATION, pos, state);
	}

	/**
	 * What can be crafted right now.
	 *
	 * @param taken how many items of every slot of this block entity the recipe uses.
	 */
	public record Craft(ItemStack result, int[] taken, List<ItemStack> remainders) {
	}

	/** Goes up with every change to the items, so menus know when to look for a recipe again. */
	@Override
	public int getChanges() {
		return changes;
	}

	@Override
	public PlayerResearch getResearch(ServerLevel level) {
		return getResearch(level, stacks.get(BOOK_SLOT));
	}

	public static PlayerResearch getResearch(ServerLevel level, ItemStack book) {
		NameAndId researcher = ResearchBook.getResearcher(book);
		return researcher == null ? PlayerResearch.EMPTY : ResearchData.get(level.getServer()).of(researcher.id());
	}

	@Override
	public RecipeOptions findOptions(ServerLevel level) {
		return findOptions(level, stacks, getResearch(level), true).affordable();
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

	/**
	 * @param stacks the ingredients, the research book and the storage, in the same order as in this block.
	 * @param useMatrix whether the ingredients themselves can be used too, or only show what to take from the storage.
	 */
	public static RecipeOptions findOptions(ServerLevel level, List<ItemStack> stacks, PlayerResearch research, boolean useMatrix) {
		CraftingInput.Positioned positioned = CraftingInput.ofPositioned(GRID_SIZE, GRID_SIZE, stacks.subList(0, MATRIX_SIZE));
		CraftingInput input = positioned.input();
		if (input.isEmpty()) {
			return new RecipeOptions(List.of());
		}

		List<RecipeOptions.Option> options = new ArrayList<>();
		if (!AWConfig.useResearch || !research.completed().isEmpty()) {
			for (RecipeHolder<?> holder : level.recipeAccess().getRecipes()) {
				if (holder.value() instanceof ResearchRecipe recipe && (!AWConfig.useResearch || research.hasCompleted(recipe.research()))) {
					recipe.match(input).ifPresent(match -> options.add(prepare(holder.id().identifier(), stacks, useMatrix, recipe.assemble(input), positioned, match, null)));
				}
			}
		}
		level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level)
				.ifPresent(holder -> options.add(prepare(holder.id().identifier(), stacks, useMatrix, holder.value().assemble(input), positioned, null, holder.value())));
		options.sort(Comparator.comparingInt(RecipeOptions.Option::needed).thenComparing(RecipeOptions.Option::recipe));
		return new RecipeOptions(List.copyOf(options));
	}

	/**
	 * Decides which slots pay for the recipe: the storage first, then the slot of the matrix itself.
	 *
	 * @param match what every slot of the input needs, or null when each of them needs one item of its own kind.
	 */
	private static RecipeOptions.Option prepare(Identifier id, List<ItemStack> stacks, boolean useMatrix, ItemStack result, CraftingInput.Positioned positioned, @Nullable List<Optional<CountedIngredient>> match, @Nullable CraftingRecipe vanilla) {
		CraftingInput input = positioned.input();
		int[] taken = new int[stacks.size()];
		int total = 0;
		boolean paidByGrid = true;
		boolean enough = !result.isEmpty();
		for (int i = 0; i < input.size(); i++) {
			ItemStack template = input.getItem(i);
			if (template.isEmpty()) {
				continue;
			}
			Predicate<ItemStack> test = stack -> ItemStack.isSameItemSameComponents(stack, template);
			int needed = 1;
			if (match != null) {
				CountedIngredient ingredient = match.get(i).orElseThrow();
				test = ingredient::test;
				needed = ingredient.count();
			}
			total += needed;
			paidByGrid &= template.getCount() >= needed;
			for (int slot = FIRST_STORAGE_SLOT; slot < stacks.size(); slot++) {
				needed -= take(stacks, taken, slot, needed, test);
			}
			if (useMatrix) {
				int matrixSlot = (positioned.top() + i / input.width()) * GRID_SIZE + positioned.left() + i % input.width();
				needed -= take(stacks, taken, matrixSlot, needed, test);
			}
			enough &= needed <= 0;
		}
		if (!enough) {
			return new RecipeOptions.Option(id, total, paidByGrid, Optional.empty());
		}
		List<ItemStack> remainders = vanilla != null ? vanilla.getRemainingItems(input) : CraftingRecipe.defaultCraftingReminder(input);
		return new RecipeOptions.Option(id, total, paidByGrid, Optional.of(new Craft(result, taken, remainders.stream().filter(stack -> !stack.isEmpty()).toList())));
	}

	private static int take(List<ItemStack> stacks, int[] taken, int slot, int needed, Predicate<ItemStack> test) {
		ItemStack stack = stacks.get(slot);
		if (needed <= 0 || stack.isEmpty() || !test.test(stack)) {
			return 0;
		}
		int amount = Math.min(needed, stack.getCount() - taken[slot]);
		taken[slot] += amount;
		return amount;
	}

	/** Pays for a craft that was found since the last change to the items. */
	@Override
	public void consume(Craft craft, Player player) {
		for (int slot = 0; slot < SIZE; slot++) {
			if (craft.taken[slot] > 0) {
				removeItem(slot, craft.taken[slot]);
			}
		}
		for (ItemStack remainder : craft.remainders) {
			ItemStack left = remainder.copy();
			for (int slot : STORAGE_SLOTS) {
				if (stacks.get(slot).isEmpty()) {
					setItem(slot, left);
					left = ItemStack.EMPTY;
					break;
				}
			}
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
		return slot != BOOK_SLOT || ResearchBook.getResearcher(stack) != null;
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return STORAGE_SLOTS;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return slot >= FIRST_STORAGE_SLOT;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot >= FIRST_STORAGE_SLOT;
	}

	@Override
	public @NonNull BlockEntityScreenData getScreenOpeningData(@NonNull ServerPlayer player) {
		return new BlockEntityScreenData(this, new ScreenData());
	}

	@Override
	protected @NonNull AbstractContainerMenu createMenu(int containerId, @NonNull Inventory inventory) {
		return new EngineeringStationMenu(containerId, inventory, this);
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
