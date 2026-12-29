package io.github.steaf23.ancientwarfare.automation.chunkloader;

import io.github.steaf23.ancientwarfare.core.util.ChunkLoaders;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;

/** Keeps the chunk that it is in loaded, and the ones around it. */
public class ChunkLoaderBlock extends Block {

	private static final int RADIUS = 1;

	public ChunkLoaderBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
		super.onPlace(state, level, pos, oldState, moved);
		if (level instanceof ServerLevel serverLevel && !oldState.is(this)) {
			ChunkPos center = ChunkPos.containing(pos);
			Set<ChunkPos> chunks = new HashSet<>();
			for (int x = -RADIUS; x <= RADIUS; x++) {
				for (int z = -RADIUS; z <= RADIUS; z++) {
					chunks.add(new ChunkPos(center.x() + x, center.z() + z));
				}
			}
			ChunkLoaders.set(serverLevel, pos, chunks);
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
		ChunkLoaders.set(level, pos, Set.of());
		super.affectNeighborsAfterRemoval(state, level, pos, moved);
	}
}
