package io.github.steaf23.ancientwarfare.worksite.core;

import io.github.steaf23.ancientwarfare.core.util.OwnedBlockEntity;
import net.minecraft.core.HolderGetter;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueTile;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityMenuProvider;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ScreenData;
import io.github.steaf23.ancientwarfare.core.registry.WorksiteUpgrades;
import io.github.steaf23.ancientwarfare.core.work.Workable;
import io.github.steaf23.ancientwarfare.worksite.upgrade.StandardUpgrade;
import io.github.steaf23.ancientwarfare.worksite.upgrade.WorksiteUpgradeItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * A block that does its job on its own, as long as something gives it energy: npcs, players, or torque.
 */
public abstract class AbstractWorksiteBlockEntity extends BaseContainerBlockEntity implements BlockEntityMenuProvider, UpgradableWorksite, OwnedBlockEntity, Workable, TorqueTile, WorldlyContainer {

	public static final double MAX_ENERGY = Workable.ENERGY_PER_USE * 3;
	private static final double MAX_INPUT = 32;
	private static final int RETRY_DELAY = 20;
	private static final int ACTIVE_CHECK_TIME = 60;

	private final Set<WorksiteUpgrade> upgrades = new LinkedHashSet<>();
	private NonNullList<ItemStack> stacks;
	private double energy = 0;
	private int retryDelay = 0;

	/**
	 * Something the worksite can do right now.
	 *
	 * @param cost which part of a single use of a tool it takes.
	 * @param work does it, and returns whether that worked.
	 */
	public record Action(double cost, BooleanSupplier work) {
	}

	protected AbstractWorksiteBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int size) {
		super(type, pos, state);
		stacks = NonNullList.withSize(size, ItemStack.EMPTY);
	}

	protected abstract @Nullable Action nextAction(ServerLevel level);

	/** Looks for new work, every tick. */
	protected void updateWorksite(ServerLevel level) {
	}

	public void serverTick(ServerLevel level) {
		if (level.hasNeighborSignal(getBlockPos())) {
			return;
		}
		if (retryDelay > 0) {
			retryDelay--;
		} else {
			Action action = nextAction(level);
			if (action != null && energyFor(action) <= energy) {
				if (action.work.getAsBoolean()) {
					energy -= energyFor(action);
					setChanged();
				} else {
					retryDelay = RETRY_DELAY;
				}
			}
		}
		if (level.getGameTime() % ACTIVE_CHECK_TIME == 0) {
			BlockState state = getBlockState();
			if (state.hasProperty(ActiveWorksiteBlock.ACTIVE) && state.getValue(ActiveWorksiteBlock.ACTIVE) != energy > 0) {
				level.setBlock(getBlockPos(), state.setValue(ActiveWorksiteBlock.ACTIVE, energy > 0), Block.UPDATE_CLIENTS);
			}
		}
		updateWorksite(level);
	}

	private double energyFor(Action action) {
		double saved = upgrades.stream().mapToDouble(u -> u instanceof StandardUpgrade upgrade ? upgrade.efficiency() : 0).sum();
		return Workable.ENERGY_PER_USE * action.cost * (1 - saved);
	}

	public double getEnergy() {
		return energy;
	}

	@Override
	public boolean hasWork() {
		return energy < MAX_ENERGY && level != null && !level.hasNeighborSignal(getBlockPos());
	}

	@Override
	public boolean isLocked() {
		return true;
	}

	@Override
	public void addEnergy(double amount) {
		addTorque(Direction.UP, amount);
	}

	@Override
	public double getMaxTorque(Direction side) {
		return MAX_ENERGY;
	}

	@Override
	public double getTorqueStored(Direction side) {
		return energy;
	}

	@Override
	public double addTorque(Direction side, double amount) {
		double used = Math.clamp(amount, 0, MAX_ENERGY - energy);
		if (used > 0) {
			energy += used;
			setChanged();
		}
		return used;
	}

	@Override
	public boolean canInputTorque(Direction side) {
		return true;
	}

	@Override
	public double getMaxTorqueInput(Direction side) {
		return MAX_INPUT;
	}

	protected boolean hasUpgrade(WorksiteUpgrade upgrade) {
		return upgrades.contains(upgrade);
	}

	@Override
	public Set<WorksiteUpgrade> installedUpgrades() {
		return upgrades;
	}

	@Override
	public Set<? extends WorksiteUpgrade> possibleUpgrades() {
		return Set.of(StandardUpgrade.ENCHANTED_TOOLS_1, StandardUpgrade.ENCHANTED_TOOLS_2,
				StandardUpgrade.TOOL_QUALITY_1, StandardUpgrade.TOOL_QUALITY_2, StandardUpgrade.TOOL_QUALITY_3);
	}

	@Override
	public void installUpgrade(WorksiteUpgrade upgrade) {
		upgrades.add(upgrade);
		sync();
	}

	@Override
	public void removeUpgrade(WorksiteUpgrade upgrade) {
		upgrades.remove(upgrade);
		sync();
	}

	public int getFortune() {
		return hasUpgrade(StandardUpgrade.ENCHANTED_TOOLS_2) ? 2 : hasUpgrade(StandardUpgrade.ENCHANTED_TOOLS_1) ? 1 : 0;
	}

	/** The tool that blocks are broken with, to find out what they drop. */
	protected ItemStack createTool(ServerLevel level, Item item) {
		ItemStack tool = new ItemStack(item);
		if (getFortune() > 0) {
			tool.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), getFortune());
		}
		return tool;
	}

	/** Saves the change, and shows it to everyone who has the block loaded. */
	protected void sync() {
		setChanged();
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_ALL);
		}
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = saveCustomOnly(registries);
		tag.remove(ContainerHelper.TAG_ITEMS);
		return tag;
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null) {
			for (WorksiteUpgrade upgrade : List.copyOf(upgrades)) {
				removeUpgrade(upgrade);
				Block.popResource(level, pos, WorksiteUpgradeItem.getStack(upgrade));
			}
		}
	}

	public static void tick(Level level, BlockPos pos, BlockState state, AbstractWorksiteBlockEntity site) {
		site.serverTick((ServerLevel) level);
	}

	@Override
	public BlockEntityScreenData getScreenOpeningData(@NonNull ServerPlayer player) {
		return new BlockEntityScreenData(this, new ScreenData());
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
		return stacks.size();
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return true;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return true;
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		stacks = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, stacks);
		energy = input.getDoubleOr("energy", 0);
		upgrades.clear();
		upgrades.addAll(input.read("upgrades", WorksiteUpgrades.UPGRADE_REGISTRY.byNameCodec().listOf()).orElse(List.of()));
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, stacks);
		output.putDouble("energy", energy);
		output.store("upgrades", WorksiteUpgrades.UPGRADE_REGISTRY.byNameCodec().listOf(), List.copyOf(upgrades));
	}
}
