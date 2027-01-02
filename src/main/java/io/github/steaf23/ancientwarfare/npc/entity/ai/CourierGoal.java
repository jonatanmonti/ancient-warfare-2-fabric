package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.playerowned.OrderProgress;
import org.jetbrains.annotations.Nullable;
import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.order.RoutingOrder;

/**
 * Carries items around in its backpack, along the points of its routing order.
 */
public class CourierGoal extends NpcGoal<PlayerOwnedNpc> {

	private @Nullable RoutingOrder order;
	private final OrderProgress progress;
	private final RouteStep step;

	public CourierGoal(PlayerOwnedNpc npc) {
		super(npc);
		step = new RouteStep(npc);
		progress = npc.orderProgress();
	}

	@Override
	public NpcTask getTask() {
		return NpcTask.WORK;
	}

	@Override
	public boolean canUse() {
		RoutingOrder current = npc.getOrderStack().getOrDefault(AWComponents.ROUTING_ORDER, RoutingOrder.EMPTY);
		if (!current.equals(order)) {
			if (order != null || progress.index >= current.points().size()) {
				progress.reset();
			}
			order = current;
			step.reset();
		}
		return !order.points().isEmpty() && npc.getBackpack() != null && !npc.upkeep().isHungry() && !npc.shouldBeAtHome();
	}

	@Override
	public void tick() {
		RoutingOrder.Point point = order.points().get(progress.index);
		boolean here = point.pos().dimension().equals(npc.level().dimension());
		if (here && !isNear(point.pos().pos(), ACTION_RANGE)) {
			moveTo(point.pos().pos());
			return;
		}
		stopMoving();
		if (!here || step.tick(point)) {
			progress.index = (progress.index + 1) % order.points().size();
			step.reset();
		}
	}
}
