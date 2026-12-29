package io.github.steaf23.ancientwarfare.automation.warehouse;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Gives a redstone signal, depending on what is in a warehouse. */
public class StockLinkerBlock extends StockSignBlock {

	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	public StockLinkerBlock(Properties properties) {
		super(properties, StockLinkerBlockEntity::new);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
	}

	static void updateNeighbors(Level level, BlockPos pos, BlockState state) {
		level.updateNeighborsAt(pos, state.getBlock());
		level.updateNeighborsAt(pos.relative(state.getValue(FACING).getOpposite()), state.getBlock());
	}

	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
		return state.getValue(LIT) ? 15 : 0;
	}

	@Override
	protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
		// The block that it hangs on.
		return state.getValue(LIT) && state.getValue(FACING) == side ? 15 : 0;
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
		if (!moved && state.getValue(LIT)) {
			updateNeighbors(level, pos, state);
		}
		super.affectNeighborsAfterRemoval(state, level, pos, moved);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LIT);
	}
}
