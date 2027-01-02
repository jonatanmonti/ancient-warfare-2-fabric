package io.github.steaf23.ancientwarfare.vehicle;

import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.core.menu.EntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.EntityScreenProvider;
import io.github.steaf23.ancientwarfare.core.menu.ScreenData;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWSounds;
import io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities;
import io.github.steaf23.ancientwarfare.core.util.Ownership;
import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.structure.gate.GateEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Every siege engine, cart and boat. The server moves it: a player that drives only sends what keys are pressed.
 * Its turret is relative to the vehicle, clockwise like the rotation of entities.
 */
public class WarVehicle extends Entity implements EntityScreenProvider, HasCustomInventoryScreen {
	private static final EntityDataAccessor<Integer> TYPE = define(EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> LEVEL = define(EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> HEALTH = define(EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> AMMO = define(EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> AMMO_COUNT = define(EntityDataSerializers.INT);
	/** How many there are of each, with four bits for every one. */
	private static final EntityDataAccessor<Integer> UPGRADES = define(EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> ARMOR = define(EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> PITCH = define(EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> TURRET = define(EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> POWER = define(EntityDataSerializers.FLOAT);
	/** Goes up with every shot. */
	private static final EntityDataAccessor<Integer> SHOTS = define(EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> SETUP_TICKS = define(EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> MOUSE_AIM = define(EntityDataSerializers.BOOLEAN);

	private static final float STEP_HEIGHT = 1.12f;
	private static final int FULL_SETUP_TICKS = 100;
	private static final int INVULNERABLE_TICKS = 10;
	private static final int HURT_ANIMATION_TICKS = 20;
	private static final float TURRET_SPEED = 1;
	private static final double AIM_DISTANCE = 140;
	private static final int UNLIMITED_AMMO = 64;
	/** The ground of a rider is this much below the seat. */
	private static final double SEAT_TO_FEET = 0.35;
	private static final double MENU_DISTANCE = 8;

	private final SimpleContainer ammo = container(VehicleType.AMMO_SLOTS);
	private final SimpleContainer upgrades = container(6);
	private final SimpleContainer armor = container(6);
	private SimpleContainer storage = new SimpleContainer(0);
	private final VehicleWeapon weapon;
	private VehicleStats stats;
	private @Nullable NameAndId owner;

	private int forwardInput;
	private int turnInput;
	private float forwardMotion;
	private float turnMotion;
	private float targetPitch;
	private float targetTurret;
	private int invulnerableTicks;
	private int hurtTicks;

	// For the client.
	private float wheels;
	private float lastWheels;
	private float lastTurret;
	private float turret;
	private float lastPitch;
	private float pitch;
	private float lastPassengerRotation;
	private double visibleSpeed;

	public WarVehicle(EntityType<? extends WarVehicle> type, Level level) {
		super(type, level);
		weapon = new VehicleWeapon(this);
		updateStats();
		blocksBuilding = true;
	}

	private static <T> EntityDataAccessor<T> define(EntityDataSerializer<T> serializer) {
		return SynchedEntityData.defineId(WarVehicle.class, serializer);
	}

	private SimpleContainer container(int size) {
		return new SimpleContainer(size) {
			@Override
			public void setChanged() {
				super.setChanged();
				contentsChanged();
			}
		};
	}

	private static final double MOVING_SPEED = 0.03;
	private static final int MOVING_SOUND_LENGTH = 36;
	private int movingSoundTicks;

	public static WarVehicle create(Level level, VehicleType type, int materialLevel) {
		WarVehicle vehicle = new WarVehicle(AWEntities.VEHICLE, level);
		vehicle.setVehicleType(type, materialLevel);
		vehicle.entityData.set(HEALTH, vehicle.stats.maxHealth());
		return vehicle;
	}

	public void setVehicleType(VehicleType type, int materialLevel) {
		entityData.set(TYPE, type.ordinal());
		entityData.set(LEVEL, Math.clamp(materialLevel, 0, VehicleLevel.COUNT - 1));
		typeChanged();
		targetPitch = Math.clamp(type.weapon.pitch, stats.minPitch(), stats.maxPitch());
		entityData.set(PITCH, targetPitch);
		entityData.set(POWER, maxVelocity());
	}

	/** It takes a while until it can be used. */
	public void startSetup() {
		entityData.set(SETUP_TICKS, FULL_SETUP_TICKS);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(TYPE, 0);
		builder.define(LEVEL, 0);
		builder.define(HEALTH, 100f);
		builder.define(AMMO, -1);
		builder.define(AMMO_COUNT, 0);
		builder.define(UPGRADES, 0);
		builder.define(ARMOR, 0);
		builder.define(PITCH, 0f);
		builder.define(TURRET, 0f);
		builder.define(POWER, 0f);
		builder.define(SHOTS, 0);
		builder.define(SETUP_TICKS, 0);
		builder.define(MOUSE_AIM, true);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (!level().isClientSide()) {
			return;
		}
		if (accessor.equals(TYPE)) {
			typeChanged();
		} else if (accessor.equals(LEVEL) || accessor.equals(UPGRADES) || accessor.equals(ARMOR)) {
			updateStats();
		} else if (accessor.equals(SHOTS) && tickCount > 0) {
			weapon.start();
		} else if (accessor.equals(HEALTH) && tickCount > 0 && getHealth() < stats.maxHealth()) {
			hurtTicks = HURT_ANIMATION_TICKS;
		}
	}

	private void typeChanged() {
		if (storage.getContainerSize() != vehicleType().storageSlots) {
			storage = new SimpleContainer(vehicleType().storageSlots);
		}
		updateStats();
		refreshDimensions();
		weapon.reset();
	}

	private void updateStats() {
		stats = VehicleStats.of(vehicleType(), materialLevel(), unpack(entityData.get(UPGRADES), VehicleUpgrade.ALL.size()), unpack(entityData.get(ARMOR), VehicleArmor.ALL.size()), pilot() instanceof FactionNpc);
	}

	private static int[] unpack(int packed, int size) {
		int[] counts = new int[size];
		for (int i = 0; i < size; i++) {
			counts[i] = packed >> i * 4 & 0xf;
		}
		return counts;
	}

	public VehicleType vehicleType() {
		return VehicleType.byIndex(entityData.get(TYPE));
	}

	public int materialLevel() {
		return entityData.get(LEVEL);
	}

	public VehicleStats stats() {
		return stats;
	}

	public VehicleWeapon weapon() {
		return weapon;
	}

	public float getHealth() {
		return entityData.get(HEALTH);
	}

	public void setHealth(float health) {
		entityData.set(HEALTH, Math.clamp(health, 0, stats.maxHealth()));
	}

	public @Nullable NameAndId getOwner() {
		return owner;
	}

	public void setOwner(@Nullable NameAndId owner) {
		this.owner = owner;
	}

	public int setupTicks() {
		return entityData.get(SETUP_TICKS);
	}

	public int hurtTicks() {
		return hurtTicks;
	}

	public SimpleContainer ammoItems() {
		return ammo;
	}

	public SimpleContainer upgradeItems() {
		return upgrades;
	}

	public SimpleContainer armorItems() {
		return armor;
	}

	public SimpleContainer storageItems() {
		return storage;
	}

	public @Nullable Entity pilot() {
		return getFirstPassenger();
	}

	@Override
	public Component getName() {
		return hasCustomName() ? super.getName() : VehicleItems.get(vehicleType(), materialLevel()).getDefaultInstance().getHoverName();
	}

	@Override
	public EntityDimensions getDimensions(Pose pose) {
		return EntityDimensions.scalable(vehicleType().width, vehicleType().height);
	}

	@Override
	public float maxUpStep() {
		return STEP_HEIGHT;
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean canBeCollidedWith(@Nullable Entity other) {
		return true;
	}

	@Override
	protected InterpolationHandler createInterpolationHandler() {
		return LinearInterpolationHandler.create(this, 3);
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 160 * 160;
	}

	// ---- Contents

	/** Counts what is inside, after someone changed it. */
	private void contentsChanged() {
		if (level().isClientSide()) {
			return;
		}
		int upgradeCounts = 0;
		for (int i = 0; i < upgrades.getContainerSize(); i++) {
			if (upgrades.getItem(i).getItem() instanceof VehicleItems.UpgradeItem item) {
				upgradeCounts += 1 << item.upgrade.ordinal() * 4;
			}
		}
		int armorCounts = 0;
		for (int i = 0; i < armor.getContainerSize(); i++) {
			if (armor.getItem(i).getItem() instanceof VehicleItems.ArmorItem item) {
				armorCounts += 1 << item.armor.ordinal() * 4;
			}
		}
		entityData.set(UPGRADES, upgradeCounts);
		entityData.set(ARMOR, armorCounts);
		updateStats();
		countAmmo();
	}

	/** Chooses other ammunition when the chosen one is used up. */
	private void countAmmo() {
		if (hasUnlimitedAmmo()) {
			entityData.set(AMMO, soldierAmmo().index());
			entityData.set(AMMO_COUNT, UNLIMITED_AMMO);
			return;
		}
		Ammo selected = selectedAmmo();
		int count = selected == null ? 0 : count(selected);
		if (count == 0) {
			List<Ammo> available = availableAmmo();
			if (!available.isEmpty()) {
				selected = available.getFirst();
				count = count(selected);
			}
		}
		entityData.set(AMMO, selected == null ? -1 : selected.index());
		entityData.set(AMMO_COUNT, count);
	}

	public int count(Ammo wanted) {
		int count = 0;
		for (int i = 0; i < ammo.getContainerSize(); i++) {
			if (ammo.getItem(i).getItem() instanceof VehicleItems.AmmoItem item && item.ammo == wanted) {
				count += ammo.getItem(i).getCount();
			}
		}
		return count;
	}

	/** What is in the ammunition slots, in their order. */
	private List<Ammo> availableAmmo() {
		List<Ammo> available = new ArrayList<>();
		for (int i = 0; i < ammo.getContainerSize(); i++) {
			if (ammo.getItem(i).getItem() instanceof VehicleItems.AmmoItem item && !available.contains(item.ammo)) {
				available.add(item.ammo);
			}
		}
		return available;
	}

	public @Nullable Ammo selectedAmmo() {
		return Ammo.byIndex(entityData.get(AMMO));
	}

	public int ammoCount() {
		return entityData.get(AMMO_COUNT);
	}

	public void selectAmmo(Ammo selected) {
		if (selected.isFor(vehicleType()) && !hasUnlimitedAmmo()) {
			entityData.set(AMMO, selected.index());
			countAmmo();
		}
	}

	/** Takes the next kind of ammunition that is in the vehicle, or the one before. */
	public void cycleAmmo(int step) {
		List<Ammo> available = availableAmmo();
		if (!available.isEmpty()) {
			selectAmmo(available.get(Math.floorMod(available.indexOf(selectedAmmo()) + step, available.size())));
		}
	}

	public boolean hasAmmo() {
		return !vehicleType().weapon.usesAmmo() || ammoCount() > 0;
	}

	/** Soldiers of the factions don't have to carry any. */
	private boolean hasUnlimitedAmmo() {
		return pilot() instanceof FactionNpc || !AWConfig.ownedSoldiersUseAmmo && pilot() instanceof PlayerOwnedNpc;
	}

	private Ammo soldierAmmo() {
		return Ammo.byName(switch (vehicleType().weapon) {
			case BALLISTA -> materialLevel() > 2 ? "ammo_ballista_bolt_flame" : "ammo_ballista_bolt";
			case CANNON -> "ammo_iron_shot_5";
			case HWACHA -> "ammo_hwacha_rocket";
			default -> vehicleType() == VehicleType.TREBUCHET_GIANT ? "ammo_stone_shot_30" : "ammo_stone_shot_10";
		});
	}

	private void useAmmo() {
		if (hasUnlimitedAmmo()) {
			return;
		}
		Ammo selected = selectedAmmo();
		for (int i = 0; i < ammo.getContainerSize(); i++) {
			if (ammo.getItem(i).getItem() instanceof VehicleItems.AmmoItem item && item.ammo == selected) {
				ammo.removeItem(i, 1);
				return;
			}
		}
	}

	// ---- Aiming

	public float turretPitch() {
		return entityData.get(PITCH);
	}

	public float turretRotation() {
		return entityData.get(TURRET);
	}

	public float turretPitch(float partialTick) {
		return Mth.lerp(partialTick, lastPitch, pitch);
	}

	public float turretRotation(float partialTick) {
		return Mth.rotLerp(partialTick, lastTurret, turret);
	}

	/** The direction where it shoots. */
	public float turretYaw() {
		return getYRot() + turretRotation();
	}

	public float power() {
		return Math.min(entityData.get(POWER), maxVelocity());
	}

	/** Heavy ammunition doesn't fly as fast. */
	public float maxVelocity() {
		Ammo selected = selectedAmmo();
		float max = vehicleType().maxAmmoWeight;
		return selected == null || selected.weight <= max ? stats.velocity() : stats.velocity() * 2 * max / (max + selected.weight);
	}

	public boolean isMouseAiming() {
		return entityData.get(MOUSE_AIM);
	}

	public void toggleMouseAim() {
		entityData.set(MOUSE_AIM, !isMouseAiming());
	}

	private static Vec3 forwards(float yaw) {
		return Vec3.directionFromRotation(0, yaw);
	}

	/** Where the ammunition leaves the vehicle, from the feet of the vehicle. */
	public Vec3 missileOffset() {
		VehicleType type = vehicleType();
		Vec3 forwards = forwards(getYRot());
		Vec3 right = new Vec3(-forwards.z, 0, forwards.x);
		float angle = turretPitch() * Mth.DEG_TO_RAD;
		return forwards.scale(type.turretForwards).add(right.scale(type.turretRight)).add(0, type.turretUp + Mth.cos(angle) * type.arm, 0)
				.subtract(forwards(turretYaw()).scale(Mth.sin(angle) * type.arm));
	}

	/** Changes the aim with the keys, by degrees or blocks per second. */
	public void aimManually(float up, float right) {
		entityData.set(MOUSE_AIM, false);
		if (vehicleType().weapon.aimsPitch()) {
			targetPitch = Math.clamp(targetPitch + up, stats.minPitch(), stats.maxPitch());
		} else if (vehicleType().weapon.aimsPower()) {
			entityData.set(POWER, Math.clamp(power() + up, 0, maxVelocity()));
		}
		targetTurret = limitTurret(targetTurret + right);
	}

	private float limitTurret(float rotation) {
		float max = stats.turretRotation();
		return max >= 180 ? Mth.wrapDegrees(rotation) : Math.clamp(Mth.wrapDegrees(rotation), -max, max);
	}

	/** Aims as well as it can. Returns whether it would hit, once the turret has turned. */
	public boolean aimAt(Vec3 target) {
		Vec3 difference = target.subtract(position().add(missileOffset()));
		boolean canHit = true;
		if (vehicleType().weapon.aimsPitch()) {
			float found = Ballistics.pitchToHit(difference.horizontalDistance(), difference.y, maxVelocity(), stats.minPitch(), stats.maxPitch());
			if (Float.isNaN(found)) {
				canHit = false;
			} else {
				targetPitch = found;
			}
		} else if (vehicleType().weapon.aimsPower()) {
			float found = Ballistics.velocityToHit(difference.horizontalDistance(), difference.y, turretPitch(), maxVelocity(), usesRockets());
			canHit = !Float.isNaN(found);
			entityData.set(POWER, canHit ? found : maxVelocity());
		}
		if (vehicleType().canAimTurret()) {
			float rotation = Mth.wrapDegrees(yawTo(target) - getYRot());
			targetTurret = limitTurret(rotation);
			canHit &= Math.abs(targetTurret - rotation) < 1;
		}
		return canHit;
	}

	private boolean usesRockets() {
		return vehicleType().weapon == VehicleType.Weapon.HWACHA;
	}

	/** The yaw to look at a position from the turret. */
	public float yawTo(Vec3 target) {
		Vec3 from = position().add(forwards(getYRot()).scale(vehicleType().turretForwards));
		return (float) (Mth.atan2(target.z - from.z, target.x - from.x) * Mth.RAD_TO_DEG) - 90;
	}

	/** Whether the turret points at a position, or the whole vehicle when it doesn't turn. */
	public boolean isAimedAt(Vec3 target, float tolerance) {
		return Math.abs(Mth.wrapDegrees(yawTo(target) - turretYaw())) < tolerance && Math.abs(targetPitch - turretPitch()) < 0.5f;
	}

	/** How far it shoots, to something that is higher or lower. */
	public double range(double height) {
		float best = Math.clamp(45, stats.minPitch(), stats.maxPitch());
		return vehicleType().weapon.usesAmmo() ? Ballistics.range(maxVelocity(), best, height - missileOffset().y, usesRockets()) : 0;
	}

	private void aimWithView(LivingEntity pilot) {
		Vec3 eyes = pilot.getEyePosition();
		Vec3 end = eyes.add(pilot.getLookAngle().scale(AIM_DISTANCE));
		HitResult block = level().clip(new ClipContext(eyes, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, pilot));
		if (block.getType() != HitResult.Type.MISS) {
			end = block.getLocation();
		}
		EntityHitResult entity = ProjectileUtil.getEntityHitResult(level(), pilot, eyes, end, new AABB(eyes, end).inflate(1), other -> other.isPickable() && other != this && !other.isSpectator(), 0.3f);
		aimAt(entity == null ? end : entity.getLocation());
	}

	private void turnTurret() {
		targetPitch = Math.clamp(targetPitch, stats.minPitch(), stats.maxPitch());
		entityData.set(PITCH, Math.clamp(Mth.approach(turretPitch(), targetPitch, TURRET_SPEED), stats.minPitch(), stats.maxPitch()));
		if (!vehicleType().canAimTurret()) {
			entityData.set(TURRET, 0f);
			return;
		}
		targetTurret = limitTurret(targetTurret);
		// With a limit it can't go around the back.
		float difference = stats.turretRotation() >= 180 ? Mth.wrapDegrees(targetTurret - turretRotation()) : targetTurret - turretRotation();
		entityData.set(TURRET, Mth.wrapDegrees(turretRotation() + Math.clamp(difference, -TURRET_SPEED, TURRET_SPEED)));
	}

	// ---- Shooting

	public boolean canFire() {
		return weapon.isReady() && vehicleType().weapon != VehicleType.Weapon.NONE && hasAmmo() && setupTicks() == 0;
	}

	public void fire() {
		if (!level().isClientSide() && canFire()) {
			entityData.set(SHOTS, entityData.get(SHOTS) + 1);
			weapon.start();
		}
	}

	/** Throws as many at once as it can carry. */
	void shootAll() {
		Ammo selected = selectedAmmo();
		int count = selected == null ? 0 : Math.max(1, (int) (vehicleType().maxAmmoWeight / selected.weight));
		for (int i = 0; i < count; i++) {
			shoot(0, 0);
		}
	}

	/** Uses one piece of ammunition. The offsets are to the right and up. */
	void shoot(float right, float up) {
		Ammo selected = selectedAmmo();
		if (!(level() instanceof ServerLevel level) || selected == null || !hasAmmo()) {
			return;
		}
		Vec3 forwards = forwards(getYRot());
		Vec3 pos = position().add(missileOffset()).add(-forwards.z * right, up, forwards.x * right);
		float spread = AWConfig.inaccurateShots ? 1 - stats.accuracy() : 0;
		for (int i = 0; i < selected.projectileCount(); i++) {
			float shotPower = power();
			float shotPitch = turretPitch();
			float yaw = turretYaw() + (float) random.nextGaussian() * spread * 10;
			if (selected.isRocket()) {
				shotPower += shotPower / stats.velocity();
				shotPitch += (random.nextFloat() * 2 - 1) * spread * 50;
			} else if (vehicleType().weapon.aimsPower()) {
				shotPower = Math.max(1, shotPower + (float) random.nextGaussian() * spread * 2.5f);
			} else {
				shotPitch += (float) random.nextGaussian() * spread * 10;
			}
			level.addFreshEntity(VehicleMissile.create(level, selected.projectile(), pos, yaw, shotPitch, shotPower, pilot(), this));
		}
		useAmmo();
	}

	void playShotSound() {
		if (!level().isClientSide()) {
			playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, 1);
		}
	}

	void playRocketSound() {
		if (!level().isClientSide()) {
			playSound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1, 1);
		}
	}

	/** The blocks that a battering ram hits. */
	public List<BlockPos> ramTargets() {
		BlockPos center = BlockPos.containing(position().add(missileOffset()));
		List<BlockPos> positions = new ArrayList<>();
		positions.add(center);
		for (Direction direction : Direction.values()) {
			positions.add(center.relative(direction));
		}
		return positions;
	}

	void ram() {
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		List<Entity> hit = new ArrayList<>();
		boolean hitBlock = false;
		for (BlockPos pos : ramTargets()) {
			for (Entity entity : level.getEntities(this, new AABB(pos), entity -> entity.isPickable() && !hasPassenger(entity) && !hit.contains(entity))) {
				hit.add(entity);
			}
			// A gate is hit for every block of it that the ram touches.
			GateEntity gate = GateEntity.at(level, pos);
			if (gate != null) {
				gate.hurtServer(level, ramDamage(), 5 + materialLevel());
				if (!hit.contains(gate)) {
					hit.add(gate);
				}
				continue;
			}
			BlockState state = level.getBlockState(pos);
			if (!state.isAir()) {
				hitBlock |= state.is(BlockTags.MINEABLE_WITH_PICKAXE);
				if (AWConfig.ramBreaksBlocks && state.getDestroySpeed(level, pos) >= 0 && random.nextDouble() < AWConfig.ramBreakChance) {
					level.destroyBlock(pos, true, this);
				}
			}
		}
		for (Entity entity : hit) {
			if (entity instanceof GateEntity gate) {
				playSound(gate.gateType().getSerializedName().contains("iron") ? AWSounds.BATTERING_RAM_HIT_IRON : AWSounds.BATTERING_RAM_HIT_WOOD, 3, 1);
			} else {
				entity.hurtServer(level, ramDamage(), 5 + materialLevel());
			}
		}
		if (hitBlock) {
			playSound(AWSounds.BATTERING_RAM_HIT_STONE, 3, 1);
		}
	}

	private DamageSource ramDamage() {
		return level().damageSources().source(VehicleDamage.BATTERING_RAM, this, pilot());
	}

	// ---- Moving

	/** What the driver wants: 1 is forwards and to the right, -1 is backwards and to the left. */
	public void setInput(int forward, int turn) {
		forwardInput = forward;
		turnInput = turn;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			tickClient();
		} else {
			tickServer();
		}
		weapon.tick();
	}

	private void tickClient() {
		Vec3 before = position();
		getInterpolation().interpolate();
		Vec3 moved = position().subtract(before);
		double forward = moved.dot(forwards(getYRot()));
		visibleSpeed = Mth.lerp(0.4, visibleSpeed, forward);
		lastWheels = wheels;
		wheels += (float) forward * 60;
		lastTurret = turret;
		turret = turretRotation();
		lastPitch = pitch;
		pitch = turretPitch();
		if (hurtTicks > 0) {
			hurtTicks--;
		}
	}

	/** The blocks per tick that it goes forwards, as it is seen. */
	public double visibleSpeed() {
		return visibleSpeed;
	}

	public float wheels(float partialTick) {
		return Mth.lerp(partialTick, lastWheels, wheels);
	}

	/** The creaking of the wood, for as long as it goes on. */
	private void playMovingSound() {
		if (movingSoundTicks > 0) {
			movingSoundTicks--;
		} else if (getDeltaMovement().horizontalDistanceSqr() > MOVING_SPEED * MOVING_SPEED && (onGround() || isInWater())) {
			playSound(AWSounds.VEHICLE_MOVING, 0.3f, 0.95f + random.nextFloat() * 0.1f);
			movingSoundTicks = MOVING_SOUND_LENGTH;
		}
	}

	private void tickServer() {
		playMovingSound();
		if (setupTicks() > 0) {
			entityData.set(SETUP_TICKS, setupTicks() - 1);
		}
		if (invulnerableTicks > 0) {
			invulnerableTicks--;
		}
		Entity pilot = pilot();
		if (pilot == null) {
			setInput(0, 0);
		} else if (pilot instanceof ServerPlayer player) {
			Input input = player.getLastClientInput();
			setInput((input.forward() ? 1 : 0) - (input.backward() ? 1 : 0), (input.right() ? 1 : 0) - (input.left() ? 1 : 0));
			if (isMouseAiming()) {
				aimWithView(player);
			}
			if (input.jump()) {
				fire();
			}
		}
		turnTurret();
		move();
	}

	private void move() {
		applyTurn();
		double vertical = getDeltaMovement().y;
		if (vehicleType().floats) {
			int submerged = submergedSlices() - 2;
			if (submerged < 0) {
				vertical -= Ballistics.GRAVITY_PER_TICK;
				forwardMotion *= 0.85f;
			} else {
				vertical = (vertical + submerged * 0.02) * 0.8;
			}
		} else {
			vertical -= Ballistics.GRAVITY_PER_TICK;
		}
		applyForward();
		setDeltaMovement(forwards(getYRot()).scale(forwardMotion).add(0, vertical, 0));
		move(MoverType.SELF, getDeltaMovement());
		applyEffectsFromBlocks();
		if (horizontalCollision) {
			forwardMotion *= 0.65f;
		}
		if (onGround() && forwardMotion != 0) {
			tearUpGround();
		}
	}

	private void applyForward() {
		float max = stats.speed() * stats.weightFactor();
		if (max <= 0) {
			forwardMotion = 0;
			return;
		}
		if (forwardInput == 0) {
			forwardMotion *= 0.96f;
			if (Math.abs(forwardMotion) < 0.02f) {
				forwardMotion = 0;
			}
			return;
		}
		float maxReverse = max * (vehicleType().floats ? 1 : 0.6f);
		boolean braking = forwardInput * forwardMotion < 0;
		float missing = 1 - Math.abs(forwardMotion) / (forwardMotion >= 0 ? max : maxReverse);
		float change = (braking ? 0.5f : Math.min(0.25f, missing)) * forwardInput * 0.0125f;
		forwardMotion = Math.clamp(forwardMotion + change, -maxReverse, max);
	}

	private void applyTurn() {
		float max = stats.turnSpeed() * stats.weightFactor();
		if (turnInput == 0) {
			turnMotion *= 0.94f;
			if (Math.abs(turnMotion) < 0.2f) {
				turnMotion = 0;
			}
		} else {
			boolean braking = turnInput * turnMotion < 0;
			float change = (braking ? 2 : 1 - Math.abs(turnMotion) / max) * turnInput * 0.1f;
			turnMotion = Math.clamp(turnMotion + change, -max, max);
		}
		setYRot(getYRot() + turnMotion);
	}

	/** Turns it a bit, for soldiers that aim with the whole vehicle. */
	public void turnBy(float degrees) {
		setYRot(getYRot() + degrees);
	}

	/** How many fifths of it are in water. */
	private int submergedSlices() {
		AABB box = getBoundingBox();
		double slice = box.getYsize() / 5;
		int submerged = 0;
		while (submerged < 5 && isWaterIn(new AABB(box.minX, box.minY + submerged * slice, box.minZ, box.maxX, box.minY + (submerged + 1) * slice, box.maxZ))) {
			submerged++;
		}
		return submerged;
	}

	private boolean isWaterIn(AABB box) {
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.minY, box.maxZ))) {
			FluidState fluid = level().getFluidState(pos);
			if (fluid.is(FluidTags.WATER) && pos.getY() + fluid.getHeight(level(), pos) > box.minY) {
				return true;
			}
		}
		return false;
	}

	private void tearUpGround() {
		for (int i = 0; i < 4; i++) {
			BlockPos pos = BlockPos.containing(getX() + (i % 2 - 0.5) * 0.8, getY(), getZ() + (i / 2 - 0.5) * 0.8);
			BlockState state = level().getBlockState(pos);
			if (state.getBlock() instanceof VegetationBlock || state.getBlock() instanceof SnowLayerBlock) {
				level().destroyBlock(pos, true, this);
			}
			if (AWConfig.vehiclesTearUpGrass && level().getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)) {
				level().setBlockAndUpdate(pos.below(), Blocks.DIRT.defaultBlockState());
			}
		}
	}

	// ---- Riding

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		if (!(level() instanceof ServerLevel)) {
			return InteractionResult.SUCCESS;
		}
		if (setupTicks() > 0) {
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.vehicle.setup", Math.ceilDiv(setupTicks(), 20)));
		} else if (player.isSecondaryUseActive()) {
			player.openMenu(this);
		} else if (pilot() == null) {
			player.startRiding(this);
		} else if (pilot() instanceof BaseNpc npc && !(npc instanceof FactionNpc)) {
			npc.stopRiding();
		}
		return InteractionResult.SUCCESS_SERVER;
	}

	@Override
	public void openCustomInventoryScreen(Player player) {
		if (!level().isClientSide()) {
			player.openMenu(this);
		}
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return getPassengers().isEmpty() && setupTicks() == 0;
	}

	@Override
	protected void addPassenger(Entity passenger) {
		super.addPassenger(passenger);
		lastPassengerRotation = getYRot();
		passengersChanged();
	}

	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		passengersChanged();
	}

	private void passengersChanged() {
		updateStats();
		if (!level().isClientSide()) {
			countAmmo();
		}
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction function) {
		if (!hasPassenger(passenger)) {
			return;
		}
		VehicleType type = vehicleType();
		Vec3 forwards = forwards(type.riderTurnsWithTurret ? turretYaw() : getYRot());
		function.accept(passenger, getX() + forwards.x * type.riderForwards - forwards.z * type.riderRight, getY() + type.riderUp - SEAT_TO_FEET, getZ() + forwards.z * type.riderForwards + forwards.x * type.riderRight);
		float turned = Mth.wrapDegrees(getYRot() - lastPassengerRotation);
		lastPassengerRotation = getYRot();
		if (passenger instanceof BaseNpc npc) {
			npc.setYRot(turretYaw());
			npc.setYHeadRot(turretYaw());
			npc.setYBodyRot(turretYaw());
		} else if (passenger.isLocalInstanceAuthoritative()) {
			passenger.setYRot(passenger.getYRot() + turned);
			passenger.setYHeadRot(passenger.getYHeadRot() + turned);
		}
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		double distance = (vehicleType().width * Mth.SQRT_OF_TWO + passenger.getBbWidth()) / 2 + 0.1;
		for (int i = 0; i < 8; i++) {
			// First to the right, then around it.
			Vec3 side = forwards(getYRot() + 90 + (i % 2 == 0 ? i : -i - 1) * 22.5f).scale(distance);
			for (int height = 1; height >= -2; height--) {
				BlockPos pos = BlockPos.containing(getX() + side.x, getY() + height, getZ() + side.z);
				double floor = level().getBlockFloorHeight(pos);
				if (DismountHelper.isBlockFloorValid(floor)) {
					Vec3 location = new Vec3(getX() + side.x, pos.getY() + floor, getZ() + side.z);
					if (DismountHelper.canDismountTo(level(), location, passenger, Pose.STANDING)) {
						return location;
					}
				}
			}
		}
		return super.getDismountLocationForPassenger(passenger);
	}

	// ---- Damage

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (isRemoved() || isInvulnerableToBase(source)) {
			return false;
		}
		if (source.is(DamageTypeTags.IS_EXPLOSION)) {
			amount *= 1 - stats.explosionArmor() / 100;
		} else {
			if (invulnerableTicks > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
				return false;
			}
			invulnerableTicks = INVULNERABLE_TICKS;
			amount *= 1 - (source.is(DamageTypeTags.IS_FIRE) ? stats.fireArmor() : stats.armor()) / 100;
		}
		setHealth(getHealth() - amount);
		if (getHealth() <= 0) {
			dropContents(level);
			level.levelEvent(null, 2001, blockPosition(), Block.getId((vehicleType().isIron() ? Blocks.IRON_BLOCK : Blocks.OAK_PLANKS).defaultBlockState()));
			kill(level);
		}
		return true;
	}

	private void dropContents(ServerLevel level) {
		for (Container container : List.of(ammo, armor, upgrades, storage)) {
			for (int i = 0; i < container.getContainerSize(); i++) {
				ItemStack stack = container.removeItemNoUpdate(i);
				if (!stack.isEmpty()) {
					spawnAtLocation(level, stack);
				}
			}
		}
	}

	/** Makes an item of it again, and drops what is inside. */
	public void pack() {
		if (level() instanceof ServerLevel level && !isRemoved()) {
			dropContents(level);
			spawnAtLocation(level, asItem());
			ejectPassengers();
			discard();
		}
	}

	private ItemStack asItem() {
		ItemStack stack = new ItemStack(VehicleItems.get(vehicleType(), materialLevel()));
		if (getHealth() < stats.maxHealth()) {
			stack.set(AWComponents.VEHICLE_HEALTH, getHealth());
		}
		return stack;
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(VehicleItems.get(vehicleType(), materialLevel()));
	}

	// ---- Menu

	public boolean isUsableBy(Player player) {
		return !isRemoved() && player.distanceTo(this) < MENU_DISTANCE;
	}

	@Override
	public @NonNull EntityScreenData getScreenOpeningData(@NonNull ServerPlayer player) {
		return new EntityScreenData(this, new ScreenData());
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new VehicleMenu(containerId, inventory, this);
	}

	// ---- Saving

	@Override
	protected void addAdditionalSaveData(ValueOutput values) {
		values.store("vehicle_type", VehicleType.CODEC, vehicleType());
		// Only for the loot of the crew, that depends on what it used.
		values.putString("weapon", vehicleType().weapon.name().toLowerCase(Locale.ROOT));
		values.putInt("material_level", materialLevel());
		values.putFloat("health", getHealth());
		values.putFloat("turret_pitch", turretPitch());
		values.putFloat("turret_rotation", turretRotation());
		values.putFloat("power", entityData.get(POWER));
		values.putInt("setup_ticks", setupTicks());
		values.putBoolean("mouse_aim", isMouseAiming());
		values.storeNullable("owner", NameAndId.CODEC, owner);
		if (selectedAmmo() != null) {
			values.putString("ammo", selectedAmmo().name());
		}
		ContainerHelper.saveAllItems(values.child("ammo_items"), ammo.getItems());
		ContainerHelper.saveAllItems(values.child("upgrade_items"), upgrades.getItems());
		ContainerHelper.saveAllItems(values.child("armor_items"), armor.getItems());
		if (storage.getContainerSize() > 0) {
			ContainerHelper.saveAllItems(values.child("storage_items"), storage.getItems());
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput values) {
		setVehicleType(values.read("vehicle_type", VehicleType.CODEC).orElse(VehicleType.CATAPULT_STAND), values.getIntOr("material_level", 0));
		ContainerHelper.loadAllItems(values.childOrEmpty("ammo_items"), ammo.getItems());
		ContainerHelper.loadAllItems(values.childOrEmpty("upgrade_items"), upgrades.getItems());
		ContainerHelper.loadAllItems(values.childOrEmpty("armor_items"), armor.getItems());
		if (storage.getContainerSize() > 0) {
			ContainerHelper.loadAllItems(values.childOrEmpty("storage_items"), storage.getItems());
		}
		values.getString("ammo").ifPresent(name -> entityData.set(AMMO, Ammo.byName(name).index()));
		contentsChanged();
		entityData.set(HEALTH, Math.clamp(values.getFloatOr("health", stats.maxHealth()), 1, stats.maxHealth()));
		targetPitch = values.getFloatOr("turret_pitch", turretPitch());
		entityData.set(PITCH, targetPitch);
		targetTurret = values.getFloatOr("turret_rotation", 0);
		entityData.set(TURRET, targetTurret);
		entityData.set(POWER, values.getFloatOr("power", maxVelocity()));
		entityData.set(SETUP_TICKS, values.getIntOr("setup_ticks", 0));
		entityData.set(MOUSE_AIM, values.getBooleanOr("mouse_aim", true));
		owner = values.read("owner", NameAndId.CODEC).orElse(null);
	}

	/** Whether the player owns it or is a friend of its owner. One without an owner is for everybody. */
	public boolean isFriend(Player player) {
		return owner == null || Ownership.isFriend(owner, player);
	}
}
