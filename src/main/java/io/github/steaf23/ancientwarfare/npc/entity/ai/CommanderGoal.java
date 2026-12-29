package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * Makes the npcs around a commander stronger.
 */
public class CommanderGoal extends Goal {

	private static final int DELAY = 40;
	private static final double RANGE = 30;

	private final BaseNpc npc;
	private final BooleanSupplier isCommander;
	private final Predicate<BaseNpc> canCommand;
	private int delay;

	public CommanderGoal(BaseNpc npc, BooleanSupplier isCommander, Predicate<BaseNpc> canCommand) {
		this.npc = npc;
		this.isCommander = isCommander;
		this.canCommand = canCommand;
	}

	@Override
	public boolean canUse() {
		if (--delay > 0) {
			return false;
		}
		delay = reducedTickDelay(DELAY);
		return isCommander.getAsBoolean();
	}

	@Override
	public boolean canContinueToUse() {
		return false;
	}

	@Override
	public void start() {
		for (BaseNpc other : npc.level().getEntitiesOfClass(BaseNpc.class, npc.getBoundingBox().inflate(RANGE, RANGE / 2, RANGE), e -> e != npc && canCommand.test(e))) {
			other.addEffect(new MobEffectInstance(MobEffects.STRENGTH, DELAY + 20), npc);
		}
	}
}
