package io.github.steaf23.ancientwarfare.core.util;

import net.minecraft.server.players.NameAndId;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import org.jspecify.annotations.Nullable;

public final class Ownership {

	private Ownership() {
	}

	public static NameAndId of(Player player) {
		return new NameAndId(player.getGameProfile());
	}

	/** Whether the player is the owner or on the team of the owner. */
	public static boolean isFriend(@Nullable NameAndId owner, Player player) {
		if (owner == null) {
			return false;
		}
		if (owner.id().equals(player.getUUID())) {
			return true;
		}
		PlayerTeam team = player.level().getScoreboard().getPlayersTeam(owner.name());
		return team != null && team.isAlliedTo(player.getTeam());
	}
}
