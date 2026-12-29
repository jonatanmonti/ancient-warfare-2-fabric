package io.github.steaf23.ancientwarfare.vehicle;

/** What the level of the material of a vehicle changes. Wood and iron have the same five levels. */
public final class VehicleLevel {
	public static final int COUNT = 5;

	private static final float[] ACCURACY = {0.85f, 0.9f, 0.93f, 0.96f, 1};
	private static final float[] HEALTH = {0.75f, 1, 1.2f, 1.4f, 2};
	private static final float[] SPEED = {0.85f, 1, 1.15f, 1.05f, 0.95f};
	private static final float[] WEIGHT = {1.25f, 1, 1.1f, 1.3f, 1.7f};

	private VehicleLevel() {
	}

	public static float accuracy(int level) {
		return ACCURACY[level];
	}

	public static float health(int level) {
		return HEALTH[level];
	}

	public static float speed(int level) {
		return SPEED[level];
	}

	public static float weight(int level) {
		return WEIGHT[level];
	}
}
