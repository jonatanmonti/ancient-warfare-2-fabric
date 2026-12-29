package io.github.steaf23.ancientwarfare.core.crafting;

import io.github.steaf23.ancientwarfare.core.registry.AWRecipes;
import io.github.steaf23.ancientwarfare.core.research.CountedIngredient;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * A recipe for the engineering station that only works for players that know the research.
 */
public abstract class ResearchRecipe implements Recipe<CraftingInput> {

	protected final Identifier research;
	protected final ItemStackTemplate result;

	protected ResearchRecipe(Identifier research, ItemStackTemplate result) {
		this.research = research;
		this.result = result;
	}

	public Identifier research() {
		return research;
	}

	public ItemStackTemplate result() {
		return result;
	}

	/**
	 * What every slot of the input has to provide, or empty when the input doesn't have the right items in the right places.
	 * Doesn't check if there are enough items.
	 */
	public abstract Optional<List<Optional<CountedIngredient>>> match(CraftingInput input);

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return match(input).isPresent();
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		return result.create();
	}

	@Override
	public RecipeType<ResearchRecipe> getType() {
		return AWRecipes.RESEARCH;
	}

	@Override
	public boolean isSpecial() {
		// Keeps it out of the vanilla recipe book, which can't show the required research.
		return true;
	}

	@Override
	public boolean showNotification() {
		return false;
	}

	@Override
	public String group() {
		return "";
	}

	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.NOT_PLACEABLE;
	}

	@Override
	public RecipeBookCategory recipeBookCategory() {
		return RecipeBookCategories.CRAFTING_MISC;
	}
}
