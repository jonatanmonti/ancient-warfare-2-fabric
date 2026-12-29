package io.github.steaf23.ancientwarfare.client.core.manual;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.npc.item.NpcSpawnerItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** One chapter of the manual, as tools/convert_manual.py writes it. */
public record ManualContent(List<Element> elements) {
	private static final String DEFAULT_LANGUAGE = "en_us";
	private static final String FOLDER = "manual/";

	/** Only one of these is there. The level is 0 for what is not a heading. */
	public record Element(String text, int level, @Nullable Image image, List<ItemStack> items, List<Link> links) {
	}

	public record Image(Identifier texture, int width, int height) {
	}

	public record Link(String text, String chapter) {
	}

	/** Chapters without a translation are in English. */
	public static ManualContent load(ResourceManager resources, String language, String chapter) {
		JsonElement json = read(resources, FOLDER + language + "/" + chapter + ".json")
				.or(() -> read(resources, FOLDER + DEFAULT_LANGUAGE + "/" + chapter + ".json"))
				.orElseGet(JsonArray::new);
		JsonObject sizes = read(resources, FOLDER + "images.json").map(JsonElement::getAsJsonObject).orElseGet(JsonObject::new);
		List<Element> elements = new ArrayList<>();
		for (JsonElement entry : json.getAsJsonArray()) {
			elements.add(parse(entry.getAsJsonObject(), sizes));
		}
		return new ManualContent(elements);
	}

	public static List<String> chapters(ResourceManager resources, String language) {
		String folder = FOLDER + language;
		return resources.listResources(folder, id -> id.getNamespace().equals(AncientWarfare.MOD_ID) && id.getPath().endsWith(".json")).keySet().stream()
				.map(id -> id.getPath().substring(folder.length() + 1, id.getPath().length() - ".json".length())).toList();
	}

	private static Optional<JsonElement> read(ResourceManager resources, String path) {
		Optional<Resource> resource = resources.getResource(AncientWarfare.id(path));
		if (resource.isEmpty()) {
			return Optional.empty();
		}
		try (Reader reader = resource.get().openAsReader()) {
			return Optional.of(JsonParser.parseReader(reader));
		} catch (IOException exception) {
			LoggerFactory.getLogger(ManualContent.class).error("Could not read {}", path, exception);
			return Optional.empty();
		}
	}

	private static Element parse(JsonObject json, JsonObject sizes) {
		if (json.has("heading")) {
			return new Element(json.get("heading").getAsString(), Math.max(1, json.get("level").getAsInt()), null, List.of(), List.of());
		}
		if (json.has("image")) {
			String name = json.get("image").getAsString();
			JsonArray size = sizes.getAsJsonArray(name);
			return new Element("", 0, new Image(AncientWarfare.id("textures/gui/manual/" + name + ".png"), size.get(0).getAsInt(), size.get(1).getAsInt()), List.of(), List.of());
		}
		if (json.has("items")) {
			return new Element("", 0, null, json.getAsJsonArray("items").asList().stream().map(ManualContent::item).toList(), List.of());
		}
		if (json.has("links")) {
			return new Element("", 0, null, List.of(), json.getAsJsonArray("links").asList().stream().map(JsonElement::getAsJsonObject)
					.map(link -> new Link(link.get("text").getAsString(), link.get("chapter").getAsString())).toList());
		}
		return new Element(json.get("text").getAsString(), 0, null, List.of(), List.of());
	}

	private static ItemStack item(JsonElement json) {
		if (json.isJsonObject()) {
			String role = json.getAsJsonObject().get("role").getAsString();
			for (NpcRole value : NpcRole.values()) {
				if (value.getSerializedName().equals(role)) {
					return NpcSpawnerItem.forRole(value);
				}
			}
			return ItemStack.EMPTY;
		}
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(json.getAsString())));
	}
}
