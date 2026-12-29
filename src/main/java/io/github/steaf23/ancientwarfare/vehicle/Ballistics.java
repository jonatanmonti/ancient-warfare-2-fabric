package io.github.steaf23.ancientwarfare.vehicle;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Where a missile lands. Velocities are in blocks per second, angles in degrees above the horizon. */
public final class Ballistics {
	public static final double GRAVITY = 9.81;
	/** What the vertical motion loses every tick. */
	public static final double GRAVITY_PER_TICK = GRAVITY * 0.05 * 0.05;
	public static final double ROCKET_ACCELERATION = 0.01;
	private static final double ROCKET_BURN_FACTOR = 3;
	private static final int MAX_TICKS = 1200;
	private static final int STEPS = 20;

	private Ballistics() {
	}

	public static int rocketBurnTicks(double velocity) {
		return (int) (velocity * ROCKET_BURN_FACTOR);
	}

	/** The direction of a yaw as entities have it and a pitch above the horizon. */
	public static Vec3 direction(float yaw, float pitch) {
		return Vec3.directionFromRotation(-pitch, yaw);
	}

	/** Moves a missile in the plane of its flight, the way that the entity does it. */
	private static final class Flight {
		private double x;
		private double y;
		private double motionX;
		private double motionY;
		private final double accelerationX;
		private final double accelerationY;
		private int burnTicks;

		private Flight(double velocity, float pitch, boolean rocket) {
			double cos = Math.cos(pitch * Mth.DEG_TO_RAD);
			double sin = Math.sin(pitch * Mth.DEG_TO_RAD);
			accelerationX = cos * ROCKET_ACCELERATION;
			accelerationY = sin * ROCKET_ACCELERATION;
			burnTicks = rocket ? rocketBurnTicks(velocity) : 0;
			motionX = rocket ? accelerationX : cos * velocity * 0.05;
			motionY = rocket ? accelerationY : sin * velocity * 0.05;
		}

		private void tick() {
			x += motionX;
			y += motionY;
			if (burnTicks > 0) {
				burnTicks--;
				motionX += accelerationX;
				motionY += accelerationY;
			} else {
				motionY -= GRAVITY_PER_TICK;
			}
		}
	}

	/** How far away it comes down to a height. Zero when it doesn't get that high. */
	public static double range(double velocity, float pitch, double height, boolean rocket) {
		Flight flight = new Flight(velocity, pitch, rocket);
		for (int i = 0; i < MAX_TICKS; i++) {
			double lastX = flight.x;
			double lastY = flight.y;
			flight.tick();
			if (flight.y < lastY && flight.y <= height) {
				return lastY < height ? 0 : Mth.lerp((lastY - height) / (lastY - flight.y), lastX, flight.x);
			}
		}
		return flight.x;
	}

	/** How high it is when it has come that far. */
	private static double heightAt(double distance, double velocity, float pitch) {
		Flight flight = new Flight(velocity, pitch, false);
		for (int i = 0; i < MAX_TICKS && flight.motionX > 1.0e-4; i++) {
			double lastX = flight.x;
			double lastY = flight.y;
			flight.tick();
			if (flight.x >= distance) {
				return Mth.lerp((distance - lastX) / (flight.x - lastX), lastY, flight.y);
			}
		}
		return Double.NEGATIVE_INFINITY;
	}

	/** The velocity to hit something at a distance and height, or NaN when it needs more than the maximum. */
	public static float velocityToHit(double distance, double height, float pitch, float maxVelocity, boolean rocket) {
		if (range(maxVelocity, pitch, height, rocket) < distance) {
			return Float.NaN;
		}
		float low = 0;
		float high = maxVelocity;
		for (int i = 0; i < STEPS; i++) {
			float middle = (low + high) / 2;
			if (range(middle, pitch, height, rocket) < distance) {
				low = middle;
			} else {
				high = middle;
			}
		}
		return high;
	}

	/** The pitch to hit something, the flattest one that is allowed, or NaN when there is none. */
	public static float pitchToHit(double distance, double height, float velocity, float minPitch, float maxPitch) {
		float flat = refinedPitch(distance, height, velocity, false);
		if (flat >= minPitch && flat <= maxPitch) {
			return flat;
		}
		float steep = refinedPitch(distance, height, velocity, true);
		return steep >= minPitch && steep <= maxPitch ? steep : Float.NaN;
	}

	private static float refinedPitch(double distance, double height, float velocity, boolean steep) {
		double aimHeight = height;
		float pitch = pitch(distance, aimHeight, velocity, steep);
		// The formula is for a smooth flight, but missiles move in steps.
		for (int i = 0; i < 3 && !Float.isNaN(pitch); i++) {
			double reached = heightAt(distance, velocity, pitch);
			if (reached == Double.NEGATIVE_INFINITY) {
				break;
			}
			aimHeight += height - reached;
			pitch = pitch(distance, aimHeight, velocity, steep);
		}
		return pitch;
	}

	private static float pitch(double distance, double height, double velocity, boolean steep) {
		double squared = velocity * velocity;
		double root = Math.sqrt(squared * squared - GRAVITY * (GRAVITY * distance * distance + 2 * height * squared));
		return (float) Math.atan((steep ? squared + root : squared - root) / (GRAVITY * distance)) * Mth.RAD_TO_DEG;
	}
}
