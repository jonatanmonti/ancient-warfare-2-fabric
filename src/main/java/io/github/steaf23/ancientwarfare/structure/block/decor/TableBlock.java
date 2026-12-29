package io.github.steaf23.ancientwarfare.structure.block.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** Tables next to each other join, only the corners have legs. */
public class TableBlock extends Block {
	private static final BooleanProperty[] LEGS = {BooleanProperty.create("northeast"), BooleanProperty.create("southeast"),
			BooleanProperty.create("southwest"), BooleanProperty.create("northwest")};
	private static final VoxelShape[] SHAPES = new VoxelShape[16];

	static {
		VoxelShape[] legs = {box(14, 0, 0, 16, 14, 2), box(14, 0, 14, 16, 14, 16), box(0, 0, 14, 2, 14, 16), box(0, 0, 0, 2, 14, 2)};
		for (int i = 0; i < SHAPES.length; i++) {
			SHAPES[i] = box(0, 14, 0, 16, 16, 16);
			for (int leg = 0; leg < legs.length; leg++) {
				if ((i >> leg & 1) != 0) {
					SHAPES[i] = Shapes.or(SHAPES[i], legs[leg]);
				}
			}
		}
	}

	public TableBlock(Properties properties) {
		super(properties);
		BlockState state = defaultBlockState();
		for (BooleanProperty leg : LEGS) {
			state = state.setValue(leg, true);
		}
		registerDefaultState(state);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LEGS);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		int index = 0;
		for (int i = 0; i < LEGS.length; i++) {
			index |= state.getValue(LEGS[i]) ? 1 << i : 0;
		}
		return SHAPES[index];
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return connect(defaultBlockState(), context.getLevel(), context.getClickedPos());
	}

	private BlockState connect(BlockState state, BlockGetter level, BlockPos pos) {
		boolean north = level.getBlockState(pos.north()).is(this);
		boolean east = level.getBlockState(pos.east()).is(this);
		boolean south = level.getBlockState(pos.south()).is(this);
		boolean west = level.getBlockState(pos.west()).is(this);
		return state.setValue(LEGS[0], !north && !east).setValue(LEGS[1], !south && !east).setValue(LEGS[2], !south && !west).setValue(LEGS[3], !north && !west);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		return connect(state, level, pos);
	}

	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return List.of(new ItemStack(this));
	}
}
