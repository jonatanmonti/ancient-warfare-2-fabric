package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.order.RoutingOrder;

/**
 * Carries items around in its backpack, along the points of its routing order.
 */
public class CourierGoal extends NpcGoal<PlayerOwnedNpc> {

	private RoutingOrder order = RoutingOrder.EMPTY;
	private final RouteStep step;
	private int index;

	public CourierGoal(PlayerOwnedNpc npc) {
		super(npc);
		step = new RouteStep(npc);
	}

	@Override
	public boolean canUse() {
		RoutingOrder current = npc.getOrderStack().getOrDefault(AWComponents.ROUTING_ORDER, RoutingOrder.EMPTY);
		if (!current.equals(order)) {
			order = current;
			index = 0;
			step.reset();
		}
		return !order.points().isEmpty() && npc.getBackpack() != null && !npc.upkeep().isHungry() && !npc.shouldBeAtHome();
	}

	@Override
	public void tick() {
		RoutingOrder.Point point = order.points().get(index);
		boolean here = point.pos().dimension().equals(npc.level().dimension());
		if (here && !isNear(point.pos().pos(), ACTION_RANGE)) {
			moveTo(point.pos().pos());
			return;
		}
		stopMoving();
		if (!here || step.tick(point)) {
			index = (index + 1) % order.points().size();
			step.reset();
		}
	}
}
