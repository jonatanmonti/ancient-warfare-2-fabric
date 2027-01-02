package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import net.minecraft.world.InteractionHand;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;

import java.util.function.DoubleSupplier;

/**
 * Shoots its target with a bow, and walks towards it when it can't see it or is too far away.
 */
public class NpcBowGoal extends NpcGoal<BaseNpc> {

	private static final int DRAW_TIME = 20;

	private final DoubleSupplier range;
	private final int reloadTime;
	private int reload;

	/** @param delay the time between two shots */
	public NpcBowGoal(BaseNpc npc, DoubleSupplier range, int delay) {
		super(npc);
		this.range = range;
		this.reloadTime = delay - DRAW_TIME;
	}

	@Override
	public NpcTask getTask() {
		return NpcTask.ATTACK;
	}

	@Override
	public boolean canUse() {
		LivingEntity target = npc.getTarget();
		return npc.isHoldingBow() && target != null && target.isAlive() && npc.canChase(target);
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
		boolean isClose = npc.standsGround() || npc.distanceToSqr(target) <= Mth.square(range.getAsDouble());
		if (npc.standsGround() || canSee && isClose) {
			stopMoving();
		} else {
			moveTo(target.position());
		}
		if (!canSee || !isClose) {
			npc.stopUsingItem();
			return;
		}
		if (!npc.isUsingItem()) {
			if (reload <= 0) {
				npc.startUsingItem(InteractionHand.MAIN_HAND);
			}
		} else if (npc.getTicksUsingItem() >= DRAW_TIME) {
			float power = BowItem.getPowerForTime(npc.getTicksUsingItem());
			npc.stopUsingItem();
			npc.performRangedAttack(target, power);
			reload = reloadTime;
		}
	}
}
