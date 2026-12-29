package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ProjectileWeaponItem;

import java.util.EnumSet;

/**
 * Holds up the shield in its other hand when the enemy hits or aims a bow, but not all the time, or it would never win.
 */
public class BlockGoal extends Goal {

	private static final int BLOCK_TIME = 30;
	private static final int PAUSE = 30;
	private static final double MELEE_RANGE = 4.5;

	private final BaseNpc npc;
	private int ticks;
	private int nextBlock;

	public BlockGoal(BaseNpc npc) {
		this.npc = npc;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = npc.getTarget();
		if (target == null || !target.isAlive() || npc.tickCount < nextBlock || !hasShield()) {
			return false;
		}
		return isAiming(target) || (npc.distanceToSqr(target) < MELEE_RANGE * MELEE_RANGE && (target.isSwinging() || npc.hurtTime > 0));
	}

	private boolean hasShield() {
		return npc.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS);
	}

	private static boolean isAiming(LivingEntity entity) {
		return entity.isUsingItem() && entity.getUseItem().getItem() instanceof ProjectileWeaponItem;
	}

	@Override
	public boolean canContinueToUse() {
		return ticks < BLOCK_TIME && hasShield() && npc.getTarget() != null && npc.getTarget().isAlive();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		ticks = 0;
		npc.startUsingItem(InteractionHand.OFF_HAND);
	}

	@Override
	public void stop() {
		npc.stopUsingItem();
		npc.getNavigation().stop();
		nextBlock = npc.tickCount + PAUSE + npc.getRandom().nextInt(PAUSE);
	}

	@Override
	public void tick() {
		ticks++;
		LivingEntity target = npc.getTarget();
		if (target == null) {
			return;
		}
		npc.getLookControl().setLookAt(target, 30, 30);
		if (npc.isWithinMeleeAttackRange(target)) {
			npc.getNavigation().stop();
		} else if (ticks % 10 == 1) {
			npc.getNavigation().moveTo(target, 0.5);
		}
	}
}
