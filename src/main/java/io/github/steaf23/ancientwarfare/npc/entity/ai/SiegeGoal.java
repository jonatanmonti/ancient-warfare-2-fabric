package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.npc.command.NpcCommand;
import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.vehicle.VehicleType;
import io.github.steaf23.ancientwarfare.vehicle.WarVehicle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.function.BooleanSupplier;

/** Gets on a siege engine that nobody uses, and drives, aims and shoots it. */
public class SiegeGoal extends NpcGoal<BaseNpc> {
	private static final double SEARCH_RANGE = 30;
	private static final int SEARCH_TIME = 20;
	private static final double RAM_RANGE = 1.5;
	private static final double ARRIVED_RANGE = 3;
	private static final int FIRE_DELAY = 20;
	private static final float TURN_TOLERANCE = 5;
	private static final float DRIVE_TOLERANCE = 10;
	private static final float SNAP_ANGLE = 2;
	private static final float AIM_TOLERANCE = 1;

	private @Nullable WarVehicle vehicle;
	private final BooleanSupplier isEngineer;
	private int searchDelay;
	private int fireDelay;

	public SiegeGoal(BaseNpc npc, BooleanSupplier isEngineer) {
		super(npc);
		this.isEngineer = isEngineer;
	}

	@Override
	public NpcTask getTask() {
		return NpcTask.ATTACK;
	}

	@Override
	public boolean canUse() {
		if (!isEngineer.getAsBoolean() || !hasTime()) {
			return false;
		}
		WarVehicle guarded = guardedVehicle();
		if (guarded != null) {
			if (npc.getVehicle() != guarded) {
				npc.stopRiding();
			}
			vehicle = guarded;
			return true;
		}
		if (npc.getVehicle() instanceof WarVehicle ridden) {
			vehicle = ridden;
			return true;
		}
		if (npc.isPassenger() || --searchDelay > 0) {
			return false;
		}
		searchDelay = reducedTickDelay(SEARCH_TIME);
		vehicle = npc.level().getEntitiesOfClass(WarVehicle.class, npc.getBoundingBox().inflate(SEARCH_RANGE), this::isFree).stream()
				.min(Comparator.comparingDouble(npc::distanceToSqr)).orElse(null);
		return vehicle != null;
	}

	@Override
	public boolean canContinueToUse() {
		WarVehicle guarded = guardedVehicle();
		return hasTime() && vehicle != null && (guarded == null || guarded == vehicle) && (npc.getVehicle() == vehicle || !npc.isPassenger() && isFree(vehicle));
	}

	/** The one that the player told it to guard, unless somebody else is on it. */
	private @Nullable WarVehicle guardedVehicle() {
		return npc instanceof PlayerOwnedNpc owned && owned.getCurrentCommand() != null && owned.getCurrentCommand().type() == NpcCommand.Type.GUARD
				&& owned.getCurrentCommand().findTarget((ServerLevel) npc.level()) instanceof WarVehicle guarded && isFreeFor(npc, guarded) ? guarded : null;
	}

	private boolean hasTime() {
		return !(npc instanceof PlayerOwnedNpc owned) || !owned.upkeep().isHungry() && owned.getFollowedPlayer() == null && !owned.shouldBeAtHome();
	}

	private boolean isFree(WarVehicle found) {
		return isFreeFor(npc, found);
	}

	static boolean isFreeFor(BaseNpc npc, WarVehicle found) {
		return !found.isRemoved() && (found.pilot() == null || found.pilot() == npc) && found.setupTicks() == 0 && found.vehicleType().isForSoldiers()
				&& (found.getOwner() == null || npc instanceof PlayerOwnedNpc owned && owned.isOwnedBy(found.getOwner().id()));
	}

	@Override
	public void stop() {
		super.stop();
		if (npc.getVehicle() instanceof WarVehicle ridden) {
			ridden.setInput(0, 0);
			npc.stopRiding();
		}
		vehicle = null;
	}

	@Override
	public void tick() {
		if (vehicle == null) {
			return;
		}
		if (npc.getVehicle() != vehicle) {
			double reach = vehicle.getBbWidth() / 2 + ACTION_RANGE;
			if (npc.distanceToSqr(vehicle) <= reach * reach) {
				stopMoving();
				npc.startRiding(vehicle);
			} else {
				moveTo(vehicle.position());
			}
			return;
		}
		if (fireDelay > 0) {
			fireDelay--;
		}
		NpcCommand command = npc instanceof PlayerOwnedNpc owned ? owned.getCurrentCommand() : null;
		if (command != null && command.type() == NpcCommand.Type.MOVE && command.pos().isPresent()) {
			if (driveTo(Vec3.atBottomCenterOf(command.pos().get().above()), vehicle.getBbWidth() / 2 + ARRIVED_RANGE)) {
				((PlayerOwnedNpc) npc).setPlayerCommand(null);
			}
			return;
		}
		LivingEntity target = npc.getTarget();
		if (target != null && target.isAlive()) {
			npc.getLookControl().setLookAt(target);
			attack(target.getBoundingBox().getCenter());
		} else if (command != null && command.type() == NpcCommand.Type.ATTACK_AREA && command.pos().isPresent()) {
			attack(Vec3.atCenterOf(command.pos().get()));
		} else {
			vehicle.setInput(0, 0);
		}
	}

	private void attack(Vec3 target) {
		if (vehicle.vehicleType().weapon == VehicleType.Weapon.RAM) {
			Vec3 front = vehicle.position().add(vehicle.missileOffset());
			if (driveTo(target, front.subtract(vehicle.position()).horizontalDistance() + RAM_RANGE) && Math.abs(yawDifference(target)) < TURN_TOLERANCE) {
				fire();
			}
			return;
		}
		double distance = target.subtract(vehicle.position()).horizontalDistance();
		if (distance > vehicle.range(target.y - vehicle.getY()) && vehicle.vehicleType().canDrive()) {
			driveTo(target, 0);
			return;
		}
		boolean canHit = vehicle.aimAt(target);
		turnTowards(target);
		if (canHit && vehicle.isAimedAt(target, AIM_TOLERANCE)) {
			fire();
		}
	}

	private void fire() {
		if (fireDelay <= 0 && vehicle.canFire()) {
			vehicle.fire();
			fireDelay = FIRE_DELAY;
		}
	}

	private float yawDifference(Vec3 target) {
		return Mth.wrapDegrees(vehicle.yawTo(target) - vehicle.getYRot());
	}

	/** Turns the whole vehicle as far as the turret can't. */
	private void turnTowards(Vec3 target) {
		float difference = yawDifference(target);
		if (vehicle.vehicleType().canAimTurret() && Math.abs(difference) < vehicle.stats().turretRotation()) {
			vehicle.setInput(0, 0);
		} else if (!vehicle.vehicleType().canAimTurret() && Math.abs(difference) < SNAP_ANGLE) {
			vehicle.setInput(0, 0);
			vehicle.turnBy(difference);
		} else {
			vehicle.setInput(0, difference > 0 ? 1 : -1);
		}
	}

	/** Goes there in a straight line. Returns whether it is there. */
	private boolean driveTo(Vec3 pos, double range) {
		if (pos.subtract(vehicle.position()).horizontalDistance() <= range) {
			turnTowards(pos);
			return true;
		}
		float difference = yawDifference(pos);
		int turn = Math.abs(difference) > TURN_TOLERANCE ? difference > 0 ? 1 : -1 : 0;
		vehicle.setInput(Math.abs(difference) < DRIVE_TOLERANCE ? 1 : 0, turn);
		return false;
	}
}
