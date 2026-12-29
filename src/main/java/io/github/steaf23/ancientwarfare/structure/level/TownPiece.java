package io.github.steaf23.ancientwarfare.structure.level;

import io.github.steaf23.ancientwarfare.core.registry.AWStructures;
import io.github.steaf23.ancientwarfare.structure.town.Town;
import io.github.steaf23.ancientwarfare.structure.town.TownBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A part of a town that is built while the world is generated. All that is in a chunk is done at once: the land has to
 * be level before the buildings come, and two pieces of a structure have no order when they start in different chunks.
 */
public class TownPiece extends StructurePiece {
	public TownPiece(StructureMap.TownTile tile) {
		super(AWStructures.TOWN_PIECE, 0, tile.box());
	}

	public TownPiece(StructurePieceSerializationContext context, CompoundTag tag) {
		super(AWStructures.TOWN_PIECE, tag);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
		StructureMap map = StructureMap.of(generator);
		BlockPos center = boundingBox.getCenter();
		Town town = map == null ? null : map.townAt(center.getX(), center.getZ());
		// Every column is only in one of the pieces.
		if (town != null) {
			TownBuilder.build(level, town, map.buildingsOf(town), chunkPos, boundingBox);
		}
	}
}
