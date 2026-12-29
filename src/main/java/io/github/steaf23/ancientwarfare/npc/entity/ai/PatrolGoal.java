package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.order.CombatOrder;
import net.minecraft.core.BlockPos;

/**
 * Walks along the points of its combat order, and waits a moment at each.
 */
public class PatrolGoal extends NpcGoal<PlayerOwnedNpc> {

	private static final int WAIT_TIME = 50;

	private CombatOrder order = CombatOrder.EMPTY;
	private int index;
	private int ticksAtPoint;

	public PatrolGoal(PlayerOwnedNpc npc) {
		super(npc);
	}

	@Override
	public boolean canUse() {
		CombatOrder current = npc.getOrderStack().getOrDefault(AWComponents.COMBAT_ORDER, CombatOrder.EMPTY);
		if (!current.equals(order)) {
			order = current;
			index = 0;
			ticksAtPoint = 0;
		}
		return npc.getTarget() == null && !order.positions().isEmpty() && order.positions().getFirst().dimension().equals(npc.level().dimension());
	}

	@Override
	public void tick() {
		BlockPos pos = order.positions().get(index).pos().above();
		if (ticksAtPoint == 0 && !isNear(pos, 2)) {
			moveTo(pos);
			return;
		}
		stopMoving();
		if (++ticksAtPoint > WAIT_TIME) {
			ticksAtPoint = 0;
			index = (index + 1) % order.positions().size();
		}
	}
}
