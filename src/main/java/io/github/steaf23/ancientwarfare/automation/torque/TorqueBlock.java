package io.github.steaf23.ancientwarfare.automation.torque;

import io.github.steaf23.ancientwarfare.core.util.SimpleEntityBlock;
import io.github.steaf23.ancientwarfare.core.work.WorkTool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A block that torque goes through. The energy leaves it at the side it faces.
 */
public class TorqueBlock extends SimpleEntityBlock {

	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

	private final TorqueTier tier;
	private final Placement placement;

	public enum Placement {
		/** The energy goes away from the player, also up and down. */
		ALONG,
		/** The energy goes away from the player, but not up or down. */
		FORWARD,
		/** The energy goes to the player. */
		BACKWARD,
	}

	public TorqueBlock(Properties properties, BlockEntityFactory factory, TorqueTier tier, Placement placement) {
		super(properties, factory);
		this.tier = tier;
		this.placement = placement;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	public TorqueTier getTier() {
		return tier;
	}

	public static TorqueTier getTier(BlockState state) {
		return state.getBlock() instanceof TorqueBlock block ? block.tier : TorqueTier.LIGHT;
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction facing = context.getHorizontalDirection();
		if (placement == Placement.ALONG && context.getClickedFace().getAxis() == Direction.Axis.Y) {
			facing = context.getClickedFace().getOpposite();
		} else if (placement == Placement.BACKWARD) {
			facing = facing.getOpposite();
		}
		return defaultBlockState().setValue(FACING, facing);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
	}

	/** @return the state after a hit with a hammer on the given side. */
	public BlockState turn(BlockState state, Direction side) {
		Direction facing = state.getValue(FACING);
		if (placement == Placement.ALONG && side.getAxis() != facing.getAxis()) {
			return state.setValue(FACING, facing.getClockWise(side.getAxis()));
		}
		return facing.getAxis() == Direction.Axis.Y ? state.setValue(FACING, facing.getClockWise(Direction.Axis.X)) : rotate(state, Rotation.CLOCKWISE_90);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return level.getBlockEntity(pos) instanceof TorqueBlockEntity torque ? torque.getShape() : super.getShape(state, level, pos, context);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		return stack.getItem() instanceof WorkTool ? InteractionResult.PASS : super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide()) {
			MenuProvider menu = state.getMenuProvider(level, pos);
			if (menu != null) {
				player.openMenu(menu);
			} else if (level.getBlockEntity(pos) instanceof TorqueBlockEntity torque) {
				player.sendOverlayMessage(torque.getStatus());
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return (l, _, _, blockEntity) -> ((TorqueBlockEntity) blockEntity).tick(l);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}
}
