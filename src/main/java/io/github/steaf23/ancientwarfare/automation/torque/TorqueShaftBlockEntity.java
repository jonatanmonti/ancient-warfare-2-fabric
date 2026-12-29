package io.github.steaf23.ancientwarfare.automation.torque;

import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Passes on energy in a straight line. Shafts in a row turn as one.
 */
public class TorqueShaftBlockEntity extends SingleCellBlockEntity {

	private static final int MAX_LENGTH = 256;

	private static final VoxelShape SHAPE_X = Block.box(0, 3, 3, 16, 13, 13);
	private static final VoxelShape SHAPE_Y = Block.box(3, 0, 3, 13, 16, 13);
	private static final VoxelShape SHAPE_Z = Block.box(3, 3, 0, 13, 13, 16);

	public TorqueShaftBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.TORQUE_SHAFT, pos, state, TorqueCell.of(TorqueBlock.getTier(state)));
	}

	@Override
	public VoxelShape getShape() {
		return switch (getFacing().getAxis()) {
			case X -> SHAPE_X;
			case Y -> SHAPE_Y;
			case Z -> SHAPE_Z;
		};
	}

	private @Nullable TorqueShaftBlockEntity getShaft(Direction side) {
		return getNeighbor(side) instanceof TorqueShaftBlockEntity shaft && shaft.getBlockState() == getBlockState() ? shaft : null;
	}

	public @Nullable TorqueShaftBlockEntity getNext() {
		return getShaft(getFacing());
	}

	public @Nullable TorqueShaftBlockEntity getPrevious() {
		return getShaft(getFacing().getOpposite());
	}

	/** The first shaft of a row decides for all of them. */
	@Override
	protected void syncPower(ServerLevel level) {
		if (getPrevious() == null) {
			super.syncPower(level);
		}
	}

	@Override
	protected int calculatePower() {
		double total = 0;
		int count = 0;
		TorqueShaftBlockEntity last = this;
		for (TorqueShaftBlockEntity shaft = this; shaft != null && count < MAX_LENGTH; shaft = shaft.getNext()) {
			total += shaft.cell.getPartFull();
			count++;
			last = shaft;
		}
		return (int) (Math.max(total / count, cell.getOutputPart(last.getTorqueOut())) * 100);
	}

	@Override
	protected void clientTick() {
		if (getPrevious() == null) {
			super.clientTick();
			int count = 0;
			for (TorqueShaftBlockEntity shaft = getNext(); shaft != null && count < MAX_LENGTH; shaft = shaft.getNext()) {
				shaft.getSpin().copy(getSpin());
				count++;
			}
		}
	}
}
