package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.order.RoutingOrder;
import io.github.steaf23.ancientwarfare.npc.order.TradeOrder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;

/**
 * Walks along the stops of its trade order and waits for customers there. Restocks after the stops where it has to.
 */
public class TraderGoal extends NpcGoal<PlayerOwnedNpc> {

	private TradeOrder order = TradeOrder.EMPTY;
	private final RouteStep step;
	private int stop;
	private int ticksAtStop;
	/** The point that it restocks at, or -1 when it isn't restocking. */
	private int restockPoint = -1;

	public TraderGoal(PlayerOwnedNpc npc) {
		super(npc);
		step = new RouteStep(npc);
	}

	@Override
	public boolean canUse() {
		TradeOrder current = npc.getOrderStack().getOrDefault(AWComponents.TRADE_ORDER, TradeOrder.EMPTY);
		if (!current.equals(order)) {
			order = current;
			stop = 0;
			ticksAtStop = 0;
			// Get something to sell first.
			restockPoint = order.restock().isEmpty() ? -1 : 0;
			step.reset();
		}
		return !order.stops().isEmpty() && !npc.upkeep().isHungry() && !npc.shouldBeAtHome();
	}

	@Override
	public void tick() {
		if (npc.getCustomer() != null) {
			stopMoving();
			npc.getLookControl().setLookAt(npc.getCustomer());
			return;
		}
		if (restockPoint >= 0) {
			restock();
			return;
		}
		TradeOrder.Stop current = order.stops().get(stop);
		if (isHere(current.pos())) {
			BlockPos pos = current.pos().pos().above();
			if (ticksAtStop == 0 && !isNear(pos, 2)) {
				moveTo(pos);
				return;
			}
			stopMoving();
			if (++ticksAtStop <= current.delay()) {
				return;
			}
		}
		ticksAtStop = 0;
		stop = (stop + 1) % order.stops().size();
		if (current.restock() && !order.restock().isEmpty()) {
			restockPoint = 0;
			step.reset();
		}
	}

	private void restock() {
		RoutingOrder.Point point = order.restock().get(restockPoint);
		if (isHere(point.pos())) {
			if (!isNear(point.pos().pos(), ACTION_RANGE)) {
				moveTo(point.pos().pos());
				return;
			}
			stopMoving();
			if (!step.tick(point)) {
				return;
			}
		}
		step.reset();
		restockPoint = restockPoint + 1 < order.restock().size() ? restockPoint + 1 : -1;
	}

	private boolean isHere(GlobalPos pos) {
		return pos.dimension().equals(npc.level().dimension());
	}
}
