package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import org.jetbrains.annotations.Nullable;

/**
 * Goes home when it wandered too far away, at night, and when it rains. Sleeps when there is a free bed.
 */
public class HomeGoal extends NpcGoal<PlayerOwnedNpc> {

	private static final int BED_RANGE = 6;
	private static final int BED_SEARCH_TIME = 40;

	private final double maxDistance;
	private final double maxDistanceAtNight;
	private int bedDelay;
	private @Nullable BlockPos bed;
	private boolean arrived;

	public HomeGoal(PlayerOwnedNpc npc, double maxDistance, double maxDistanceAtNight) {
		super(npc);
		this.maxDistance = maxDistance;
		this.maxDistanceAtNight = maxDistanceAtNight;
	}

	@Override
	public boolean canUse() {
		BlockPos home = npc.getHome().getPosition();
		return home != null && (npc.shouldBeAtHome() || !isNear(home, npc.shouldSleep() ? maxDistanceAtNight : maxDistance));
	}

	@Override
	public boolean canContinueToUse() {
		return npc.getHome().exists() && (npc.shouldBeAtHome() || !arrived);
	}

	@Override
	public void start() {
		super.start();
		bed = null;
		bedDelay = 0;
		arrived = false;
	}

	@Override
	public void stop() {
		super.stop();
		if (npc.isSleeping()) {
			npc.stopSleeping();
		}
	}

	@Override
	public void tick() {
		BlockPos home = npc.getHome().getPosition();
		if (home == null || npc.isSleeping()) {
			return;
		}
		if (!arrived) {
			if (isNear(home, ACTION_RANGE)) {
				arrived = true;
				stopMoving();
			} else {
				moveTo(home);
			}
			return;
		}
		if (!npc.shouldSleep()) {
			return;
		}
		if (bed == null || !isFreeBed(bed)) {
			if (--bedDelay <= 0) {
				bedDelay = BED_SEARCH_TIME;
				bed = findBed(home);
			}
		} else if (isNear(bed, ACTION_RANGE)) {
			stopMoving();
			npc.startSleeping(bed);
		} else {
			moveTo(bed);
		}
	}

	private boolean isFreeBed(BlockPos pos) {
		BlockState state = npc.level().getBlockState(pos);
		return state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD && !state.getValue(BedBlock.OCCUPIED);
	}

	private @Nullable BlockPos findBed(BlockPos home) {
		// The closest positions come first.
		for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(home, BED_RANGE, BED_RANGE, BED_RANGE)) {
			if (isFreeBed(pos)) {
				return pos.immutable();
			}
		}
		return null;
	}
}
