package io.github.steaf23.ancientwarfare.automation.warehouse;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A few kinds of items, each with a number.
 */
public class Filters {

	private static final Codec<List<Saved>> CODEC = Saved.CODEC.listOf();

	private record Saved(int index, ItemStack stack, int amount) {

		private static final Codec<Saved> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.INT.fieldOf("slot").forGetter(Saved::index),
				ItemStack.CODEC.fieldOf("item").forGetter(Saved::stack),
				Codec.INT.optionalFieldOf("amount", 1).forGetter(Saved::amount)
		).apply(instance, Saved::new));
	}

	private final ItemStack[] stacks;
	private final int[] amounts;

	public Filters(int size) {
		stacks = new ItemStack[size];
		amounts = new int[size];
		clear();
	}

	private void clear() {
		Arrays.fill(stacks, ItemStack.EMPTY);
		Arrays.fill(amounts, 0);
	}

	public int size() {
		return stacks.length;
	}

	public boolean isEmpty() {
		return Arrays.stream(stacks).allMatch(ItemStack::isEmpty);
	}

	/** Always with a count of one. */
	public ItemStack getStack(int index) {
		return stacks[index];
	}

	public int getAmount(int index) {
		return amounts[index];
	}

	public void set(int index, ItemStack stack, int amount) {
		stacks[index] = stack.copyWithCount(1);
		amounts[index] = stack.isEmpty() ? 0 : Math.max(0, amount);
	}

	/** @return the first filter for this kind of item, or -1. */
	public int find(ItemStack stack) {
		for (int i = 0; i < stacks.length; i++) {
			if (!stacks[i].isEmpty() && ItemStack.isSameItemSameComponents(stacks[i], stack)) {
				return i;
			}
		}
		return -1;
	}

	/** The amounts of all filters for this kind of item together. */
	public int getTotalAmount(ItemStack stack) {
		int total = 0;
		for (int i = 0; i < stacks.length; i++) {
			if (!stacks[i].isEmpty() && ItemStack.isSameItemSameComponents(stacks[i], stack)) {
				total += amounts[i];
			}
		}
		return total;
	}

	public void load(ValueInput input) {
		clear();
		for (Saved saved : input.read("filters", CODEC).orElse(List.of())) {
			if (saved.index >= 0 && saved.index < stacks.length) {
				set(saved.index, saved.stack, saved.amount);
			}
		}
	}

	public void save(ValueOutput output) {
		List<Saved> saved = new ArrayList<>();
		for (int i = 0; i < stacks.length; i++) {
			if (!stacks[i].isEmpty()) {
				saved.add(new Saved(i, stacks[i], amounts[i]));
			}
		}
		output.store("filters", CODEC, saved);
	}
}
