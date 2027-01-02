package io.github.steaf23.ancientwarfare.vehicle;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import java.util.Locale;
import java.util.Optional;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.core.registry.AWSounds;
import io.github.steaf23.ancientwarfare.vehicle.VehicleType.Weapon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;


/** What a vehicle shoots, and what happens where it lands. */
public final class Ammo {
	private static final List<Ammo> ALL = new ArrayList<>();
	private static final int[] STONE_WEIGHTS = {10, 15, 30, 45};
	private static final int[] IRON_WEIGHTS = {5, 10, 15, 25};
	private static final int[] IRON_DAMAGE = {10, 15, 30, 45};
	private static final float BURST_VELOCITY = 10;
	private static final float GROUND_BURST_MIN_PITCH = 35;
	private static final int FIRE_SEARCH = 5;
	private static final int FIRE_ABOVE = 2;
	private static final double AIRBURST_GROUND = 12;
	private static final double AIRBURST_ENTITY = 10;

	/** Only come out of other ammunition. */
	public static final Ammo BALL_SHOT = new Ammo("ammo_ball_shot", 1, 5, 0.15f, Model.STONE, Weapon.NONE, Effect.HIT);
	public static final Ammo IRON_BALL_SHOT = new Ammo("ammo_iron_ball_shot", 1, 8, 0.05f, Model.STONE, Weapon.NONE, Effect.HIT);

	public static final Ammo BALLISTA_BOLT = new Ammo("ammo_ballista_bolt", 2, 18, 0.3f, Model.WOODEN_BOLT, Weapon.BALLISTA, Effect.BOLT);
	public static final Ammo BALLISTA_FLAME_BOLT = new Ammo("ammo_ballista_bolt_flame", 2.2f, 16, 0.3f, Model.WOODEN_BOLT, Weapon.BALLISTA, Effect.FLAME_BOLT);

	static {
		new Ammo("ammo_ballista_bolt_explosive", 2.6f, 15, 0.3f, Model.WOODEN_BOLT, Weapon.BALLISTA, Effect.EXPLOSIVE_BOLT);
		new Ammo("ammo_ballista_bolt_iron", 2, 30, 0.3f, Model.IRON_BOLT, Weapon.BALLISTA, Effect.BOLT);
		for (int weight : STONE_WEIGHTS) {
			shot("stone_shot_" + weight, weight, weight, Weapon.CATAPULT, Effect.STONE);
		}
		for (int weight : STONE_WEIGHTS) {
			shot("flame_shot_" + weight, weight, 8, Weapon.CATAPULT, Effect.FLAME);
		}
		for (int weight : STONE_WEIGHTS) {
			shot("explosive_shot_" + weight, weight, weight, Weapon.CATAPULT, Effect.EXPLOSIVE);
		}
		for (int weight : STONE_WEIGHTS) {
			shot("explosive_shot_" + weight + "_big", weight, weight, Weapon.CATAPULT, Effect.HIGH_EXPLOSIVE);
		}
		for (int weight : STONE_WEIGHTS) {
			shot("napalm_shot_" + weight, weight, weight, Weapon.CATAPULT, Effect.NAPALM);
		}
		for (int weight : STONE_WEIGHTS) {
			shot("cluster_shot_" + weight, weight, weight, Weapon.CATAPULT, Effect.CLUSTER);
		}
		for (int weight : STONE_WEIGHTS) {
			shot("pebble_shot_" + weight, weight, 5, Weapon.CATAPULT, Effect.HIT).spread = BALL_SHOT;
		}
		for (int i = 0; i < IRON_WEIGHTS.length; i++) {
			shot("iron_shot_" + IRON_WEIGHTS[i], IRON_WEIGHTS[i], IRON_DAMAGE[i], Weapon.CANNON, Effect.IRON);
		}
		for (int weight : IRON_WEIGHTS) {
			shot("grape_shot_" + weight, weight, 8, Weapon.CANNON, Effect.HIT).spread = IRON_BALL_SHOT;
		}
		for (int weight : IRON_WEIGHTS) {
			shot("canister_shot_" + weight, weight, 8, Weapon.CANNON, Effect.CANISTER);
		}
		new Ammo("ammo_hwacha_rocket", 1, 6, 0.2f, Model.WOODEN_ARROW, Weapon.HWACHA, Effect.BOLT);
		new Ammo("ammo_hwacha_rocket_flame", 1.1f, 5, 0.2f, Model.WOODEN_ARROW, Weapon.HWACHA, Effect.FLAME_BOLT);
		new Ammo("ammo_hwacha_rocket_explosive", 1.3f, 4, 0.2f, Model.WOODEN_ARROW, Weapon.HWACHA, Effect.EXPLOSIVE_ROCKET);
		new Ammo("ammo_hwacha_rocket_airburst", 1.4f, 0, 0.2f, Model.WOODEN_ARROW, Weapon.HWACHA, Effect.AIRBURST);
	}

	public enum Model {
		WOODEN_BOLT("arrow_wood"), IRON_BOLT("arrow_iron"), WOODEN_ARROW("arrow_wood"), STONE("ammo_stone_shot");

		public final String texture;

		Model(String texture) {
			this.texture = texture;
		}

		public boolean isArrow() {
			return this != STONE;
		}
	}

	private enum Effect {
		HIT, BOLT, FLAME_BOLT, EXPLOSIVE_BOLT, EXPLOSIVE_ROCKET, STONE, IRON, FLAME, EXPLOSIVE, HIGH_EXPLOSIVE, NAPALM, CLUSTER, CANISTER, AIRBURST
	}

	private final int index;
	private final String name;
	public final float weight;
	public final float damage;
	public final float scale;
	public final Model model;
	private final Weapon weapon;
	private final Effect effect;
	private @Nullable Ammo spread;

	private Ammo(String name, float weight, float damage, float scale, Model model, Weapon weapon, Effect effect) {
		this.name = name;
		this.weight = weight;
		this.damage = AWConfig.number(AWConfig.ammoDamage, name, damage);
		this.scale = scale;
		this.model = model;
		this.weapon = weapon;
		this.effect = effect;
		index = ALL.size();
		ALL.add(this);
	}

	private static Ammo shot(String name, int weight, float damage, Weapon weapon, Effect effect) {
		return new Ammo("ammo_" + name, weight, damage, weight / (weight + 45f) * 2, Model.STONE, weapon, effect);
	}

	public static List<Ammo> all() {
		return ALL;
	}

	/** Null for a number that isn't one of an ammunition. */
	public static @Nullable Ammo byIndex(int index) {
		return index < 0 || index >= ALL.size() ? null : ALL.get(index);
	}

	public static Ammo byName(String name) {
		return ALL.stream().filter(ammo -> ammo.name.equals(name)).findFirst().orElse(BALL_SHOT);
	}

	public int index() {
		return index;
	}

	public String name() {
		return name;
	}

	/** The others only come out of other ammunition. */
	public boolean hasItem() {
		return weapon != Weapon.NONE;
	}

	/** Trebuchets throw the same things as catapults. */
	public boolean isFor(Weapon other) {
		return hasItem() && weapon == (other == Weapon.TREBUCHET ? Weapon.CATAPULT : other);
	}

	public boolean isFor(VehicleType type) {
		return isFor(type.weapon) && (AWConfig.oversizeAmmo || type == VehicleType.TREBUCHET_GIANT || !isOversize());
	}

	private boolean isOversize() {
		return weapon == Weapon.CATAPULT && weight > 15 || weapon == Weapon.CANNON && weight > 10;
	}

	/** Whether it stays where it landed. */
	public boolean staysInGround() {
		return effect == Effect.BOLT || effect == Effect.FLAME_BOLT;
	}

	public boolean isRocket() {
		return weapon == Weapon.HWACHA;
	}

	/** What it does, when it isn't just a stone or a bolt. */
	public Optional<MutableComponent> description() {
		String key = "tooltip.ancientwarfare.vehicle.ammo.";
		if (spread != null) {
			return Optional.of(Component.translatable(key + "spread", projectileCount()));
		}
		return switch (effect) {
			case HIT, BOLT, STONE, IRON -> Optional.empty();
			case CLUSTER, CANISTER -> Optional.of(Component.translatable(key + "cluster", (int) weight));
			case FLAME_BOLT, EXPLOSIVE_BOLT, EXPLOSIVE_ROCKET, FLAME, EXPLOSIVE, HIGH_EXPLOSIVE, NAPALM, AIRBURST -> Optional.of(Component.translatable(key + effect.name().toLowerCase(Locale.ROOT)));
		};
	}

	/** What really flies out of the vehicle. */
	public Ammo projectile() {
		return spread == null ? this : spread;
	}

	public int projectileCount() {
		return spread == null ? 1 : (int) weight;
	}

	/** Whether it goes off above the ground. */
	public boolean goesOffAt(ServerLevel level, VehicleMissile missile) {
		if (effect != Effect.AIRBURST || missile.getDeltaMovement().y > 0) {
			return false;
		}
		BlockPos pos = missile.blockPosition();
		for (int i = 1; i <= AIRBURST_GROUND; i++) {
			if (!level.isEmptyBlock(pos.below(i))) {
				return true;
			}
		}
		return !level.getEntities(missile, missile.getBoundingBox().inflate(AIRBURST_ENTITY), entity -> missile.canHit(entity) && entity.distanceTo(missile) < AIRBURST_ENTITY).isEmpty();
	}

	public void goOff(ServerLevel level, VehicleMissile missile) {
		burst(level, missile, missile.position(), null, BALL_SHOT, 4);
	}

	public void hitBlock(ServerLevel level, VehicleMissile missile, BlockPos pos, Direction side, Vec3 location) {
		Vec3 outside = location.add(side.getUnitVec3().scale(0.2));
		switch (effect) {
			case HIT -> {
			}
			case BOLT -> missile.playSound(AWSounds.BALLISTA_BOLT_HIT_GROUND, 2, 1);
			case FLAME_BOLT -> {
				missile.playSound(AWSounds.BALLISTA_BOLT_HIT_GROUND, 2, 1);
				ignite(level, pos.above(FIRE_ABOVE));
			}
			case EXPLOSIVE_BOLT, EXPLOSIVE_ROCKET -> explode(level, missile, outside, effect == Effect.EXPLOSIVE_BOLT ? 0.8f : 0.6f);
			case STONE -> smash(level, missile, pos, 5 + (weight * 0.2f + weight * 0.8f * level.getRandom().nextFloat()) * 0.6f);
			case IRON -> smash(level, missile, pos, 5 + weight * 0.2f + weight * 0.8f * level.getRandom().nextFloat());
			case FLAME -> burnAround(level, pos.above(FIRE_ABOVE));
			case EXPLOSIVE -> explode(level, missile, outside, 3.5f * weight / 45);
			case HIGH_EXPLOSIVE -> explode(level, missile, outside, 7 * weight / 45);
			case NAPALM -> pourLava(level, missile, pos.above(FIRE_ABOVE));
			case CLUSTER -> burst(level, missile, outside, side, BALL_SHOT, (int) weight);
			case CANISTER -> burst(level, missile, outside, side, IRON_BALL_SHOT, (int) weight);
			case AIRBURST -> goOff(level, missile);
		}
	}

	public void hitEntity(ServerLevel level, VehicleMissile missile, Entity target) {
		Vec3 top = new Vec3(target.getX(), target.getY() + target.getBbHeight(), target.getZ());
		switch (effect) {
			case HIT, STONE, IRON -> hurt(level, missile, target, VehicleDamage.MISSILE);
			case BOLT -> {
				hurt(level, missile, target, VehicleDamage.MISSILE);
				missile.playSound(AWSounds.BALLISTA_BOLT_HIT_ENTITY, 2, 1);
			}
			case FLAME_BOLT -> {
				hurt(level, missile, target, VehicleDamage.FLAME_MISSILE);
				target.igniteForSeconds(4);
				missile.playSound(AWSounds.BALLISTA_BOLT_HIT_ENTITY, 2, 1);
			}
			case EXPLOSIVE_BOLT, EXPLOSIVE_ROCKET -> {
				hurt(level, missile, target, VehicleDamage.EXPLOSIVE_MISSILE);
				target.igniteForSeconds(3);
				explode(level, missile, top, effect == Effect.EXPLOSIVE_BOLT ? 1.2f : 0.8f);
			}
			case FLAME -> {
				hurt(level, missile, target, VehicleDamage.FLAME_MISSILE);
				target.igniteForSeconds(3);
				burnAround(level, target.blockPosition().above(FIRE_ABOVE));
			}
			case NAPALM -> {
				hurt(level, missile, target, VehicleDamage.FLAME_MISSILE);
				target.igniteForSeconds(3);
				pourLava(level, missile, target.blockPosition().above(FIRE_ABOVE));
			}
			case EXPLOSIVE -> explode(level, missile, missile.position(), 3.5f * weight / 45);
			case HIGH_EXPLOSIVE -> explode(level, missile, missile.position(), 7 * weight / 45);
			case CLUSTER -> burst(level, missile, top, null, BALL_SHOT, (int) weight);
			case CANISTER -> burst(level, missile, top, null, IRON_BALL_SHOT, (int) weight);
			case AIRBURST -> goOff(level, missile);
		}
	}

	private void hurt(ServerLevel level, VehicleMissile missile, Entity target, ResourceKey<DamageType> type) {
		target.hurtServer(level, level.damageSources().source(type, missile, missile.getOwner()), damage);
	}

	private static void explode(ServerLevel level, VehicleMissile missile, Vec3 pos, float power) {
		level.explode(missile, level.damageSources().source(VehicleDamage.EXPLOSIVE_MISSILE, missile, missile.getOwner()), null, pos, power, AWConfig.shotsStartFires, explosion());
	}

	private static Level.ExplosionInteraction explosion() {
		return AWConfig.shotsDestroyBlocks ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE;
	}

	/** Breaks what is not too hard, and less of it further away. */
	private static void smash(ServerLevel level, VehicleMissile missile, BlockPos center, float maxHardness) {
		if (!AWConfig.shotsDestroyBlocks) {
			return;
		}
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
			BlockState state = level.getBlockState(pos);
			float hardness = state.getDestroySpeed(level, pos);
			if (!state.isAir() && hardness >= 0 && hardness < maxHardness - Math.sqrt(center.distSqr(pos)) * 15) {
				level.destroyBlock(pos, true, missile);
			}
		}
	}

	private void burnAround(ServerLevel level, BlockPos center) {
		double radius = weight >= 45 ? 2.3 : weight >= 30 ? 2 : weight >= 15 ? 1 : 0;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, 0, -2), center.offset(2, 0, 2))) {
			if (center.distSqr(pos) <= radius * radius) {
				ignite(level, pos);
			}
		}
	}

	/** The first ground at or below a position, or null. */
	private static @Nullable BlockPos aboveGround(ServerLevel level, BlockPos start) {
		if (!AWConfig.shotsStartFires) {
			return null;
		}
		for (int i = 0; i < FIRE_SEARCH; i++) {
			BlockPos pos = start.below(i);
			if (!level.isEmptyBlock(pos)) {
				return level.isEmptyBlock(pos.above()) ? pos.above() : null;
			}
		}
		return null;
	}

	private static void ignite(ServerLevel level, BlockPos start) {
		BlockPos pos = aboveGround(level, start);
		if (pos != null) {
			BlockState fire = BaseFireBlock.getState(level, pos);
			if (fire.canSurvive(level, pos)) {
				level.setBlockAndUpdate(pos, fire);
			}
		}
	}

	private void pourLava(ServerLevel level, VehicleMissile missile, BlockPos center) {
		Direction direction = Direction.getApproximateNearest(missile.getDeltaMovement().multiply(1, 0, 1));
		if (direction.getAxis().isVertical()) {
			direction = Direction.NORTH;
		}
		pour(level, center);
		if (weight >= 15) {
			pour(level, center.relative(direction));
		}
		if (weight >= 30) {
			pour(level, center.relative(direction.getOpposite()));
		}
		if (weight >= 45) {
			pour(level, center.relative(direction.getClockWise()));
			pour(level, center.relative(direction.getCounterClockWise()));
		}
	}

	private static void pour(ServerLevel level, BlockPos start) {
		BlockPos pos = aboveGround(level, start);
		if (pos != null) {
			level.setBlockAndUpdate(pos, Blocks.LAVA.defaultBlockState());
		}
	}

	/** @param side the side of the block that was hit, or null in the air, where the pieces fly to all sides */
	private static void burst(ServerLevel level, VehicleMissile missile, Vec3 pos, @Nullable Direction side, Ammo pieces, int count) {
		level.explode(missile, level.damageSources().source(VehicleDamage.EXPLOSIVE_MISSILE, missile, missile.getOwner()), null, pos, 1, AWConfig.shotsStartFires, explosion());
		float range = 90 - (side == null ? -90 : GROUND_BURST_MIN_PITCH);
		for (int i = 0; i < count; i++) {
			float pitch = 90 - level.getRandom().nextFloat() * range;
			float yaw = side == null || side.getAxis().isVertical() ? level.getRandom().nextFloat() * 360 : side.toYRot() - 45 + level.getRandom().nextFloat() * 90;
			float velocity = BURST_VELOCITY * Math.max(0.5f, level.getRandom().nextFloat());
			level.addFreshEntity(VehicleMissile.create(level, pieces, pos, yaw, pitch, velocity, missile.getOwner(), null));
		}
	}
}
