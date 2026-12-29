package io.github.steaf23.ancientwarfare.worksite.farm;

import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Picks what grows on trees, bushes and vines, without breaking the plant. It plants cocoa on jungle trees, and berry bushes.
 */
public class FruitFarmBlockEntity extends PlotWorksiteBlockEntity {

	private static final int HEIGHT = 7;

	private final Set<BlockPos> toPick = new LinkedHashSet<>();
	private final Set<BlockPos> toPlant = new LinkedHashSet<>();
	private final Set<BlockPos> toFertilize = new LinkedHashSet<>();

	public FruitFarmBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.FRUIT_FARM, pos, state, stack -> stack.is(Items.COCOA_BEANS) || stack.is(Items.SWEET_BERRIES), PlotWorksiteBlockEntity::isBoneMeal);
	}

	private static boolean isRipe(BlockState state) {
		return state.is(Blocks.COCOA) && state.getValue(CocoaBlock.AGE) == CocoaBlock.MAX_AGE
				|| state.is(Blocks.SWEET_BERRY_BUSH) && state.getValue(SweetBerryBushBlock.AGE) == SweetBerryBushBlock.MAX_AGE
				|| CaveVines.hasGlowBerries(state);
	}

	private static boolean isFruitPlant(BlockState state) {
		return state.is(Blocks.COCOA) || state.is(Blocks.SWEET_BERRY_BUSH) || state.hasProperty(CaveVines.BERRIES);
	}

	@Override
	public WorkType getWorkType() {
		return WorkType.FARMING;
	}

	@Override
	protected void scan(ServerLevel level, BlockPos bottom) {
		for (int y = 0; y < HEIGHT; y++) {
			BlockPos pos = bottom.above(y);
			BlockState state = level.getBlockState(pos);
			if (isRipe(state)) {
				toPick.add(pos);
			} else if (isFruitPlant(state)) {
				if (canFertilize(level, pos, state)) {
					toFertilize.add(pos);
				}
			} else if (state.isAir() && findPlant(level, pos) != null) {
				toPlant.add(pos);
			}
		}
	}

	private record Plant(int slot, BlockState state) {
	}

	private @Nullable Plant findPlant(ServerLevel level, BlockPos pos) {
		int cocoa = findSlot(plants, stack -> stack.is(Items.COCOA_BEANS));
		if (cocoa >= 0) {
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				BlockState state = Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.FACING, direction);
				if (state.canSurvive(level, pos)) {
					return new Plant(cocoa, state);
				}
			}
		}
		int berries = findSlot(plants, stack -> stack.is(Items.SWEET_BERRIES));
		BlockState bush = Blocks.SWEET_BERRY_BUSH.defaultBlockState();
		return berries >= 0 && bush.canSurvive(level, pos) ? new Plant(berries, bush) : null;
	}

	@Override
	protected @Nullable Action nextAction(ServerLevel level) {
		if (!toPick.isEmpty()) {
			return new Action(1, () -> pick(level, next(toPick)));
		} else if (!toPlant.isEmpty()) {
			return new Action(1, () -> plant(level, next(toPlant)));
		} else if (!toFertilize.isEmpty() && has(supplies, PlotWorksiteBlockEntity::isBoneMeal)) {
			return new Action(1, () -> fertilize(level, next(toFertilize)));
		}
		return null;
	}

	private boolean pick(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!isRipe(state)) {
			return false;
		}
		List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, pos, null, null, createTool(level, Items.DIAMOND_HOE)));
		BlockState picked;
		if (state.is(Blocks.COCOA)) {
			picked = state.setValue(CocoaBlock.AGE, 0);
			// The bean that stays on the tree.
			drops.stream().filter(stack -> stack.is(Items.COCOA_BEANS)).findFirst().ifPresent(stack -> stack.shrink(1));
		} else if (state.is(Blocks.SWEET_BERRY_BUSH)) {
			picked = state.setValue(SweetBerryBushBlock.AGE, 1);
		} else {
			picked = state.setValue(CaveVines.BERRIES, false);
		}
		if (!canHold(drops, plants, output)) {
			return false;
		}
		level.setBlock(pos, picked, Block.UPDATE_ALL);
		level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
		store(drops, plants, output);
		return true;
	}

	private boolean plant(ServerLevel level, BlockPos pos) {
		Plant plant = findPlant(level, pos);
		if (plant == null || !level.getBlockState(pos).isAir()) {
			return false;
		}
		level.setBlock(pos, plant.state, Block.UPDATE_ALL);
		removeItem(plant.slot, 1);
		return true;
	}

	@Override
	protected void onBoundsChanged() {
		super.onBoundsChanged();
		toPick.clear();
		toPlant.clear();
		toFertilize.clear();
	}
}
