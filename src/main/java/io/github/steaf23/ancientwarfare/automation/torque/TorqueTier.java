package io.github.steaf23.ancientwarfare.automation.torque;

import io.github.steaf23.ancientwarfare.core.AWConfig;
import java.util.Locale;

/** How well a part for torque is made. */
public enum TorqueTier {
	LIGHT(AWConfig.lightTransfer, AWConfig.lightStorage, AWConfig.lightEfficiency),
	MEDIUM(AWConfig.mediumTransfer, AWConfig.mediumStorage, AWConfig.mediumEfficiency),
	HEAVY(AWConfig.heavyTransfer, AWConfig.heavyStorage, AWConfig.heavyEfficiency);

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
