package io.github.steaf23.ancientwarfare.npc.entity.ai;

import net.minecraft.world.entity.ai.attributes.Attributes;
import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.function.IntSupplier;
import java.util.function.Predicate;

/**
 * Makes the npcs around a commander stronger.
 */
public class CommanderGoal extends Goal {

	private static final int DELAY = 40;

	private final BaseNpc npc;
	/** How strong its soldiers get, 0 when it is not a commander. */
	private final IntSupplier commander;
	private final Predicate<BaseNpc> canCommand;
	private int delay;

	public CommanderGoal(BaseNpc npc, IntSupplier commander, Predicate<BaseNpc> canCommand) {
		this.npc = npc;
		this.commander = commander;
		this.canCommand = canCommand;
	}

	@Override
	public boolean canUse() {
		if (--delay > 0) {
			return false;
		}
		delay = reducedTickDelay(DELAY);
		return commander.getAsInt() > 0;
	}

	@Override
	public boolean canContinueToUse() {
		return false;
	}

	@Override
	public void start() {
		double range = npc.getAttributeValue(Attributes.FOLLOW_RANGE);
		for (BaseNpc other : npc.level().getEntitiesOfClass(BaseNpc.class, npc.getBoundingBox().inflate(range, range / 2, range), e -> e != npc && canCommand.test(e))) {
			other.addEffect(new MobEffectInstance(MobEffects.STRENGTH, DELAY + 20, commander.getAsInt() - 1), npc);
		}
	}
}
