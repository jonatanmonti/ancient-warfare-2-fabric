package io.github.steaf23.ancientwarfare.core.util;

import io.github.steaf23.ancientwarfare.core.work.WorkTool;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;

/**
 * A block that opens the screen of its block entity.
 */
public class MenuBlock extends SimpleEntityBlock {

	public MenuBlock(Properties properties, BlockEntityFactory factory) {
		super(properties, factory);
	}

	@Override
	protected @NotNull InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		// Lets the tool do its work instead of opening the screen.
		return stack.getItem() instanceof WorkTool ? InteractionResult.PASS : super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	@Override
	protected @NotNull InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
		if (!world.isClientSide() && Ownership.canOpen(world.getBlockEntity(pos), player)) {
			MenuProvider factory = state.getMenuProvider(world, pos);
			if (factory != null) {
				player.openMenu(factory);
			}
		}

		return InteractionResult.SUCCESS;
	}
}
