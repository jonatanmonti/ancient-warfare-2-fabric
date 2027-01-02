package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * Runs from enemies, to its home or its town hall when it has one. It stays away longer every time that it gets scared.
 */
public class FleeGoal extends NpcGoal<PlayerOwnedNpc> {

	private static final double SIGHT_RANGE = 16;
	private static final int SEARCH_TIME = 5;
	private static final int STAY_AWAY_TIME = 50;
	private static final int MAX_FEAR = 600;

	private int searchDelay;
	private int time;
	private int fear;
	private @Nullable LivingEntity enemy;
	private @Nullable Vec3 awayPos;
	private int ticks;
	/** There is an enemy at its home. */
	private boolean isHomeLost;

	public FleeGoal(PlayerOwnedNpc npc) {
		super(npc);
	}

	@Override
	public NpcTask getTask() {
		return NpcTask.FLEE;
	}

	@Override
	public int getTaskMask() {
		return super.getTaskMask() | NpcTask.HOME.mask() | (isHomeLost ? NpcTask.ALARM.mask() : 0);
	}

	@Override
	public boolean canUse() {
		fear = Math.max(0, fear - 1);
		if (--searchDelay > 0) {
			return false;
		}
		searchDelay = reducedTickDelay(SEARCH_TIME);
		enemy = findEnemy();
		return enemy != null;
	}

	@Override
	public boolean canContinueToUse() {
		return time > 0;
	}

	@Override
	public void start() {
		super.start();
		time = STAY_AWAY_TIME + fear;
		fear = Math.min(MAX_FEAR, fear + STAY_AWAY_TIME);
		awayPos = null;
		ticks = 0;
		isHomeLost = false;
	}

	@Override
	public void stop() {
		super.stop();
		enemy = null;
	}

	@Override
	public void tick() {
		time--;
		if (++ticks % STAY_AWAY_TIME == 0) {
			callSoldiers();
		}
		if (time % SEARCH_TIME == 0) {
			LivingEntity found = findEnemy();
			if (found != null) {
				enemy = found;
				time = Math.max(time, STAY_AWAY_TIME);
			}
		}
		BlockPos home = npc.getHome().getPosition();
		isHomeLost = home != null && isEnemyAt(home);
		BlockPos shelter = home == null || isHomeLost ? npc.getTownHallPos() : home;
		if (shelter != null && !isEnemyAt(shelter)) {
			if (!isNear(shelter, ACTION_RANGE)) {
				moveTo(shelter);
			}
			return;
		}
		if (enemy != null && (awayPos == null || npc.getNavigation().isDone())) {
			awayPos = DefaultRandomPos.getPosAway(npc, 16, 7, enemy.position());
		}
		if (awayPos != null) {
			moveTo(awayPos);
		}
	}

	private boolean isEnemyAt(BlockPos pos) {
		return enemy != null && enemy.isAlive() && enemy.distanceToSqr(Vec3.atCenterOf(pos)) < SIGHT_RANGE;
	}

	private void callSoldiers() {
		npc.level().getEntitiesOfClass(PlayerOwnedNpc.class, npc.getBoundingBox().inflate(SIGHT_RANGE, 3, SIGHT_RANGE),
						other -> other.getSubtype().equals("soldier") && npc.isFriendOf(other) && npc.hasLineOfSight(other))
				.forEach(soldier -> soldier.respondToDistress(npc));
	}

	private @Nullable LivingEntity findEnemy() {
		return npc.level().getEntitiesOfClass(LivingEntity.class, npc.getBoundingBox().inflate(SIGHT_RANGE, 3, SIGHT_RANGE),
						e -> e.isAlive() && npc.isHostileTowards(e) && npc.hasLineOfSight(e))
				.stream().min(Comparator.comparingDouble(npc::distanceToSqr)).orElse(null);
	}
}
