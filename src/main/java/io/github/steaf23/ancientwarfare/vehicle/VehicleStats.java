package io.github.steaf23.ancientwarfare.vehicle;

/** What a vehicle can do, with its material, upgrades and armor. */
public record VehicleStats(float speed, float turnSpeed, float minPitch, float maxPitch, float turretRotation, float velocity, int reloadTicks, float accuracy,
                           float maxHealth, float weight, float baseWeight, float armor, float explosionArmor, float fireArmor) {
	private static final float BASE_WEIGHT = 1000;
	private static final float BASE_RELOAD_TICKS = 100;
	private static final float PITCH_STEP = 3;
	private static final float ENGINEER_PITCH = 12;

	/** @param upgrades how many there are of each, in the order of {@link VehicleUpgrade}, and the same for the armor */
	public static VehicleStats of(VehicleType type, int level, int[] upgrades, int[] armors, boolean factionEngineer) {
		float speed = type.speed * VehicleLevel.speed(level);
		float accuracy = type.weapon.accuracy * VehicleLevel.accuracy(level);
		for (int i = 0; i < count(upgrades, VehicleUpgrade.AIM); i++) {
			accuracy += (1 - accuracy) * 0.5f;
		}
		if (type.canDrive()) {
			speed += 0.0125f * count(upgrades, VehicleUpgrade.SPEED);
		}
		float shift = PITCH_STEP * (count(upgrades, VehicleUpgrade.PITCH_UP) - count(upgrades, VehicleUpgrade.PITCH_DOWN));
		float extension = (type.weapon.aimsPitch() ? PITCH_STEP * count(upgrades, VehicleUpgrade.TURRET_PITCH) : 0) + (factionEngineer ? ENGINEER_PITCH : 0);
		float baseWeight = BASE_WEIGHT * VehicleLevel.weight(level);
		float weight = baseWeight;
		float general = 0;
		float explosion = 0;
		float fire = 0;
		for (VehicleArmor armor : VehicleArmor.ALL) {
			int amount = armors[armor.ordinal()];
			general += amount * armor.general;
			explosion += amount * armor.explosion;
			fire += amount * armor.fire;
			weight += amount * VehicleArmor.WEIGHT;
		}
		return new VehicleStats(speed, type.turnSpeed * VehicleLevel.speed(level), type.minPitch() + shift - extension, type.maxPitch() + shift + extension, type.turretRotation,
				type.velocity * (float) Math.pow(1.1, count(upgrades, VehicleUpgrade.POWER)),
				Math.round(BASE_RELOAD_TICKS * (float) Math.pow(0.9, count(upgrades, VehicleUpgrade.RELOAD))),
				accuracy, type.health * VehicleLevel.health(level), weight, baseWeight, general, explosion, fire);
	}

	private static int count(int[] upgrades, VehicleUpgrade upgrade) {
		return upgrades[upgrade.ordinal()];
	}

	/** Heavy armor makes it slower. */
	public float weightFactor() {
		return Math.min(1, baseWeight / weight);
	}
}
