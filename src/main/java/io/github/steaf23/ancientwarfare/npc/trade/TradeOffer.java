package io.github.steaf23.ancientwarfare.npc.trade;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A trade as the customer sees it.
 * @param available whether the trader can do it now
 * @param left how many times it can do it, or -1 when that is not known
 * @param refillAt the game time when a trade that is sold out is available again, or 0
 */
public record TradeOffer(Trade trade, boolean available, int left, long refillAt) {
	public static final StreamCodec<RegistryFriendlyByteBuf, TradeOffer> STREAM_CODEC = StreamCodec.composite(
			Trade.STREAM_CODEC, TradeOffer::trade,
			ByteBufCodecs.BOOL, TradeOffer::available,
			ByteBufCodecs.VAR_INT, TradeOffer::left,
			ByteBufCodecs.VAR_LONG, TradeOffer::refillAt,
			TradeOffer::new);

	public TradeOffer(Trade trade, boolean available) {
		this(trade, available, -1, 0);
	}
}
