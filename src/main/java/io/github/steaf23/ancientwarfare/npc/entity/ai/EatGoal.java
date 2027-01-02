package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import net.minecraft.core.BlockPos;

/**
 * Gets food from the place where the npc has its upkeep.
 */
public class EatGoal extends NpcGoal<PlayerOwnedNpc> {

	private static final int RETRY_TIME = 20;
	private int delay;

	public EatGoal(PlayerOwnedNpc npc) {
		super(npc);
	}

	@Override
	public NpcTask getTask() {
		return NpcTask.UPKEEP;
	}

	@Override
	public boolean canUse() {
		return npc.upkeep().isHungry() && npc.getUpkeepPos() != null;
	}

	/** Once it is there, it eats until it has enough. */
	@Override
	public boolean canContinueToUse() {
		return npc.getUpkeepPos() != null && npc.upkeep().getTicksRemaining() < npc.getUpkeepAmount();
	}

	@Override
	public void start() {
		super.start();
		delay = 0;
	}

	@Override
	public void tick() {
		BlockPos pos = npc.getUpkeepPos();
		if (pos == null) {
			return;
		}
		if (!isNear(pos, ACTION_RANGE)) {
			moveTo(pos);
		} else {
			stopMoving();
			if (--delay <= 0) {
				delay = RETRY_TIME;
				npc.eatFrom(pos);
			}
		}
	}
}
