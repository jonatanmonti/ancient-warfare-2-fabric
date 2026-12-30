package io.github.steaf23.ancientwarfare.worksite.farm;

import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.NetherFungusBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.AzaleaBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Plants saplings, and cuts the trees that grow out of them. With shears it keeps the leaves.
 */
public class TreeFarmBlockEntity extends PlotWorksiteBlockEntity {

	private final Set<BlockPos> toPlant = new LinkedHashSet<>();
	private final Set<BlockPos> toFertilize = new LinkedHashSet<>();
	private final Set<BlockPos> trunks = new LinkedHashSet<>();
	private final Set<BlockPos> leaves = new LinkedHashSet<>();

	public TreeFarmBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.TREE_FARM, pos, state, TreeFarmBlockEntity::isSapling, stack -> isBoneMeal(stack) || isShears(stack));
	}

	private static boolean isSapling(ItemStack stack) {
		return stack.getItem() instanceof BlockItem item && isSapling(item.getBlock());
	}

	private static boolean isSapling(Block block) {
		return block instanceof SaplingBlock || block instanceof AzaleaBlock || block instanceof MushroomBlock || block instanceof NetherFungusBlock || block instanceof ChorusFlowerBlock;
	}

	private static boolean isShears(ItemStack stack) {
		return stack.is(Items.SHEARS);
	}

	@Override
	public WorkType getWorkType() {
		return WorkType.FORESTRY;
	}

	@Override
	protected void scan(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.canBeReplaced()) {
			if (findPlant(level, pos) >= 0) {
				toPlant.add(pos);
			}
		} else if (isSapling(state.getBlock()) && !(state.getBlock() instanceof ChorusFlowerBlock)) {
			if (canFertilize(level, pos, state)) {
				toFertilize.add(pos);
			}
		} else if (trunks.isEmpty() && leaves.isEmpty()) {
			TreeFinder.Tree tree = TreeFinder.find(level, pos);
			trunks.addAll(tree.trunks());
			leaves.addAll(tree.leaves());
			setChanged();
		}
	}

	private int findPlant(ServerLevel level, BlockPos pos) {
		return findSlot(plants, stack -> stack.getItem() instanceof BlockItem item && item.getBlock().defaultBlockState().canSurvive(level, pos));
	}

	@Override
	protected @Nullable Action nextAction(ServerLevel level) {
		if (!leaves.isEmpty()) {
			boolean shear = has(supplies, TreeFarmBlockEntity::isShears);
			return new Action(shear ? 1 : 1 / 10.0, () -> cut(level, leaves, createTool(level, shear ? Items.SHEARS : Items.DIAMOND_AXE)));
		} else if (!trunks.isEmpty()) {
			return new Action(1 / 2.0, () -> cut(level, trunks, createTool(level, Items.DIAMOND_AXE)));
		} else if (!toPlant.isEmpty()) {
			return new Action(1, () -> plant(level, next(toPlant)));
		} else if (!toFertilize.isEmpty() && has(supplies, PlotWorksiteBlockEntity::isBoneMeal)) {
			return new Action(1, () -> fertilize(level, next(toFertilize)));
		}
		return null;
	}

	private boolean cut(ServerLevel level, Set<BlockPos> positions, ItemStack tool) {
		// Things that decayed or were cut by someone else in the meantime.
		positions.removeIf(pos -> !TreeFinder.isPartOfTree(level.getBlockState(pos)));
		if (positions.isEmpty()) {
			return false;
		}
		BlockPos pos = positions.iterator().next();
		// Chorus flowers only drop when a player breaks them.
		List<ItemStack> extra = level.getBlockState(pos).is(Blocks.CHORUS_FLOWER) ? List.of(new ItemStack(Items.CHORUS_FLOWER)) : List.of();
		if (!harvest(level, pos, tool, extra, plants, output)) {
			return false;
		}
		positions.remove(pos);
		return true;
	}

	private boolean plant(ServerLevel level, BlockPos pos) {
		int slot = findPlant(level, pos);
		if (slot < 0 || !level.getBlockState(pos).canBeReplaced()) {
			return false;
		}
		BlockState sapling = ((BlockItem) getItem(slot).getItem()).getBlock().defaultBlockState();
		level.setBlock(pos, sapling, Block.UPDATE_ALL);
		sapling.getSounds(level).placeSound().ifPresent(sound -> level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0f, 0.8f));
		removeItem(slot, 1);
		return true;
	}

	@Override
	protected void onBoundsChanged() {
		super.onBoundsChanged();
		toPlant.clear();
		toFertilize.clear();
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		trunks.clear();
		trunks.addAll(input.read("trunks", BlockPos.CODEC.listOf()).orElse(List.of()));
		leaves.clear();
		leaves.addAll(input.read("leaves", BlockPos.CODEC.listOf()).orElse(List.of()));
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		output.store("trunks", BlockPos.CODEC.listOf(), List.copyOf(trunks));
		output.store("leaves", BlockPos.CODEC.listOf(), List.copyOf(leaves));
	}
}
