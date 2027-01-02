package io.github.steaf23.ancientwarfare.client.datagen.faction;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** The registry of the original mod, converted by tools/convert_npcs.py. */
public final class NpcRegistryFile {

	private static final JsonObject DATA = read();

	private NpcRegistryFile() {
	}

	private static JsonObject read() {
		try {
			return JsonParser.parseString(Files.readString(Path.of("../../aw2_data/npcs.json"))).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	public static JsonObject get(String name) {
		return DATA.getAsJsonObject(name);
	}
}
