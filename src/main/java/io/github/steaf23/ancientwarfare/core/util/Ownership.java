package io.github.steaf23.ancientwarfare.core.util;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.network.chat.Component;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import org.jspecify.annotations.Nullable;

public final class Ownership {

	public static final AttachmentType<NameAndId> OWNER = AttachmentRegistry.createPersistent(AncientWarfare.id("owner"), NameAndId.CODEC);

	private Ownership() {
	}

	public static void initialize() {
	}

	/** Whether the player can open the block. Tells them who can when they can't. */
	public static boolean canOpen(@Nullable BlockEntity blockEntity, Player player) {
		if (!(blockEntity instanceof OwnedBlockEntity owned) || !owned.isLocked() || owned.getOwner() == null || isFriend(owned.getOwner(), player)) {
			return true;
		}
		player.sendOverlayMessage(Component.translatable("text.ancientwarfare.belongs_to", owned.getOwner().name()));
		return false;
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
