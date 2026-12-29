package io.github.steaf23.ancientwarfare.vehicle;

import java.util.List;
import java.util.Locale;

/** Goes in the armor slots of a vehicle. The numbers are the percentage of the damage that one of them takes away. */
public enum VehicleArmor {
	STONE(2.5f, 2.5f, 7),
	IRON(7, 2.5f, 2.5f),
	OBSIDIAN(2.5f, 7, 2.5f);

	public static final float WEIGHT = 50;
	public static final List<VehicleArmor> ALL = List.of(values());

	public final float general;
	public final float explosion;
	public final float fire;

	VehicleArmor(float general, float explosion, float fire) {
		this.general = general;
		this.explosion = explosion;
		this.fire = fire;
	}

	public String itemName() {
		return "armor_" + name().toLowerCase(Locale.ROOT);
	}
}
