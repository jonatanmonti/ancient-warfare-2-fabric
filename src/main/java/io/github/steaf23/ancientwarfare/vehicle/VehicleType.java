package io.github.steaf23.ancientwarfare.vehicle;

import io.github.steaf23.ancientwarfare.core.AWConfig;
import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.List;
import java.util.Locale;

import static io.github.steaf23.ancientwarfare.vehicle.VehicleUpgrade.*;

/**
 * Everything that can be driven. The order is that of the original mod, which stored the types as numbers.
 * Offsets are in blocks: forwards, up and to the right.
 */
public enum VehicleType implements StringRepresentable {
	CATAPULT_STAND(new Builder(Weapon.CATAPULT, 2, 1.7f).turn(0.75f).velocity(37).turret(0, 3 / 16f).rider(1.2f, 0)),
	CATAPULT_STAND_TURRET(new Builder(Weapon.CATAPULT, 2.7f, 2).turn(0.75f).velocity(32).turret(0, 0.4f).rider(1.2f, 0.55f).rotates(45).riderTurns()),
	CATAPULT_MOBILE(new Builder(Weapon.CATAPULT, 2.7f, 2).drives(4.2f, 1.7f).velocity(32).turret(0, 0.9375f).rider(1.2f, 0.55f).bays(3, 3)),
	CATAPULT_MOBILE_TURRET(new Builder(Weapon.CATAPULT, 2.7f, 2).drives(4, 1.5f).velocity(30).turret(0, 0.9375f).rider(0.8f, 0.65f).rotates(180).riderTurns().bays(3, 3)),
	BALLISTA_STAND(new Builder(Weapon.BALLISTA, 1.2f, 1.4f).turn(1).velocity(45).turret(0, 1.125f).rider(-1.8f, 0.35f).riderStands()),
	BALLISTA_STAND_TURRET(new Builder(Weapon.BALLISTA, 1.2f, 1.4f).turn(1).velocity(42).turret(0, 1.125f).rider(-1.8f, 0.35f).riderStands().rotates(45).riderTurns()),
	BALLISTA_MOBILE(new Builder(Weapon.BALLISTA, 2.7f, 1.4f).drives(4.2f, 1.7f).velocity(42).turret(1, 1.2f).rider(-1.2f, 0.55f).bays(3, 3)),
	BALLISTA_MOBILE_TURRET(new Builder(Weapon.BALLISTA, 2.7f, 1.4f).drives(4, 2.25f).velocity(37).turret(1, 1.2f).rider(-1.2f, 0.55f).rotates(360).bays(3, 3)),
	BATTERING_RAM(new Builder(Weapon.RAM, 2.7f, 2.1f).drives(4.5f, 1).velocity(0).turret(2.6f, 1.8f).turretRight(-0.3f).rider(0, 0.65f).riderRight(0.325f).bays(6, 3)),
	CANNON_STAND(new Builder(Weapon.CANNON, 1.2f, 1.4f).turn(0.75f).velocity(42).turret(0, 11.5f / 16).rider(-1.5f, 0.35f).riderStands()),
	CANNON_STAND_TURRET(new Builder(Weapon.CANNON, 1.2f, 1.6f).turn(0.75f).velocity(40).turret(0, 13.5f / 16).rider(-1.25f, 0.55f).rotates(45).riderTurns().bays(3, 3)),
	CANNON_MOBILE(new Builder(Weapon.CANNON, 1.9f, 1.5f).drives(3.5f, 1.5f).velocity(38).turret(0, 14.5f / 16).rider(-2.45f, 0.35f).riderStands().bays(3, 3)),
	HWACHA(new Builder(Weapon.HWACHA, 2, 2).drives(3.5f, 1).velocity(42).turret(0, 0.5f).rider(-1.4f, 0.35f).riderStands().bays(3, 3)),
	TREBUCHET_STAND(new Builder(Weapon.TREBUCHET, 2, 2).turn(0.5f).velocity(40).turret(0, 125.5f / 16).rider(1.425f, 0.35f).riderStands()),
	TREBUCHET_STAND_TURRET(new Builder(Weapon.TREBUCHET, 2.7f, 2.7f).turn(0.5f).velocity(40).turret(0, 135 / 16f).rider(1.275f, 0.55f).rotates(45).riderTurns().bays(3, 3)),
	TREBUCHET_MOBILE(new Builder(Weapon.TREBUCHET, 2.7f, 2.7f).drives(3.7f, 1).velocity(40).turret(0, 137.5f / 16).rider(1.275f, 0.65f).bays(3, 3)),
	TREBUCHET_GIANT(new Builder(Weapon.TREBUCHET, 5, 5).turn(0.5f).velocity(50).turret(0, 125.5f / 16 * 2.5f).rider(3.5625f, 0.35f).riderStands().bays(6, 6).maxAmmoWeight(30).health(175)),
	CHEST_CART(new Builder(Weapon.NONE, 2.7f, 1.8f).drives(3.7f, 1.75f).rider(2.85f, 0.35f).riderStands().bays(6, 6).storage()),
	BOAT_BALLISTA(new Builder(Weapon.BALLISTA, 2.7f, 1.4f).drives(6.2f, 2).floats().velocity(42).turret(23 / 16f, 1.325f).rider(-1, 0.55f).rotates(360).bays(3, 3)),
	BOAT_CATAPULT(new Builder(Weapon.CATAPULT, 2.7f, 1.4f).drives(6.2f, 2).floats().velocity(32).turret(0, 1.125f).arm(37 / 16f).rider(1.1f, 0.55f).bays(3, 3)),
	BOAT_TRANSPORT(new Builder(Weapon.NONE, 2.7f, 1.4f).drives(6.2f, 2).floats().rider(1.4f, 0.55f).bays(6, 6).storage());

	public static final Codec<VehicleType> CODEC = StringRepresentable.fromEnum(VehicleType::values);
	public static final List<VehicleType> ALL = List.of(values());
	public static final int AMMO_SLOTS = 6;
	public static final int STORAGE_SLOTS = 216;
	/** How far above and below the horizon the weapons go whose pitch can be aimed. */
	private static final float PITCH_RANGE = 15;

	public enum Weapon {
		NONE(0, 0, 0, 1, List.of(SPEED)),
		CATAPULT(20, 0.95f, 10, 2, List.of(AIM, VehicleUpgrade.PITCH_DOWN, VehicleUpgrade.PITCH_UP, POWER, RELOAD)),
		BALLISTA(0, 0.98f, 2, 0, List.of(VehicleUpgrade.PITCH_DOWN, VehicleUpgrade.PITCH_UP, TURRET_PITCH, POWER, RELOAD, AIM)),
		RAM(0, 0.99f, 0, 0, List.of(SPEED, RELOAD)),
		CANNON(0, 0.98f, 10, 0, List.of(VehicleUpgrade.PITCH_DOWN, VehicleUpgrade.PITCH_UP, TURRET_PITCH, POWER, RELOAD, AIM)),
		HWACHA(39, 0.75f, 1, 1, List.of(AIM, VehicleUpgrade.PITCH_DOWN, VehicleUpgrade.PITCH_UP, POWER, RELOAD, SPEED)),
		TREBUCHET(70, 0.85f, 10, 0, List.of(AIM, VehicleUpgrade.PITCH_DOWN, VehicleUpgrade.PITCH_UP, POWER, RELOAD));

		public final float pitch;
		public final float accuracy;
		public final float maxAmmoWeight;
		/** How far from the axis the ammunition leaves. */
		private final float arm;
		private final List<VehicleUpgrade> upgrades;

		Weapon(float pitch, float accuracy, float maxAmmoWeight, float arm, List<VehicleUpgrade> upgrades) {
			this.pitch = pitch;
			this.accuracy = accuracy;
			this.maxAmmoWeight = maxAmmoWeight;
			this.arm = arm;
			this.upgrades = upgrades;
		}

		/** The others are aimed with their power. */
		public boolean aimsPitch() {
			return this == BALLISTA || this == CANNON;
		}

		public boolean aimsPower() {
			return this == CATAPULT || this == HWACHA || this == TREBUCHET;
		}

		public boolean usesAmmo() {
			return this != NONE && this != RAM;
		}
	}

	public final Weapon weapon;
	public final float width;
	public final float height;
	/** Blocks per tick. */
	public final float speed;
	/** Degrees per tick. */
	public final float turnSpeed;
	/** Blocks per second. */
	public final float velocity;
	public final float turretForwards;
	public final float turretUp;
	public final float turretRight;
	public final float arm;
	public final float riderForwards;
	public final float riderUp;
	public final float riderRight;
	public final boolean riderSits;
	public final boolean riderTurnsWithTurret;
	/** How far the turret turns to each side. */
	public final float turretRotation;
	public final int armorSlots;
	public final int upgradeSlots;
	public final int storageSlots;
	public final float maxAmmoWeight;
	public final float health;
	public final boolean floats;

	VehicleType(Builder builder) {
		weapon = builder.weapon;
		width = builder.width;
		height = builder.height;
		speed = builder.speed * 0.05f;
		turnSpeed = builder.turnSpeed;
		velocity = builder.velocity;
		turretForwards = builder.turretForwards;
		turretUp = builder.turretUp;
		turretRight = builder.turretRight;
		arm = builder.arm;
		riderForwards = builder.riderForwards;
		riderUp = builder.riderUp;
		riderRight = builder.riderRight;
		riderSits = builder.riderSits;
		riderTurnsWithTurret = builder.riderTurnsWithTurret;
		turretRotation = builder.turretRotation;
		armorSlots = builder.armorSlots;
		upgradeSlots = builder.upgradeSlots;
		storageSlots = builder.storageSlots;
		maxAmmoWeight = builder.maxAmmoWeight;
		health = AWConfig.number(AWConfig.vehicleHealth, getSerializedName(), builder.health);
		floats = builder.floats;
	}

	public static VehicleType byIndex(int index) {
		return ALL.get(Math.floorMod(index, ALL.size()));
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}

	public boolean canDrive() {
		return speed > 0;
	}

	public boolean canAimTurret() {
		return turretRotation > 0;
	}

	public float minPitch() {
		return weapon.aimsPitch() ? weapon.pitch - PITCH_RANGE : weapon.pitch;
	}

	public float maxPitch() {
		return weapon.aimsPitch() ? weapon.pitch + PITCH_RANGE : weapon.pitch;
	}

	/** Cannons are made of iron, everything else of wood. */
	public boolean isIron() {
		return weapon == Weapon.CANNON;
	}

	/** Whether a siege engineer can do something with it. */
	public boolean isForSoldiers() {
		return weapon != Weapon.NONE;
	}

	public boolean accepts(VehicleUpgrade upgrade) {
		return weapon.upgrades.contains(upgrade) || upgrade == SPEED && canDrive();
	}

	private static class Builder {
		private final Weapon weapon;
		private final float width;
		private final float height;
		private float speed;
		private float turnSpeed;
		private float velocity;
		private float turretForwards;
		private float turretUp;
		private float turretRight;
		private float arm;
		private float riderForwards;
		private float riderUp;
		private float riderRight;
		private boolean riderSits = true;
		private boolean riderTurnsWithTurret;
		private float turretRotation;
		private int armorSlots = 4;
		private int upgradeSlots = 4;
		private int storageSlots;
		private float maxAmmoWeight;
		private float health = 100;
		private boolean floats;

		private Builder(Weapon weapon, float width, float height) {
			this.weapon = weapon;
			this.width = width;
			this.height = height;
			arm = weapon.arm;
			maxAmmoWeight = weapon.maxAmmoWeight;
		}

		private Builder drives(float speed, float turnSpeed) {
			this.speed = speed;
			return turn(turnSpeed);
		}

		private Builder turn(float turnSpeed) {
			this.turnSpeed = turnSpeed;
			return this;
		}

		private Builder floats() {
			floats = true;
			return this;
		}

		private Builder velocity(float velocity) {
			this.velocity = velocity;
			return this;
		}

		private Builder turret(float forwards, float up) {
			turretForwards = forwards;
			turretUp = up;
			return this;
		}

		private Builder turretRight(float right) {
			turretRight = right;
			return this;
		}

		private Builder arm(float arm) {
			this.arm = arm;
			return this;
		}

		private Builder rider(float forwards, float up) {
			riderForwards = forwards;
			riderUp = up;
			return this;
		}

		private Builder riderRight(float right) {
			riderRight = right;
			return this;
		}

		private Builder riderStands() {
			riderSits = false;
			return this;
		}

		private Builder riderTurns() {
			riderTurnsWithTurret = true;
			return this;
		}

		private Builder rotates(float degrees) {
			turretRotation = degrees;
			return this;
		}

		private Builder bays(int armor, int upgrades) {
			armorSlots = armor;
			upgradeSlots = upgrades;
			return this;
		}

		private Builder storage() {
			storageSlots = STORAGE_SLOTS;
			return this;
		}

		private Builder maxAmmoWeight(float weight) {
			maxAmmoWeight = weight;
			return this;
		}

		private Builder health(float health) {
			this.health = health;
			return this;
		}
	}
}
