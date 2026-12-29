package io.github.steaf23.ancientwarfare.worksite.upgrade;

import io.github.steaf23.ancientwarfare.worksite.core.WorksiteUpgrade;

import java.util.Locale;

public enum StandardUpgrade implements WorksiteUpgrade {
	SIZE_MEDIUM,
	SIZE_LARGE,
	QUARRY_MEDIUM,
	QUARRY_LARGE,
	ENCHANTED_TOOLS_1,
	ENCHANTED_TOOLS_2,
	TOOL_QUALITY_1,
	TOOL_QUALITY_2,
	TOOL_QUALITY_3,
	BASIC_CHUNK_LOADER,
	QUARRY_CHUNK_LOADER;

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	@Override
	public boolean overrides(WorksiteUpgrade other) {
		return switch (this) {
			case SIZE_LARGE -> other == SIZE_MEDIUM;
			case QUARRY_LARGE -> other == QUARRY_MEDIUM;
			case ENCHANTED_TOOLS_2 -> other == ENCHANTED_TOOLS_1;
			case TOOL_QUALITY_2 -> other == TOOL_QUALITY_1;
			case TOOL_QUALITY_3 -> other == TOOL_QUALITY_1 || other == TOOL_QUALITY_2;
			default -> false;
		};
	}

	/** Which part of the energy of every action it saves. */
	public double efficiency() {
		return switch (this) {
			case ENCHANTED_TOOLS_1, TOOL_QUALITY_1 -> 0.05;
			case ENCHANTED_TOOLS_2 -> 0.1;
			case TOOL_QUALITY_2 -> 0.15;
			case TOOL_QUALITY_3 -> 0.25;
			default -> 0;
		};
	}
}
