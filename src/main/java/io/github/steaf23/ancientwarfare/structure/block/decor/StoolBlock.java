package io.github.steaf23.ancientwarfare.structure.block.decor;

import io.github.steaf23.ancientwarfare.structure.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class StoolBlock extends ShapedBlock {

	public StoolBlock(Properties properties) {
		super(properties, box(3, 0, 3, 13, 9, 13));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player.isSecondaryUseActive()) {
			return super.useWithoutItem(state, level, pos, player, hit);
		}
		if (level instanceof ServerLevel serverLevel) {
			SeatEntity.sit(serverLevel, pos, 0.5, player);
		}
		return InteractionResult.SUCCESS;
	}
}
