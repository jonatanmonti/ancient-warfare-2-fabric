package io.github.steaf23.ancientwarfare.structure.block.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Decoration that can hide loot and a trap: urns, gravestones and coffins. */
public class LootDecorBlock extends DecorBlock implements EntityBlock {

	public LootDecorBlock(Properties properties, DecorSpec spec) {
		super(properties, spec);
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return part(state) == 0 ? new LootDecorBlockEntity(pos, state) : null;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (spec.loot() != DecorSpec.Loot.USE) {
			return super.useWithoutItem(state, level, pos, player, hit);
		}
		if (player instanceof ServerPlayer && level.getBlockEntity(mainPos(pos, state)) instanceof LootDecorBlockEntity be) {
			be.open(player);
		}
		return InteractionResult.SUCCESS;
	}
}
