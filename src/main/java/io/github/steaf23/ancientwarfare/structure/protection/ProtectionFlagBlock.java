package io.github.steaf23.ancientwarfare.structure.protection;

import io.github.steaf23.ancientwarfare.structure.block.factionbanner.FactionBannerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Claiming it, when nobody defends the structure any more, makes its chests and walls available. */
public class ProtectionFlagBlock extends FactionBannerBlock {

	public ProtectionFlagBlock(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ProtectionFlagBlockEntity(pos, state);
	}

	@Override
	protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof ProtectionFlagBlockEntity flag && flag.isProtectedFrom(player)) {
			return 0;
		}
		return super.getDestroyProgress(state, player, level, pos);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof ProtectionFlagBlockEntity flag) {
			flag.claim(serverLevel, serverPlayer);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (level.getBlockEntity(pos) instanceof ProtectionFlagBlockEntity flag && flag.owner() == null) {
			level.addParticle(ParticleTypes.SMOKE, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble() * 2, pos.getZ() + random.nextDouble(), 0, 0.02, 0);
		}
	}
}
