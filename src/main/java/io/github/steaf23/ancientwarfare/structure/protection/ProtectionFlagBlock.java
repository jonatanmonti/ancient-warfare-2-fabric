package io.github.steaf23.ancientwarfare.structure.protection;

import net.minecraft.core.particles.DustParticleOptions;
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

	private static final DustParticleOptions SPARK = new DustParticleOptions(0xffd54a, 0.5f);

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
		for (int i = random.nextInt(10); i > 0; i--) {
			double x = pos.getX() + random.nextDouble();
			double y = pos.getY() + random.nextDouble() * 1.9;
			double z = pos.getZ() + random.nextDouble();
			level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0, 0);
			level.addParticle(SPARK, x, y, z, 0, 0, 0);
		}
	}
}
