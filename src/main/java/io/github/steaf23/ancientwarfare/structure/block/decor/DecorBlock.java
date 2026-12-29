package io.github.steaf23.ancientwarfare.structure.block.decor;

import io.github.steaf23.ancientwarfare.structure.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Function;

/**
 * Decoration found in the structures. It can be made of several blocks, of which the first one is the main one.
 */
public class DecorBlock extends Block {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	private static final IntegerProperty[] PARTS = new IntegerProperty[9];

	/** The properties are defined by the constructor of Block, when the field is not set yet. */
	private static @Nullable DecorSpec creating;

	protected final DecorSpec spec;
	private final @Nullable IntegerProperty part;

	public DecorBlock(Properties properties, DecorSpec spec) {
		super(remember(properties, spec));
		this.spec = spec;
		this.part = partProperty(spec);
		BlockState state = defaultBlockState().setValue(FACING, Direction.NORTH);
		registerDefaultState(part == null ? state : state.setValue(part, 0));
	}

	public static Function<Properties, Block> of(DecorSpec spec) {
		return properties -> spec.loot() == DecorSpec.Loot.NONE ? new DecorBlock(properties, spec) : new LootDecorBlock(properties, spec);
	}

	private static Properties remember(Properties properties, DecorSpec spec) {
		creating = spec;
		return properties;
	}

	private static synchronized @Nullable IntegerProperty partProperty(DecorSpec spec) {
		int size = spec.size();
		if (size > 1 && PARTS[size] == null) {
			PARTS[size] = IntegerProperty.create("part", 0, size - 1);
		}
		return size > 1 ? PARTS[size] : null;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
		IntegerProperty partProperty = partProperty(creating);
		if (partProperty != null) {
			builder.add(partProperty);
		}
	}

	public DecorSpec spec() {
		return spec;
	}

	public int part(BlockState state) {
		return part == null ? 0 : state.getValue(part);
	}

	public BlockState withPart(BlockState state, int index) {
		return part == null ? state : state.setValue(part, index);
	}

	public BlockPos mainPos(BlockPos pos, BlockState state) {
		return spec.mainPos(pos, state.getValue(FACING), part(state));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return spec.shape(state.getValue(FACING), part(state));
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction facing = spec.isFacingAway() ? context.getHorizontalDirection() : context.getHorizontalDirection().getOpposite();
		for (int i = 1; i < spec.size(); i++) {
			BlockPos pos = spec.partPos(context.getClickedPos(), facing, i);
			if (!context.getLevel().isInWorldBounds(pos) || !context.getLevel().getBlockState(pos).canBeReplaced(context)) {
				return null;
			}
		}
		return defaultBlockState().setValue(FACING, facing);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide()) {
			for (int i = 1; i < spec.size(); i++) {
				level.setBlock(spec.partPos(pos, state.getValue(FACING), i), withPart(state, i), UPDATE_ALL);
			}
		}
	}

	private boolean isComplete(LevelReader level, BlockPos pos, BlockState state) {
		BlockPos main = mainPos(pos, state);
		for (int i = 0; i < spec.size(); i++) {
			BlockState other = level.getBlockState(spec.partPos(main, state.getValue(FACING), i));
			if (!other.is(this) || part(other) != i || other.getValue(FACING) != state.getValue(FACING)) {
				return false;
			}
		}
		return true;
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		// Only the loss of a part matters: while the block is being placed the others are not there yet.
		if (spec.size() > 1 && !neighbor.is(this) && level instanceof Level && isPartOf(pos, state, neighborPos) && !isComplete(level, pos, state)) {
			ticks.scheduleTick(pos, this, 1);
		}
		return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
	}

	private boolean isPartOf(BlockPos pos, BlockState state, BlockPos other) {
		BlockPos main = mainPos(pos, state);
		for (int i = 0; i < spec.size(); i++) {
			if (spec.partPos(main, state.getValue(FACING), i).equals(other)) {
				return true;
			}
		}
		return false;
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		super.tick(state, level, pos, random);
		if (spec.size() > 1 && !isComplete(level, pos, state)) {
			level.destroyBlock(pos, true);
		}
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide() && player.isCreative()) {
			BlockPos main = mainPos(pos, state);
			if (!main.equals(pos) && level.getBlockState(main).is(this)) {
				level.setBlock(main, Blocks.AIR.defaultBlockState(), UPDATE_ALL | UPDATE_SUPPRESS_DROPS);
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return part(state) == 0 ? List.of(new ItemStack(this)) : List.of();
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (spec.seat() < 0 || player.isSecondaryUseActive()) {
			return super.useWithoutItem(state, level, pos, player, hit);
		}
		if (level instanceof ServerLevel serverLevel) {
			SeatEntity.sit(serverLevel, mainPos(pos, state), spec.seat(), player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}
}
