package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.playerowned.OrderProgress;
import org.jetbrains.annotations.Nullable;
import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.order.CombatOrder;
import net.minecraft.core.BlockPos;

/**
 * Walks along the points of its combat order, and waits a moment at each.
 */
public class PatrolGoal extends NpcGoal<PlayerOwnedNpc> {

	private static final int WAIT_TIME = 50;

	private @Nullable CombatOrder order;
	private final OrderProgress progress;

	public PatrolGoal(PlayerOwnedNpc npc) {
		super(npc);
		progress = npc.orderProgress();
	}

	@Override
	public NpcTask getTask() {
		return NpcTask.PATROL;
	}

	@Override
	public boolean canUse() {
		CombatOrder current = npc.getOrderStack().getOrDefault(AWComponents.COMBAT_ORDER, CombatOrder.EMPTY);
		if (!current.equals(order)) {
			if (order != null || progress.index >= current.positions().size()) {
				progress.reset();
			}
			order = current;
		}
		return npc.getTarget() == null && !order.positions().isEmpty() && order.positions().getFirst().dimension().equals(npc.level().dimension());
	}

	@Override
	public void tick() {
		BlockPos pos = order.positions().get(progress.index).pos().above();
		if (progress.ticks == 0 && !isNear(pos, 2)) {
			moveTo(pos);
			return;
		}
		stopMoving();
		if (++progress.ticks > WAIT_TIME) {
			progress.ticks = 0;
			progress.index = (progress.index + 1) % order.positions().size();
		}
	}
}
