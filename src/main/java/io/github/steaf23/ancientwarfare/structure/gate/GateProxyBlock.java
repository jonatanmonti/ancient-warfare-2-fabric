package io.github.steaf23.ancientwarfare.structure.gate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Fills the place of a gate, so that nothing can walk through it or build in it. The gate itself is an entity. */
public class GateProxyBlock extends Block {
	public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
	private static final VoxelShape WIDE_ON_X = Block.box(0, 0, 7, 16, 16, 9);
	private static final VoxelShape WIDE_ON_Z = Block.box(7, 0, 0, 9, 16, 16);

	public GateProxyBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(PART, Part.CLOSED_X));
	}

	public enum Part implements StringRepresentable {
		CLOSED_X("closed_x"), CLOSED_Z("closed_z"),
		OPEN("open"),
		/** The sides of an open gate can still be clicked to close it. */
		FRAME_X("frame_x"), FRAME_Z("frame_z"),
		/** An open drawbridge. */
		FLOOR("floor");

		private final String id;

		Part(String id) {
			this.id = id;
		}

		@Override
		public String getSerializedName() {
			return id;
		}

		boolean isPassable() {
			return this == OPEN || this == FRAME_X || this == FRAME_Z;
		}
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(PART);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(PART)) {
			case FRAME_X -> WIDE_ON_X;
			case FRAME_Z -> WIDE_ON_Z;
			// The gate is clicked instead.
			default -> Shapes.empty();
		};
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(PART)) {
			case CLOSED_X -> WIDE_ON_X;
			case CLOSED_Z -> WIDE_ON_Z;
			case FLOOR -> Shapes.block();
			default -> Shapes.empty();
		};
	}

	@Override
	protected VoxelShape getOcclusionShape(BlockState state) {
		return Shapes.empty();
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState state) {
		return true;
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return state.getValue(PART).isPassable();
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		if (rotation == Rotation.NONE || rotation == Rotation.CLOCKWISE_180) {
			return state;
		}
		return state.setValue(PART, switch (state.getValue(PART)) {
			case CLOSED_X -> Part.CLOSED_Z;
			case CLOSED_Z -> Part.CLOSED_X;
			case FRAME_X -> Part.FRAME_Z;
			case FRAME_Z -> Part.FRAME_X;
			case OPEN -> Part.OPEN;
			case FLOOR -> Part.FLOOR;
		});
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		GateEntity gate = GateEntity.at(level, pos);
		return gate == null ? InteractionResult.PASS : gate.interact(player, InteractionHand.MAIN_HAND, hit.getLocation());
	}

	/** Goes away when its gate does not exist anymore. */
	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		int x = pos.getX() >> 4;
		int z = pos.getZ() >> 4;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (!level.areEntitiesLoaded(ChunkPos.pack(x + dx, z + dz))) {
					return;
				}
			}
		}
		if (GateEntity.at(level, pos) == null) {
			level.removeBlock(pos, false);
		}
	}
}
