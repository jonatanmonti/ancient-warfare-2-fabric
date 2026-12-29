package io.github.steaf23.ancientwarfare.automation.torque;

/** Something that turns on the client, faster when there is more power. */
public class Spin {

	/** At full power, in degrees. */
	private static final float MAX_SPEED = 30;
	private static final float ACCELERATION = 0.2f;

	private float power = 0;
	private float rotation = 0;
	private float lastRotation = 0;

	/** @param target the power that it speeds up or slows down to, in percents. */
	public void tick(int target) {
		power += (target - power) * ACCELERATION;
		if (target == 0 && power < 0.1f) {
			power = 0;
		}
		turn(-MAX_SPEED * power / 100);
	}

	public void turn(float degrees) {
		// Not between 0 and 360 itself, because then it would turn back when it is drawn between two ticks.
		rotation %= 360;
		lastRotation = rotation;
		rotation += degrees;
	}

	public void copy(Spin other) {
		power = other.power;
		rotation = other.rotation;
		lastRotation = other.lastRotation;
	}

	public float get(float partialTick) {
		return lastRotation + (rotation - lastRotation) * partialTick;
	}
}
