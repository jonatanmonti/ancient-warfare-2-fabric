package io.github.steaf23.ancientwarfare.worksite.quarry;

import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedArea;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedWorksiteBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.core.WorksiteUpgrade;
import io.github.steaf23.ancientwarfare.worksite.upgrade.StandardUpgrade;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Digs away everything below it, chunk by chunk and from the top down.
 */
public class QuarryBlockEntity extends BoundedWorksiteBlockEntity {

	/** How many blocks that can't be dug it passes by in a single tick. */
	private static final int MAX_STEPS = 512;

	private @Nullable BlockPos current;
	private boolean finished = false;

	public QuarryBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.QUARRY, pos, state, Section.output());
	}

	@Override
	public WorkType getWorkType() {
		return WorkType.MINING;
	}

	@Override
	public int getMaxWidth() {
		return hasUpgrade(StandardUpgrade.QUARRY_LARGE) ? 64 : hasUpgrade(StandardUpgrade.QUARRY_MEDIUM) ? 32 : 16;
	}

	@Override
	protected int getMinY() {
		return Math.min(getMaxY(), level == null ? getMaxY() : level.getMinY());
	}

	@Override
	protected int getMaxY() {
		return getBlockPos().getY() - 1;
	}

	@Override
	public Set<? extends WorksiteUpgrade> possibleUpgrades() {
		return Set.of(StandardUpgrade.ENCHANTED_TOOLS_1, StandardUpgrade.ENCHANTED_TOOLS_2,
				StandardUpgrade.TOOL_QUALITY_1, StandardUpgrade.TOOL_QUALITY_2, StandardUpgrade.TOOL_QUALITY_3,
				StandardUpgrade.QUARRY_MEDIUM, StandardUpgrade.QUARRY_LARGE, StandardUpgrade.QUARRY_CHUNK_LOADER);
	}

	@Override
	public void installUpgrade(WorksiteUpgrade upgrade) {
		// Better tools could take what had to be left behind.
		onBoundsChanged();
		super.installUpgrade(upgrade);
	}

	@Override
	protected void onBoundsChanged() {
		current = null;
		finished = false;
	}

	private BlockPos getCurrent() {
		if (current == null) {
			BoundedArea bounds = getBounds();
			current = bounds.min().atY(bounds.max().getY());
		}
		return current;
	}

	@Override
	protected Set<ChunkPos> getChunksToLoad() {
		return new HashSet<>(List.of(ChunkPos.containing(getCurrent())));
	}

	@Override
	protected @Nullable Action nextAction(ServerLevel level) {
		return finished ? null : new Action(1, () -> dig(level));
	}

	private boolean dig(ServerLevel level) {
		for (int steps = 0; !canDig(level, getCurrent()); steps++) {
			if (steps >= MAX_STEPS) {
				return false;
			}
			if (!advance()) {
				finished = true;
				setChanged();
				return false;
			}
		}
		return harvest(level, getCurrent(), createTool(level, Items.NETHERITE_PICKAXE), List.of(), sections().getFirst());
	}

	/** @return whether there is anything left. */
	private boolean advance() {
		BoundedArea bounds = getBounds();
		BlockPos pos = getCurrent();
		int chunkX = pos.getX() & ~15;
		int chunkZ = pos.getZ() & ~15;
		int startX = Math.max(bounds.min().getX(), chunkX);
		int startZ = Math.max(bounds.min().getZ(), chunkZ);
		if (pos.getX() < Math.min(bounds.max().getX(), chunkX + 15)) {
			current = pos.east();
		} else if (pos.getZ() < Math.min(bounds.max().getZ(), chunkZ + 15)) {
			current = new BlockPos(startX, pos.getY(), pos.getZ() + 1);
		} else if (pos.getY() > bounds.min().getY()) {
			current = new BlockPos(startX, pos.getY() - 1, startZ);
		} else {
			if (chunkX + 16 <= bounds.max().getX()) {
				current = new BlockPos(chunkX + 16, bounds.max().getY(), startZ);
			} else if (chunkZ + 16 <= bounds.max().getZ()) {
				current = new BlockPos(bounds.min().getX(), bounds.max().getY(), chunkZ + 16);
			} else {
				return false;
			}
			updateChunkLoading();
		}
		setChanged();
		return true;
	}

	private boolean canDig(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.getDestroySpeed(level, pos) < 0) {
			return false;
		}
		if (state.is(BlockTags.NEEDS_DIAMOND_TOOL)) {
			return hasUpgrade(StandardUpgrade.TOOL_QUALITY_2) || hasUpgrade(StandardUpgrade.TOOL_QUALITY_3);
		}
		return !state.is(BlockTags.NEEDS_IRON_TOOL)
				|| hasUpgrade(StandardUpgrade.TOOL_QUALITY_1) || hasUpgrade(StandardUpgrade.TOOL_QUALITY_2) || hasUpgrade(StandardUpgrade.TOOL_QUALITY_3);
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		current = input.read("current", BlockPos.CODEC).orElse(null);
		finished = input.getBooleanOr("finished", false);
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable("current", BlockPos.CODEC, current);
		output.putBoolean("finished", finished);
	}
}
