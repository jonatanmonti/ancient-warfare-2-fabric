package io.github.steaf23.ancientwarfare.core.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * An ingredient that needs more than one item. In json it is either a normal ingredient, or an object with "ingredient" and "count".
 */
public record CountedIngredient(Ingredient ingredient, int count) {

	private static final Codec<CountedIngredient> FULL_CODEC = RecordCodecBuilder.create(i -> i.group(
			Ingredient.CODEC.fieldOf("ingredient").forGetter(CountedIngredient::ingredient),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(CountedIngredient::count)
	).apply(i, CountedIngredient::new));

	public static final Codec<CountedIngredient> CODEC = Codec.withAlternative(FULL_CODEC, Ingredient.CODEC.xmap(ingredient -> new CountedIngredient(ingredient, 1), CountedIngredient::ingredient));

	/** Whether the stack is of the right kind, its count is not looked at. */
	public boolean test(ItemStack stack) {
		return ingredient.test(stack);
	}
}
