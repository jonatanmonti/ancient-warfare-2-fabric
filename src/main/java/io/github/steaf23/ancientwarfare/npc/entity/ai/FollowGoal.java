package io.github.steaf23.ancientwarfare.npc.entity.ai;

import net.minecraft.world.entity.LivingEntity;
import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import net.minecraft.world.entity.player.Player;

/**
 * Follows the player that told it to.
 */
public class FollowGoal extends NpcGoal<PlayerOwnedNpc> {

	private static final double RANGE = 4;

	public FollowGoal(PlayerOwnedNpc npc) {
		super(npc);
	}

	@Override
	public NpcTask getTask() {
		return NpcTask.FOLLOW;
	}

	@Override
	public boolean canUse() {
		Player player = npc.getFollowedPlayer();
		LivingEntity target = npc.getTarget();
		// What is close by comes first.
		return player != null && (target == null || npc.distanceTo(player) >= RANGE || npc.distanceTo(target) >= RANGE);
	}

	@Override
	public void tick() {
		Player player = npc.getFollowedPlayer();
		if (player == null) {
			return;
		}
		npc.getLookControl().setLookAt(player);
		if (npc.distanceToSqr(player) > RANGE * RANGE) {
			moveTo(player.position());
		} else {
			stopMoving();
		}
	}
}
