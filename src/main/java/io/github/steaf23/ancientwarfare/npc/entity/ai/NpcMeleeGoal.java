package io.github.steaf23.ancientwarfare.npc.entity.ai;

import net.minecraft.world.entity.ai.attributes.Attributes;
import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/**
 * Fights with whatever is in the main hand, unless that is a bow.
 */
public class NpcMeleeGoal extends MeleeAttackGoal {

	private static final double SECOND = 20;

	private final BaseNpc npc;
	private int ticksUntilAttack;

	public NpcMeleeGoal(BaseNpc npc) {
		super(npc, 1.0, true);
		this.npc = npc;
	}

	@Override
	public boolean canUse() {
		return !npc.isHoldingBow() && npc.getTarget() != null && npc.canChase(npc.getTarget()) && super.canUse();
	}

	@Override
	public boolean canContinueToUse() {
		return !npc.isHoldingBow() && npc.getTarget() != null && npc.canChase(npc.getTarget()) && super.canContinueToUse();
	}

	// How long it takes until the next hit depends on the weapon.

	@Override
	public void tick() {
		ticksUntilAttack = Math.max(0, ticksUntilAttack - 1);
		super.tick();
	}

	@Override
	protected void resetAttackCooldown() {
		ticksUntilAttack = getAttackInterval();
	}

	@Override
	protected boolean isTimeToAttack() {
		return ticksUntilAttack <= 0;
	}

	@Override
	protected int getTicksUntilNextAttack() {
		return ticksUntilAttack;
	}

	@Override
	protected int getAttackInterval() {
		int ticks = (int) (SECOND / npc.getAttributeValue(Attributes.ATTACK_SPEED));
		return ticks > 0 ? ticks : (int) SECOND;
	}
}
