package io.github.steaf23.ancientwarfare.structure.block.decor;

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
public class StakeBlock extends DecorBlock {

	public StakeBlock(Properties properties) {
		super(properties, DecorSpec.of(3, 0, 0, 13, 16, 11).above(box(6, 0, 6, 10, 16, 10)).above(box(6, 0, 6, 10, 16, 10)));
		registerDefaultState(defaultBlockState().setValue(FireDecorBlock.LIT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(FireDecorBlock.LIT);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		return part(state) == 0 && FireDecorBlock.useFire(stack, state, level, pos, player, hand)
				? InteractionResult.SUCCESS : super.useItemOn(stack, state, level, pos, player, hand, hit);
	}
}
