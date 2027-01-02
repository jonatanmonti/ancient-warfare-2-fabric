package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.BooleanSupplier;

/** Throws potions at its target, from close by. */
public class PotionGoal extends NpcGoal<FactionNpc> {

	private static final double RANGE_SQUARED = 20;
	private static final int DELAY = 80;

	private final BooleanSupplier isPriest;
	private int delay;

	public PotionGoal(FactionNpc npc, BooleanSupplier isPriest) {
		super(npc);
		this.isPriest = isPriest;
	}

	@Override
	public NpcTask getTask() {
		return NpcTask.ATTACK;
	}

	@Override
	public boolean canUse() {
		return isPriest.getAsBoolean() && npc.getTarget() != null && npc.getTarget().isAlive();
	}

	@Override
	public void tick() {
		LivingEntity target = npc.getTarget();
		if (target == null) {
			return;
		}
		delay--;
		npc.getLookControl().setLookAt(target, 30, 30);
		if (npc.distanceToSqr(target) > RANGE_SQUARED || !npc.getSensing().hasLineOfSight(target)) {
			moveTo(target.position(), 0.8);
			return;
		}
		stopMoving();
		if (delay <= 0) {
			delay = DELAY;
			npc.swingForAttack(InteractionHand.MAIN_HAND);
			npc.throwPotion(target);
		}
	}
}
