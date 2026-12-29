package io.github.steaf23.ancientwarfare.npc.order;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;

/**
 * Opens the screen of the order that the player holds.
 */
public record OpenOrderPayload(InteractionHand hand) implements CustomPacketPayload {
	public static final Type<OpenOrderPayload> ID = new Type<>(AncientWarfare.id("open_order"));
	static final StreamCodec<ByteBuf, InteractionHand> HAND_CODEC = ByteBufCodecs.BOOL.map(
			main -> main ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, hand -> hand == InteractionHand.MAIN_HAND);
	public static final StreamCodec<ByteBuf, OpenOrderPayload> CODEC = HAND_CODEC.map(OpenOrderPayload::new, OpenOrderPayload::hand);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return ID;
	}
}
