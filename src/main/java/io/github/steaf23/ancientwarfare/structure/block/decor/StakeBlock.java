package io.github.steaf23.ancientwarfare.structure.block.decor;

import io.github.steaf23.ancientwarfare.structure.editor.EditorPayloads;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** A stake to burn someone at, whose pile of wood can be lit. */
public class StakeBlock extends DecorBlock implements EntityBlock {

	public StakeBlock(Properties properties) {
		super(properties, DecorSpec.of(3, 0, 0, 13, 16, 11).above(box(6, 0, 6, 10, 16, 10)).above(box(6, 0, 6, 10, 16, 10)));
		registerDefaultState(defaultBlockState().setValue(FireDecorBlock.LIT, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(FireDecorBlock.LIT);
	}

	/** The upper parts shine when the creature is on fire. */
	static void light(Level level, BlockPos pos, BlockState state, boolean wood, boolean creature) {
		StakeBlock stake = (StakeBlock) state.getBlock();
		for (int i = 0; i < stake.spec().size(); i++) {
			BlockPos part = stake.spec().partPos(pos, state.getValue(FACING), i);
			BlockState current = level.getBlockState(part);
			if (current.is(stake)) {
				level.setBlock(part, current.setValue(FireDecorBlock.LIT, i == 0 ? wood : creature), UPDATE_ALL);
			}
		}
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return part(state) == 0 ? new StakeBlockEntity(pos, state) : null;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		return part(state) == 0 ? EditorPayloads.open(level, pos, player) : super.useWithoutItem(state, level, pos, player, hit);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		return part(state) == 0 && FireDecorBlock.useFire(stack, state, level, pos, player, hand)
				? InteractionResult.SUCCESS : super.useItemOn(stack, state, level, pos, player, hand, hit);
	}
}
