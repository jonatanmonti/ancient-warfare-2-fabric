package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import net.minecraft.world.entity.player.Player;

/**
 * Follows the player that told it to.
 */
public class FollowGoal extends NpcGoal<PlayerOwnedNpc> {

	public FollowGoal(PlayerOwnedNpc npc) {
		super(npc);
	}

	@Override
	public boolean canUse() {
		return npc.getFollowedPlayer() != null && npc.getTarget() == null;
	}

	@Override
	public void tick() {
		Player player = npc.getFollowedPlayer();
		if (player == null) {
			return;
		}
		npc.getLookControl().setLookAt(player);
		if (npc.distanceToSqr(player) > ACTION_RANGE * ACTION_RANGE) {
			moveTo(player.position());
		} else {
			stopMoving();
		}
	}
}
