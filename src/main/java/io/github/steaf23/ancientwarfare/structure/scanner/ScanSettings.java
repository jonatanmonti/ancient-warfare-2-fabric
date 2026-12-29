package io.github.steaf23.ancientwarfare.structure.scanner;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.structure.template.StructureRules;

/** How a scanned structure will be called, and where it appears in the world, if it does. */
public record ScanSettings(String name, StructureRules rules) {
	public static final int MAX_NAME = 60;
	public static final ScanSettings DEFAULT = new ScanSettings("", StructureRules.NONE);

	public static final Codec<ScanSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.optionalFieldOf("name", "").forGetter(ScanSettings::name),
			StructureRules.CODEC.optionalFieldOf("rules", StructureRules.NONE).forGetter(ScanSettings::rules)
	).apply(i, ScanSettings::new));

	public ScanSettings {
		name = name.length() > MAX_NAME ? name.substring(0, MAX_NAME) : name;
	}

	public static ScanSettings of(String name, boolean survival) {
		return new ScanSettings(name, StructureRules.NONE.withSurvival(survival));
	}

	/** Only builders in creative mode decide about the world, others just whether the drafting station knows it. */
	public ScanSettings forPlayer(boolean creative) {
		return creative ? new ScanSettings(name, rules.limited()) : of(name, rules.selection().survival());
	}
}
