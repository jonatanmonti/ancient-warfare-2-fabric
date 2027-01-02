package io.github.steaf23.ancientwarfare.npc.entity.ai;

import org.jetbrains.annotations.Nullable;
import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.npc.command.NpcCommand;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.vehicle.WarVehicle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;

/**
 * Goes where the player told it to go with a command baton, or stays close to what it has to guard.
 */
public class CommandGoal extends NpcGoal<PlayerOwnedNpc> {

	public CommandGoal(PlayerOwnedNpc npc) {
		super(npc);
	}

	@Override
	public @Nullable NpcTask getTask() {
		NpcCommand command = npc.getCurrentCommand();
		return command != null && command.type() == NpcCommand.Type.GUARD ? NpcTask.GUARD : null;
	}

	@Override
	public boolean canUse() {
		NpcCommand command = npc.getCurrentCommand();
		if (npc.getVehicle() instanceof WarVehicle vehicle && command != null && (command.type() == NpcCommand.Type.ATTACK_AREA || command.type() == NpcCommand.Type.MOVE && vehicle.vehicleType().canDrive())) {
			// The siege engineer does it with the vehicle.
			return false;
		}
		if (command != null && command.type() == NpcCommand.Type.GUARD && npc.getRole() == NpcRole.SIEGE_ENGINEER && command.findTarget((ServerLevel) npc.level()) instanceof WarVehicle guarded
				&& SiegeGoal.isFreeFor(npc, guarded)) {
			// The best way to guard it is to sit on it.
			return false;
		}
		// Fighting comes first, unless the player told it to go somewhere.
		return command != null && (command.type() == NpcCommand.Type.MOVE || npc.getTarget() == null);
	}

	@Override
	public void start() {
		super.start();
		if (npc.getVehicle() instanceof WarVehicle) {
			npc.stopRiding();
		}
	}

	@Override
	public void tick() {
		NpcCommand command = npc.getCurrentCommand();
		if (command == null) {
			return;
		}
		if (command.type() == NpcCommand.Type.GUARD) {
			guard(command.findTarget((ServerLevel) npc.level()));
		} else if (command.pos().isEmpty() || isNear(command.pos().get().above(), ACTION_RANGE)) {
			npc.setPlayerCommand(null);
		} else {
			moveTo(command.pos().get().above());
		}
	}

	private void guard(Entity target) {
		if (target == null || !target.isAlive()) {
			npc.setPlayerCommand(null);
		} else if (target instanceof AbstractHorse && npc.getVehicle() == target) {
			npc.stopRiding();
			npc.setPlayerCommand(null);
		} else if (npc.distanceToSqr(target) > ACTION_RANGE * ACTION_RANGE) {
			moveTo(target.position());
		} else {
			stopMoving();
			if (target instanceof AbstractHorse && target.getPassengers().isEmpty()) {
				npc.startRiding(target);
				npc.setPlayerCommand(null);
			}
		}
	}
}
