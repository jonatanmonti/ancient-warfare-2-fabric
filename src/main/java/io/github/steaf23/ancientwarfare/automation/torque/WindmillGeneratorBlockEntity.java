package io.github.steaf23.ancientwarfare.automation.torque;

import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Takes the energy of the sails behind it, when it is connected to the middle of them. Bigger sails make more.
 */
public class WindmillGeneratorBlockEntity extends SingleCellBlockEntity {

	public WindmillGeneratorBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.WINDMILL_GENERATOR, pos, state, TorqueCell.of(TorqueTier.LIGHT));
	}

	@Override
	protected void update(ServerLevel level) {
		BlockPos behind = getBlockPos().relative(getFacing().getOpposite());
		if (level.isLoaded(behind) && level.getBlockEntity(behind) instanceof WindmillBladeBlockEntity blade && blade.isCenter()) {
			cell.add(blade.getSize() * AWConfig.windmillOutput);
		}
	}

	@Override
	public boolean canInputTorque(Direction side) {
		return false;
	}
}
