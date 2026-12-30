package io.github.steaf23.ancientwarfare.core.crafting;

import net.minecraft.world.inventory.DataSlot;
import java.util.List;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import io.github.steaf23.ancientwarfare.core.menu.sync.DataApplier;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import io.github.steaf23.ancientwarfare.core.research.PlayerResearch;
import io.github.steaf23.ancientwarfare.core.research.ResearchBook;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

public class EngineeringStationMenu extends ExtendedContainerMenu {

	public static final int BUTTON_PREVIOUS_RECIPE = 0;
	public static final int BUTTON_NEXT_RECIPE = 1;
	private static final int RESULT_INDEX = 0;
	private static final int MATRIX_START = 1;
	private static final int BOOK_INDEX = MATRIX_START + EngineeringStationBlockEntity.MATRIX_SIZE;
	private static final int STORAGE_START = BOOK_INDEX + 1;

	private final int playerStart;
	private final Container container;
	private final @Nullable CraftingStation station;
	private final ResultContainer result = new ResultContainer();
	private final DataSlot recipeCount = DataSlot.standalone();
	private final DataSlot recipeIndex = DataSlot.standalone();

	// What the current result is based on, only used on the server.
	private Optional<EngineeringStationBlockEntity.Craft> craft = Optional.empty();
	private RecipeOptions options = new RecipeOptions(List.of());
	private int knownChanges = -1;
	private @Nullable PlayerResearch knownResearch = null;

	public EngineeringStationMenu(int containerId, Inventory playerInv, BlockEntityScreenData screenData) {
		this(AWContainerMenus.ENGINEERING_STATION, containerId, playerInv, new SimpleContainer(EngineeringStationBlockEntity.SIZE), null, 2);
	}

	// Server ctor
	public EngineeringStationMenu(int containerId, Inventory playerInv, EngineeringStationBlockEntity station) {
		this(AWContainerMenus.ENGINEERING_STATION, containerId, playerInv, station, station, 2);
	}

	protected EngineeringStationMenu(MenuType<?> type, int containerId, Inventory playerInv, Container container, @Nullable CraftingStation station, int storageRows) {
		super(type, containerId, playerInv);
		this.container = container;
		this.station = station;

		addSlot(new CraftResultSlot(134, 26));
		for (int y = 0; y < 3; y++) {
			for (int x = 0; x < 3; x++) {
				addSlot(new Slot(container, y * 3 + x, 44 + 18 * x, 8 + 18 * y, Slot.Section.INPUT));
			}
		}
		addSlot(new Slot(container, EngineeringStationBlockEntity.BOOK_SLOT, 8, 26, Slot.Section.INPUT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return ResearchBook.getResearcher(stack) != null;
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
		for (int y = 0; y < storageRows; y++) {
			for (int x = 0; x < 9; x++) {
				addSlot(new Slot(container, EngineeringStationBlockEntity.FIRST_STORAGE_SLOT + y * 9 + x, 8 + 18 * x, 66 + 18 * y, Slot.Section.CONTAINER));
			}
		}
		playerStart = STORAGE_START + storageRows * 9;
		addStandardInventorySlots(playerInv, 8, storageRows > 0 ? 74 + storageRows * 18 : 82);
		addDataSlot(recipeCount);
		addDataSlot(recipeIndex);
		updateResult();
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
		if (station == null || id != BUTTON_PREVIOUS_RECIPE && id != BUTTON_NEXT_RECIPE) {
			return false;
		}
		updateResult();
		station.setChosenRecipe(options.next(station.getChosenRecipe(), id == BUTTON_NEXT_RECIPE ? 1 : -1));
		return true;
	}

	/**
	 * Looks for a recipe again when the items or the research changed.
	 *
	 * @return whether the result was still up to date.
	 */
	private boolean updateResult() {
		if (station == null || !(getPlayer().level() instanceof ServerLevel level)) {
			return true;
		}
		PlayerResearch research = station.getResearch(level);
		if (station.getChanges() == knownChanges && knownResearch != null && research.completed().equals(knownResearch.completed())) {
			return true;
		}
		knownChanges = station.getChanges();
		knownResearch = research;
		options = station.findOptions(level);
		craft = options.craft(station.getChosenRecipe());
		recipeCount.set(options.all().size());
		recipeIndex.set(options.selected(station.getChosenRecipe()));
		result.setItem(0, craft.map(c -> c.result().copy()).orElse(ItemStack.EMPTY));
		return false;
	}

	@Override
	public void broadcastChanges() {
		updateResult();
		super.broadcastChanges();
	}

	@Override
	public @Nullable DataApplier<?, ?> getDataApplier(String key) {
		return null;
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
		return slot.container != result && super.canTakeItemForPickAll(stack, slot);
	}

	@Override
	public @NotNull ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		if (index == RESULT_INDEX) {
			if (!hasRoomFor(player, stack)) {
				return ItemStack.EMPTY;
			}
			moveItemStackTo(stack, playerStart, slots.size(), true);
			slot.setByPlayer(ItemStack.EMPTY);
			slot.onTake(player, original);
			return original;
		}
		boolean moved;
		if (index >= playerStart) {
			moved = moveItemStackTo(stack, BOOK_INDEX, playerStart, false);
		} else {
			moved = moveItemStackTo(stack, playerStart, slots.size(), true);
		}
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return original;
	}

	private static boolean hasRoomFor(Player player, ItemStack stack) {
		int room = 0;
		for (ItemStack other : player.getInventory().getNonEquipmentItems()) {
			if (other.isEmpty()) {
				room += stack.getMaxStackSize();
			} else if (ItemStack.isSameItemSameComponents(other, stack)) {
				room += other.getMaxStackSize() - other.getCount();
			}
		}
		return room >= stack.getCount();
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	private class CraftResultSlot extends Slot {

		CraftResultSlot(int x, int y) {
			super(result, 0, x, y, Section.RESULT);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public boolean mayPickup(Player player) {
			// Someone else could have taken the ingredients in the meantime.
			return updateResult();
		}

		@Override
		public void onTake(Player player, ItemStack stack) {
			stack.onCraftedBy(player, stack.getCount());
			if (station != null) {
				craft.ifPresent(c -> station.consume(c, player));
				craft = Optional.empty();
				updateResult();
			}
			super.onTake(player, stack);
		}

		@Override
		public boolean isFake() {
			return true;
		}
	}
}
