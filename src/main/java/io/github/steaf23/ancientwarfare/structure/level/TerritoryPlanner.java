package io.github.steaf23.ancientwarfare.structure.level;

import io.github.steaf23.ancientwarfare.structure.town.TownTemplate;
import io.github.steaf23.ancientwarfare.structure.town.TownPlanner;
import io.github.steaf23.ancientwarfare.structure.town.TownLibrary;
import io.github.steaf23.ancientwarfare.structure.town.Town;
import com.mojang.logging.LogUtils;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import io.github.steaf23.ancientwarfare.structure.template.StructureRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/** Decides who a territory belongs to, and what is built in it. Only the shape of the land is known at this point. */
class TerritoryPlanner {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final int CHUNKS = StructureMap.TERRITORY_CHUNKS;
	private static final float CHANCE_PER_CHUNK = 0.075f;
	/** Structures that are tried in the same place before leaving it empty. */
	private static final int TRIES = 4;
	private static final int SPAWN_PROTECTION = 400;
	private static final int SAMPLE_DISTANCE = 8;
	/** Bigger structures are for the center of a territory. */
	private static final int BIG_CLUSTER = 50;

	private static final int TOWN_TRIES = 24;
	/** Blocks between two towns. */
	private static final int TOWN_DISTANCE = 1440;
	/** Chunks that stay free at the edge of a territory, for the slope around the town. */
	private static final int TOWN_MARGIN = 1;
	private static final int TOWN_WATER_DEPTH = 4;
	/** How much lower than where it starts the land of a town can be, and how much there can be between its lowest and highest part. */
	private static final int TOWN_DROP = 3;
	private static final int TOWN_CLIMB = 40;

	private final StructureMap map;
	private final ServerLevel level;
	private final Structure.GenerationContext context;
	private final NoiseBiomeResolver biomes;
	private final Identifier dimension;
	private final int seaLevel;
	private final Optional<Holder.Reference<StructureSet>> villages;
	private final Map<Long, Integer> floorHeights = new HashMap<>();
	private final Map<Identifier, List<StructureHeader>> candidatesByBiome = new HashMap<>();

	TerritoryPlanner(StructureMap map, ServerLevel level, Structure.GenerationContext context) {
		this.map = map;
		this.level = level;
		this.context = context;
		this.biomes = context.biomeSource().createUncachedResolver(context.randomState());
		this.dimension = level.dimension().identifier();
		this.seaLevel = context.chunkGenerator().getSeaLevel();
		this.villages = context.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).get(BuiltinStructureSets.VILLAGES);
	}

	/** @return the name of the territory */
	String plan(int territoryX, int territoryZ) {
		long start = System.nanoTime();
		RandomSource random = RandomSource.create(context.seed() ^ territoryX * 341873128712L ^ territoryZ * 132897987541L);
		int minChunkX = territoryX * CHUNKS;
		int minChunkZ = territoryZ * CHUNKS;
		BoundingBox land = new BoundingBox(minChunkX * 16, level.getMinY(), minChunkZ * 16, (minChunkX + CHUNKS) * 16 - 1, level.getMaxY(), (minChunkZ + CHUNKS) * 16 - 1);
		String name = chooseName(random, land);
		TerritorySettings settings = TerritorySettings.get(name);
		float budget = settings.clusterValue() * CHUNKS * CHUNKS;

		Town town = planTown(random, land, name, budget);
		if (town != null) {
			budget -= TownLibrary.get(town.id()).selection().cluster();
		}

		List<int[]> places = new ArrayList<>();
		for (int x = 0; x < CHUNKS; x++) {
			for (int z = 0; z < CHUNKS; z++) {
				if (random.nextFloat() < CHANCE_PER_CHUNK * settings.chance()) {
					places.add(new int[]{(minChunkX + x) * 16 + random.nextInt(16), (minChunkZ + z) * 16 + random.nextInt(16)});
				}
			}
		}
		BlockPos center = land.getCenter();
		places.sort(Comparator.comparingInt(place -> Math.max(Math.abs(place[0] - center.getX()), Math.abs(place[1] - center.getZ()))));
		int built = 0;
		for (int[] place : places) {
			if ((long) place[0] * place[0] + (long) place[1] * place[1] < SPAWN_PROTECTION * SPAWN_PROTECTION) {
				continue;
			}
			float distance = Math.max(Math.abs(place[0] - center.getX()), Math.abs(place[1] - center.getZ())) / (CHUNKS * 8f);
			StructureHeader placed = build(random, land, name, budget, place[0], place[1], distance);
			if (placed != null) {
				budget -= placed.rules().selection().cluster();
				built++;
			}
		}
		LOGGER.debug("Territory {} at {} {} has {} structures, planned in {} ms", name, center.getX(), center.getZ(), built, (System.nanoTime() - start) / 1_000_000);
		return name;
	}

	/** Looks for a place that is level enough, and lets a town be as big as the land allows. */
	private @Nullable Town planTown(RandomSource random, BoundingBox land, String territory, float budget) {
		List<Map.Entry<Identifier, TownTemplate>> templates = TownLibrary.all().stream().filter(entry -> {
			TownTemplate.Selection selection = entry.getValue().selection();
			return selection.weight() > 0 && (selection.territory().isEmpty() || selection.territory().equals(territory)) && selection.cluster() < budget
					&& entry.getValue().location().allowsDimension(dimension);
		}).toList();
		if (templates.isEmpty()) {
			return null;
		}
		int firstX = (land.minX() >> 4) + TOWN_MARGIN;
		int firstZ = (land.minZ() >> 4) + TOWN_MARGIN;
		int lastX = (land.maxX() >> 4) - TOWN_MARGIN;
		int lastZ = (land.maxZ() >> 4) - TOWN_MARGIN;
		for (int i = 0; i < TOWN_TRIES; i++) {
			int x = random.nextIntBetweenInclusive(firstX, lastX);
			int z = random.nextIntBetweenInclusive(firstZ, lastZ);
			if (map.towns().stream().anyMatch(other -> Math.hypot(other.centerX() - x * 16, other.centerZ() - z * 16) < TOWN_DISTANCE)) {
				continue;
			}
			Identifier biome = biomeAt(x * 16, z * 16);
			List<Map.Entry<Identifier, TownTemplate>> suitable = templates.stream().filter(entry -> entry.getValue().location().allowsBiome(biome)).toList();
			if (suitable.isEmpty()) {
				continue;
			}
			int longest = suitable.stream().mapToInt(entry -> entry.getValue().selection().maxSize()).max().orElse(0) + 1;
			int[] area = levelArea(x, z, longest, new int[]{firstX, firstZ, lastX, lastZ});
			if (area == null) {
				continue;
			}
			int shortSide = Math.min(area[2] - area[0], area[3] - area[1]) + 1;
			List<Map.Entry<Identifier, TownTemplate>> fitting = suitable.stream().filter(entry -> entry.getValue().selection().minSize() <= shortSide).toList();
			if (fitting.isEmpty()) {
				continue;
			}
			int chosen = random.nextInt(fitting.stream().mapToInt(entry -> entry.getValue().selection().weight()).sum());
			int index = 0;
			while ((chosen -= fitting.get(index).getValue().selection().weight()) >= 0) {
				index++;
			}
			TownTemplate template = fitting.get(index).getValue();
			// No side is more than twice as long as the other one.
			int limit = Math.min(template.selection().maxSize() + 1, shortSide * 2);
			Town town = new Town(fitting.get(index).getKey(), area[0], area[1], Math.min(area[2], area[0] + limit - 1), Math.min(area[3], area[1] + limit - 1), 0, false);
			town = new Town(town.id(), town.minX(), town.minZ(), town.maxX(), town.maxZ(), Math.max(seaLevel, heightAround(town)), false);
			if (town.outer().inflatedBy(SPAWN_PROTECTION / 2, 0, SPAWN_PROTECTION / 2).isInside(0, town.surface(), 0) || !map.isFree(town.outer()) || isVillageNear(town.outer())) {
				continue;
			}
			map.add(town, TownPlanner.buildings(town, template));
			LOGGER.debug("Town {} at {}", town.id(), town.center());
			return town;
		}
		return null;
	}

	/** Grows a square around a chunk for as long as the land is not too steep. */
	private int @Nullable [] levelArea(int x, int z, int longest, int[] limits) {
		int start = chunkHeight(x, z);
		int lowest = Math.max(seaLevel - TOWN_WATER_DEPTH, start - TOWN_DROP);
		int highest = lowest + TOWN_CLIMB;
		if (start < lowest || start > highest) {
			return null;
		}
		int[] area = {x, z, x, z};
		boolean[] done = new boolean[4];
		while (!(done[0] && done[1] && done[2] && done[3])) {
			for (int side = 0; side < 4; side++) {
				if (done[side]) {
					continue;
				}
				boolean alongX = side % 2 == 1;
				int next = area[side] + (side < 2 ? -1 : 1);
				int length = alongX ? area[3] - area[1] + 1 : area[2] - area[0] + 1;
				done[side] = length >= longest || (side < 2 ? next < limits[side] : next > limits[side]);
				for (int i = alongX ? area[0] : area[1]; !done[side] && i <= (alongX ? area[2] : area[3]); i++) {
					int height = alongX ? chunkHeight(i, next) : chunkHeight(next, i);
					done[side] = height < lowest || height > highest;
				}
				if (!done[side]) {
					area[side] = next;
				}
			}
		}
		return area;
	}

	/** The average of some places, or something very low when there is deep water. */
	private int chunkHeight(int chunkX, int chunkZ) {
		int total = 0;
		for (int i = 0; i < 4; i++) {
			int height = floorHeight(chunkX * 16 + 4 + i % 2 * 8, chunkZ * 16 + 4 + i / 2 * 8) - 1;
			if (height < seaLevel - TOWN_WATER_DEPTH * 2) {
				return Integer.MIN_VALUE;
			}
			total += height;
		}
		return total / 4;
	}

	private int heightAround(Town town) {
		BoundingBox bounds = town.bounds();
		int total = 0;
		int count = 0;
		for (int x = bounds.minX(); x <= bounds.maxX(); x += SAMPLE_DISTANCE) {
			total += floorHeight(x, bounds.minZ()) + floorHeight(x, bounds.maxZ()) - 2;
			count += 2;
		}
		for (int z = bounds.minZ(); z <= bounds.maxZ(); z += SAMPLE_DISTANCE) {
			total += floorHeight(bounds.minX(), z) + floorHeight(bounds.maxX(), z) - 2;
			count += 2;
		}
		return total / count;
	}

	private Identifier biomeAt(int x, int z) {
		return biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(Math.max(seaLevel, floorHeight(x, z))), QuartPos.fromBlock(z))
				.unwrapKey().map(net.minecraft.resources.ResourceKey::identifier).orElse(Identifier.withDefaultNamespace("plains"));
	}

	private List<StructureHeader> candidates(Identifier biome) {
		return candidatesByBiome.computeIfAbsent(biome, key -> StructureLibrary.all().stream().filter(header -> {
			StructureRules rules = header.rules();
			return rules.selection().worldGen() && rules.selection().weight() > 0 && rules.location().allowsBiome(key) && rules.location().allowsDimension(dimension);
		}).toList());
	}

	/** Whoever has the most to build in the biomes that are here has the best chance. */
	private String chooseName(RandomSource random, BoundingBox land) {
		Map<String, Float> weights = new TreeMap<>();
		for (int x = 1; x <= 3; x++) {
			for (int z = 1; z <= 3; z++) {
				for (StructureHeader header : candidates(biomeAt(land.minX() + CHUNKS * 4 * x, land.minZ() + CHUNKS * 4 * z))) {
					StructureRules.Selection selection = header.rules().selection();
					weights.merge(selection.territory(), selection.weight() * TerritorySettings.get(selection.territory()).weight(), Float::sum);
				}
			}
		}
		float total = 0;
		for (float weight : weights.values()) {
			total += weight;
		}
		float chosen = random.nextFloat() * total;
		for (Map.Entry<String, Float> entry : weights.entrySet()) {
			chosen -= entry.getValue();
			if (chosen <= 0) {
				return entry.getKey();
			}
		}
		return StructureRules.GENERIC_TERRITORY;
	}

	private @Nullable StructureHeader build(RandomSource random, BoundingBox land, String territory, float budget, int x, int z, float distance) {
		List<StructureHeader> candidates = new ArrayList<>();
		BlockPos column = new BlockPos(x, 0, z);
		int floor = floorHeight(x, z);
		int water = Math.max(0, seaLevel - floor);
		for (StructureHeader header : candidates(biomeAt(x, z))) {
			StructureRules.Selection selection = header.rules().selection();
			if ((selection.territory().equals(territory) || selection.territory().equals(StructureRules.GENERIC_TERRITORY))
					&& selection.cluster() <= budget && suitsWater(header.rules().terrain(), water)
					&& !(selection.unique() && map.exists(header.id())) && !map.isNear(header.id(), column, selection.spacing())) {
				candidates.add(header);
			}
		}
		for (int i = 0; i < TRIES && !candidates.isEmpty(); i++) {
			StructureHeader header = choose(random, candidates, distance);
			candidates.remove(header);
			Rotation rotation = Rotation.getRandom(random);
			BlockPos origin = new BlockPos(x, Math.max(floor, water > 0 ? seaLevel : floor), z);
			if (fits(header, origin, rotation, land)) {
				map.add(StructureMap.Placed.of(header, origin, rotation, false));
				return header;
			}
		}
		return null;
	}

	private static boolean suitsWater(StructureRules.Terrain terrain, int water) {
		return switch (terrain.type()) {
			case WATER -> water > 0;
			case ISLAND -> water > 0 && water >= terrain.minWaterDepth() && water <= terrain.maxWaterDepth();
			default -> water == 0;
		};
	}

	private static StructureHeader choose(RandomSource random, List<StructureHeader> candidates, float distance) {
		float total = 0;
		for (StructureHeader header : candidates) {
			total += weight(header, distance);
		}
		float chosen = random.nextFloat() * total;
		for (StructureHeader header : candidates) {
			chosen -= weight(header, distance);
			if (chosen <= 0) {
				return header;
			}
		}
		return candidates.getLast();
	}

	private static float weight(StructureHeader header, float distance) {
		StructureRules.Selection selection = header.rules().selection();
		return selection.weight() * (selection.cluster() > BIG_CLUSTER ? Math.max(0.05f, 1 - distance) : 1);
	}

	private boolean fits(StructureHeader header, BlockPos origin, Rotation rotation, BoundingBox land) {
		StructureRules.Terrain terrain = header.rules().terrain();
		BoundingBox bounds = header.bounds(origin, rotation);
		BoundingBox outer = bounds.inflatedBy(terrain.border(), 0, terrain.border());
		if (outer.minX() < land.minX() || outer.maxX() > land.maxX() || outer.minZ() < land.minZ() || outer.maxZ() > land.maxZ()
				|| bounds.minY() <= level.getMinY() || bounds.maxY() > level.getMaxY() || !map.isFree(outer.inflatedBy(2, 0, 2))) {
			return false;
		}
		int lowest;
		int highest;
		switch (terrain.type()) {
			case ISLAND -> {
				lowest = origin.getY() - terrain.maxWaterDepth();
				highest = origin.getY() - terrain.minWaterDepth();
			}
			case WATER -> {
				lowest = level.getMinY();
				highest = origin.getY() - header.offset().getY();
			}
			default -> {
				if (origin.getY() < terrain.minHeight() || terrain.maxHeight() < 255 && origin.getY() > terrain.maxHeight()) {
					return false;
				}
				lowest = Math.max(seaLevel, origin.getY() - terrain.fill() - (terrain.border() > 0 ? 0 : header.offset().getY()));
				highest = origin.getY() + terrain.leveling() + 1;
			}
		}
		// The corners tell most of the bad places apart, the rest of the edge is only for what is left.
		for (int step : new int[]{Integer.MAX_VALUE, SAMPLE_DISTANCE}) {
			for (int x = outer.minX(); ; x = Math.min(outer.maxX(), step > outer.maxX() - x ? outer.maxX() : x + step)) {
				if (isOutside(x, outer.minZ(), lowest, highest) || isOutside(x, outer.maxZ(), lowest, highest)) {
					return false;
				}
				if (x == outer.maxX()) {
					break;
				}
			}
			for (int z = outer.minZ(); ; z = Math.min(outer.maxZ(), step > outer.maxZ() - z ? outer.maxZ() : z + step)) {
				if (isOutside(outer.minX(), z, lowest, highest) || isOutside(outer.maxX(), z, lowest, highest)) {
					return false;
				}
				if (z == outer.maxZ()) {
					break;
				}
			}
		}
		return !isVillageNear(outer);
	}

	private boolean isVillageNear(BoundingBox box) {
		int chunks = Math.max(box.getXSpan(), box.getZSpan()) / 32 + 5;
		BlockPos center = box.getCenter();
		return villages.isPresent() && level.getChunkSource().getGeneratorState().hasStructureChunkInRange(villages.get(), center.getX() >> 4, center.getZ() >> 4, chunks);
	}

	private boolean isOutside(int x, int z, int lowest, int highest) {
		int height = floorHeight(x, z);
		return height < lowest || height > highest;
	}

	/** The first block over the ground, even if it is under water. */
	private int floorHeight(int x, int z) {
		// Nobody notices when the land is off by a block, and a lot of the places repeat.
		int column = x & ~1;
		int row = z & ~1;
		return floorHeights.computeIfAbsent(BlockPos.asLong(column, 0, row),
				ignored -> context.chunkGenerator().getFirstFreeHeight(column, row, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState()));
	}
}
