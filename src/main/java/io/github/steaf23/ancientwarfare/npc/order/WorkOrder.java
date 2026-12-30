package io.github.steaf23.ancientwarfare.npc.order;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The worksites that a worker goes to.
 */
public record WorkOrder(List<Entry> entries, Priority priority, boolean nightShift) implements NpcOrder<WorkOrder> {

	public static final int MAX_SIZE = 8;
	public static final int MAX_TIME = 20 * 60 * 60;
	public static final WorkOrder EMPTY = new WorkOrder(List.of(), Priority.ROUTE, false);

	public static final Codec<WorkOrder> CODEC = RecordCodecBuilder.create(i -> i.group(
			Entry.CODEC.listOf().fieldOf("entries").forGetter(WorkOrder::entries),
			Priority.CODEC.fieldOf("priority").forGetter(WorkOrder::priority),
			Codec.BOOL.fieldOf("night_shift").forGetter(WorkOrder::nightShift)
	).apply(i, WorkOrder::new));

	/** A place to work at, and for how many ticks when the order is timed. */
	public record Entry(GlobalPos pos, int time) {
		public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
				GlobalPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
				Codec.INT.fieldOf("time").forGetter(Entry::time)
		).apply(i, Entry::new));
	}

	public enum Priority implements StringRepresentable {
		/** Goes to the first site that needs work. */
		SITE_NEED("site_need"),
		/** Goes to the next site when there is nothing left to do. */
		ROUTE("route"),
		/** Stays at each site for a fixed time. */
		TIMED("timed");

		public static final Codec<Priority> CODEC = StringRepresentable.fromEnum(Priority::values);
		private final String name;

		Priority(String name) {
			this.name = name;
		}

		@Override
		public String getSerializedName() {
			return name;
		}
	}

	@Override
	public List<GlobalPos> positions() {
		return entries.stream().map(Entry::pos).toList();
	}

	@Override
	public @Nullable WorkOrder with(Level level, GlobalPos pos, Direction side) {
		if (entries.size() >= MAX_SIZE) {
			return null;
		}
		List<Entry> result = new ArrayList<>(entries);
		result.add(new Entry(pos, 0));
		return new WorkOrder(List.copyOf(result), priority, nightShift);
	}

	@Override
	public WorkOrder apply(Edit edit, ItemStack stack) {
		int index = edit.index();
		return switch (edit.action()) {
			case MOVE_UP, MOVE_DOWN, REMOVE -> new WorkOrder(NpcOrder.edit(entries, edit), priority, nightShift);
			case SET_TIME -> {
				if (index < 0 || index >= entries.size()) {
					yield this;
				}
				List<Entry> result = new ArrayList<>(entries);
				result.set(index, new Entry(entries.get(index).pos(), Math.clamp(edit.value(), 0, MAX_TIME)));
				yield new WorkOrder(List.copyOf(result), priority, nightShift);
			}
			case NEXT_PRIORITY -> new WorkOrder(entries, Priority.values()[(priority.ordinal() + 1) % Priority.values().length], nightShift);
			case TOGGLE_SHIFT -> new WorkOrder(entries, priority, !nightShift);
			default -> this;
		};
	}
}
