package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;

/**
 * Shoots its target with a bow, and walks towards it when it can't see it or is too far away.
 */
public class NpcBowGoal extends NpcGoal<BaseNpc> {

	private static final double RANGE = 30;
	private static final int DRAW_TIME = 20;
	private static final int RELOAD_TIME = 15;

	private int reload;

	public NpcBowGoal(BaseNpc npc) {
		super(npc);
	}

	@Override
	public boolean canUse() {
		LivingEntity target = npc.getTarget();
		return npc.isHoldingBow() && target != null && target.isAlive();
	}

	@Override
	public void start() {
		super.start();
		npc.setAggressive(true);
	}

	@Override
	public void stop() {
		super.stop();
		npc.setAggressive(false);
		npc.stopUsingItem();
	}

	@Override
	public void tick() {
		LivingEntity target = npc.getTarget();
		if (target == null) {
			return;
		}
		npc.getLookControl().setLookAt(target, 30, 30);
		reload--;
		boolean canSee = npc.getSensing().hasLineOfSight(target);
		if (canSee && npc.distanceToSqr(target) <= RANGE * RANGE) {
			stopMoving();
		} else {
			moveTo(target.position());
			if (!canSee) {
				npc.stopUsingItem();
				return;
			}
		}
		if (!npc.isUsingItem()) {
			if (reload <= 0) {
				npc.startUsingItem(InteractionHand.MAIN_HAND);
			}
		} else if (npc.getTicksUsingItem() >= DRAW_TIME) {
			float power = BowItem.getPowerForTime(npc.getTicksUsingItem());
			npc.stopUsingItem();
			npc.performRangedAttack(target, power);
			reload = RELOAD_TIME;
		}
	}
}
