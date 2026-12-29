package io.github.steaf23.ancientwarfare.automation.torque;

import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.NonNull;

import java.util.Arrays;

/**
 * Brings the energy from five sides together at the front.
 */
public class TorqueJunctionBlockEntity extends TorqueBlockEntity {

	private static final int MIN = 3;
	private static final int MAX = 13;

	/** One for every direction. */
	protected final TorqueCell[] cells = new TorqueCell[Direction.values().length];

	public TorqueJunctionBlockEntity(BlockPos pos, BlockState state) {
		this(AWBlockEntities.TORQUE_JUNCTION, pos, state);
	}

	protected TorqueJunctionBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		Arrays.setAll(cells, _ -> TorqueCell.of(TorqueBlock.getTier(state)));
	}

	protected TorqueCell cell(Direction side) {
		return cells[side.ordinal()];
	}

	public boolean isConnected(Direction side) {
		TorqueTile neighbor = getNeighbor(side);
		return neighbor != null && (canOutputTorque(side) && neighbor.canInputTorque(side.getOpposite()) || canInputTorque(side) && neighbor.canOutputTorque(side.getOpposite()));
	}

	@Override
	public VoxelShape getShape() {
		return Block.box(
				isConnected(Direction.WEST) ? 0 : MIN, isConnected(Direction.DOWN) ? 0 : MIN, isConnected(Direction.NORTH) ? 0 : MIN,
				isConnected(Direction.EAST) ? 16 : MAX, isConnected(Direction.UP) ? 16 : MAX, isConnected(Direction.SOUTH) ? 16 : MAX);
	}

	@Override
	protected double getTotalEnergy() {
		return Arrays.stream(cells).mapToDouble(TorqueCell::getEnergy).sum();
	}

	@Override
	protected double loseEnergy() {
		return Arrays.stream(cells).mapToDouble(TorqueCell::lose).sum();
	}

	@Override
	protected double sendEnergy(ServerLevel level) {
		TorqueCell out = cell(getFacing());
		double total = getTotalEnergy() - out.getEnergy();
		if (total > 0) {
			double moved = Math.min(total, out.getRoom());
			for (TorqueCell in : cells) {
				if (in != out) {
					in.setEnergy(in.getEnergy() * (1 - moved / total));
				}
			}
			out.setEnergy(out.getEnergy() + moved);
		}
		return push(level, getFacing(), out);
	}

	@Override
	protected int calculatePower() {
		TorqueCell out = cell(getFacing());
		return (int) (Math.max(out.getPartFull(), Math.min(1, out.getOutputPart(getTorqueOut()))) * 100);
	}

	@Override
	public double getMaxTorque(Direction side) {
		return cell(side).getMax();
	}

	@Override
	public double getTorqueStored(Direction side) {
		return cell(side).getEnergy();
	}

	@Override
	public double addTorque(Direction side, double energy) {
		return canInputTorque(side) ? cell(side).add(energy) : 0;
	}

	@Override
	public boolean canInputTorque(Direction side) {
		return side != getFacing();
	}

	@Override
	public double getMaxTorqueInput(Direction side) {
		return canInputTorque(side) ? cell(side).getMaxInput() : 0;
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		for (Direction side : Direction.values()) {
			cell(side).setEnergy(input.getDoubleOr("energy_" + side.getName(), 0));
		}
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		for (Direction side : Direction.values()) {
			output.putDouble("energy_" + side.getName(), cell(side).getEnergy());
		}
	}
}
