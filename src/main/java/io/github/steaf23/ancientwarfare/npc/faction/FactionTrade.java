package io.github.steaf23.ancientwarfare.npc.faction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.npc.trade.Trade;

import java.util.List;

/**
 * Something that a trader of a faction sells.
 * @param refillTime after how many ticks it can be bought once more, always when this is 0 and never when it is negative
 * @param maxTrades how many times it can be bought when nobody did for a while
 */
public record FactionTrade(Trade trade, int refillTime, int maxTrades) {
	public static final Codec<FactionTrade> CODEC = RecordCodecBuilder.create(i -> i.group(
			Trade.CODEC.fieldOf("trade").forGetter(FactionTrade::trade),
			Codec.INT.fieldOf("refill_time").forGetter(FactionTrade::refillTime),
			Codec.intRange(1, Integer.MAX_VALUE).fieldOf("max_trades").forGetter(FactionTrade::maxTrades)
	).apply(i, FactionTrade::new));

	public static final Codec<List<FactionTrade>> LIST_CODEC = CODEC.listOf().fieldOf("trades").codec();
}
