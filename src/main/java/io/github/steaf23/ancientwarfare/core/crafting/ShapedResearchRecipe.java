package io.github.steaf23.ancientwarfare.core.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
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
import java.util.Map;
import java.util.Optional;

public class ShapedResearchRecipe extends ResearchRecipe {

	public static final MapCodec<ShapedResearchRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Identifier.CODEC.fieldOf("research").forGetter(ShapedResearchRecipe::research),
			Pattern.MAP_CODEC.forGetter(recipe -> recipe.pattern),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(ShapedResearchRecipe::result)
	).apply(i, ShapedResearchRecipe::new));

	private final Pattern pattern;

	public ShapedResearchRecipe(Identifier research, Pattern pattern, ItemStackTemplate result) {
		super(research, result);
		this.pattern = pattern;
	}

	@Override
	public Optional<List<Optional<CountedIngredient>>> match(CraftingInput input) {
		if (input.width() != pattern.width || input.height() != pattern.height) {
			return Optional.empty();
		}
		return match(input, false).or(() -> match(input, true));
	}

	private Optional<List<Optional<CountedIngredient>>> match(CraftingInput input, boolean mirrored) {
		List<Optional<CountedIngredient>> slots = new ArrayList<>();
		for (int y = 0; y < pattern.height; y++) {
			for (int x = 0; x < pattern.width; x++) {
				Optional<CountedIngredient> ingredient = pattern.get(mirrored ? pattern.width - 1 - x : x, y);
				ItemStack stack = input.getItem(x, y);
				if (ingredient.isPresent() ? !ingredient.get().test(stack) : !stack.isEmpty()) {
					return Optional.empty();
				}
				slots.add(ingredient);
			}
		}
		return Optional.of(slots);
	}

	@Override
	public RecipeSerializer<? extends Recipe<CraftingInput>> getSerializer() {
		return AWRecipes.SHAPED_RESEARCH;
	}

	/**
	 * @param rows the rows as written in the json, without empty rows and columns around them.
	 */
	public record Pattern(List<String> rows, Map<String, CountedIngredient> key, int width, int height) {

		static final MapCodec<Pattern> MAP_CODEC = RecordCodecBuilder.<Raw>mapCodec(i -> i.group(
				Codec.STRING.listOf(1, 3).fieldOf("pattern").forGetter(Raw::pattern),
				Codec.unboundedMap(Codec.string(1, 1), CountedIngredient.CODEC).fieldOf("key").forGetter(Raw::key)
		).apply(i, Raw::new)).flatXmap(Pattern::parse, pattern -> DataResult.success(new Raw(pattern.rows, pattern.key)));

		private record Raw(List<String> pattern, Map<String, CountedIngredient> key) {
		}

		private static DataResult<Pattern> parse(Raw raw) {
			int rawWidth = raw.pattern.getFirst().length();
			int left = rawWidth, right = -1, top = raw.pattern.size(), bottom = -1;
			for (int y = 0; y < raw.pattern.size(); y++) {
				String row = raw.pattern.get(y);
				if (row.length() != rawWidth || rawWidth > 3) {
					return DataResult.error(() -> "Every row of a pattern needs the same width, of at most 3");
				}
				for (int x = 0; x < rawWidth; x++) {
					char symbol = row.charAt(x);
					if (symbol == ' ') {
						continue;
					}
					if (!raw.key.containsKey(String.valueOf(symbol))) {
						return DataResult.error(() -> "Pattern uses the symbol '" + symbol + "', which is not in the key");
					}
					left = Math.min(left, x);
					right = Math.max(right, x);
					top = Math.min(top, y);
					bottom = Math.max(bottom, y);
				}
			}
			if (right < 0) {
				return DataResult.error(() -> "The pattern is empty");
			}
			List<String> rows = new ArrayList<>();
			for (int y = top; y <= bottom; y++) {
				rows.add(raw.pattern.get(y).substring(left, right + 1));
			}
			return DataResult.success(new Pattern(List.copyOf(rows), raw.key, right - left + 1, bottom - top + 1));
		}

		Optional<CountedIngredient> get(int x, int y) {
			return Optional.ofNullable(key.get(String.valueOf(rows.get(y).charAt(x))));
		}
	}
}
