package io.github.steaf23.ancientwarfare.npc.entity.ai;

import java.util.stream.Stream;
import java.util.Comparator;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.OrderProgress;
import org.jetbrains.annotations.Nullable;
import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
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

	private @Nullable TradeOrder order;
	private final OrderProgress progress;
	private final RouteStep step;
	/** Where it waits for the night or the rain to pass. */
	private @Nullable BlockPos shelter;

	public TraderGoal(PlayerOwnedNpc npc) {
		super(npc);
		step = new RouteStep(npc);
		progress = npc.orderProgress();
	}

	@Override
	public NpcTask getTask() {
		return npc.shouldBeAtHome() ? NpcTask.HOME : NpcTask.WORK;
	}

	@Override
	public boolean canUse() {
		TradeOrder current = npc.getOrderStack().getOrDefault(AWComponents.TRADE_ORDER, TradeOrder.EMPTY);
		if (!current.equals(order)) {
			if (order != null || progress.index >= current.stops().size() || progress.restockPoint >= current.restock().size() || progress.index == 0 && progress.ticks == 0) {
				progress.reset();
				// Get something to sell first.
				progress.restockPoint = current.restock().isEmpty() ? -1 : 0;
			}
			order = current;
			step.reset();
		}
		return !order.stops().isEmpty() && !npc.upkeep().isHungry() && (!npc.shouldBeAtHome() || findShelter() != null);
	}

	@Override
	public void tick() {
		if (npc.getCustomer() != null) {
			stopMoving();
			npc.getLookControl().setLookAt(npc.getCustomer());
			return;
		}
		if (npc.shouldBeAtHome()) {
			if (shelter == null) {
				shelter = findShelter();
			}
			if (shelter != null) {
				if (isNear(shelter, 2)) {
					stopMoving();
				} else {
					moveTo(shelter);
				}
			}
			return;
		}
		shelter = null;
		if (progress.restockPoint >= 0) {
			restock();
			return;
		}
		TradeOrder.Stop current = order.stops().get(progress.index);
		if (isHere(current.pos())) {
			BlockPos pos = current.pos().pos().above();
			if (progress.ticks == 0 && !isNear(pos, 2)) {
				moveTo(pos);
				return;
			}
			stopMoving();
			if (++progress.ticks <= current.delay()) {
				return;
			}
		}
		progress.ticks = 0;
		progress.index = (progress.index + 1) % order.stops().size();
		if (current.restock() && !order.restock().isEmpty()) {
			progress.restockPoint = 0;
			step.reset();
		}
	}

	/** It stays on its route: at the stop it goes to or the one it comes from, whichever is closer. */
	private @Nullable BlockPos findShelter() {
		TradeOrder.Stop next = order.stops().get(progress.index);
		TradeOrder.Stop last = order.stops().get(Math.floorMod(progress.index - 1, order.stops().size()));
		return Stream.of(next, last)
				.filter(stop -> isHere(stop.pos()))
				.map(stop -> stop.pos().pos().above())
				.min(Comparator.comparingDouble(pos -> pos.distToCenterSqr(npc.position())))
				.orElse(null);
	}

	private void restock() {
		RoutingOrder.Point point = order.restock().get(progress.restockPoint);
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
		progress.restockPoint = progress.restockPoint + 1 < order.restock().size() ? progress.restockPoint + 1 : -1;
	}

	private boolean isHere(GlobalPos pos) {
		return pos.dimension().equals(npc.level().dimension());
	}
}
