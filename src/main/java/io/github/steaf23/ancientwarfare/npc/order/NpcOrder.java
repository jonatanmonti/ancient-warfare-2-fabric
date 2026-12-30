package io.github.steaf23.ancientwarfare.npc.order;

import net.minecraft.nbt.NbtAccounter;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * What is written on an order that the player gives to an npc.
 */
public interface NpcOrder<O extends NpcOrder<O>> {

	/** Something that the player can change on the screen of the order. */
	enum Action implements StringRepresentable {
		MOVE_UP,
		MOVE_DOWN,
		REMOVE,
		/** Changes the time of a point, or the amount of upkeep, to a value in ticks. */
		SET_TIME,
		NEXT_PRIORITY,
		TOGGLE_SHIFT,
		NEXT_SIDE,
		NEXT_TYPE,
		PREVIOUS_TYPE,
		TOGGLE_IGNORE_DAMAGE,
		TOGGLE_IGNORE_COMPONENTS,
		/** Adds the item in a slot of the inventory of the player, the value is the number of that slot. */
		ADD_ITEM,
		/** Changes how many items are meant, 0 removes the item. */
		SET_COUNT,
		/** Adds a trade. */
		ADD,
		/** Whether the trader restocks after visiting a point. */
		TOGGLE_RESTOCK;

		public static final Codec<Action> CODEC = StringRepresentable.fromEnum(Action::values);

		@Override
		public String getSerializedName() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/**
	 * A change to an order.
	 * @param section the list that is changed, for orders that have more than one
	 * @param index the entry of that list
	 * @param slot the item of that entry
	 */
	record Edit(Action action, int section, int index, int slot, int value) {
		public static final StreamCodec<ByteBuf, Edit> CODEC = StreamCodec.composite(
				ByteBufCodecs.fromCodec(Action.CODEC, NbtAccounter::defaultQuota), Edit::action,
				ByteBufCodecs.VAR_INT, Edit::section,
				ByteBufCodecs.VAR_INT, Edit::index,
				ByteBufCodecs.VAR_INT, Edit::slot,
				ByteBufCodecs.VAR_INT, Edit::value,
				Edit::new);

		public Edit(Action action, int index, int value) {
			this(action, 0, index, 0, value);
		}
	}

	/** Places that the order mentions. */
	List<GlobalPos> positions();

	/** Adds a place to the order, or returns null when it can't be used. */
	@Nullable O with(Level level, GlobalPos pos, Direction side);

	/**
	 * Applies a change that a player asked for, which may not make sense.
	 * @param stack the item to add when the action is {@link Action#ADD_ITEM}
	 */
	O apply(Edit edit, ItemStack stack);

	/** Changes one entry of a list, when it exists. */
	static <T> List<T> replace(List<T> list, int index, UnaryOperator<T> change) {
		if (index < 0 || index >= list.size()) {
			return list;
		}
		List<T> result = new ArrayList<>(list);
		result.set(index, change.apply(list.get(index)));
		return List.copyOf(result);
	}

	static <T> List<T> edit(List<T> list, Edit edit) {
		Action action = edit.action();
		int index = edit.index();
		int other = action == Action.MOVE_UP ? index - 1 : index + 1;
		if (index < 0 || index >= list.size()) {
			return list;
		}
		List<T> result = new ArrayList<>(list);
		if (action == Action.REMOVE) {
			result.remove(index);
		} else if ((action == Action.MOVE_UP || action == Action.MOVE_DOWN) && other >= 0 && other < list.size()) {
			result.set(index, list.get(other));
			result.set(other, list.get(index));
		}
		return List.copyOf(result);
	}
}
