package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Attacks what its owner fights with.
 */
public class OwnerTargetGoal extends Goal {

	private static final double RANGE = 30;

	private final PlayerOwnedNpc npc;
	private int lastHurtBy;
	private int lastHurt;
	private @Nullable LivingEntity found;

	public OwnerTargetGoal(PlayerOwnedNpc npc) {
		this.npc = npc;
		setFlags(EnumSet.of(Flag.TARGET));
	}

	@Override
	public boolean canUse() {
		LivingEntity owner = npc.getOwner();
		if (owner == null || owner.distanceToSqr(npc) > RANGE * RANGE) {
			return false;
		}
		found = null;
		if (owner.getLastHurtByMobTimestamp() != lastHurtBy) {
			lastHurtBy = owner.getLastHurtByMobTimestamp();
			found = owner.getLastHurtByMob();
		} else if (owner.getLastHurtMobTimestamp() != lastHurt) {
			lastHurt = owner.getLastHurtMobTimestamp();
			found = owner.getLastHurtMob();
		}
		return found != null && found.isAlive() && npc.canAttack(found);
	}

	@Override
	public boolean canContinueToUse() {
		return false;
	}

	@Override
	public void start() {
		npc.setTarget(found);
	}
}
