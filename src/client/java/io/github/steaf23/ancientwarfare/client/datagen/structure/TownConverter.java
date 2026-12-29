package io.github.steaf23.ancientwarfare.client.datagen.structure;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureRules;
import io.github.steaf23.ancientwarfare.structure.template.legacy.LegacyBiomes;
import io.github.steaf23.ancientwarfare.structure.town.TownTemplate;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Reads the towns (.awt) of the original mod. */
class TownConverter {
	private static final Map<String, Block> ROADS = Map.of("coarse_dirt", Blocks.COARSE_DIRT, "minecraft:dirt", Blocks.DIRT, "minecraft:grass_path", Blocks.DIRT_PATH,
			"minecraft:cobblestone", Blocks.COBBLESTONE, "minecraft:gravel", Blocks.GRAVEL);
	private static final Identifier OVERWORLD = Identifier.withDefaultNamespace("overworld");

	private final Map<String, Identifier> structures = new HashMap<>();
	/** Buildings that the towns ask for and that don't exist, the original skips them too. */
	final Set<String> missing = new TreeSet<>();

	TownConverter(Collection<StructureHeader> headers) {
		headers.forEach(header -> structures.put(header.name(), header.id()));
	}

	JsonElement convert(List<String> lines) {
		Map<String, String> header = new HashMap<>();
		Map<String, List<String>> sections = new HashMap<>();
		List<String> section = null;
		boolean inHeader = false;
		for (String raw : lines) {
			String line = raw.trim();
			if (line.isEmpty() || line.startsWith("#")) {
				continue;
			}
			if (line.startsWith(":end")) {
				section = null;
				inHeader = false;
			} else if (inHeader) {
				int split = line.indexOf('=');
				header.put(line.substring(0, split), line.substring(split + 1).trim());
			} else if (section != null) {
				section.add(line);
			} else if (line.equals("header:")) {
				inHeader = true;
			} else if (line.endsWith(":")) {
				section = new ArrayList<>();
				sections.put(line.substring(0, line.length() - 1), section);
			}
		}
		TownTemplate town = new TownTemplate(header.get("name"),
				new TownTemplate.Selection(number(header, "minSize"), number(header, "maxSize"), number(header, "selectionWeight"), number(header, "clusterValue"),
						header.getOrDefault("territoryName", ""), Boolean.parseBoolean(header.get("preventNaturalHostileSpawns"))),
				new StructureRules.Location(Boolean.parseBoolean(header.get("biomeWhiteList")), biomes(header.getOrDefault("biomeList", "")), true, List.of(OVERWORLD)),
				new TownTemplate.Layout(number(header, "townBlockSize"), number(header, "townPlotSize"), number(header, "exteriorSize"), number(header, "interiorEmptyPlotChance")),
				walls(header, sections),
				new TownTemplate.Buildings(names(sections, "uniqueStructures"), names(sections, "mainStructures"), weighted(sections, "houseStructures"),
						weighted(sections, "cosmeticStructures"), weighted(sections, "exteriorStructures")),
				roads(header.getOrDefault("roadBlocks", "")),
				structure(header.getOrDefault("lamp", "0")),
				biomes(header.getOrDefault("biomeReplacement", "")).stream().findFirst());
		return TownTemplate.CODEC.encodeStart(JsonOps.INSTANCE, town).getOrThrow();
	}

	private static int number(Map<String, String> header, String key) {
		return Integer.parseInt(header.getOrDefault(key, "0"));
	}

	private static List<Identifier> biomes(String list) {
		Set<Identifier> biomes = new LinkedHashSet<>();
		for (String biome : list.split(",")) {
			// The other ones belong to mods.
			if (biome.trim().startsWith("minecraft:") && !biome.trim().equals("minecraft:")) {
				biomes.addAll(LegacyBiomes.convert(biome.trim()));
			}
		}
		return List.copyOf(biomes);
	}

	private static List<BlockState> roads(String list) {
		List<BlockState> roads = new ArrayList<>();
		for (String entry : list.split("\\|")) {
			if (entry.isBlank()) {
				continue;
			}
			JsonObject json = JsonParser.parseString(entry).getAsJsonObject();
			String variant = json.has("properties") && json.getAsJsonObject("properties").has("variant") ? json.getAsJsonObject("properties").get("variant").getAsString() : "";
			Block block = ROADS.getOrDefault(variant, ROADS.get(json.get("name").getAsString()));
			if (block == null) {
				throw new IllegalArgumentException("Unknown road " + entry);
			}
			roads.add(block.defaultBlockState());
		}
		return roads.isEmpty() ? List.of(Blocks.GRAVEL.defaultBlockState()) : roads;
	}

	private TownTemplate.Walls walls(Map<String, String> header, Map<String, List<String>> sections) {
		if (number(header, "wallStyle") == 0) {
			return TownTemplate.Walls.NONE;
		}
		List<Identifier> corners = new ArrayList<>();
		Map<String, Identifier> pieces = new TreeMap<>();
		for (String line : sections.getOrDefault("walls", List.of())) {
			String[] parts = line.split(":");
			structure(parts[0]).ifPresent(id -> {
				if (parts[1].equals("corner")) {
					corners.add(id);
				} else {
					pieces.put(parts[2], id);
				}
			});
		}
		Map<String, List<Integer>> patterns = new TreeMap<>();
		for (String line : sections.getOrDefault("wallPatterns", List.of())) {
			String[] parts = line.split(":");
			patterns.put(parts[0], Arrays.stream(parts[1].split("-")).map(Integer::parseInt).toList());
		}
		return new TownTemplate.Walls(number(header, "wallSize"), corners, pieces, patterns);
	}

	private List<Identifier> names(Map<String, List<String>> sections, String section) {
		return sections.getOrDefault(section, List.of()).stream().map(this::structure).flatMap(Optional::stream).toList();
	}

	private List<TownTemplate.Weighted> weighted(Map<String, List<String>> sections, String section) {
		List<TownTemplate.Weighted> entries = new ArrayList<>();
		for (String line : sections.getOrDefault(section, List.of())) {
			String[] parts = line.split(":");
			structure(parts[0]).ifPresent(id -> entries.add(new TownTemplate.Weighted(id, Integer.parseInt(parts[1].trim()))));
		}
		return entries;
	}

	private Optional<Identifier> structure(String name) {
		if (name.isBlank() || name.equals("0")) {
			return Optional.empty();
		}
		Identifier id = structures.get(name.trim());
		if (id == null) {
			missing.add(name.trim());
		}
		return Optional.ofNullable(id);
	}
}
