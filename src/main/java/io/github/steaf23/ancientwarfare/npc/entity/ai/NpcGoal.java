package io.github.steaf23.ancientwarfare.npc.entity.ai;

import org.jetbrains.annotations.Nullable;
import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Something that an npc does, that involves walking somewhere.
 */
public abstract class NpcGoal<T extends BaseNpc> extends Goal {

	/** How close an npc has to be to something to use it. */
	public static final double ACTION_RANGE = 3.0;

	protected final T npc;
	private int pathDelay;

	protected NpcGoal(T npc) {
		this.npc = npc;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	/** What to show above the npc while it does this, or null when that is nothing special. */
	public @Nullable NpcTask getTask() {
		return null;
	}

	/** All that it does at once, as the bits of {@link NpcTask}. */
	public int getTaskMask() {
		return getTask() == null ? 0 : getTask().mask();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		pathDelay = 0;
	}

	@Override
	public void stop() {
		npc.getNavigation().stop();
	}

	protected final boolean isNear(BlockPos pos, double range) {
		return npc.distanceToSqr(Vec3.atBottomCenterOf(pos)) <= range * range;
	}

	protected final void moveTo(BlockPos pos) {
		moveTo(Vec3.atBottomCenterOf(pos));
	}

	/** Has to be called every tick while the npc should walk there. */
	protected final void moveTo(Vec3 pos) {
		moveTo(pos, 1.0);
	}

	protected final void moveTo(Vec3 pos, double speed) {
		if (--pathDelay > 0) {
			return;
		}
		double distance = npc.position().distanceTo(pos);
		double maxDistance = npc.getAttributeValue(Attributes.FOLLOW_RANGE) * 0.9;
		if (distance > maxDistance) {
			// Too far away to find a path in one go, walk a part of it first.
			pos = npc.position().add(pos.subtract(npc.position()).scale(maxDistance / distance));
			pathDelay = 60;
		} else {
			pathDelay = distance > 32 ? 40 : distance > 16 ? 20 : 10;
		}
		npc.getNavigation().moveTo(pos.x, pos.y, pos.z, speed);
	}

	protected final void stopMoving() {
		pathDelay = 0;
		npc.getNavigation().stop();
	}
}
