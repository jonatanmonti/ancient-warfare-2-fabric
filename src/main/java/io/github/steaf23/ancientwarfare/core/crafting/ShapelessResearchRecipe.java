package io.github.steaf23.ancientwarfare.core.crafting;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.core.registry.AWRecipes;
import io.github.steaf23.ancientwarfare.core.research.CountedIngredient;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ShapelessResearchRecipe extends ResearchRecipe {

	public static final MapCodec<ShapelessResearchRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Identifier.CODEC.fieldOf("research").forGetter(ShapelessResearchRecipe::research),
			CountedIngredient.CODEC.listOf(1, 9).fieldOf("ingredients").forGetter(recipe -> recipe.ingredients),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(ShapelessResearchRecipe::result)
	).apply(i, ShapelessResearchRecipe::new));

	private final List<CountedIngredient> ingredients;

	public ShapelessResearchRecipe(Identifier research, List<CountedIngredient> ingredients, ItemStackTemplate result) {
		super(research, result);
		this.ingredients = ingredients;
	}

	@Override
	public Optional<List<Optional<CountedIngredient>>> match(CraftingInput input) {
		if (input.ingredientCount() != ingredients.size()) {
			return Optional.empty();
		}
		List<Optional<CountedIngredient>> slots = new ArrayList<>();
		return assign(input, slots, new boolean[ingredients.size()]) ? Optional.of(slots) : Optional.empty();
	}

	/** Gives the next slot one of the ingredients that is still unused, going back when that leaves a later slot without any. */
	private boolean assign(CraftingInput input, List<Optional<CountedIngredient>> slots, boolean[] used) {
		int slot = slots.size();
		if (slot == input.size()) {
			return true;
		}
		ItemStack stack = input.getItem(slot);
		if (stack.isEmpty()) {
			slots.add(Optional.empty());
			if (assign(input, slots, used)) {
				return true;
			}
			slots.removeLast();
			return false;
		}
		for (int i = 0; i < used.length; i++) {
			if (used[i] || !ingredients.get(i).test(stack)) {
				continue;
			}
			used[i] = true;
			slots.add(Optional.of(ingredients.get(i)));
			if (assign(input, slots, used)) {
				return true;
			}
			slots.removeLast();
			used[i] = false;
		}
		return false;
	}

	@Override
	public RecipeSerializer<? extends Recipe<CraftingInput>> getSerializer() {
		return AWRecipes.SHAPELESS_RESEARCH;
	}
}
