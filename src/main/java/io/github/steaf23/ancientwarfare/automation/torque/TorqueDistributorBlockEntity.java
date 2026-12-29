package io.github.steaf23.ancientwarfare.automation.torque;

import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;
import java.util.List;

/**
 * Spreads the energy from the back over the other five sides.
 */
public class TorqueDistributorBlockEntity extends TorqueJunctionBlockEntity {

	public TorqueDistributorBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.TORQUE_DISTRIBUTOR, pos, state);
	}

	private Direction getInput() {
		return getFacing().getOpposite();
	}

	@Override
	public boolean canInputTorque(Direction side) {
		return side == getInput();
	}

	@Override
	public boolean canOutputTorque(Direction side) {
		return side != getInput();
	}

	@Override
	protected double sendEnergy(ServerLevel level) {
		TorqueCell in = cell(getInput());
		List<Direction> outputs = Arrays.stream(Direction.values()).filter(side -> canOutputTorque(side) && isConnected(side)).toList();
		double wanted = outputs.stream().mapToDouble(side -> cell(side).getRoom()).sum();
		if (wanted > 0 && in.getEnergy() > 0) {
			double part = Math.min(wanted, in.getEnergy()) / wanted;
			for (Direction side : outputs) {
				double moved = cell(side).getRoom() * part;
				cell(side).setEnergy(cell(side).getEnergy() + moved);
				in.setEnergy(in.getEnergy() - moved);
			}
		}
		double sent = 0;
		for (Direction side : outputs) {
			sent += push(level, side, cell(side));
		}
		return sent;
	}

	@Override
	protected int calculatePower() {
		double full = Arrays.stream(cells).mapToDouble(TorqueCell::getPartFull).max().orElse(0);
		return (int) (Math.max(full, Math.min(1, cell(getFacing()).getOutputPart(getTorqueOut()))) * 100);
	}
}
