package io.github.steaf23.ancientwarfare.worksite.core;

import io.github.steaf23.ancientwarfare.core.util.ChunkLoaders;
import io.github.steaf23.ancientwarfare.worksite.menu.WorksiteMenu;
import io.github.steaf23.ancientwarfare.worksite.upgrade.StandardUpgrade;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/**
 * A worksite that works on an area next to it, and has inventories that can be reached from sides of choice.
 */
public abstract class BoundedWorksiteBlockEntity extends AbstractWorksiteBlockEntity implements SidedSections {

	/** A part of the inventory with a purpose of its own. */
	public record Section(String name, int start, int size, Predicate<ItemStack> filter) {

		public static final int OUTPUT_SIZE = 27;

		public static Section output() {
			return new Section("output", 0, OUTPUT_SIZE, _ -> true);
		}

		int[] slots() {
			return IntStream.range(start, start + size).toArray();
		}

		boolean contains(int slot) {
			return slot >= start && slot < start + size;
		}
	}

	/** Something that can be changed in the screen of the worksite. */
	public record Setting(String name, int value, boolean isToggle) {
	}

	/** The sides of the block, seen from the front. */
	public enum MachineSide {
		TOP, BOTTOM, FRONT, REAR, LEFT, RIGHT;

		public Direction toDirection(Direction front) {
			return switch (this) {
				case TOP -> Direction.UP;
				case BOTTOM -> Direction.DOWN;
				case FRONT -> front;
				case REAR -> front.getOpposite();
				case LEFT -> front.getCounterClockWise();
				case RIGHT -> front.getClockWise();
			};
		}

		public static MachineSide of(Direction direction, Direction front) {
			return Arrays.stream(values()).filter(side -> side.toDirection(front) == direction).findFirst().orElseThrow();
		}
	}


	private final List<Section> sections;
	private final int[] sideSections = new int[MachineSide.values().length];
	private @Nullable BoundedArea bounds;

	protected BoundedWorksiteBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, Section... sections) {
		super(type, pos, state, Arrays.stream(sections).mapToInt(Section::size).sum());
		this.sections = List.of(sections);
		Arrays.fill(sideSections, NO_SECTION);
		sideSections[MachineSide.BOTTOM.ordinal()] = 0;
		if (sections.length > 1) {
			sideSections[MachineSide.FRONT.ordinal()] = 1;
		}
		if (sections.length > 2) {
			sideSections[MachineSide.TOP.ordinal()] = 2;
		}
	}

	// ---- The area ----

	public abstract int getMaxWidth();

	protected abstract int getMinY();

	protected abstract int getMaxY();

	/** Whether single columns of the area can be left out. */
	public boolean hasTargets() {
		return false;
	}

	/** The area changed, so everything that was known about it is outdated. */
	protected void onBoundsChanged() {
	}

	@Override
	public Direction getFront() {
		return getBlockState().getValue(WorksiteBlock.FACING);
	}

	public BoundedArea getBounds() {
		if (bounds == null) {
			Direction direction = getFront().getOpposite();
			Direction right = direction.getClockWise();
			bounds = withHeight(BoundedArea.of(getBlockPos().relative(direction).relative(right, -2), getBlockPos().relative(direction, 5).relative(right, 2)));
		}
		return bounds;
	}

	private BoundedArea withHeight(BoundedArea area) {
		return area.withHeight(getMinY(), getMaxY());
	}

	public boolean canUseBounds(BoundedArea area) {
		return area.xSize() <= getMaxWidth() && area.zSize() <= getMaxWidth() && area.isNextTo(getBlockPos());
	}

	public void setBounds(BoundedArea area) {
		if (canUseBounds(area)) {
			bounds = withHeight(area);
			onBoundsChanged();
			updateChunkLoading();
			sync();
		}
	}

	@Override
	public Set<? extends WorksiteUpgrade> possibleUpgrades() {
		Set<WorksiteUpgrade> upgrades = new HashSet<>(super.possibleUpgrades());
		upgrades.addAll(Set.of(StandardUpgrade.SIZE_MEDIUM, StandardUpgrade.SIZE_LARGE, StandardUpgrade.BASIC_CHUNK_LOADER));
		return upgrades;
	}

	@Override
	public void installUpgrade(WorksiteUpgrade upgrade) {
		super.installUpgrade(upgrade);
		updateChunkLoading();
	}

	@Override
	public void removeUpgrade(WorksiteUpgrade upgrade) {
		super.removeUpgrade(upgrade);
		updateChunkLoading();
	}

	protected void updateChunkLoading() {
		if (level instanceof ServerLevel serverLevel) {
			Set<ChunkPos> chunks = new HashSet<>();
			if (hasUpgrade(StandardUpgrade.BASIC_CHUNK_LOADER) || hasUpgrade(StandardUpgrade.QUARRY_CHUNK_LOADER)) {
				chunks.add(ChunkPos.containing(getBlockPos()));
				chunks.addAll(getChunksToLoad());
			}
			ChunkLoaders.set(serverLevel, getBlockPos(), chunks);
		}
	}

	protected Set<ChunkPos> getChunksToLoad() {
		return getBounds().chunks();
	}

	// ---- The inventory ----

	public List<Section> sections() {
		return sections;
	}

	@Override
	public List<String> getSectionNames() {
		return sections.stream().map(Section::name).toList();
	}

	@Override
	public int getSection(MachineSide side) {
		return sideSections[side.ordinal()];
	}

	@Override
	public void cycleSection(MachineSide side) {
		int next = sideSections[side.ordinal()] + 1;
		sideSections[side.ordinal()] = next >= sections.size() ? NO_SECTION : next;
		sync();
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		int section = getSection(MachineSide.of(side, getFront()));
		return section == NO_SECTION ? new int[0] : sections.get(section).slots();
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return sections.stream().anyMatch(section -> section.contains(slot) && section.filter.test(stack));
	}

	/** @return the slot of the first item that matches, or -1. */
	protected int findSlot(Section section, Predicate<ItemStack> filter) {
		for (int slot : section.slots()) {
			if (!getItem(slot).isEmpty() && filter.test(getItem(slot))) {
				return slot;
			}
		}
		return -1;
	}

	protected boolean has(Section section, Predicate<ItemStack> filter) {
		return findSlot(section, filter) >= 0;
	}

	protected boolean canHold(List<ItemStack> items, Section... targets) {
		NonNullList<ItemStack> copy = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
		for (int slot = 0; slot < copy.size(); slot++) {
			copy.set(slot, getItem(slot).copy());
		}
		return items.stream().allMatch(stack -> insert(copy, stack, targets).isEmpty());
	}

	/** Puts the items in the first section that has room, and drops what doesn't fit. */
	protected void store(List<ItemStack> items, Section... targets) {
		for (ItemStack stack : items) {
			ItemStack rest = insert(getItems(), stack, targets);
			if (!rest.isEmpty() && level != null) {
				Block.popResource(level, getBlockPos().above(), rest);
			}
		}
		setChanged();
	}

	private ItemStack insert(NonNullList<ItemStack> contents, ItemStack stack, Section... targets) {
		ItemStack rest = stack.copy();
		for (Section section : targets) {
			if (!section.filter.test(rest)) {
				continue;
			}
			for (boolean empty : new boolean[]{false, true}) {
				for (int slot : section.slots()) {
					ItemStack present = contents.get(slot);
					if (rest.isEmpty()) {
						return ItemStack.EMPTY;
					}
					if (present.isEmpty() && empty) {
						contents.set(slot, rest.split(Math.min(rest.getCount(), getMaxStackSize(rest))));
					} else if (!present.isEmpty() && !empty && ItemStack.isSameItemSameComponents(present, rest)) {
						int moved = Math.min(rest.getCount(), getMaxStackSize(present) - present.getCount());
						if (moved > 0) {
							present.grow(moved);
							rest.shrink(moved);
						}
					}
				}
			}
		}
		return rest;
	}

	/** Takes the items that are lying around in the area. */
	protected void pickUpItems(ServerLevel level, Predicate<ItemStack> filter, Section... targets) {
		List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, getBounds().asBox().expandTowards(0, 1, 0), item -> item.isAlive() && filter.test(item.getItem()));
		for (ItemEntity item : items) {
			ItemStack rest = insert(getItems(), item.getItem(), targets);
			if (rest.isEmpty()) {
				item.discard();
			} else if (rest.getCount() != item.getItem().getCount()) {
				item.setItem(rest);
			}
			setChanged();
		}
	}

	/** Breaks a block, if what it drops fits in here. */
	protected boolean harvest(ServerLevel level, BlockPos pos, ItemStack tool, List<ItemStack> extraDrops, Section... targets) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir()) {
			return false;
		}
		List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, pos, level.getBlockEntity(pos), null, tool));
		drops.addAll(extraDrops);
		if (!canHold(drops, targets) || !level.destroyBlock(pos, false)) {
			return false;
		}
		store(drops, targets);
		return true;
	}

	// ---- The screen ----

	public List<Setting> getSettings() {
		return List.of();
	}

	/** @param change 1 or -1, or either of them to flip a switch. */
	public void changeSetting(int index, int change) {
	}

	@Override
	protected @NonNull AbstractContainerMenu createMenu(int containerId, @NonNull Inventory inventory) {
		return new WorksiteMenu(containerId, inventory, this);
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		bounds = input.read("bounds", BoundedArea.CODEC).orElse(null);
		input.getIntArray("side_sections").filter(sides -> sides.length == sideSections.length).ifPresent(sides -> {
			for (int i = 0; i < sides.length; i++) {
				sideSections[i] = Math.clamp(sides[i], NO_SECTION, sections.size() - 1);
			}
		});
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		output.store("bounds", BoundedArea.CODEC, getBounds());
		output.putIntArray("side_sections", sideSections);
	}
}
