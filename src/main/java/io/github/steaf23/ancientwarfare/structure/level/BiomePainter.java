package io.github.steaf23.ancientwarfare.structure.level;

import net.minecraft.core.QuartPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.List;

/** Turns the land that something was built on into another biome. */
public final class BiomePainter {
	public interface Area {
		boolean contains(int x, int z);
	}

	private BiomePainter() {
	}

	/** @param area takes the block in the middle of what the game keeps a biome for, which is 4 blocks wide */
	public static void paint(ServerLevelAccessor level, ChunkAccess chunk, Identifier id, Area area) {
		Holder<Biome> biome = level.registryAccess().lookupOrThrow(Registries.BIOME).get(ResourceKey.create(Registries.BIOME, id)).orElse(null);
		if (biome == null) {
			return;
		}
		chunk.fillBiomesFromNoise((x, y, z) -> area.contains(QuartPos.toBlock(x) + 2, QuartPos.toBlock(z) + 2) ? biome : chunk.getNoiseBiome(x, y, z));
		chunk.markUnsaved();
		if (level instanceof ServerLevel serverLevel) {
			serverLevel.getChunkSource().chunkMap.resendBiomesForChunks(List.of(chunk));
		}
	}
}
