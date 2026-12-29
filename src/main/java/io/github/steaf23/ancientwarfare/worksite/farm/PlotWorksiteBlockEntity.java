package io.github.steaf23.ancientwarfare.worksite.farm;

import io.github.steaf23.ancientwarfare.worksite.core.BoundedArea;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedWorksiteBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.upgrade.StandardUpgrade;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;

import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.Collection;
import java.util.Iterator;
import java.util.Queue;
import java.util.function.Predicate;

/**
 * A worksite that grows things on the ground. It looks at one spot of its area every tick.
 */
public abstract class PlotWorksiteBlockEntity extends BoundedWorksiteBlockEntity {

	public static final int MAX_SIZE = 16;
	private static final int EXTRA_SIZE = 3;
	private static final int PICKUP_TIME = 20;

	protected final Section output = sections().get(0);
	protected final Section plants = sections().get(1);
	protected final Section supplies = sections().get(2);

	private final Queue<BlockPos> toScan = new ArrayDeque<>();
	private BitSet excluded = new BitSet();

	protected PlotWorksiteBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, Predicate<ItemStack> isPlant, Predicate<ItemStack> isSupply) {
		super(type, pos, state, Section.output(),
				new Section("plants", Section.OUTPUT_SIZE, EXTRA_SIZE, isPlant),
				new Section("supplies", Section.OUTPUT_SIZE + EXTRA_SIZE, EXTRA_SIZE, isSupply));
	}

	protected static boolean isBoneMeal(ItemStack stack) {
		return stack.is(Items.BONE_MEAL);
	}

	protected abstract void scan(ServerLevel level, BlockPos pos);

	@Override
	protected void updateWorksite(ServerLevel level) {
		if (toScan.isEmpty()) {
			for (BlockPos pos : BlockPos.betweenClosed(getBounds().min(), getBounds().max())) {
				if (isTarget(pos)) {
					toScan.add(pos.immutable());
				}
			}
		}
		BlockPos pos = toScan.poll();
		if (pos != null && level.isLoaded(pos)) {
			scan(level, pos);
		}
		if (level.getGameTime() % PICKUP_TIME == 0) {
			pickUpItems(level, _ -> true, plants, output);
		}
	}

	/** The next spot that still is a target. */
	protected static BlockPos next(Collection<BlockPos> positions) {
		Iterator<BlockPos> iterator = positions.iterator();
		BlockPos pos = iterator.next();
		iterator.remove();
		return pos;
	}

	protected boolean canFertilize(ServerLevel level, BlockPos pos, BlockState state) {
		return state.getBlock() instanceof BonemealableBlock plant && plant.isValidBonemealTarget(level, pos, state, BonemealSource.MOB);
	}

	protected boolean fertilize(ServerLevel level, BlockPos pos) {
		int slot = findSlot(supplies, PlotWorksiteBlockEntity::isBoneMeal);
		if (slot < 0 || !canFertilize(level, pos, level.getBlockState(pos)) || !BoneMealItem.growCrop(getItem(slot), level, pos)) {
			return false;
		}
		level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 15);
		setChanged();
		return true;
	}

	@Override
	public int getMaxWidth() {
		return hasUpgrade(StandardUpgrade.SIZE_LARGE) ? MAX_SIZE : hasUpgrade(StandardUpgrade.SIZE_MEDIUM) ? 9 : 5;
	}

	@Override
	protected int getMinY() {
		return getBlockPos().getY();
	}

	@Override
	protected int getMaxY() {
		return getBlockPos().getY();
	}

	@Override
	public boolean hasTargets() {
		return true;
	}

	public BitSet getExcluded() {
		return excluded;
	}

	public void setExcluded(BitSet excluded) {
		this.excluded = excluded;
		onBoundsChanged();
		sync();
	}

	public static int getIndex(BoundedArea bounds, BlockPos pos) {
		return (pos.getZ() - bounds.min().getZ()) * MAX_SIZE + pos.getX() - bounds.min().getX();
	}

	protected boolean isTarget(BlockPos pos) {
		return getBounds().contains(pos) && !excluded.get(getIndex(getBounds(), pos));
	}

	@Override
	protected void onBoundsChanged() {
		toScan.clear();
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		excluded = input.read("excluded", ExtraCodecs.BIT_SET).orElseGet(BitSet::new);
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		output.store("excluded", ExtraCodecs.BIT_SET, excluded);
	}
}
