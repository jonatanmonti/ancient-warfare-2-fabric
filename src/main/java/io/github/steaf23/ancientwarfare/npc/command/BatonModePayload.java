package io.github.steaf23.ancientwarfare.npc.command;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.util.EntityHelper;
import io.github.steaf23.ancientwarfare.npc.item.CommandBaton;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Sent when the player turns the wheel of the mouse while sneaking with a command baton.
 */
public record BatonModePayload(boolean forward) implements CustomPacketPayload {
	public static final Type<BatonModePayload> ID = new Type<>(AncientWarfare.id("baton_mode"));
	public static final StreamCodec<ByteBuf, BatonModePayload> CODEC = ByteBufCodecs.BOOL.map(BatonModePayload::new, BatonModePayload::forward);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return ID;
	}

	public void handle(Player player) {
		ItemStack baton = EntityHelper.getItemFromEitherHand(player, AWItems.COMMAND_BATONS);
		if (!baton.isEmpty()) {
			CommandBaton.Mode mode = CommandBaton.getMode(baton).next(forward ? 1 : -1);
			baton.set(AWComponents.BATON_MODE, mode);
			player.sendOverlayMessage(mode.getDescription());
		}
	}
}
