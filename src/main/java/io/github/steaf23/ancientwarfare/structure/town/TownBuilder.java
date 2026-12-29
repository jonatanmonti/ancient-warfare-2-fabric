package io.github.steaf23.ancientwarfare.structure.town;

import io.github.steaf23.ancientwarfare.structure.level.StructureMap;
import io.github.steaf23.ancientwarfare.structure.template.StructureData;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import io.github.steaf23.ancientwarfare.structure.template.StructurePlacer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;

/** Turns the plan of a town into blocks, a chunk at a time, while the world is generated or later. */
public class TownBuilder {
	/** How far down there are no holes. */
	private static final int FOUNDATION = 5;
	private static final int CHUNKS_PER_TICK = 2;

	/** The ones that players make. */
	private static final Queue<Work> WORK = new ArrayDeque<>();

	private record Work(ServerLevel level, Town town, List<StructureMap.Placed> buildings, Queue<ChunkPos> chunks) {
	}

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(_ -> {
			for (int i = 0; i < CHUNKS_PER_TICK && !WORK.isEmpty(); i++) {
				Work work = WORK.peek();
				ChunkPos chunk = work.chunks.poll();
				if (chunk == null) {
					WORK.remove();
				} else {
					build(work.level, work.town, work.buildings, chunk);
				}
			}
		});
		// Nobody can go on with it later, so it is finished before the world is saved.
		ServerLifecycleEvents.SERVER_STOPPING.register(_ -> {
			for (Work work : WORK) {
				work.chunks.forEach(chunk -> build(work.level, work.town, work.buildings, chunk));
			}
			WORK.clear();
		});
	}

	public static boolean isWorking() {
		return !WORK.isEmpty();
	}

	/** Builds a town where a player wants it. */
	public static boolean start(ServerLevel level, Town town) {
		TownTemplate template = TownLibrary.get(town.id());
		if (template == null) {
			return false;
		}
		List<StructureMap.Placed> buildings = TownPlanner.buildings(town, template);
		StructureMap.get(level).add(town, buildings);
		BoundingBox outer = town.outer();
		Queue<ChunkPos> chunks = new ArrayDeque<>();
		for (int x = outer.minX() >> 4; x <= outer.maxX() >> 4; x++) {
			for (int z = outer.minZ() >> 4; z <= outer.maxZ() >> 4; z++) {
				chunks.add(new ChunkPos(x, z));
			}
		}
		WORK.add(new Work(level, town, buildings, chunks));
		return true;
	}

	private static void build(WorldGenLevel level, Town town, List<StructureMap.Placed> buildings, ChunkPos pos) {
		build(level, town, buildings, pos, town.outer());
	}

	/** Only builds what is in the chunk and in the given box. */
	public static void build(WorldGenLevel level, Town town, List<StructureMap.Placed> buildings, ChunkPos pos, BoundingBox outer) {
		TownTemplate template = TownLibrary.get(town.id());
		BoundingBox clip = new BoundingBox(Math.max(outer.minX(), pos.getMinBlockX()), level.getMinY(), Math.max(outer.minZ(), pos.getMinBlockZ()),
				Math.min(outer.maxX(), pos.getMaxBlockX()), level.getMaxY(), Math.min(outer.maxZ(), pos.getMaxBlockZ()));
		if (clip.minX() > clip.maxX() || clip.minZ() > clip.maxZ()) {
			return;
		}
		if (template != null) {
			changeBiome(level, town, template, level.getChunk(pos.x(), pos.z()));
		}
		BoundingBox bounds = town.bounds();
		for (int x = clip.minX(); x <= clip.maxX(); x++) {
			for (int z = clip.minZ(); z <= clip.maxZ(); z++) {
				int distance = Math.max(Math.max(bounds.minX() - x, x - bounds.maxX()), Math.max(bounds.minZ() - z, z - bounds.maxZ()));
				shapeLand(level, x, z, town.surface(), Math.max(0, distance) / (town.slope() + 1f));
			}
		}
		if (template != null) {
			RandomSource random = RandomSource.create(pos.pack() ^ outer.minX() * 31L ^ outer.minZ());
			for (TownPlanner.Area road : TownPlanner.roads(town, template)) {
				for (int x = Math.max(road.minX(), clip.minX()); x <= Math.min(road.maxX(), clip.maxX()); x++) {
					for (int z = Math.max(road.minZ(), clip.minZ()); z <= Math.min(road.maxZ(), clip.maxZ()); z++) {
						BlockPos block = new BlockPos(x, town.surface(), z);
						level.setBlock(block, template.roads().get(random.nextInt(template.roads().size())), Block.UPDATE_CLIENTS);
						level.setBlock(block.below(), Blocks.COBBLESTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
					}
				}
			}
		}
		for (StructureMap.Placed building : buildings) {
			if (building.bounds().intersects(clip)) {
				StructureData data = StructureLibrary.get(building.id());
				if (data != null) {
					new StructurePlacer(data, building.origin(), building.rotation()).place(level, clip);
				}
			}
		}
	}

	private static void changeBiome(WorldGenLevel level, Town town, TownTemplate template, ChunkAccess chunk) {
		Holder<Biome> biome = template.biome().flatMap(id -> level.registryAccess().lookupOrThrow(Registries.BIOME).get(ResourceKey.create(Registries.BIOME, id))).orElse(null);
		if (biome == null) {
			return;
		}
		chunk.fillBiomesFromNoise((x, y, z) -> town.contains(QuartPos.toBlock(x) + 2, QuartPos.toBlock(z) + 2) ? biome : chunk.getNoiseBiome(x, y, z));
		chunk.markUnsaved();
		if (level instanceof ServerLevel serverLevel) {
			serverLevel.getChunkSource().chunkMap.resendBiomesForChunks(List.of(chunk));
		}
	}

	/** @param slope 0 in the town, and closer to 1 the further away it is */
	private static void shapeLand(WorldGenLevel level, int x, int z, int surface, float slope) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
		// The one for world generation doesn't know about the plants that came over from the chunks around it.
		int highest = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
		int ground = highest;
		while (ground > level.getMinY() && !isGround(level.getBlockState(pos.setY(ground)))) {
			ground--;
		}
		int target = slope == 0 ? surface : Mth.floor(Mth.lerp(slope, surface, ground) + 0.5f);
		boolean wet = !level.getFluidState(pos.setY(ground + 1)).isEmpty();
		if (slope > 0 && wet && target <= ground) {
			return;
		}
		boolean dry = level.getBiome(pos).is(Biomes.DESERT);
		BlockState top = level.getBlockState(pos.setY(ground));
		if (wet || top.is(Blocks.DIRT) || top.is(BlockTags.BASE_STONE_OVERWORLD)) {
			top = (dry ? Blocks.SAND : Blocks.GRASS_BLOCK).defaultBlockState();
		}
		BlockState filling = (dry ? Blocks.SANDSTONE : Blocks.DIRT).defaultBlockState();

		for (int y = highest; y > target; y--) {
			if (!level.getBlockState(pos.setY(y)).isAir()) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		if (ground < target) {
			for (int y = ground; y < target; y++) {
				level.setBlock(pos.setY(y), filling, Block.UPDATE_CLIENTS);
			}
		}
		if (ground != target) {
			level.setBlock(pos.setY(target), top, Block.UPDATE_CLIENTS);
		}
		if (slope == 0) {
			for (int y = surface - 1; y > surface - FOUNDATION; y--) {
				if (!isGround(level.getBlockState(pos.setY(y)))) {
					level.setBlock(pos, filling, Block.UPDATE_CLIENTS);
				}
			}
			level.setBlock(pos.setY(surface - FOUNDATION), Blocks.COBBLESTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	private static boolean isGround(BlockState state) {
		return state.isSolid() && state.getFluidState().isEmpty() && !state.canBeReplaced() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES);
	}
}
