package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;

/** Runs to a friend who fled from an enemy, to fight whatever is there. */
public class DistressGoal extends NpcGoal<PlayerOwnedNpc> {

	private static final double RANGE = 2;

	public DistressGoal(PlayerOwnedNpc npc) {
		super(npc);
	}

	@Override
	public NpcTask getTask() {
		return NpcTask.FOLLOW;
	}

	@Override
	public int getTaskMask() {
		return super.getTaskMask() | NpcTask.ATTACK.mask();
	}

	@Override
	public boolean canUse() {
		PlayerOwnedNpc other = npc.getDistressedNpc();
		if (other == null) {
			return false;
		}
		if (!other.isAlive() || other.level() != npc.level() || npc.distanceToSqr(other) <= RANGE * RANGE) {
			npc.respondToDistress(null);
			return false;
		}
		return true;
	}

	@Override
	public void tick() {
		PlayerOwnedNpc other = npc.getDistressedNpc();
		if (other != null) {
			npc.getLookControl().setLookAt(other, 10, 30);
			moveTo(other.position());
		}
	}
}
