package io.github.steaf23.ancientwarfare.automation.torque;

import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import team.reborn.energy.api.EnergyStorage;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.ToDoubleFunction;

/** The energy that most mods for Fabric share. Must only be loaded when it is there, see {@link ForeignEnergy}. */
final class TeamRebornEnergy {
	private static final Map<BlockEntity, Side[]> SIDES = new WeakHashMap<>();

	private TeamRebornEnergy() {
	}

	static ForeignEnergy.Output register() {
		EnergyStorage.SIDED.registerFallback((level, _, _, blockEntity, side) ->
				!level.isClientSide() && side != null && blockEntity instanceof TorqueTile tile && tile.canInputTorque(side) ? find(blockEntity, side) : null);
		return TeamRebornEnergy::push;
	}

	private static Side find(BlockEntity blockEntity, Direction side) {
		Side[] sides = SIDES.computeIfAbsent(blockEntity, _ -> new Side[Direction.values().length]);
		if (sides[side.ordinal()] == null) {
			sides[side.ordinal()] = new Side(new WeakReference<>(blockEntity), side);
		}
		return sides[side.ordinal()];
	}

	private static double push(ServerLevel level, BlockPos pos, Direction side, double torque) {
		long offered = (long) (torque * ForeignEnergy.PER_TORQUE);
		EnergyStorage target = offered <= 0 ? null : EnergyStorage.SIDED.find(level, pos, side);
		if (target == null || !target.supportsInsertion()) {
			return 0;
		}
		try (Transaction transaction = Transaction.openOuter()) {
			long used = target.insert(offered, transaction);
			transaction.commit();
			return (double) used / ForeignEnergy.PER_TORQUE;
		}
	}

	/** One side of a machine. What is put in only becomes torque once the transaction went through. */
	private static final class Side extends SnapshotParticipant<Long> implements EnergyStorage {
		private final WeakReference<BlockEntity> machine;
		private final Direction side;
		private long pending = 0;

		private Side(WeakReference<BlockEntity> machine, Direction side) {
			this.machine = machine;
			this.side = side;
		}

		private double read(ToDoubleFunction<TorqueTile> value) {
			return machine.get() instanceof TorqueTile tile ? value.applyAsDouble(tile) : 0;
		}

		@Override
		public long insert(long maxAmount, TransactionContext transaction) {
			double accepted = read(tile -> tile.canInputTorque(side) ? Math.min(tile.getMaxTorqueInput(side), tile.getMaxTorque(side) - tile.getTorqueStored(side)) : 0);
			long inserted = Math.min(maxAmount, (long) (accepted * ForeignEnergy.PER_TORQUE) - pending);
			if (inserted <= 0) {
				return 0;
			}
			updateSnapshots(transaction);
			pending += inserted;
			return inserted;
		}

		@Override
		public boolean supportsExtraction() {
			return false;
		}

		@Override
		public long extract(long maxAmount, TransactionContext transaction) {
			return 0;
		}

		@Override
		public long getAmount() {
			return (long) (read(tile -> tile.getTorqueStored(side)) * ForeignEnergy.PER_TORQUE) + pending;
		}

		@Override
		public long getCapacity() {
			return (long) (read(tile -> tile.getMaxTorque(side)) * ForeignEnergy.PER_TORQUE);
		}

		@Override
		protected Long createSnapshot() {
			return pending;
		}

		@Override
		protected void readSnapshot(Long snapshot) {
			pending = snapshot;
		}

		@Override
		protected void onFinalCommit() {
			double torque = (double) pending / ForeignEnergy.PER_TORQUE;
			pending = 0;
			if (torque > 0 && machine.get() instanceof TorqueTile tile) {
				tile.addTorque(side, torque);
			}
		}
	}
}
