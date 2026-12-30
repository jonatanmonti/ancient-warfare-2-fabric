package io.github.steaf23.ancientwarfare.npc.order;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.core.util.CountedItem;
import io.github.steaf23.ancientwarfare.npc.trade.Trade;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * What a trader sells, where it goes to sell it, and where it leaves its earnings and gets new goods.
 * Restocking works like the route of a courier.
 */
public record TradeOrder(List<Trade> trades, List<Stop> stops, List<RoutingOrder.Point> restock) implements NpcOrder<TradeOrder> {

	public static final int SECTION_TRADES = 0;
	public static final int SECTION_STOPS = 1;
	public static final int SECTION_RESTOCK = 2;
	/** The items of a trade are numbered: first what the player gives, from here on what they get. */
	public static final int OUTPUT_SLOT = Trade.MAX_ITEMS;

	public static final int MAX_TRADES = 32;
	public static final int MAX_STOPS = 32;
	public static final int DEFAULT_DELAY = 1200;

	public static final TradeOrder EMPTY = new TradeOrder(List.of(), List.of(), List.of());
	public static final Codec<TradeOrder> CODEC = RecordCodecBuilder.create(i -> i.group(
			Trade.CODEC.listOf().fieldOf("trades").forGetter(TradeOrder::trades),
			Stop.CODEC.listOf().fieldOf("stops").forGetter(TradeOrder::stops),
			RoutingOrder.Point.CODEC.listOf().fieldOf("restock").forGetter(TradeOrder::restock)
	).apply(i, TradeOrder::new));

	/** A place where the trader waits for customers. */
	public record Stop(GlobalPos pos, int delay, boolean restock) {
		public static final Codec<Stop> CODEC = RecordCodecBuilder.create(i -> i.group(
				GlobalPos.CODEC.fieldOf("pos").forGetter(Stop::pos),
				Codec.INT.fieldOf("delay").forGetter(Stop::delay),
				Codec.BOOL.fieldOf("restock").forGetter(Stop::restock)
		).apply(i, Stop::new));
	}

	@Override
	public List<GlobalPos> positions() {
		return Stream.concat(stops.stream().map(Stop::pos), restock.stream().map(RoutingOrder.Point::pos)).toList();
	}

	/** Inventories are for restocking, everything else is a stop. */
	@Override
	public @Nullable TradeOrder with(Level level, GlobalPos pos, Direction side) {
		if (level.getBlockEntity(pos.pos()) instanceof Container) {
			List<RoutingOrder.Point> points = RoutingOrder.addPoint(restock, level, pos, side);
			return points == null ? null : new TradeOrder(trades, stops, points);
		}
		if (stops.size() >= MAX_STOPS) {
			return null;
		}
		List<Stop> result = new ArrayList<>(stops);
		// Restocking after the first stop is enough, unless the player wants something else.
		result.add(new Stop(pos, DEFAULT_DELAY, stops.isEmpty()));
		return new TradeOrder(trades, List.copyOf(result), restock);
	}

	@Override
	public TradeOrder apply(Edit edit, ItemStack stack) {
		return switch (edit.section()) {
			case SECTION_TRADES -> new TradeOrder(editTrades(edit, stack), stops, restock);
			case SECTION_STOPS -> new TradeOrder(trades, editStops(edit), restock);
			case SECTION_RESTOCK -> new TradeOrder(trades, stops, RoutingOrder.editPoints(restock, edit, stack));
			default -> this;
		};
	}

	private List<Trade> editTrades(Edit edit, ItemStack stack) {
		return switch (edit.action()) {
			case MOVE_UP, MOVE_DOWN, REMOVE -> NpcOrder.edit(trades, edit);
			case ADD -> trades.size() >= MAX_TRADES ? trades : Stream.concat(trades.stream(), Stream.of(Trade.EMPTY)).toList();
			case ADD_ITEM -> NpcOrder.replace(trades, edit.index(), trade -> edit.slot() >= OUTPUT_SLOT
					? new Trade(trade.input(), CountedItem.add(trade.output(), stack, Trade.MAX_ITEMS))
					: new Trade(CountedItem.add(trade.input(), stack, Trade.MAX_ITEMS), trade.output()));
			case SET_COUNT -> NpcOrder.replace(trades, edit.index(), trade -> edit.slot() >= OUTPUT_SLOT
					? new Trade(trade.input(), CountedItem.setCount(trade.output(), edit.slot() - OUTPUT_SLOT, edit.value()))
					: new Trade(CountedItem.setCount(trade.input(), edit.slot(), edit.value()), trade.output()));
			default -> trades;
		};
	}

	private List<Stop> editStops(Edit edit) {
		return switch (edit.action()) {
			case MOVE_UP, MOVE_DOWN, REMOVE -> NpcOrder.edit(stops, edit);
			case SET_TIME -> NpcOrder.replace(stops, edit.index(), stop -> new Stop(stop.pos(), Math.clamp(edit.value(), 0, WorkOrder.MAX_TIME), stop.restock()));
			case TOGGLE_RESTOCK -> NpcOrder.replace(stops, edit.index(), stop -> new Stop(stop.pos(), stop.delay(), !stop.restock()));
			default -> stops;
		};
	}
}
