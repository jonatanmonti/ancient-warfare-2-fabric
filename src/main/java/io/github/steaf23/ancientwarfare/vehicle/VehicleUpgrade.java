package io.github.steaf23.ancientwarfare.vehicle;

import java.util.List;
import java.util.Locale;

/** Goes in the upgrade slots of a vehicle. */
public enum VehicleUpgrade {
	SPEED, AIM, RELOAD, POWER, TURRET_PITCH, PITCH_UP, PITCH_DOWN;

	public static final List<VehicleUpgrade> ALL = List.of(values());

	public String itemName() {
		return "vehicle_upgrade_" + name().toLowerCase(Locale.ROOT);
	}
}
