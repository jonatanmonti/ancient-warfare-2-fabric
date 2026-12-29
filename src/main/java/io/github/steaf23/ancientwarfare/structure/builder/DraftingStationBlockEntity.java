package io.github.steaf23.ancientwarfare.structure.builder;

import io.github.steaf23.ancientwarfare.core.menu.BlockEntityMenuProvider;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ScreenData;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.util.SidedContainer;
import io.github.steaf23.ancientwarfare.structure.template.StructureData;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/** Collects the materials of a structure and turns them into the block that builds it. */
public class DraftingStationBlockEntity extends BaseContainerBlockEntity implements BlockEntityMenuProvider, WorldlyContainer {
	public static final int INPUTS = 27;
	public static final int OUTPUT = INPUTS;
	public static final int SIZE = INPUTS + 1;
	private static final int[] INPUT_SLOTS = IntStream.range(0, INPUTS).toArray();
	private static final int[] OUTPUT_SLOTS = {OUTPUT};

	private NonNullList<ItemStack> stacks = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private @Nullable StructurePlan plan;
	private boolean started;
	private List<BuildMaterials.Material> missing = List.of();
	private int total;
	private int changes;

	public DraftingStationBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.DRAFTING_STATION, pos, state);
	}

	public @Nullable StructurePlan getPlan() {
		return plan;
	}

	public boolean isStarted() {
		return started;
	}

	public List<BuildMaterials.Material> getMissing() {
		return missing;
	}

	public int getTotal() {
		return total;
	}

	/** Goes up every time that something other than the items is different. */
	public int getStatusChanges() {
		return changes;
	}

	public void choose(StructureHeader header) {
		StructureData data = started || !header.rules().selection().survival() ? null : StructureLibrary.get(header.id());
		if (data == null) {
			return;
		}
		plan = StructurePlan.of(header);
		missing = BuildMaterials.of(data);
		total = missing.stream().mapToInt(BuildMaterials.Material::count).sum();
		statusChanged();
	}

	public void start() {
		if (plan != null) {
			started = true;
			statusChanged();
		}
	}

	/** What was already used is lost. */
	public void stop() {
		plan = null;
		started = false;
		missing = List.of();
		total = 0;
		statusChanged();
	}

	private void statusChanged() {
		changes++;
		setChanged();
	}

	void serverTick(ServerLevel level) {
		if (!started || plan == null) {
			return;
		}
		if (!missing.isEmpty()) {
			takeMaterial(level);
		} else if (stacks.get(OUTPUT).isEmpty()) {
			ItemStack builder = new ItemStack(AWBlocks.STRUCTURE_BUILDER);
			builder.set(AWComponents.STRUCTURE_PLAN, plan);
			stacks.set(OUTPUT, builder);
			stop();
		}
	}

	private void takeMaterial(ServerLevel level) {
		for (int slot = 0; slot < INPUTS; slot++) {
			ItemStack stack = stacks.get(slot);
			for (int i = 0; i < missing.size() && !stack.isEmpty(); i++) {
				BuildMaterials.Material material = missing.get(i);
				if (!stack.is(material.item())) {
					continue;
				}
				boolean bucket = stack.is(Items.WATER_BUCKET) || stack.is(Items.LAVA_BUCKET);
				stack.shrink(1);
				if (bucket) {
					ItemStack rest = SidedContainer.insert(this, INPUT_SLOTS, new ItemStack(Items.BUCKET));
					if (!rest.isEmpty()) {
						Containers.dropItemStack(level, getBlockPos().getX(), getBlockPos().getY() + 1, getBlockPos().getZ(), rest);
					}
				}
				List<BuildMaterials.Material> left = new ArrayList<>(missing);
				if (material.count() > 1) {
					left.set(i, new BuildMaterials.Material(material.item(), material.count() - 1));
				} else {
					left.remove(i);
				}
				missing = List.copyOf(left);
				statusChanged();
				return;
			}
		}
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return side == Direction.DOWN ? OUTPUT_SLOTS : INPUT_SLOTS;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return slot != OUTPUT;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot == OUTPUT;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot != OUTPUT;
	}

	@Override
	public BlockEntityScreenData getScreenOpeningData(ServerPlayer player) {
		return new BlockEntityScreenData(this, new ScreenData());
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return new DraftingStationMenu(containerId, inventory, this);
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable(getBlockState().getBlock().getDescriptionId());
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return stacks;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		stacks = items;
	}

	@Override
	public int getContainerSize() {
		return SIZE;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, stacks);
		output.storeNullable("plan", StructurePlan.CODEC, plan);
		output.putBoolean("started", started);
		output.store("missing", BuildMaterials.Material.CODEC.listOf(), missing);
		output.putInt("total", total);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		stacks = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, stacks);
		plan = input.read("plan", StructurePlan.CODEC).orElse(null);
		started = input.getBooleanOr("started", false);
		missing = input.read("missing", BuildMaterials.Material.CODEC.listOf()).orElse(List.of());
		total = input.getIntOr("total", 0);
	}
}
