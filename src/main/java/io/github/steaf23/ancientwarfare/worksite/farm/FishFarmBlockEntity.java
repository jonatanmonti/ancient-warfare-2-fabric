package io.github.steaf23.ancientwarfare.worksite.farm;

import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedArea;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedWorksiteBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.upgrade.StandardUpgrade;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Catches fish and ink in the water below it, the more water the better.
 */
public class FishFarmBlockEntity extends BoundedWorksiteBlockEntity {

	private static final int DEPTH = 5;
	private static final int MAX_WATER = 16 * 16 * DEPTH;
	private static final int COUNT_TIME = 200;

	private boolean catchFish = true;
	private boolean catchInk = true;
	private int water = 0;
	private int countDelay = 0;

	public FishFarmBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.FISH_FARM, pos, state, Section.output());
	}

	@Override
	public WorkType getWorkType() {
		return WorkType.FARMING;
	}

	@Override
	public int getMaxWidth() {
		return hasUpgrade(StandardUpgrade.SIZE_LARGE) ? 16 : hasUpgrade(StandardUpgrade.SIZE_MEDIUM) ? 9 : 5;
	}

	@Override
	protected int getMinY() {
		return getBlockPos().getY() - DEPTH;
	}

	@Override
	protected int getMaxY() {
		return getBlockPos().getY() - 1;
	}

	@Override
	protected void onBoundsChanged() {
		countDelay = 0;
	}

	@Override
	protected void updateWorksite(ServerLevel level) {
		if (countDelay-- <= 0) {
			countDelay = COUNT_TIME;
			water = countWater(level);
		}
	}

	private int countWater(ServerLevel level) {
		int count = 0;
		BoundedArea bounds = getBounds();
		for (BlockPos top : BlockPos.betweenClosed(bounds.min().atY(bounds.max().getY()), bounds.max())) {
			for (BlockPos pos = top.immutable(); pos.getY() >= bounds.min().getY() && level.getFluidState(pos).is(FluidTags.WATER); pos = pos.below()) {
				count++;
			}
		}
		return count;
	}

	@Override
	protected @Nullable Action nextAction(ServerLevel level) {
		return water > 0 && (catchFish || catchInk) ? new Action(1, () -> fish(level)) : null;
	}

	private boolean fish(ServerLevel level) {
		RandomSource random = level.getRandom();
		if (random.nextInt(MAX_WATER) >= water) {
			return false;
		}
		List<ItemStack> caught;
		if (catchFish && (!catchInk || random.nextBoolean())) {
			LootParams params = new LootParams.Builder(level)
					.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(getBlockPos()))
					.withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
					.withLuck(getFortune())
					.create(LootContextParamSets.FISHING);
			caught = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING).getRandomItems(params);
		} else {
			caught = List.of(new ItemStack(Items.INK_SAC, 1 + random.nextInt(getFortune() + 1)));
		}
		Section output = sections().getFirst();
		if (!canHold(caught, output)) {
			return false;
		}
		store(caught, output);
		return true;
	}

	@Override
	public List<Setting> getSettings() {
		return List.of(new Setting("harvest_fish", catchFish ? 1 : 0, true), new Setting("harvest_ink", catchInk ? 1 : 0, true));
	}

	@Override
	public void changeSetting(int index, int change) {
		switch (index) {
			case 0 -> catchFish = !catchFish;
			case 1 -> catchInk = !catchInk;
			default -> {
				return;
			}
		}
		sync();
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		catchFish = input.getBooleanOr("catch_fish", true);
		catchInk = input.getBooleanOr("catch_ink", true);
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean("catch_fish", catchFish);
		output.putBoolean("catch_ink", catchInk);
	}
}
