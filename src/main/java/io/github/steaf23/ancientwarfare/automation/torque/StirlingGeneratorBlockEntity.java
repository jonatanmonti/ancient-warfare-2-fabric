package io.github.steaf23.ancientwarfare.automation.torque;

import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityMenuProvider;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ImplementedContainer;
import io.github.steaf23.ancientwarfare.core.menu.ScreenData;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Burns fuel, and stores a lot of the energy that it makes.
 */
public class StirlingGeneratorBlockEntity extends SingleCellBlockEntity implements ImplementedContainer, BlockEntityMenuProvider {

	public static final int MAX_ENERGY = 1600;

	private final NonNullList<ItemStack> fuel = NonNullList.withSize(1, ItemStack.EMPTY);
	private int burnTime = 0;
	private int totalBurnTime = 0;

	public StirlingGeneratorBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.STIRLING_GENERATOR, pos, state, new TorqueCell(0, 4, MAX_ENERGY, TorqueTier.MEDIUM.efficiency()));
	}

	public static boolean isFuel(ItemStack stack) {
		return stack.has(DataComponents.COOKING_FUEL);
	}

	@Override
	protected void update(ServerLevel level) {
		if (burnTime > 0) {
			burnTime--;
			cell.setEnergy(cell.getEnergy() + AWConfig.stirlingOutput);
			setChanged();
		} else if (cell.getRoom() >= 1 && isFuel(getItem(0))) {
			ItemStack stack = getItem(0);
			int time = getBurnTime(level, stack);
			if (time > 0) {
				ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
				stack.shrink(1);
				if (remainder != null && stack.isEmpty()) {
					setItem(0, remainder.create());
				}
				burnTime = time;
				totalBurnTime = time;
				setChanged();
			}
		}
	}

	private int getBurnTime(ServerLevel level, ItemStack stack) {
		LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.BLOCK_STATE, getBlockState())
				.withParameter(LootContextParams.BLOCK_ENTITY, this)
				.withParameter(LootContextParams.CONTAINER, this)
				.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(getBlockPos()))
				.create(LootContextParamSets.CONTAINER_PROCESS);
		return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, new LootContext.Builder(params).create(Optional.empty()), 0);
	}

	public int getBurnTime() {
		return burnTime;
	}

	public int getTotalBurnTime() {
		return totalBurnTime;
	}

	@Override
	public boolean canInputTorque(Direction side) {
		return false;
	}

	@Override
	public NonNullList<ItemStack> getItems() {
		return fuel;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return isFuel(stack);
	}

	@Override
	public boolean canTakeItem(Container target, int slot, ItemStack stack) {
		// Empty buckets go out, fuel stays.
		return !isFuel(stack);
	}

	@Override
	public boolean stillValid(Player player) {
		return Container.stillValidBlockEntity(this, player);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null) {
			Containers.dropContents(level, pos, this);
		}
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable(getBlockState().getBlock().getDescriptionId());
	}

	@Override
	public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new StirlingGeneratorMenu(containerId, inventory, this);
	}

	@Override
	public BlockEntityScreenData getScreenOpeningData(ServerPlayer player) {
		return new BlockEntityScreenData(this, new ScreenData());
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		fuel.clear();
		ContainerHelper.loadAllItems(input, fuel);
		burnTime = input.getIntOr("burn_time", 0);
		totalBurnTime = input.getIntOr("total_burn_time", 0);
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, fuel);
		output.putInt("burn_time", burnTime);
		output.putInt("total_burn_time", totalBurnTime);
	}
}
