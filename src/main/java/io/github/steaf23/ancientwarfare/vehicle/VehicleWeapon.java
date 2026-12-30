package io.github.steaf23.ancientwarfare.vehicle;

import io.github.steaf23.ancientwarfare.core.registry.AWSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/**
 * Fires and reloads, and moves the parts that do it. The server tells the clients only when a shot starts, they go through the same steps.
 * What the two angles are depends on the weapon: the arm and the string of a trebuchet, the bow and its string of a ballista, and so on.
 */
public class VehicleWeapon {
	private static final float BOW_DRAWN = 67.5f;
	private static final float BOW_LOOSE = 30;
	private static final float CATAPULT_UP = 70;
	private static final float TREBUCHET_DOWN = -27;
	private static final float TREBUCHET_UP = 90;
	private static final float SLING_DOWN = -64;
	private static final float SLING_FACTOR = 1.3162316f;
	private static final float TRIGGER_SET = -70;
	private static final float RAM_SWING = 30;
	private static final int FUSE_TICKS = 10;
	public static final int ROCKETS = 36;
	private static final int ROCKET_COLUMNS = 9;
	private static final int ROCKET_INTERVAL = 5;

	private enum Step {
		READY, FIRING, LAUNCHING, RELOADING
	}

	private final WarVehicle vehicle;
	private Step step = Step.READY;
	private int ticks;
	private int reloadTicks;
	private float angle;
	private float lastAngle;
	private float string;
	private float lastString;
	private float crank;
	private float lastCrank;

	public VehicleWeapon(WarVehicle vehicle) {
		this.vehicle = vehicle;
		rest();
	}

	/** Puts the parts where they are when it is loaded. */
	private void rest() {
		switch (vehicle.vehicleType().weapon) {
			case BALLISTA -> angle = BOW_DRAWN;
			case TREBUCHET -> {
				angle = TREBUCHET_DOWN;
				string = SLING_DOWN;
			}
			default -> angle = 0;
		}
	}

	/** After the type of the vehicle has changed. */
	public void reset() {
		step = Step.READY;
		reloadTicks = 0;
		rest();
		lastAngle = angle;
		lastString = string;
	}

	public boolean isReady() {
		return step == Step.READY;
	}

	/** How much of the reloading is done, from 0 to 1. */
	public float reloadProgress() {
		return switch (step) {
			case READY -> 1;
			case FIRING, LAUNCHING -> 0;
			case RELOADING -> 1 - Math.clamp(reloadTicks / (float) vehicle.stats().reloadTicks(), 0, 1);
		};
	}

	public float angle(float partialTick) {
		return Mth.lerp(partialTick, lastAngle, angle);
	}

	public float string(float partialTick) {
		return vehicle.vehicleType().weapon == VehicleType.Weapon.BALLISTA ? bowString(angle(partialTick)) : Mth.lerp(partialTick, lastString, string);
	}

	public float crank(float partialTick) {
		return Mth.lerp(partialTick, lastCrank, crank);
	}

	public float trigger() {
		return angle >= BOW_DRAWN ? TRIGGER_SET : 0;
	}

	private static float bowString(float bow) {
		return -30 - (bow - BOW_LOOSE) / 37.5f * 1.305f * bow;
	}

	public void start() {
		step = Step.FIRING;
		ticks = 0;
		if (!vehicle.level().isClientSide()) {
			switch (vehicle.vehicleType().weapon) {
				case BALLISTA -> vehicle.playSound(AWSounds.BALLISTA_LAUNCH, 6, 1);
				case CATAPULT -> vehicle.playSound(AWSounds.CATAPULT_LAUNCH, 6, 1);
				case TREBUCHET -> vehicle.playSound(vehicle.vehicleType() == VehicleType.TREBUCHET_GIANT ? AWSounds.GIANT_TREBUCHET_LAUNCH : AWSounds.TREBUCHET_LAUNCH, 6, 1);
				case RAM -> vehicle.playSound(AWSounds.BATTERING_RAM_LAUNCH, 2, 1);
				case CANNON -> {
					vehicle.playSound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.5f, 0.25f);
					vehicle.playSound(SoundEvents.TNT_PRIMED, 1, 0.5f);
				}
				default -> {
				}
			}
		}
	}

	public void tick() {
		lastAngle = angle;
		lastString = string;
		lastCrank = crank;
		if (step == Step.RELOADING) {
			reload();
			if (reloadTicks-- <= 0) {
				step = Step.READY;
				reloadTicks = 0;
				rest();
			}
		}
		if (step == Step.FIRING) {
			fire();
		}
		if (step == Step.LAUNCHING) {
			launch();
		}
	}

	private void fire() {
		switch (vehicle.vehicleType().weapon) {
			case CATAPULT -> {
				angle += 4;
				if (angle >= CATAPULT_UP) {
					angle = CATAPULT_UP;
					step = Step.LAUNCHING;
				}
			}
			case TREBUCHET -> {
				float increment = (TREBUCHET_UP - TREBUCHET_DOWN) / 20;
				angle += increment;
				string += SLING_FACTOR * increment;
				if (angle >= TREBUCHET_UP) {
					angle = TREBUCHET_UP;
					string = TREBUCHET_UP;
					step = Step.LAUNCHING;
				}
			}
			case RAM -> {
				if (++angle >= RAM_SWING) {
					step = Step.LAUNCHING;
				}
			}
			case CANNON -> {
				if (vehicle.level().isClientSide()) {
					vehicle.level().addParticle(ParticleTypes.SMOKE, vehicle.getX(), vehicle.getY() + 1.2, vehicle.getZ(), 0, 0.05, 0);
				}
				if (++ticks > FUSE_TICKS) {
					vehicle.playShotSound();
					step = Step.LAUNCHING;
				}
			}
			case BALLISTA -> {
				vehicle.shoot(0, 0);
				step = Step.LAUNCHING;
			}
			default -> {
				ticks = 0;
				step = Step.LAUNCHING;
			}
		}
	}

	private void launch() {
		switch (vehicle.vehicleType().weapon) {
			case CATAPULT, TREBUCHET -> {
				vehicle.shootAll();
				startReloading();
			}
			case CANNON -> {
				vehicle.shoot(0, 0);
				startReloading();
			}
			case BALLISTA -> {
				angle -= 7.5f;
				if (angle < BOW_LOOSE) {
					angle = BOW_LOOSE;
					startReloading();
				}
			}
			case RAM -> {
				angle -= 2;
				if (angle <= -RAM_SWING) {
					vehicle.ram();
					startReloading();
				}
			}
			case HWACHA -> {
				if (ticks % ROCKET_INTERVAL == 0) {
					int rocket = ticks / ROCKET_INTERVAL;
					if (rocket >= ROCKETS || !vehicle.hasAmmo()) {
						startReloading();
						return;
					}
					vehicle.shoot(rocket % ROCKET_COLUMNS / 8f - 0.5f, rocket / ROCKET_COLUMNS / 8f);
					vehicle.playRocketSound();
				}
				ticks++;
			}
			case NONE -> step = Step.READY;
		}
	}

	private void startReloading() {
		step = Step.RELOADING;
		reloadTicks = vehicle.stats().reloadTicks();
		if (!vehicle.level().isClientSide()) {
			switch (vehicle.vehicleType().weapon) {
				case BALLISTA -> vehicle.playSound(AWSounds.BALLISTA_RELOAD, 1, 1);
				case CATAPULT -> vehicle.playSound(AWSounds.CATAPULT_RELOAD, 1, 1);
				case TREBUCHET -> vehicle.playSound(AWSounds.TREBUCHET_RELOAD, 2, 1);
				default -> {
				}
			}
		}
	}

	private void reload() {
		int total = vehicle.stats().reloadTicks();
		switch (vehicle.vehicleType().weapon) {
			case BALLISTA -> {
				angle = Math.min(BOW_DRAWN, angle + (BOW_DRAWN - BOW_LOOSE) / total);
				crank -= 4;
			}
			case CATAPULT -> {
				angle = Math.max(0, angle - 80f / (total - 2));
				crank += angle > 0 ? 4 : 0;
			}
			case TREBUCHET -> {
				float increment = (TREBUCHET_UP - TREBUCHET_DOWN) / total;
				angle = Math.max(TREBUCHET_DOWN, angle - increment);
				string = Math.max(SLING_DOWN, string - SLING_FACTOR * increment);
			}
			case RAM -> angle = Math.min(0, angle + 1);
			default -> {
			}
		}
	}
}
