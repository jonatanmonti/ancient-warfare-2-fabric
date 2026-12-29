package io.github.steaf23.ancientwarfare.structure.template.legacy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The lines that say where a structure can be. */
public class StructureValidator {
	private final Map<String, String> values = new HashMap<>();

	public StructureValidator(List<String> lines) {
		for (String line : lines) {
			int split = line.indexOf('=');
			if (split > 0) {
				values.put(line.substring(0, split), line.substring(split + 1).trim());
			}
		}
	}

	public String get(String key, String fallback) {
		String value = values.getOrDefault(key, "");
		return value.isEmpty() ? fallback : value;
	}

	public boolean getBoolean(String key, boolean fallback) {
		return Boolean.parseBoolean(get(key, Boolean.toString(fallback)));
	}

	public int getInt(String key, int fallback) {
		try {
			return Integer.parseInt(get(key, ""));
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	public List<String> getList(String key) {
		String value = get(key, "");
		return value.isEmpty() ? List.of() : List.of(value.split(","));
	}
}
