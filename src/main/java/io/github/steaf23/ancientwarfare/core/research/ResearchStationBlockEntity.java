package io.github.steaf23.ancientwarfare.core.research;

import io.github.steaf23.ancientwarfare.core.util.OwnedBlockEntity;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityMenuProvider;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ScreenData;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.core.work.Workable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Works through the research queue of the player that owns the book in the first slot.
 */
public class ResearchStationBlockEntity extends BaseContainerBlockEntity implements BlockEntityMenuProvider, WorldlyContainer, OwnedBlockEntity, Workable {

	public static final int BOOK_SLOT = 0;
	public static final int FIRST_RESOURCE_SLOT = 1;
	public static final int SIZE = 10;
	public static final int MAX_ENERGY = 1600;

	private static final int[] RESOURCE_SLOTS = IntStream.range(FIRST_RESOURCE_SLOT, SIZE).toArray();
	private static final int START_CHECK_DELAY = 40;

	private NonNullList<ItemStack> stacks = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private double energy = 0;
	private boolean useAdjacentInventory = false;
	private Direction inventoryDirection = Direction.NORTH;
	private Direction inventorySide = Direction.NORTH;

	private int startCheckDelay = 0;
	private int viewers = 0;

	public ResearchStationBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.RESEARCH_STATION, pos, state);
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, ResearchStationBlockEntity station) {
		if (station.viewers > 0) {
			// Whoever is looking at the station is working at it.
			station.addEnergy(1);
		}

		NameAndId researcher = station.getResearcher();
		if (researcher == null) {
			return;
		}
		ResearchData data = ResearchData.get(level.getServer());
		Registry<ResearchGoal> goals = ResearchGoal.registry(level.registryAccess());
		if (data.of(researcher.id()).current().isPresent()) {
			if (station.energy >= AWConfig.energyPerResearchTick) {
				station.energy -= AWConfig.energyPerResearchTick;
				data.update(researcher.id(), research -> research.work(1, goals));
				station.setChanged();
			}
		} else if (--station.startCheckDelay <= 0) {
			station.startCheckDelay = START_CHECK_DELAY;
			station.tryStartNext(data, goals, researcher);
		}
	}

	private void tryStartNext(ResearchData data, Registry<ResearchGoal> goals, NameAndId researcher) {
		PlayerResearch research = data.of(researcher.id());
		if (research.queue().isEmpty()) {
			return;
		}
		ResearchGoal goal = goals.getValue(research.queue().getFirst());
		if (goal == null) {
			data.update(researcher.id(), r -> r.dequeue(r.queue().getFirst(), goals));
			return;
		}
		boolean paid = !AWConfig.researchNeedsItems || takeResources(this, RESOURCE_SLOTS, null, goal.resources());
		if (!paid && useAdjacentInventory) {
			Container adjacent = HopperBlockEntity.getContainerAt(level, getBlockPos().relative(inventoryDirection));
			if (adjacent != null) {
				int[] slots = adjacent instanceof WorldlyContainer worldly ? worldly.getSlotsForFace(inventorySide) : IntStream.range(0, adjacent.getContainerSize()).toArray();
				paid = takeResources(adjacent, slots, inventorySide, goal.resources());
			}
		}
		if (paid) {
			data.update(researcher.id(), PlayerResearch::startNext);
		}
	}

	/** Takes everything that is needed, or nothing at all. */
	static boolean takeResources(Container container, int[] slots, @Nullable Direction side, List<CountedIngredient> resources) {
		int[] taken = new int[container.getContainerSize()];
		for (CountedIngredient resource : resources) {
			int needed = resource.count();
			for (int slot : slots) {
				ItemStack stack = container.getItem(slot);
				int available = stack.getCount() - taken[slot];
				if (needed == 0 || available <= 0 || !resource.test(stack)) {
					continue;
				}
				if (side != null && container instanceof WorldlyContainer worldly && !worldly.canTakeItemThroughFace(slot, stack, side)) {
					continue;
				}
				int take = Math.min(available, needed);
				taken[slot] += take;
				needed -= take;
			}
			if (needed > 0) {
				return false;
			}
		}
		for (int slot : slots) {
			if (taken[slot] > 0) {
				container.removeItem(slot, taken[slot]);
			}
		}
		container.setChanged();
		return true;
	}

	public @Nullable NameAndId getResearcher() {
		return ResearchBook.getResearcher(stacks.get(BOOK_SLOT));
	}

	public ResearchStationPayload.Status getStatus() {
		NameAndId researcher = getResearcher();
		PlayerResearch research = researcher == null ? PlayerResearch.EMPTY : ResearchData.get(level.getServer()).of(researcher.id());
		return new ResearchStationPayload.Status(Optional.ofNullable(researcher), research, (int) energy, useAdjacentInventory, inventoryDirection, inventorySide);
	}

	public void toggleUseAdjacentInventory() {
		useAdjacentInventory = !useAdjacentInventory;
		setChanged();
	}

	public void cycleInventoryDirection() {
		inventoryDirection = next(inventoryDirection);
		setChanged();
	}

	public void cycleInventorySide() {
		inventorySide = next(inventorySide);
		setChanged();
	}

	private static Direction next(Direction direction) {
		return Direction.values()[(direction.ordinal() + 1) % Direction.values().length];
	}

	void addViewer() {
		viewers++;
	}

	void removeViewer() {
		viewers = Math.max(0, viewers - 1);
	}

	@Override
	public WorkType getWorkType() {
		return WorkType.RESEARCH;
	}

	@Override
	public boolean hasWork() {
		return energy < MAX_ENERGY;
	}

	@Override
	public void addEnergy(double amount) {
		energy = Math.min(MAX_ENERGY, energy + amount);
		setChanged();
	}

	@Override
	public void setChanged() {
		super.setChanged();
		if (level != null && !level.isClientSide() && !isRemoved()) {
			BlockState state = level.getBlockState(getBlockPos());
			boolean hasBook = !stacks.get(BOOK_SLOT).isEmpty();
			if (state.getBlock() instanceof ResearchStationBlock && state.getValue(ResearchStationBlock.HAS_BOOK) != hasBook) {
				level.setBlock(getBlockPos(), state.setValue(ResearchStationBlock.HAS_BOOK, hasBook), Block.UPDATE_ALL);
			}
		}
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot != BOOK_SLOT || ResearchBook.getResearcher(stack) != null;
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return RESOURCE_SLOTS;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return slot != BOOK_SLOT;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot != BOOK_SLOT;
	}

	@Override
	public @NonNull BlockEntityScreenData getScreenOpeningData(@NonNull ServerPlayer player) {
		return new BlockEntityScreenData(this, new ScreenData());
	}

	@Override
	protected @NonNull AbstractContainerMenu createMenu(int containerId, @NonNull Inventory inventory) {
		return new ResearchStationMenu(containerId, inventory, this);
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
		output.putDouble("energy", energy);
		output.putBoolean("use_adjacent_inventory", useAdjacentInventory);
		output.store("inventory_direction", Direction.CODEC, inventoryDirection);
		output.store("inventory_side", Direction.CODEC, inventorySide);
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		stacks = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, stacks);
		energy = input.getDoubleOr("energy", 0);
		useAdjacentInventory = input.getBooleanOr("use_adjacent_inventory", false);
		inventoryDirection = input.read("inventory_direction", Direction.CODEC).orElse(Direction.NORTH);
		inventorySide = input.read("inventory_side", Direction.CODEC).orElse(Direction.NORTH);
	}
}
