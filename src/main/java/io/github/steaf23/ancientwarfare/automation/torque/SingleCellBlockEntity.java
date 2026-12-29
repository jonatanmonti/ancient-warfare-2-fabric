package io.github.steaf23.ancientwarfare.automation.torque;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;

/**
 * Takes energy in at the back, and gives it away at the front.
 */
public abstract class SingleCellBlockEntity extends TorqueBlockEntity {

	protected final TorqueCell cell;

	protected SingleCellBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, TorqueCell cell) {
		super(type, pos, state);
		this.cell = cell;
	}

	@Override
	protected double getTotalEnergy() {
		return cell.getEnergy();
	}

	@Override
	protected double loseEnergy() {
		return cell.lose();
	}

	@Override
	protected double sendEnergy(ServerLevel level) {
		return push(level, getFacing(), cell);
	}

	@Override
	protected int calculatePower() {
		return (int) (Math.max(cell.getPartFull(), cell.getOutputPart(getTorqueOut())) * 100);
	}

	@Override
	public double getMaxTorque(Direction side) {
		return cell.getMax();
	}

	@Override
	public double getTorqueStored(Direction side) {
		return cell.getEnergy();
	}

	@Override
	public double addTorque(Direction side, double energy) {
		return canInputTorque(side) ? cell.add(energy) : 0;
	}

	@Override
	public boolean canInputTorque(Direction side) {
		return side == getFacing().getOpposite();
	}

	@Override
	public double getMaxTorqueInput(Direction side) {
		return canInputTorque(side) ? cell.getMaxInput() : 0;
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		cell.setEnergy(input.getDoubleOr("energy", 0));
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		output.putDouble("energy", cell.getEnergy());
	}
}
