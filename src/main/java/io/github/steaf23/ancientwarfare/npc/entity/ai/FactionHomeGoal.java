package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.vehicle.WarVehicle;
import net.minecraft.core.BlockPos;

/**
 * Takes the npcs of the factions back to the place they guard. Those that shoot go back when they lost sight of their target,
 * and those that don't fight at night and when they get wet.
 */
public class FactionHomeGoal extends NpcGoal<FactionNpc> {

	private static final double RANGE = 50;
	private static final double LEASH = 30;
	private static final double CLOSE_RANGE = 5;

	private boolean arrived;

	public FactionHomeGoal(FactionNpc npc) {
		super(npc);
	}

	private boolean staysClose() {
		return npc.shouldBeAtHome() || npc.guardsFromAfar() && npc.getTarget() == null;
	}

	@Override
	public NpcTask getTask() {
		return NpcTask.HOME;
	}

	@Override
	public boolean canUse() {
		BlockPos home = npc.getHome().getPosition();
		if (home == null || npc.getVehicle() instanceof WarVehicle || npc.getTarget() != null && !npc.guardsFromAfar()) {
			return false;
		}
		// Without this check, those that wait at home would not even look around.
		return npc.shouldBeAtHome() || !isNear(home, staysClose() ? CLOSE_RANGE : RANGE);
	}

	@Override
	public boolean canContinueToUse() {
		return npc.getHome().exists() && (npc.shouldBeAtHome() || !arrived);
	}

	@Override
	public void start() {
		super.start();
		arrived = false;
	}

	@Override
	public void tick() {
		BlockPos home = npc.getHome().getPosition();
		if (home == null || arrived) {
			return;
		}
		if (isNear(home, staysClose() ? CLOSE_RANGE : LEASH)) {
			arrived = true;
			stopMoving();
		} else {
			moveTo(home);
		}
	}
}
