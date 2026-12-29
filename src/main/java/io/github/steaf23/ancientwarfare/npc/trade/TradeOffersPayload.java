package io.github.steaf23.ancientwarfare.npc.trade;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/**
 * Tells a customer that the offers of the trader changed.
 */
public record TradeOffersPayload(int containerId, List<TradeOffer> offers) implements CustomPacketPayload {
	public static final Type<TradeOffersPayload> ID = new Type<>(AncientWarfare.id("trade_offers"));
	static final StreamCodec<RegistryFriendlyByteBuf, List<TradeOffer>> OFFERS_CODEC = TradeOffer.STREAM_CODEC.apply(ByteBufCodecs.list());
	public static final StreamCodec<RegistryFriendlyByteBuf, TradeOffersPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, TradeOffersPayload::containerId,
			OFFERS_CODEC, TradeOffersPayload::offers,
			TradeOffersPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return ID;
	}
}
