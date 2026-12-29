package io.github.steaf23.ancientwarfare.npc.order;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.core.util.CountedItem;
import io.github.steaf23.ancientwarfare.core.util.SidedContainer;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * The inventories that a courier visits, and what it does at each of them.
 */
public record RoutingOrder(List<Point> points) implements NpcOrder<RoutingOrder> {

	public static final int MAX_SIZE = 32;
	public static final RoutingOrder EMPTY = new RoutingOrder(List.of());
	public static final Codec<RoutingOrder> CODEC = Point.CODEC.listOf().xmap(RoutingOrder::new, RoutingOrder::points);

	public enum Type implements StringRepresentable {
		/** Fills the target up to the given amounts. */
		FILL_TARGET_TO(true),
		/** Fills the backpack up to the given amounts. */
		FILL_COURIER_TO(false),
		DEPOSIT_ALL_OF(true),
		WITHDRAW_ALL_OF(false),
		DEPOSIT_ALL_EXCEPT(true),
		WITHDRAW_ALL_EXCEPT(false),
		/** Moves a part of the items: one half for a count of 2, one third for 3 and so on. */
		DEPOSIT_RATIO(true),
		WITHDRAW_RATIO(false),
		/** Moves exactly the given amounts, or nothing. */
		DEPOSIT_EXACT(true),
		WITHDRAW_EXACT(false),
		/** Fills up to the given amounts, but only when that is possible in one go. */
		FILL_MINIMUM(true),
		TAKE_MINIMUM(false);

		public static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);
		private final boolean deposits;

		Type(boolean deposits) {
			this.deposits = deposits;
		}

		public boolean deposits() {
			return deposits;
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public record Point(GlobalPos pos, Direction side, Type type, boolean ignoreDamage, boolean ignoreComponents, List<CountedItem> items) {
		public static final int MAX_ITEMS = 12;
		public static final Codec<Point> CODEC = RecordCodecBuilder.create(i -> i.group(
				GlobalPos.CODEC.fieldOf("pos").forGetter(Point::pos),
				Direction.CODEC.fieldOf("side").forGetter(Point::side),
				Type.CODEC.fieldOf("type").forGetter(Point::type),
				Codec.BOOL.optionalFieldOf("ignore_damage", false).forGetter(Point::ignoreDamage),
				Codec.BOOL.optionalFieldOf("ignore_components", false).forGetter(Point::ignoreComponents),
				CountedItem.CODEC.listOf().fieldOf("items").forGetter(Point::items)
		).apply(i, Point::new));

		private boolean matches(CountedItem item, ItemStack stack) {
			return item.matches(stack, ignoreDamage, ignoreComponents);
		}

		/** Moves the items, and returns how many stacks that were, rounded up. */
		public int run(SidedContainer npc, SidedContainer target) {
			SidedContainer from = type.deposits() ? npc : target;
			SidedContainer to = type.deposits() ? target : npc;
			if (type == Type.DEPOSIT_ALL_EXCEPT || type == Type.WITHDRAW_ALL_EXCEPT) {
				int moved = from.moveTo(to, stack -> items.stream().noneMatch(item -> matches(item, stack)), Integer.MAX_VALUE);
				return Math.ceilDiv(moved, 64);
			}
			float stacks = 0;
			for (CountedItem item : items) {
				Predicate<ItemStack> filter = stack -> matches(item, stack);
				int present = from.count(filter);
				int amount = switch (type) {
					case FILL_TARGET_TO, FILL_COURIER_TO -> item.count() - to.count(filter);
					case DEPOSIT_ALL_OF, WITHDRAW_ALL_OF -> present;
					case DEPOSIT_RATIO, WITHDRAW_RATIO -> present / item.count();
					case DEPOSIT_EXACT, WITHDRAW_EXACT -> present >= item.count() && to.getRoomFor(item.stack()) >= item.count() ? item.count() : 0;
					case FILL_MINIMUM, TAKE_MINIMUM -> {
						int missing = item.count() - to.count(filter);
						yield present >= missing && to.getRoomFor(item.stack()) >= missing ? missing : 0;
					}
					case DEPOSIT_ALL_EXCEPT, WITHDRAW_ALL_EXCEPT -> 0;
				};
				if (amount > 0) {
					stacks += (float) from.moveTo(to, filter, amount) / item.stack().getMaxStackSize();
				}
			}
			return (int) Math.ceil(stacks);
		}

		Point apply(Edit edit, ItemStack stack) {
			return switch (edit.action()) {
				case NEXT_SIDE -> new Point(pos, Direction.values()[(side.ordinal() + 1) % Direction.values().length], type, ignoreDamage, ignoreComponents, items);
				case NEXT_TYPE -> withType(1);
				case PREVIOUS_TYPE -> withType(-1);
				case TOGGLE_IGNORE_DAMAGE -> new Point(pos, side, type, !ignoreDamage, ignoreComponents, items);
				case TOGGLE_IGNORE_COMPONENTS -> new Point(pos, side, type, ignoreDamage, !ignoreComponents, items);
				case ADD_ITEM -> withItems(CountedItem.add(items, stack, MAX_ITEMS));
				case SET_COUNT -> withItems(CountedItem.setCount(items, edit.slot(), edit.value()));
				default -> this;
			};
		}

		private Point withType(int step) {
			return new Point(pos, side, Type.values()[Math.floorMod(type.ordinal() + step, Type.values().length)], ignoreDamage, ignoreComponents, items);
		}

		private Point withItems(List<CountedItem> newItems) {
			return new Point(pos, side, type, ignoreDamage, ignoreComponents, newItems);
		}
	}

	/** Adds a point to a list, or returns null when there can't be one. The first point takes items, the next ones bring them. */
	static @Nullable List<Point> addPoint(List<Point> points, Level level, GlobalPos pos, Direction side) {
		if (points.size() >= MAX_SIZE || !(level.getBlockEntity(pos.pos()) instanceof Container)) {
			return null;
		}
		List<Point> result = new ArrayList<>(points);
		result.add(new Point(pos, side, points.isEmpty() ? Type.WITHDRAW_ALL_EXCEPT : Type.DEPOSIT_ALL_EXCEPT, false, false, List.of()));
		return List.copyOf(result);
	}

	static List<Point> editPoints(List<Point> points, Edit edit, ItemStack stack) {
		return switch (edit.action()) {
			case MOVE_UP, MOVE_DOWN, REMOVE -> NpcOrder.edit(points, edit);
			default -> NpcOrder.replace(points, edit.index(), point -> point.apply(edit, stack));
		};
	}

	@Override
	public List<GlobalPos> positions() {
		return points.stream().map(Point::pos).toList();
	}

	@Override
	public @Nullable RoutingOrder with(Level level, GlobalPos pos, Direction side) {
		List<Point> result = addPoint(points, level, pos, side);
		return result == null ? null : new RoutingOrder(result);
	}

	@Override
	public RoutingOrder apply(Edit edit, ItemStack stack) {
		return new RoutingOrder(editPoints(points, edit, stack));
	}
}
