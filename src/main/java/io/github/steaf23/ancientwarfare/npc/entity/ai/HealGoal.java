package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.function.BooleanSupplier;

/**
 * Heals everyone who is not an enemy, players and npcs first.
 */
public class HealGoal extends NpcGoal<BaseNpc> {

	private static final int DELAY = 20;
	private static final float AMOUNT = 0.5f;

	private final BooleanSupplier isMedic;
	private int searchDelay;
	private int healDelay;
	private @Nullable LivingEntity patient;

	public HealGoal(BaseNpc npc, BooleanSupplier isMedic) {
		super(npc);
		this.isMedic = isMedic;
	}

	@Override
	public boolean canUse() {
		if (!isMedic.getAsBoolean() || --searchDelay > 0) {
			return false;
		}
		searchDelay = reducedTickDelay(DELAY);
		double range = npc.getAttributeValue(Attributes.FOLLOW_RANGE) / 2;
		patient = npc.level().getEntitiesOfClass(LivingEntity.class, npc.getBoundingBox().inflate(range, range / 2, range), this::needsHelp).stream()
				.min(Comparator.<LivingEntity>comparingInt(e -> e instanceof Player || e instanceof BaseNpc ? 0 : 1).thenComparingDouble(npc::distanceToSqr))
				.orElse(null);
		return patient != null;
	}

	@Override
	public boolean canContinueToUse() {
		return patient != null && isMedic.getAsBoolean() && needsHelp(patient);
	}

	private boolean needsHelp(LivingEntity entity) {
		return entity != npc && entity.isAlive() && entity.getHealth() < entity.getMaxHealth() && !npc.isHostileTowards(entity);
	}

	@Override
	public void tick() {
		npc.getLookControl().setLookAt(patient);
		if (!npc.isWithinMeleeAttackRange(patient)) {
			moveTo(patient.position());
			healDelay = DELAY;
			return;
		}
		stopMoving();
		if (--healDelay <= 0) {
			healDelay = DELAY;
			npc.swingForAttack(InteractionHand.MAIN_HAND);
			patient.heal(AMOUNT);
		}
	}
}
