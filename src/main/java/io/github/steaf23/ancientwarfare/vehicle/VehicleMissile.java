package io.github.steaf23.ancientwarfare.vehicle;

import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** Something that was shot by a vehicle. */
public class VehicleMissile extends Projectile {
	private static final EntityDataAccessor<Integer> AMMO = SynchedEntityData.defineId(VehicleMissile.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> IN_GROUND = SynchedEntityData.defineId(VehicleMissile.class, EntityDataSerializers.BOOLEAN);
	/** Until which tick a rocket goes faster. */
	private static final EntityDataAccessor<Integer> BURN_TICKS = SynchedEntityData.defineId(VehicleMissile.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Vector3fc> ACCELERATION = SynchedEntityData.defineId(VehicleMissile.class, EntityDataSerializers.VECTOR3);

	private static final int MAX_TICKS = 6000;
	private static final int ARMED_TICKS = 20;
	private static final float HIT_MARGIN = 0.3f;

	private int age;
	private @Nullable BlockPos stuckIn;
	private @Nullable BlockState stuckState;
	private @Nullable Entity launcher;

	public VehicleMissile(EntityType<? extends VehicleMissile> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	/**
	 * @param pitch    above the horizon
	 * @param velocity in blocks per second
	 * @param launcher the vehicle, which it can't hit
	 */
	public static VehicleMissile create(Level level, Ammo ammo, Vec3 pos, float yaw, float pitch, float velocity, @Nullable Entity shooter, @Nullable Entity launcher) {
		VehicleMissile missile = new VehicleMissile(AWEntities.VEHICLE_MISSILE, level);
		missile.setPos(pos);
		missile.setOwner(shooter);
		missile.launcher = launcher;
		missile.entityData.set(AMMO, ammo.index());
		Vec3 direction = Ballistics.direction(yaw, pitch);
		if (ammo.isRocket()) {
			Vec3 acceleration = direction.scale(Ballistics.ROCKET_ACCELERATION);
			missile.entityData.set(BURN_TICKS, Ballistics.rocketBurnTicks(velocity));
			missile.entityData.set(ACCELERATION, acceleration.toVector3f());
			missile.setDeltaMovement(acceleration);
		} else {
			missile.setDeltaMovement(direction.scale(velocity * 0.05));
		}
		missile.pointForwards();
		missile.yRotO = missile.getYRot();
		missile.xRotO = missile.getXRot();
		return missile;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(AMMO, 0);
		builder.define(IN_GROUND, false);
		builder.define(BURN_TICKS, 0);
		builder.define(ACCELERATION, new Vector3f());
	}

	public Ammo ammo() {
		Ammo ammo = Ammo.byIndex(entityData.get(AMMO));
		return ammo == null ? Ammo.BALL_SHOT : ammo;
	}

	public boolean isInGround() {
		return entityData.get(IN_GROUND);
	}

	public boolean canHit(Entity entity) {
		return entity.isAlive() && entity.isPickable() && !(entity instanceof VehicleMissile) && entity != getOwner()
				&& (launcher == null || entity != launcher && entity.getVehicle() != launcher) && (AWConfig.friendlyFire || !isFriend(entity));
	}

	/** Soldiers don't hurt their own side. */
	private boolean isFriend(Entity entity) {
		return switch (getOwner()) {
			case PlayerOwnedNpc npc -> npc.isFriendOf(entity);
			case FactionNpc npc -> entity instanceof FactionNpc && !npc.isHostileTowards(entity);
			case null, default -> false;
		};
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			if (++age > MAX_TICKS) {
				discard();
				return;
			}
			if (isInGround()) {
				if (stuckState == null && stuckIn != null) {
					stuckState = level.getBlockState(stuckIn);
				}
				if (stuckIn != null && level.getBlockState(stuckIn) == stuckState) {
					return;
				}
				entityData.set(IN_GROUND, false);
				setDeltaMovement(Vec3.ZERO);
			}
			if (hitSomething(level) || age > ARMED_TICKS && ammo().goesOffAt(level, this)) {
				if (isAlive() && !isInGround()) {
					ammo().goOff(level, this);
					discard();
				}
				return;
			}
		} else if (isInGround()) {
			return;
		}
		Vec3 motion = getDeltaMovement();
		setPos(position().add(motion));
		if (tickCount <= entityData.get(BURN_TICKS)) {
			setDeltaMovement(motion.add(new Vec3(entityData.get(ACCELERATION))));
			if (level().isClientSide()) {
				level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0, 0, 0);
			}
		} else {
			setDeltaMovement(motion.add(0, -Ballistics.GRAVITY_PER_TICK, 0));
		}
		pointForwards();
	}

	/** Whether it doesn't fly any further. */
	private boolean hitSomething(ServerLevel level) {
		Vec3 start = position();
		Vec3 end = start.add(getDeltaMovement());
		BlockHitResult block = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		boolean hitBlock = block.getType() != HitResult.Type.MISS;
		if (hitBlock) {
			end = block.getLocation();
		}
		EntityHitResult entity = ProjectileUtil.getEntityHitResult(level, this, start, end, getBoundingBox().expandTowards(getDeltaMovement()).inflate(1), this::canHit, HIT_MARGIN);
		if (entity != null) {
			setPos(entity.getLocation());
			ammo().hitEntity(level, this, entity.getEntity());
			discard();
			return true;
		}
		if (!hitBlock) {
			return false;
		}
		setPos(end.subtract(getDeltaMovement().normalize().scale(0.05)));
		ammo().hitBlock(level, this, block.getBlockPos(), block.getDirection(), block.getLocation());
		if (ammo().staysInGround()) {
			stuckIn = block.getBlockPos();
			stuckState = level.getBlockState(stuckIn);
			entityData.set(IN_GROUND, true);
			needsSync = true;
		} else {
			discard();
		}
		return true;
	}

	private void pointForwards() {
		Vec3 motion = getDeltaMovement();
		if (motion.lengthSqr() > 1.0e-7) {
			yRotO = getYRot();
			xRotO = getXRot();
			setYRot((float) Mth.atan2(-motion.x, motion.z) * Mth.RAD_TO_DEG);
			setXRot((float) -Mth.atan2(motion.y, motion.horizontalDistance()) * Mth.RAD_TO_DEG);
			yRotO = getYRot() - Mth.wrapDegrees(getYRot() - yRotO);
		}
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 160 * 160;
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput values) {
		super.addAdditionalSaveData(values);
		values.putString("ammo", ammo().name());
		values.putInt("age", age);
		values.putInt("burn_ticks", Math.max(0, entityData.get(BURN_TICKS) - tickCount));
		values.store("acceleration", Vec3.CODEC, new Vec3(entityData.get(ACCELERATION)));
		values.storeNullable("stuck_in", BlockPos.CODEC, isInGround() ? stuckIn : null);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput values) {
		super.readAdditionalSaveData(values);
		entityData.set(AMMO, Ammo.byName(values.getStringOr("ammo", "")).index());
		age = values.getIntOr("age", 0);
		entityData.set(BURN_TICKS, values.getIntOr("burn_ticks", 0));
		entityData.set(ACCELERATION, values.read("acceleration", Vec3.CODEC).orElse(Vec3.ZERO).toVector3f());
		stuckIn = values.read("stuck_in", BlockPos.CODEC).orElse(null);
		if (stuckIn != null) {
			entityData.set(IN_GROUND, true);
		}
	}
}
