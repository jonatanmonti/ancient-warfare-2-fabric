package io.github.steaf23.ancientwarfare.automation.crafting;

import io.github.steaf23.ancientwarfare.core.crafting.EngineeringStationMenu;
import io.github.steaf23.ancientwarfare.core.crafting.RecipeOptions;
import java.util.Objects;
import net.minecraft.resources.Identifier;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import io.github.steaf23.ancientwarfare.core.menu.MenuHelper;
import io.github.steaf23.ancientwarfare.core.menu.sync.DataApplier;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class AutoCraftingMenu extends ExtendedContainerMenu {

	private static final int BLOCK_SLOTS = 18 + 9 + 1 + 9;
	private static final int FIRST_MATRIX_INDEX = 18 + 9 + 1;

	private final Container container;
	private final @Nullable AutoCraftingBlockEntity station;
	private final ResultContainer result = new ResultContainer();
	private final DataSlot energy;
	private final DataSlot recipeCount = DataSlot.standalone();
	private final DataSlot recipeIndex = DataSlot.standalone();
	private RecipeOptions options = new RecipeOptions(List.of());
	private @Nullable Identifier knownChoice;
	/** The recipe that the result belongs to. */
	private List<ItemStack> knownRecipe = List.of();

	// Client ctor
	public AutoCraftingMenu(int containerId, Inventory playerInv, BlockEntityScreenData screenData) {
		this(containerId, playerInv, new SimpleContainer(AutoCraftingBlockEntity.SIZE), null);
	}

	public AutoCraftingMenu(int containerId, Inventory playerInv, AutoCraftingBlockEntity station) {
		this(containerId, playerInv, station, station);
	}

	private AutoCraftingMenu(int containerId, Inventory playerInv, Container container, @Nullable AutoCraftingBlockEntity station) {
		super(AWContainerMenus.AUTO_CRAFTING, containerId, playerInv);
		this.container = container;
		this.station = station;

		addRows(AutoCraftingBlockEntity.FIRST_STORAGE_SLOT, 2, 81, false);
		addRows(AutoCraftingBlockEntity.FIRST_OUTPUT_SLOT, 1, 129, true);
		addSlot(new Slot(container, AutoCraftingBlockEntity.BOOK_SLOT, 8, 34, Slot.Section.INPUT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return container.canPlaceItem(getContainerSlot(), stack);
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
		for (int i = 0; i < AutoCraftingBlockEntity.MATRIX_SIZE; i++) {
			addSlot(new Slot(container, i, 44 + i % 3 * 18, 16 + i / 3 * 18, Slot.Section.INPUT) {
				@Override
				public int getMaxStackSize() {
					return 1;
				}
			});
		}
		addStandardInventorySlots(playerInv, 8, 159);
		addSlot(new Slot(result, 0, 134, 34, Slot.Section.RESULT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return false;
			}

			@Override
			public boolean mayPickup(Player player) {
				return false;
			}

			@Override
			public boolean isFake() {
				return true;
			}
		});
		addDataSlot(recipeCount);
		addDataSlot(recipeIndex);
		energy = addDataSlot(station == null ? DataSlot.standalone() : new DataSlot() {
			@Override
			public int get() {
				return (int) station.getEnergy();
			}

			@Override
			public void set(int value) {
			}
		});
	}

	private void addRows(int firstSlot, int rows, int y, boolean output) {
		for (int i = 0; i < rows * 9; i++) {
			addSlot(new Slot(container, firstSlot + i, 8 + i % 9 * 18, y + i / 9 * 18, Slot.Section.CONTAINER) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return !output;
				}
			});
		}
	}

	public int getEnergy() {
		return energy.get();
	}

	/** How many recipes the items in the grid fit, and which of them is shown. */
	public int getRecipeCount() {
		return recipeCount.get();
	}

	public int getRecipeIndex() {
		return recipeIndex.get();
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (station == null || id != EngineeringStationMenu.BUTTON_PREVIOUS_RECIPE && id != EngineeringStationMenu.BUTTON_NEXT_RECIPE) {
			return false;
		}
		station.setChosenRecipe(options.next(station.getChosenRecipe(), id == EngineeringStationMenu.BUTTON_NEXT_RECIPE ? 1 : -1));
		return true;
	}

	@Override
	public void broadcastChanges() {
		if (station != null && getPlayer().level() instanceof ServerLevel level) {
			List<ItemStack> recipe = new ArrayList<>();
			for (int slot = 0; slot <= AutoCraftingBlockEntity.BOOK_SLOT; slot++) {
				recipe.add(station.getItem(slot).copy());
			}
			if (!ItemStack.listMatches(recipe, knownRecipe) || !Objects.equals(station.getChosenRecipe(), knownChoice)) {
				knownRecipe = recipe;
				knownChoice = station.getChosenRecipe();
				options = station.getOptions(level);
				result.setItem(0, options.craft(knownChoice).map(craft -> craft.result().copy()).orElse(ItemStack.EMPTY));
				recipeCount.set(options.all().size());
				recipeIndex.set(options.selected(knownChoice));
			}
		}
		super.broadcastChanges();
	}

	@Override
	public @Nullable DataApplier<?, ?> getDataApplier(String key) {
		return null;
	}

	@Override
	public @NotNull ItemStack quickMoveStack(Player player, int index) {
		if (index == slots.size() - 1) {
			return ItemStack.EMPTY;
		}
		return MenuHelper.quickMove(slots.get(index), index, index < BLOCK_SLOTS ? BLOCK_SLOTS : FIRST_MATRIX_INDEX, slots.size() - 1, this::moveItemStackTo, false);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}
}
