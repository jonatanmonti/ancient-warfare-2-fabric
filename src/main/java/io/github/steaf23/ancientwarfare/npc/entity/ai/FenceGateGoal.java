package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/** Opens the fence gates on its way, and closes them behind it. Together with {@link NpcNavigation}, that finds a way through them. */
public class FenceGateGoal extends Goal {

	private static final double RANGE_SQUARED = 2.25;

	private final BaseNpc npc;
	private final Set<BlockPos> opened = new HashSet<>();

	public FenceGateGoal(BaseNpc npc) {
		this.npc = npc;
	}

	@Override
	public boolean canUse() {
		return !opened.isEmpty() || npc.getNavigation().isInProgress() && npc.getNavigation().getNodeEvaluator().canOpenDoors();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void stop() {
		opened.forEach(pos -> setOpen(pos, false));
		opened.clear();
	}

	@Override
	public void tick() {
		for (Iterator<BlockPos> it = opened.iterator(); it.hasNext(); ) {
			BlockPos pos = it.next();
			if (distanceTo(pos) > RANGE_SQUARED && npc.level().getEntitiesOfClass(BaseNpc.class, new AABB(pos).inflate(0.5), other -> other != npc && !other.isHostileTowards(npc)).isEmpty()) {
				it.remove();
				setOpen(pos, false);
			}
		}
		Path path = npc.getNavigation().getPath();
		if (path == null || path.isDone() || !npc.getNavigation().getNodeEvaluator().canOpenDoors()) {
			return;
		}
		int next = path.getNextNodeIndex();
		for (int i = Math.max(0, next - 1); i < Math.min(path.getNodeCount(), next + 2); i++) {
			BlockPos pos = path.getNodePos(i);
			if (distanceTo(pos) <= RANGE_SQUARED && setOpen(pos, true)) {
				opened.add(pos);
				if (setOpen(pos.above(), true)) {
					opened.add(pos.above());
				}
			}
		}
	}

	private double distanceTo(BlockPos pos) {
		return Vec3.atCenterOf(pos).subtract(npc.position()).horizontalDistanceSqr();
	}

	private boolean setOpen(BlockPos pos, boolean open) {
		BlockState state = npc.level().getBlockState(pos);
		if (!(state.getBlock() instanceof FenceGateBlock) || state.getValue(FenceGateBlock.OPEN) == open) {
			return false;
		}
		state = state.setValue(FenceGateBlock.OPEN, open);
		if (open && state.getValue(FenceGateBlock.FACING) == npc.getDirection().getOpposite()) {
			state = state.setValue(FenceGateBlock.FACING, npc.getDirection());
		}
		npc.level().setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
		npc.level().playSound(null, pos, open ? SoundEvents.FENCE_GATE_OPEN : SoundEvents.FENCE_GATE_CLOSE, SoundSource.BLOCKS, 1, npc.getRandom().nextFloat() * 0.1f + 0.9f);
		npc.level().gameEvent(npc, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
		return true;
	}
}
