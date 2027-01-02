package io.github.steaf23.ancientwarfare.automation.torque;

import io.github.steaf23.ancientwarfare.core.util.OwnedBlockEntity;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.core.work.Workable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;

/**
 * Turns the work of players and npcs into torque.
 */
public class HandCrankedGeneratorBlockEntity extends SingleCellBlockEntity implements OwnedBlockEntity, Workable {

	private static final int INPUT_EVENT = 1;
	private static final double SPEED = 2;

	private final TorqueCell inputCell = new TorqueCell(Workable.ENERGY_PER_USE * 3, 0, Workable.ENERGY_PER_USE * 3, TorqueTier.LIGHT.efficiency());
	private int inputPower = 0;
	private final Spin inputSpin = new Spin();

	public HandCrankedGeneratorBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.HAND_CRANKED_GENERATOR, pos, state, new TorqueCell(0, 32, 32, TorqueTier.LIGHT.efficiency()));
	}

	@Override
	public WorkType getWorkType() {
		return WorkType.CRAFTING;
	}

	@Override
	public boolean hasWork() {
		return inputCell.getRoom() > 0;
	}

	@Override
	public void addEnergy(double energy) {
		inputCell.add(energy);
		setChanged();
	}

	@Override
	protected void update(ServerLevel level) {
		double moved = Math.min(Math.min(SPEED, cell.getRoom()), inputCell.getEnergy());
		inputCell.setEnergy(inputCell.getEnergy() - moved);
		cell.setEnergy(cell.getEnergy() + moved * AWConfig.handCrankOutput);
	}

	@Override
	protected double getTotalEnergy() {
		return cell.getEnergy() + inputCell.getEnergy();
	}

	@Override
	protected double loseEnergy() {
		return cell.lose() + inputCell.lose();
	}

	@Override
	protected void syncPower(ServerLevel level) {
		super.syncPower(level);
		int current = (int) (inputCell.getPartFull() * 100);
		if (current != inputPower) {
			inputPower = current;
			sendEvent(INPUT_EVENT, inputPower);
		}
	}

	@Override
	public boolean triggerEvent(int id, int value) {
		if (id == INPUT_EVENT) {
			inputPower = value;
			return true;
		}
		return super.triggerEvent(id, value);
	}

	@Override
	protected void clientTick() {
		super.clientTick();
		inputSpin.tick(inputPower);
	}

	public float getCrankRotation(float partialTick) {
		return inputSpin.get(partialTick);
	}

	@Override
	public boolean canInputTorque(Direction side) {
		return false;
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		inputCell.setEnergy(input.getDoubleOr("input_energy", 0));
		inputPower = input.getIntOr("input_power", 0);
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		output.putDouble("input_energy", inputCell.getEnergy());
		output.putInt("input_power", inputPower);
	}
}
