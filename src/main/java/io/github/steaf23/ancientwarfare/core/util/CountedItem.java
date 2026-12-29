package io.github.steaf23.ancientwarfare.core.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * An amount of an item, that may be more than a stack of it.
 */
public record CountedItem(ItemStackTemplate item, int count) {

	public static final int MAX_COUNT = 9999;

	public static final Codec<CountedItem> CODEC = RecordCodecBuilder.create(i -> i.group(
			ItemStackTemplate.MAP_CODEC.forGetter(CountedItem::item),
			Codec.intRange(1, MAX_COUNT).optionalFieldOf("amount", 1).forGetter(CountedItem::count)
	).apply(i, CountedItem::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, CountedItem> STREAM_CODEC = StreamCodec.composite(
			ItemStackTemplate.STREAM_CODEC, CountedItem::item,
			ByteBufCodecs.VAR_INT, CountedItem::count,
			CountedItem::new);

	public CountedItem {
		item = item.withCount(1);
	}

	public static CountedItem of(ItemStack stack) {
		return new CountedItem(ItemStackTemplate.fromNonEmptyStack(stack), stack.getCount());
	}

	/** One of the item. */
	public ItemStack stack() {
		return item.create();
	}

	public boolean matches(ItemStack stack) {
		return matches(stack, false, false);
	}

	public boolean matches(ItemStack stack, boolean ignoreDamage, boolean ignoreComponents) {
		if (stack.isEmpty() || !stack.is(item.item())) {
			return false;
		}
		if (ignoreComponents) {
			return true;
		}
		// Not the patch of the template, because that one may have values that the item has anyway.
		return components(stack.getComponentsPatch(), ignoreDamage).equals(components(stack().getComponentsPatch(), ignoreDamage));
	}

	private static DataComponentPatch components(DataComponentPatch patch, boolean ignoreDamage) {
		return ignoreDamage ? patch.forget(type -> type == DataComponents.DAMAGE) : patch;
	}

	/** Adds an item to a list, or adds to its count when it is already there. */
	public static List<CountedItem> add(List<CountedItem> list, ItemStack stack, int maxSize) {
		if (stack.isEmpty()) {
			return list;
		}
		for (int i = 0; i < list.size(); i++) {
			if (list.get(i).matches(stack)) {
				return setCount(list, i, list.get(i).count() + stack.getCount());
			}
		}
		if (list.size() >= maxSize) {
			return list;
		}
		List<CountedItem> result = new ArrayList<>(list);
		result.add(of(stack));
		return List.copyOf(result);
	}

	/** Changes how many there are of an item in a list, removing it when there are none left. */
	public static List<CountedItem> setCount(List<CountedItem> list, int index, int count) {
		if (index < 0 || index >= list.size()) {
			return list;
		}
		List<CountedItem> result = new ArrayList<>(list);
		if (count <= 0) {
			result.remove(index);
		} else {
			result.set(index, new CountedItem(list.get(index).item(), Math.min(count, MAX_COUNT)));
		}
		return List.copyOf(result);
	}
}
