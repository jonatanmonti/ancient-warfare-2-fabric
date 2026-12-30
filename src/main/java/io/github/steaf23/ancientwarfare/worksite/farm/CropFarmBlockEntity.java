package io.github.steaf23.ancientwarfare.worksite.farm;

import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Tills, plants, fertilizes and harvests.
 */
public class CropFarmBlockEntity extends PlotWorksiteBlockEntity {

	private static final double COST = 1 / 5.0;
	private static final int MAX_STALK_HEIGHT = 10;

	private final Set<BlockPos> toTill = new LinkedHashSet<>();
	private final Set<BlockPos> toPlant = new LinkedHashSet<>();
	private final Set<BlockPos> toHarvest = new LinkedHashSet<>();
	private final Set<BlockPos> toFertilize = new LinkedHashSet<>();

	public CropFarmBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.CROP_FARM, pos, state, CropFarmBlockEntity::isPlantable, PlotWorksiteBlockEntity::isBoneMeal);
	}

	private static boolean isPlantable(ItemStack stack) {
		return stack.getItem() instanceof BlockItem item && !(item.getBlock() instanceof SaplingBlock)
				&& (item.getBlock() instanceof VegetationBlock || isStalk(item.getBlock()));
	}

	/** Plants that are cut above the lowest block, which grows again. */
	private static boolean isStalk(Block block) {
		return block instanceof SugarCaneBlock || block instanceof CactusBlock || block instanceof BambooStalkBlock;
	}

	private static boolean isTillable(BlockState state) {
		return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.DIRT_PATH);
	}

	private static boolean isGourd(BlockState state) {
		return state.is(Blocks.PUMPKIN) || state.is(Blocks.MELON);
	}

	private static boolean isMature(BlockState state) {
		return switch (state.getBlock()) {
			case CropBlock crop -> crop.isMaxAge(state);
			case NetherWartBlock _ -> state.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE;
			case PitcherCropBlock _ -> state.getValue(PitcherCropBlock.AGE) == PitcherCropBlock.MAX_AGE && state.getValue(PitcherCropBlock.HALF) == DoubleBlockHalf.LOWER;
			case MushroomBlock _ -> true;
			default -> state.is(Blocks.TORCHFLOWER) || isGourd(state);
		};
	}

	@Override
	public WorkType getWorkType() {
		return WorkType.FARMING;
	}

	@Override
	protected void scan(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.canBeReplaced()) {
			if (findPlant(level, pos) >= 0) {
				toPlant.add(pos);
			} else if (isTillable(level.getBlockState(pos.below()))) {
				toTill.add(pos.below());
			}
			return;
		}
		if (state.getBlock() instanceof StemBlock || state.getBlock() instanceof AttachedStemBlock) {
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				if (isGourd(level.getBlockState(pos.relative(direction)))) {
					toHarvest.add(pos.relative(direction));
				}
			}
		} else if (isStalk(state.getBlock()) ? level.getBlockState(pos.above()).is(state.getBlock()) : isMature(state)) {
			toHarvest.add(pos);
		}
		if (!(state.getBlock() instanceof SweetBerryBushBlock) && !(state.getBlock() instanceof MushroomBlock) && !isStalk(state.getBlock())
				&& state.getBlock() instanceof VegetationBlock && canFertilize(level, pos, state)) {
			toFertilize.add(pos);
		}
	}

	/** @return the slot of something that can grow at this spot, or -1. */
	private int findPlant(ServerLevel level, BlockPos pos) {
		return findSlot(plants, stack -> stack.getItem() instanceof BlockItem item && item.getBlock().defaultBlockState().canSurvive(level, pos));
	}

	@Override
	protected @Nullable Action nextAction(ServerLevel level) {
		if (!toHarvest.isEmpty()) {
			return new Action(COST, () -> harvestCrop(level, next(toHarvest)));
		} else if (!toFertilize.isEmpty() && has(supplies, PlotWorksiteBlockEntity::isBoneMeal)) {
			return new Action(COST, () -> fertilize(level, next(toFertilize)));
		} else if (!toPlant.isEmpty()) {
			return new Action(COST, () -> plant(level, next(toPlant)));
		} else if (!toTill.isEmpty()) {
			return new Action(COST, () -> till(level, next(toTill)));
		}
		return null;
	}

	private boolean till(ServerLevel level, BlockPos pos) {
		if (!isTillable(level.getBlockState(pos)) || !level.getBlockState(pos.above()).canBeReplaced()) {
			return false;
		}
		if (!level.getBlockState(pos.above()).isAir()) {
			level.destroyBlock(pos.above(), false);
		}
		level.setBlock(pos, Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_ALL);
		level.playSound(null, pos, SoundEvents.HOE_TILL.value(), SoundSource.BLOCKS, 1.0f, 1.0f);
		return true;
	}

	private boolean plant(ServerLevel level, BlockPos pos) {
		int slot = findPlant(level, pos);
		if (slot < 0 || !level.getBlockState(pos).canBeReplaced()) {
			return false;
		}
		place(level, pos, ((BlockItem) getItem(slot).getItem()).getBlock().defaultBlockState());
		removeItem(slot, 1);
		return true;
	}

	private static void place(ServerLevel level, BlockPos pos, BlockState state) {
		level.setBlock(pos, state, Block.UPDATE_ALL);
		state.getSounds(level).placeSound().ifPresent(sound -> level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0f, 0.8f));
	}

	private boolean harvestCrop(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		ItemStack tool = createTool(level, Items.DIAMOND_HOE);
		if (isStalk(state.getBlock())) {
			return harvestStalk(level, pos, state.getBlock(), tool);
		}
		if (!isMature(state)) {
			return false;
		}
		List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, pos, null, null, tool));
		if (!canHold(drops, plants, output) || !level.destroyBlock(pos, false)) {
			return false;
		}
		// Puts one of the seeds back right away.
		BlockState seedling = state.getBlock().defaultBlockState();
		if (!isGourd(state) && seedling.canSurvive(level, pos)) {
			for (ItemStack drop : drops) {
				if (drop.getItem() instanceof BlockItem item && item.getBlock() == state.getBlock()) {
					drop.shrink(1);
					place(level, pos, seedling);
					break;
				}
			}
		}
		store(drops, plants, output);
		return true;
	}

	private boolean harvestStalk(ServerLevel level, BlockPos pos, Block block, ItemStack tool) {
		List<BlockPos> stalk = new ArrayList<>();
		List<ItemStack> drops = new ArrayList<>();
		for (BlockPos current = pos.above(); stalk.size() < MAX_STALK_HEIGHT && level.getBlockState(current).is(block); current = current.above()) {
			stalk.addFirst(current);
			drops.addAll(Block.getDrops(level.getBlockState(current), level, current, null, null, tool));
		}
		if (stalk.isEmpty() || !canHold(drops, plants, output)) {
			return false;
		}
		// From the top down, so nothing breaks by itself.
		stalk.forEach(current -> level.destroyBlock(current, false));
		store(drops, plants, output);
		return true;
	}

	@Override
	protected void onBoundsChanged() {
		super.onBoundsChanged();
		toTill.clear();
		toPlant.clear();
		toHarvest.clear();
		toFertilize.clear();
	}
}
