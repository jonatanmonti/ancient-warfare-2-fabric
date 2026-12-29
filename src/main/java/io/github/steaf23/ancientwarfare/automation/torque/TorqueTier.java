package io.github.steaf23.ancientwarfare.automation.torque;

import java.util.Locale;

/** How well a part for torque is made. */
public enum TorqueTier {
	LIGHT(32, 9600, 0.9999), MEDIUM(192, 14400, 0.99995), HEAVY(1024, 24000, 0.99999);

	private final double maxTransfer;
	private final double maxStorage;
	private final double efficiency;

	TorqueTier(double maxTransfer, double maxStorage, double efficiency) {
		this.maxTransfer = maxTransfer;
		this.maxStorage = maxStorage;
		this.efficiency = efficiency;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** How much goes through per tick. */
	public double maxTransfer() {
		return maxTransfer;
	}

	/** How much every block of a flywheel stores. */
	public double maxStorage() {
		return maxStorage;
	}

	/** Which part of the energy is still there after a tick. */
	public double efficiency() {
		return efficiency;
	}
}
