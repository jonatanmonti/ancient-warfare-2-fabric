package io.github.steaf23.ancientwarfare.automation.warehouse;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Holds items without slots. Only the total amount is limited.
 */
public class ItemStorage {

	private record Entry(ItemStack stack, int count) {

		private static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				ItemStack.CODEC.fieldOf("item").forGetter(Entry::stack),
				Codec.INT.fieldOf("count").forGetter(Entry::count)
		).apply(instance, Entry::new));
	}

	private final int capacity;
	private final Map<ItemKey, Integer> items = new LinkedHashMap<>();
	private int used = 0;

	public ItemStorage(int capacity) {
		this.capacity = capacity;
	}

	public int getCapacity() {
		return capacity;
	}

	public int getUsed() {
		return used;
	}

	public int getRoom() {
		return Math.max(0, capacity - used);
	}

	public int count(ItemKey item) {
		return items.getOrDefault(item, 0);
	}

	public Map<ItemKey, Integer> getItems() {
		return Collections.unmodifiableMap(items);
	}

	/** @return how many of them fit. */
	public int insert(ItemKey item, int amount) {
		int inserted = Math.min(amount, getRoom());
		if (inserted > 0) {
			items.merge(item, inserted, Integer::sum);
			used += inserted;
		}
		return inserted;
	}

	/** @return how many of them there were. */
	public int extract(ItemKey item, int amount) {
		int present = count(item);
		int extracted = Math.min(amount, present);
		if (extracted > 0) {
			if (extracted == present) {
				items.remove(item);
			} else {
				items.put(item, present - extracted);
			}
			used -= extracted;
		}
		return extracted;
	}

	/** Everything in here, in stacks of a normal size. */
	public List<ItemStack> toStacks() {
		List<ItemStack> stacks = new ArrayList<>();
		items.forEach((item, count) -> {
			for (int left = count; left > 0; left -= item.getMaxStackSize()) {
				stacks.add(item.toStack(Math.min(left, item.getMaxStackSize())));
			}
		});
		return stacks;
	}

	public static Codec<ItemStorage> codec(int capacity) {
		return Entry.CODEC.listOf().xmap(entries -> {
			ItemStorage storage = new ItemStorage(capacity);
			for (Entry entry : entries) {
				storage.items.merge(ItemKey.of(entry.stack), entry.count, Integer::sum);
				storage.used += entry.count;
			}
			return storage;
		}, storage -> storage.items.entrySet().stream().map(entry -> new Entry(entry.getKey().toStack(1), entry.getValue())).toList());
	}
}
