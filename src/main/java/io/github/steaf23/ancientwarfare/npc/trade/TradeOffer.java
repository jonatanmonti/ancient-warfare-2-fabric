package io.github.steaf23.ancientwarfare.npc.trade;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A trade as the customer sees it.
 * @param available whether the trader can do it now
 */
public record TradeOffer(Trade trade, boolean available) {
	public static final StreamCodec<RegistryFriendlyByteBuf, TradeOffer> STREAM_CODEC = StreamCodec.composite(
			Trade.STREAM_CODEC, TradeOffer::trade,
			ByteBufCodecs.BOOL, TradeOffer::available,
			TradeOffer::new);
}
