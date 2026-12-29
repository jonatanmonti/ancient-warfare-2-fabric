package io.github.steaf23.ancientwarfare.automation.chunkloader;

import io.github.steaf23.ancientwarfare.core.util.ChunkLoaders;
import io.github.steaf23.ancientwarfare.core.util.MenuBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/** Keeps the chunks loaded that a player chose. */
public class DeluxeChunkLoaderBlock extends MenuBlock {

	public DeluxeChunkLoaderBlock(Properties properties) {
		super(properties, DeluxeChunkLoaderBlockEntity::new);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
		super.onPlace(state, level, pos, oldState, moved);
		if (level instanceof ServerLevel serverLevel && !oldState.is(this)) {
			ChunkLoaders.set(serverLevel, pos, Set.of(ChunkPos.containing(pos)));
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
		ChunkLoaders.set(level, pos, Set.of());
		super.affectNeighborsAfterRemoval(state, level, pos, moved);
	}
}
