package io.github.steaf23.ancientwarfare.structure.level;

import io.github.steaf23.ancientwarfare.core.registry.AWStructures;
import io.github.steaf23.ancientwarfare.structure.template.StructureData;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import io.github.steaf23.ancientwarfare.structure.template.StructurePlacer;
import io.github.steaf23.ancientwarfare.structure.template.StructureRules;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** A structure, or a part of a big one, that is built while the world is generated. */
public class AWStructurePiece extends StructurePiece {
	/** How far down the ground is filled under a structure that hangs over a hole. */
	private static final int MAX_FILL = 32;

	private final Identifier id;
	private final BlockPos origin;
	private final Rotation rotation;

	public AWStructurePiece(StructureMap.Tile tile) {
		super(AWStructures.WORLD_STRUCTURE_PIECE, 0, tile.box());
		this.id = tile.structure().id();
		this.origin = tile.structure().origin();
		this.rotation = tile.structure().rotation();
	}

	public AWStructurePiece(StructurePieceSerializationContext context, CompoundTag tag) {
		super(AWStructures.WORLD_STRUCTURE_PIECE, tag);
		this.id = tag.read("id_of_structure", Identifier.CODEC).orElseThrow();
		this.origin = tag.read("origin", BlockPos.CODEC).orElseThrow();
		this.rotation = tag.read("rotation", Rotation.CODEC).orElse(Rotation.NONE);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.store("id_of_structure", Identifier.CODEC, id);
		tag.store("origin", BlockPos.CODEC, origin);
		tag.store("rotation", Rotation.CODEC, rotation);
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
		StructureData data = StructureLibrary.get(id);
		if (data == null) {
			return;
		}
		StructurePlacer placer = new StructurePlacer(data, origin, rotation);
		BoundingBox bounds = placer.bounds();
		StructureRules.Terrain terrain = data.header().rules().terrain();
		BoundingBox clip = new BoundingBox(Math.max(chunk.minX(), boundingBox.minX()), level.getMinY(), Math.max(chunk.minZ(), boundingBox.minZ()),
				Math.min(chunk.maxX(), boundingBox.maxX()), level.getMaxY(), Math.min(chunk.maxZ(), boundingBox.maxZ()));
		boolean onGround = terrain.type() != StructureRules.Type.WATER && terrain.type() != StructureRules.Type.ISLAND;
		for (int x = clip.minX(); x <= clip.maxX(); x++) {
			for (int z = clip.minZ(); z <= clip.maxZ(); z++) {
				int distance = Math.max(Math.max(bounds.minX() - x, x - bounds.maxX()), Math.max(bounds.minZ() - z, z - bounds.maxZ()));
				if (distance > 0) {
					if (onGround && !terrain.keepsTerrain()) {
						smooth(level, x, z, distance / (terrain.border() + 1f));
					}
				} else {
					prepare(level, x, z, bounds, terrain, onGround);
				}
			}
		}
		placer.place(level, clip);
	}

	/** Makes the land around the structure climb or go down to it little by little. */
	private void smooth(WorldGenLevel level, int x, int z, float distance) {
		int surface = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
		int target = Mth.floor(Mth.lerp(distance, origin.getY() - 1, surface) + 0.5f);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, surface, z);
		if (target == surface || !level.getFluidState(pos.above()).isEmpty()) {
			return;
		}
		BlockState top = level.getBlockState(pos);
		BlockState below = level.getBlockState(pos.setY(surface - 1));
		if (below.isAir() || !below.getFluidState().isEmpty()) {
			below = Blocks.DIRT.defaultBlockState();
		}
		// Plants can have come over from the chunks around this one.
		for (int y = target < surface ? level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1 : surface; y > target; y--) {
			level.setBlock(pos.setY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		for (int y = surface; y < target; y++) {
			level.setBlock(pos.setY(y), below, Block.UPDATE_CLIENTS);
		}
		level.setBlock(pos.setY(target), top, Block.UPDATE_CLIENTS);
	}

	/** Takes away the land over the structure, and fills the holes under it. */
	private static void prepare(WorldGenLevel level, int x, int z, BoundingBox bounds, StructureRules.Terrain terrain, boolean onGround) {
		if (terrain.type() == StructureRules.Type.WATER) {
			return;
		}
		int surface = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, surface - 1, z);
		BlockState ground = level.getBlockState(pos);
		if (ground.isAir() || !ground.getFluidState().isEmpty()) {
			ground = Blocks.DIRT.defaultBlockState();
		}
		if (onGround && !terrain.keepsTerrain()) {
			int highest = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
			for (int y = highest; y > bounds.maxY(); y--) {
				level.setBlock(pos.setY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		for (int y = bounds.minY() - 1; y > Math.max(surface, bounds.minY() - 1 - MAX_FILL); y--) {
			level.setBlock(pos.setY(y), ground, Block.UPDATE_CLIENTS);
		}
	}
}
