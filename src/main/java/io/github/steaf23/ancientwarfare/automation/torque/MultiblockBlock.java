package io.github.steaf23.ancientwarfare.automation.torque;

import io.github.steaf23.ancientwarfare.core.util.SimpleEntityBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Forms a bigger machine together with the blocks next to it.
 */
public class MultiblockBlock extends SimpleEntityBlock {

	private final TorqueTier tier;

	/** What the block entities of these blocks have in common. */
	public interface Part {

		/** Finds out again which machine this is a part of. */
		void formMultiblock(ServerLevel level);

		void tick(Level level);
	}

	public MultiblockBlock(Properties properties, BlockEntityFactory factory, TorqueTier tier) {
		super(properties, factory);
		this.tier = tier;
	}

	public static TorqueTier getTier(BlockState state) {
		return state.getBlock() instanceof MultiblockBlock block ? block.tier : TorqueTier.LIGHT;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		level.scheduleTick(pos, this, 1);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		for (Direction direction : Direction.values()) {
			if (level.getBlockState(pos.relative(direction)).is(this)) {
				level.scheduleTick(pos.relative(direction), this, 1);
			}
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.getBlockEntity(pos) instanceof Part part) {
			part.formMultiblock(level);
		}
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return (l, _, _, blockEntity) -> ((Part) blockEntity).tick(l);
	}
}
