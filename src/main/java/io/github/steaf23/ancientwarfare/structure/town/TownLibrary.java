package io.github.steaf23.ancientwarfare.structure.town;

import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

/** The kinds of towns of the mod and of the data packs. */
public class TownLibrary {
	public static final String FOLDER = "aw_towns";

	private static final Logger LOGGER = LogUtils.getLogger();
	private static volatile Map<Identifier, TownTemplate> templates = Map.of();

	public static void load(ResourceManager resources) {
		Map<Identifier, TownTemplate> found = new TreeMap<>();
		resources.listResources(FOLDER, id -> id.getPath().endsWith(".json")).forEach((file, resource) -> {
			try (Reader reader = resource.openAsReader()) {
				Identifier id = file.withPath(path -> path.substring(FOLDER.length() + 1, path.length() - ".json".length()));
				found.put(id, TownTemplate.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow());
			} catch (IOException | RuntimeException e) {
				LOGGER.error("Could not read the town {}", file, e);
			}
		});
		templates = found;
	}

	public static Collection<Map.Entry<Identifier, TownTemplate>> all() {
		return templates.entrySet();
	}

	public static @Nullable TownTemplate get(Identifier id) {
		return templates.get(id);
	}
}
