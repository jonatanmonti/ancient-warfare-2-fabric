package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/**
 * Fights with whatever is in the main hand, unless that is a bow.
 */
public class NpcMeleeGoal extends MeleeAttackGoal {

	private final BaseNpc npc;

	public NpcMeleeGoal(BaseNpc npc) {
		super(npc, 1.0, true);
		this.npc = npc;
	}

	@Override
	public boolean canUse() {
		return !npc.isHoldingBow() && super.canUse();
	}

	@Override
	public boolean canContinueToUse() {
		return !npc.isHoldingBow() && super.canContinueToUse();
	}
}
