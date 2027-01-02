package io.github.steaf23.ancientwarfare.npc.faction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.npc.trade.TradeOffer;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.stream.IntStream;

/**
 * What one trader of a faction sells, and how much it has left of everything.
 */
public class FactionShop {

	/** How many times something can be bought, and when it can be bought once more. */
	private record Stock(int available, long refillAt) {
		private static final Codec<Stock> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("available").forGetter(Stock::available),
				Codec.LONG.fieldOf("refill_at").forGetter(Stock::refillAt)
		).apply(i, Stock::new));

		private Stock refill(FactionTrade trade, long time) {
			if (trade.refillTime() == 0) {
				return new Stock(trade.maxTrades(), 0);
			}
			if (trade.refillTime() < 0 || available >= trade.maxTrades() || time < refillAt) {
				return this;
			}
			long refills = 1 + (time - refillAt) / trade.refillTime();
			return new Stock((int) Math.min(trade.maxTrades(), available + refills), refillAt + refills * trade.refillTime());
		}
	}

	public static final Codec<FactionShop> CODEC = RecordCodecBuilder.create(i -> i.group(
			FactionTrade.CODEC.listOf().fieldOf("trades").forGetter(shop -> shop.trades),
			Stock.CODEC.listOf().fieldOf("stock").forGetter(shop -> List.of(shop.stock))
	).apply(i, FactionShop::new));

	private final List<FactionTrade> trades;
	private final Stock[] stock;

	private FactionShop(List<FactionTrade> trades, List<Stock> stock) {
		this.trades = trades;
		this.stock = IntStream.range(0, trades.size())
				.mapToObj(i -> i < stock.size() ? stock.get(i) : new Stock(trades.get(i).maxTrades(), 0))
				.toArray(Stock[]::new);
	}

	public FactionShop(List<FactionTrade> trades) {
		this(trades, List.of());
	}

	public List<TradeOffer> getOffers(long time) {
		return IntStream.range(0, trades.size())
				.mapToObj(i -> {
					Stock current = stock[i].refill(trades.get(i), time);
					boolean refills = current.available() <= 0 && trades.get(i).refillTime() > 0;
					return new TradeOffer(trades.get(i).trade(), current.available() > 0, current.available(), refills ? current.refillAt() : 0);
				})
				.toList();
	}

	public List<FactionTrade> trades() {
		return trades;
	}

	public boolean trade(Player player, int index, long time) {
		FactionTrade trade = trades.get(index);
		Stock current = stock[index].refill(trade, time);
		if (current.available() <= 0 || !trade.trade().perform(player, null)) {
			return false;
		}
		// The time starts when the first one is sold.
		long refillAt = current.available() >= trade.maxTrades() ? time + trade.refillTime() : current.refillAt();
		stock[index] = new Stock(current.available() - 1, refillAt);
		return true;
	}
}
