package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.core.util.OwnedBlockEntity;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.core.backpack.BackpackContainer;
import io.github.steaf23.ancientwarfare.core.util.SidedContainer;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.order.RoutingOrder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;

/**
 * Moves items between the backpack of an npc and the inventory it stands at. That takes longer when there is more to move.
 */
class RouteStep {

	private static final int MIN_TIME = 20;
	private static final int FASTER = 30;

	private final PlayerOwnedNpc npc;
	private int ticksLeft = -1;

	RouteStep(PlayerOwnedNpc npc) {
		this.npc = npc;
	}

	void reset() {
		ticksLeft = -1;
	}

	/** Can't take anything from the blocks of someone else. */
	private boolean canUse(BlockPos pos) {
		return !(npc.level().getBlockEntity(pos) instanceof OwnedBlockEntity owned) || npc.obeys(owned.getOwner());
	}

	/** Has to be called every tick when the npc is at the point. Returns whether it is ready to go to the next one. */
	boolean tick(RoutingOrder.Point point) {
		BlockPos pos = point.pos().pos();
		npc.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
		if (ticksLeft < 0) {
			BackpackContainer backpack = npc.getBackpack();
			SidedContainer target = canUse(pos) ? SidedContainer.at(npc.level(), pos, point.side()) : null;
			int stacks = backpack == null || target == null ? 0 : point.run(SidedContainer.of(backpack), target);
			if (stacks > 0) {
				npc.addExperience(stacks * AWConfig.npcXpPerItemMoved);
			}
			ticksLeft = Math.max(MIN_TIME, (AWConfig.npcWorkTicks - FASTER - npc.getLevel()) * stacks);
		}
		if (ticksLeft > MIN_TIME && ticksLeft % 10 == 0) {
			npc.swingForAttack(InteractionHand.MAIN_HAND);
		}
		return --ticksLeft < 0;
	}
}
