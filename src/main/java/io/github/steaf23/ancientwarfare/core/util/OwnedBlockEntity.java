package io.github.steaf23.ancientwarfare.core.util;

import net.minecraft.server.players.NameAndId;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/** A block entity that belongs to the player who placed it. The npcs of others stay away from it. */
public interface OwnedBlockEntity {

	/** Null for those from before they had an owner and those that weren't placed by a player: they are for everyone. */
	default @Nullable NameAndId getOwner() {
		return ((BlockEntity) this).getAttached(Ownership.OWNER);
	}

	default void setOwner(NameAndId owner) {
		((BlockEntity) this).setAttached(Ownership.OWNER, owner);
	}

	/** Whether only the owner and its friends can open it. */
	default boolean isLocked() {
		return false;
	}
}
