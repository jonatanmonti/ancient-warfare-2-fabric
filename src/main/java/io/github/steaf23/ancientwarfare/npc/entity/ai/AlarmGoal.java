package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import net.minecraft.core.BlockPos;

/** Comes to the place where it gets its food while the alarm of its town hall is on. */
public class AlarmGoal extends NpcGoal<PlayerOwnedNpc> {

	public AlarmGoal(PlayerOwnedNpc npc) {
		super(npc);
	}

	@Override
	public NpcTask getTask() {
		return NpcTask.ALARM;
	}

	@Override
	public boolean canUse() {
		return npc.isAlarmed() && npc.getUpkeepPos() != null;
	}

	@Override
	public void tick() {
		BlockPos pos = npc.getUpkeepPos();
		if (pos == null) {
			return;
		}
		if (isNear(pos, ACTION_RANGE)) {
			stopMoving();
		} else {
			moveTo(pos);
		}
	}
}
