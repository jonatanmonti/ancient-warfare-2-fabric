package io.github.steaf23.ancientwarfare.automation.torque;

import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Stores energy in the flywheel below it, and takes it out again when there is demand. Redstone stops the output.
 */
public class FlywheelControllerBlockEntity extends SingleCellBlockEntity {

	private final TorqueCell inputCell;

	public FlywheelControllerBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.FLYWHEEL_CONTROLLER, pos, state, TorqueCell.of(TorqueBlock.getTier(state)));
		inputCell = TorqueCell.of(TorqueBlock.getTier(state));
	}

	public @Nullable FlywheelStorageBlockEntity getFlywheel() {
		return level != null && level.getBlockEntity(getBlockPos().below()) instanceof FlywheelStorageBlockEntity storage ? storage.getController() : null;
	}

	@Override
	protected double getTotalEnergy() {
		FlywheelStorageBlockEntity flywheel = getFlywheel();
		return inputCell.getEnergy() + cell.getEnergy() + (flywheel == null ? 0 : flywheel.getEnergy());
	}

	@Override
	protected double loseEnergy() {
		return cell.lose() + inputCell.lose();
	}

	@Override
	protected double sendEnergy(ServerLevel level) {
		double sent = level.hasNeighborSignal(getBlockPos()) ? 0 : super.sendEnergy(level);
		// The output comes first, and what is left goes to the flywheel.
		move(inputCell, cell.getRoom());
		FlywheelStorageBlockEntity flywheel = getFlywheel();
		if (flywheel != null) {
			double taken = Math.min(flywheel.getEnergy(), cell.getRoom());
			cell.setEnergy(cell.getEnergy() + taken);
			double stored = Math.min(inputCell.getEnergy(), flywheel.getMaxEnergy() - flywheel.getEnergy() + taken);
			inputCell.setEnergy(inputCell.getEnergy() - stored);
			flywheel.setEnergy(flywheel.getEnergy() - taken + stored);
		}
		return sent;
	}

	private void move(TorqueCell from, double max) {
		double moved = Math.min(from.getEnergy(), max);
		from.setEnergy(from.getEnergy() - moved);
		cell.setEnergy(cell.getEnergy() + moved);
	}

	@Override
	protected int calculatePower() {
		return level != null && level.hasNeighborSignal(getBlockPos()) ? 0 : super.calculatePower();
	}

	@Override
	public double getTorqueStored(Direction side) {
		return side == getFacing() ? cell.getEnergy() : inputCell.getEnergy();
	}

	@Override
	public double addTorque(Direction side, double energy) {
		return canInputTorque(side) ? inputCell.add(energy) : 0;
	}

	@Override
	public double getMaxTorqueInput(Direction side) {
		return canInputTorque(side) ? inputCell.getMaxInput() : 0;
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		inputCell.setEnergy(input.getDoubleOr("input_energy", 0));
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		output.putDouble("input_energy", inputCell.getEnergy());
	}
}
