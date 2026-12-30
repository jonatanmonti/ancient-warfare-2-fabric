package io.github.steaf23.ancientwarfare.core.crafting;

import io.github.steaf23.ancientwarfare.core.crafting.EngineeringStationBlockEntity.Craft;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Everything that the items in the grid can become. Many recipes of the mod use the same items, and only need more or less of them.
 */
public record RecipeOptions(List<Option> all) {

	/**
	 * @param needed how many items it uses in total
	 * @param paidByGrid whether the grid alone has enough of everything
	 * @param craft empty when there is not enough of something
	 */
	public record Option(Identifier recipe, int needed, boolean paidByGrid, Optional<Craft> craft) {
	}

	/** Only what there is enough for. */
	public RecipeOptions affordable() {
		return new RecipeOptions(all.stream().filter(option -> option.craft.isPresent()).toList());
	}

	/** The one that the player chose, otherwise the one that uses most of what is in the grid, otherwise the smallest. Is -1 when there is none. */
	public int selected(@Nullable Identifier chosen) {
		int best = all.isEmpty() ? -1 : 0;
		for (int i = 0; i < all.size(); i++) {
			Option option = all.get(i);
			if (option.recipe.equals(chosen)) {
				return i;
			}
			if (option.paidByGrid && (!all.get(best).paidByGrid || option.needed > all.get(best).needed)) {
				best = i;
			}
		}
		return best;
	}

	public Optional<Craft> craft(@Nullable Identifier chosen) {
		int selected = selected(chosen);
		return selected < 0 ? Optional.empty() : all.get(selected).craft;
	}

	/** The one after or before the selected one, going around at the end. */
	public @Nullable Identifier next(@Nullable Identifier chosen, int step) {
		return all.isEmpty() ? chosen : all.get(Math.floorMod(selected(chosen) + step, all.size())).recipe;
	}
}
