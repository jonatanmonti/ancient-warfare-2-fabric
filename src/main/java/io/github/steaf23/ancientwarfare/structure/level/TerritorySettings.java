package io.github.steaf23.ancientwarfare.structure.level;

import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/**
 * How full of structures the lands of each faction or theme are.
 *
 * @param clusterValue how much can be built in every chunk
 * @param chance       how often something is attempted
 * @param weight       how often this territory is chosen over others
 */
public record TerritorySettings(float clusterValue, float chance, float weight) {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final TerritorySettings DEFAULT = new TerritorySettings(1, 1, 1);
	private static final Codec<Map<String, TerritorySettings>> CODEC = Codec.unboundedMap(Codec.STRING, RecordCodecBuilder.create(i -> i.group(
			Codec.FLOAT.optionalFieldOf("cluster_value_per_chunk", 1f).forGetter(TerritorySettings::clusterValue),
			Codec.FLOAT.optionalFieldOf("generation_chance", 1f).forGetter(TerritorySettings::chance),
			Codec.FLOAT.optionalFieldOf("weight", 1f).forGetter(TerritorySettings::weight)
	).apply(i, TerritorySettings::new)));
	private static volatile Map<String, TerritorySettings> settings = Map.of();

	public static TerritorySettings get(String territory) {
		return settings.getOrDefault(territory, DEFAULT);
	}

	public static void load(ResourceManager resources) {
		Map<String, TerritorySettings> loaded = new HashMap<>();
		for (var resource : resources.getResourceStack(AncientWarfare.id(StructureLibrary.FOLDER + "/territories.json"))) {
			try (Reader reader = resource.openAsReader()) {
				loaded.putAll(CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow());
			} catch (IOException | RuntimeException e) {
				LOGGER.error("Could not read the territories of {}", resource.sourcePackId(), e);
			}
		}
		settings = loaded;
	}
}
