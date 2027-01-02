package io.github.steaf23.ancientwarfare.structure.template.legacy;

import net.minecraft.resources.Identifier;

import java.util.List;

/** Many biomes of 1.12 were split, joined or renamed. */
public class LegacyBiomes {
	/** The biomes that took the place of the given one, none when it was from another mod. */
	public static List<Identifier> convert(String oldName) {
		String name = oldName.trim().replaceFirst("^minecraft_", "minecraft:");
		if (!name.startsWith("minecraft:")) {
			return List.of();
		}
		String[] names = switch (name.substring("minecraft:".length())) {
			case "plains" -> new String[]{"plains"};
			case "mutated_plains" -> new String[]{"sunflower_plains"};
			case "desert", "desert_hills", "mutated_desert" -> new String[]{"desert"};
			case "extreme_hills" -> new String[]{"windswept_hills", "meadow", "stony_peaks"};
			case "smaller_extreme_hills", "extreme_hills_with_trees" -> new String[]{"windswept_forest", "windswept_hills"};
			case "mutated_extreme_hills", "mutated_extreme_hills_with_trees" -> new String[]{"windswept_gravelly_hills"};
			case "forest", "forest_hills" -> new String[]{"forest"};
			case "mutated_forest" -> new String[]{"flower_forest"};
			case "birch_forest", "birch_forest_hills" -> new String[]{"birch_forest"};
			case "mutated_birch_forest", "mutated_birch_forest_hills" -> new String[]{"old_growth_birch_forest"};
			case "roofed_forest", "mutated_roofed_forest" -> new String[]{"dark_forest", "pale_garden"};
			case "taiga", "taiga_hills", "mutated_taiga" -> new String[]{"taiga"};
			case "taiga_cold", "taiga_cold_hills", "mutated_taiga_cold" -> new String[]{"snowy_taiga", "grove"};
			case "redwood_taiga", "redwood_taiga_hills" -> new String[]{"old_growth_pine_taiga"};
			case "mutated_redwood_taiga", "mutated_redwood_taiga_hills" -> new String[]{"old_growth_spruce_taiga"};
			case "swampland", "mutated_swampland" -> new String[]{"swamp", "mangrove_swamp"};
			case "jungle", "jungle_hills", "mutated_jungle" -> new String[]{"jungle", "bamboo_jungle"};
			case "jungle_edge", "mutated_jungle_edge" -> new String[]{"sparse_jungle"};
			case "savanna", "mutated_savanna" -> new String[]{"savanna"};
			case "savanna_rock", "mutated_savanna_rock" -> new String[]{"savanna_plateau", "windswept_savanna"};
			case "mesa", "mesa_clear_rock" -> new String[]{"badlands"};
			case "mesa_rock", "mutated_mesa_rock" -> new String[]{"wooded_badlands"};
			case "mutated_mesa", "mutated_mesa_clear_rock" -> new String[]{"eroded_badlands"};
			case "ice_flats" -> new String[]{"snowy_plains"};
			case "mutated_ice_flats" -> new String[]{"ice_spikes"};
			case "ice_mountains" -> new String[]{"snowy_slopes", "snowy_plains"};
			case "beaches" -> new String[]{"beach"};
			case "stone_beach" -> new String[]{"stony_shore"};
			case "cold_beach" -> new String[]{"snowy_beach"};
			case "mushroom_island", "mushroom_island_shore" -> new String[]{"mushroom_fields"};
			case "ocean" -> new String[]{"ocean", "lukewarm_ocean", "warm_ocean", "cold_ocean"};
			case "deep_ocean" -> new String[]{"deep_ocean", "deep_lukewarm_ocean", "deep_cold_ocean"};
			case "frozen_ocean" -> new String[]{"frozen_ocean", "deep_frozen_ocean"};
			case "river" -> new String[]{"river"};
			case "frozen_river" -> new String[]{"frozen_river"};
			case "hell" -> new String[]{"nether_wastes", "crimson_forest", "warped_forest", "soul_sand_valley", "basalt_deltas"};
			default -> new String[0];
		};
		return java.util.Arrays.stream(names).map(Identifier::withDefaultNamespace).toList();
	}
}
