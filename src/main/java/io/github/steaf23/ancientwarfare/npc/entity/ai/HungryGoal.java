package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import net.minecraft.core.BlockPos;

/**
 * Refuses to do anything else, and waits at home, while there is nothing to eat.
 */
public class HungryGoal extends NpcGoal<PlayerOwnedNpc> {

	public HungryGoal(PlayerOwnedNpc npc) {
		super(npc);
	}

	@Override
	public NpcTask getTask() {
		return NpcTask.IDLE_HUNGRY;
	}

	@Override
	public boolean canUse() {
		return npc.getTarget() == null && npc.upkeep().isHungry();
	}

	@Override
	public void tick() {
		BlockPos home = npc.getHome().getPosition();
		if (home != null && !isNear(home, ACTION_RANGE)) {
			moveTo(home);
		}
	}
}
