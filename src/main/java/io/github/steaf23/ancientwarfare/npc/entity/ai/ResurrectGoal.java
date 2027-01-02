package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.npc.block.entity.TownHallBlockEntity;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import org.jspecify.annotations.Nullable;

/**
 * Brings the npcs back that died near the town hall of this priest.
 */
public class ResurrectGoal extends NpcGoal<PlayerOwnedNpc> {

	private static final int CHECK_TIME = 200;
	private static final int RESURRECTION_TIME = 100;
	private static final int XP = 5;

	private int checkDelay = CHECK_TIME;
	private int ticksWorked;

	public ResurrectGoal(PlayerOwnedNpc npc) {
		super(npc);
	}

	private @Nullable TownHallBlockEntity getTownHall() {
		BlockPos pos = npc.getTownHallPos();
		return pos != null && npc.level().isLoaded(pos) && npc.level().getBlockEntity(pos) instanceof TownHallBlockEntity townHall ? townHall : null;
	}

	@Override
	public NpcTask getTask() {
		return NpcTask.WORK;
	}

	@Override
	public boolean canUse() {
		if (--checkDelay > 0) {
			return false;
		}
		checkDelay = reducedTickDelay(CHECK_TIME);
		return canContinueToUse();
	}

	@Override
	public boolean canContinueToUse() {
		TownHallBlockEntity townHall = getTownHall();
		return townHall != null && townHall.hasDeaths() && !npc.upkeep().isHungry() && !npc.shouldBeAtHome();
	}

	@Override
	public void start() {
		super.start();
		ticksWorked = 0;
	}

	@Override
	public void tick() {
		TownHallBlockEntity townHall = getTownHall();
		if (townHall == null || !(npc.level() instanceof ServerLevel level)) {
			return;
		}
		BlockPos pos = townHall.getBlockPos();
		if (!isNear(pos, ACTION_RANGE)) {
			ticksWorked = 0;
			moveTo(pos);
			return;
		}
		stopMoving();
		npc.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
		if (++ticksWorked % 10 == 0) {
			npc.swingForAttack(InteractionHand.MAIN_HAND);
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 5, 0.4, 0.3, 0.4, 0);
		}
		if (ticksWorked >= RESURRECTION_TIME) {
			ticksWorked = 0;
			if (townHall.resurrectNext(level, npc)) {
				npc.addExperience(XP);
			}
		}
	}
}
