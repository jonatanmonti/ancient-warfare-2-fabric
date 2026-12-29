package io.github.steaf23.ancientwarfare.structure.level;

import java.util.function.Consumer;
import java.util.LinkedHashMap;
import io.github.steaf23.ancientwarfare.structure.town.Town;
import java.util.Optional;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the structures of a world are. The land is split into square territories, and what each has is decided the first
 * time that one of its chunks is needed. World generation asks from many threads, so everything here is synchronized.
 */
public class StructureMap extends SavedData {
	/** Side of a territory. The biggest structure is almost 400 blocks wide. */
	public static final int TERRITORY_CHUNKS = 32;
	/** Chunks only look for structures that start up to 8 chunks away, so the ones that are wider are split. */
	private static final int MAX_TILE = 176;

	/**
	 * @param built it was made by a player, not by the world
	 * @param flag  the protection flag of the structure, once it was seen
	 */
	public record Placed(Identifier id, BlockPos origin, Rotation rotation, BoundingBox bounds, boolean built, boolean conquered, Optional<BlockPos> flag) {
		private static final Codec<Placed> CODEC = RecordCodecBuilder.create(i -> i.group(
				Identifier.CODEC.fieldOf("id").forGetter(Placed::id),
				BlockPos.CODEC.fieldOf("origin").forGetter(Placed::origin),
				Rotation.CODEC.fieldOf("rotation").forGetter(Placed::rotation),
				BoundingBox.CODEC.fieldOf("bounds").forGetter(Placed::bounds),
				Codec.BOOL.optionalFieldOf("built", false).forGetter(Placed::built),
				Codec.BOOL.optionalFieldOf("conquered", false).forGetter(Placed::conquered),
				BlockPos.CODEC.optionalFieldOf("flag").forGetter(Placed::flag)
		).apply(i, Placed::new));

		public static Placed of(StructureHeader header, BlockPos origin, Rotation rotation, boolean built) {
			return new Placed(header.id(), origin, rotation, header.bounds(origin, rotation), built, false, Optional.empty());
		}
	}

	/** The part of a town that belongs to a chunk. */
	public record TownTile(Town town, BoundingBox box) {
	}

	/** What starts in a chunk. */
	public record Tiles(List<Tile> structures, List<TownTile> towns) {
		private static final Tiles NONE = new Tiles(List.of(), List.of());

		public boolean isEmpty() {
			return structures.isEmpty() && towns.isEmpty();
		}
	}

	/** The part of a structure that belongs to a chunk. */
	public record Tile(Placed structure, BoundingBox box) {
	}

	private record Territory(int x, int z, String name) {
		private static final Codec<Territory> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("x").forGetter(Territory::x),
				Codec.INT.fieldOf("z").forGetter(Territory::z),
				Codec.STRING.fieldOf("name").forGetter(Territory::name)
		).apply(i, Territory::new));
	}

	public static final Codec<StructureMap> CODEC = RecordCodecBuilder.create(i -> i.group(
			Territory.CODEC.listOf().fieldOf("territories").forGetter(StructureMap::savedTerritories),
			Placed.CODEC.listOf().fieldOf("structures").forGetter(StructureMap::all),
			Town.CODEC.listOf().optionalFieldOf("towns", List.of()).forGetter(StructureMap::towns)
	).apply(i, StructureMap::new));
	private static final SavedDataType<StructureMap> TYPE = new SavedDataType<>(AncientWarfare.id("structures"), StructureMap::new, CODEC, null);

	/** World generation only knows the generator of the world that it works for. */
	private static final Map<ChunkGenerator, StructureMap> BY_GENERATOR = new ConcurrentHashMap<>();

	private final Map<Long, Territory> territories = new HashMap<>();
	private final List<Placed> structures = new ArrayList<>();
	private final Map<Long, List<Tile>> tiles = new HashMap<>();
	/** The buildings of every town, in the order in which they are built. */
	private final Map<Town, List<Placed>> towns = new LinkedHashMap<>();
	private final Map<Long, List<TownTile>> townTiles = new HashMap<>();
	private final Map<Identifier, List<BlockPos>> origins = new HashMap<>();
	private @Nullable ServerLevel level;

	private StructureMap() {
	}

	private StructureMap(List<Territory> territories, List<Placed> structures, List<Town> towns) {
		territories.forEach(territory -> this.territories.put(ChunkPos.pack(territory.x, territory.z), territory));
		towns.forEach(this::index);
		structures.forEach(this::index);
	}

	public static void initialize() {
		ServerLevelEvents.LOAD.register((server, level) -> {
			StructureMap map = get(level);
			map.level = level;
			BY_GENERATOR.put(level.getChunkSource().getGenerator(), map);
		});
		ServerLevelEvents.UNLOAD.register((server, level) -> BY_GENERATOR.remove(level.getChunkSource().getGenerator()));
	}

	public static StructureMap get(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	/** What world generation has to start in a chunk. */
	public static Tiles tilesFor(Structure.GenerationContext context) {
		StructureMap map = BY_GENERATOR.get(context.chunkGenerator());
		if (map == null || map.level == null || StructureLibrary.all().isEmpty()) {
			return Tiles.NONE;
		}
		ChunkPos pos = context.chunkPos();
		synchronized (map) {
			// A structure never leaves its territory, so no other one has to be known.
			int x = Math.floorDiv(pos.x(), TERRITORY_CHUNKS);
			int z = Math.floorDiv(pos.z(), TERRITORY_CHUNKS);
			if (!map.territories.containsKey(ChunkPos.pack(x, z))) {
				String name = new TerritoryPlanner(map, map.level, context).plan(x, z);
				map.territories.put(ChunkPos.pack(x, z), new Territory(x, z, name));
				map.setDirty();
			}
			return new Tiles(List.copyOf(map.tiles.getOrDefault(pos.pack(), List.of())), List.copyOf(map.townTiles.getOrDefault(pos.pack(), List.of())));
		}
	}

	private synchronized List<Territory> savedTerritories() {
		return List.copyOf(territories.values());
	}

	public synchronized List<Placed> all() {
		return List.copyOf(structures);
	}

	public synchronized void add(Placed structure) {
		index(structure);
		setDirty();
	}

	public synchronized void add(Town town, List<Placed> buildings) {
		index(town);
		buildings.forEach(this::index);
		setDirty();
	}

	public synchronized List<Town> towns() {
		return List.copyOf(towns.keySet());
	}

	public synchronized List<Placed> buildingsOf(Town town) {
		return List.copyOf(towns.getOrDefault(town, List.of()));
	}

	public synchronized @Nullable Town townAt(int x, int z) {
		for (Town town : towns.keySet()) {
			if (town.contains(x, z)) {
				return town;
			}
		}
		return null;
	}

	/** The town that the world is being generated with at a place. */
	public static @Nullable Town generatedTownAt(ChunkGenerator generator, int x, int z) {
		StructureMap map = BY_GENERATOR.get(generator);
		return map == null ? null : map.townAt(x, z);
	}

	/** Null when the world of the generator was closed. */
	static @Nullable StructureMap of(ChunkGenerator generator) {
		return BY_GENERATOR.get(generator);
	}

	private void index(Town town) {
		towns.put(town, new ArrayList<>());
		if (!town.built()) {
			split(town.outer(), box -> townTiles.computeIfAbsent(ChunkPos.pack(box.getCenter()), ignored -> new ArrayList<>()).add(new TownTile(town, box)));
		}
	}

	private void index(Placed structure) {
		structures.add(structure);
		if (structure.built) {
			return;
		}
		// The towns build what is in them themselves.
		BlockPos center = structure.bounds.getCenter();
		Town town = townAt(center.getX(), center.getZ());
		if (town != null && !town.built()) {
			towns.get(town).add(structure);
			return;
		}
		origins.computeIfAbsent(structure.id, ignored -> new ArrayList<>()).add(structure.origin);
		StructureHeader header = StructureLibrary.header(structure.id);
		int border = header == null ? 0 : header.rules().terrain().border();
		split(structure.bounds.inflatedBy(border, 0, border), box -> tiles.computeIfAbsent(ChunkPos.pack(box.getCenter()), ignored -> new ArrayList<>()).add(new Tile(structure, box)));
	}

	private static void split(BoundingBox box, Consumer<BoundingBox> tiles) {
		int tilesX = Math.ceilDiv(box.getXSpan(), MAX_TILE);
		int tilesZ = Math.ceilDiv(box.getZSpan(), MAX_TILE);
		for (int x = 0; x < tilesX; x++) {
			for (int z = 0; z < tilesZ; z++) {
				BoundingBox tile = new BoundingBox(
						box.minX() + box.getXSpan() * x / tilesX, box.minY(), box.minZ() + box.getZSpan() * z / tilesZ,
						box.minX() + box.getXSpan() * (x + 1) / tilesX - 1, box.maxY(), box.minZ() + box.getZSpan() * (z + 1) / tilesZ - 1);
				tiles.accept(tile);
			}
		}
	}

	public synchronized @Nullable Placed structureAt(BlockPos pos) {
		for (Placed structure : structures) {
			if (structure.bounds.isInside(pos)) {
				return structure;
			}
		}
		return null;
	}

	public synchronized boolean isNear(Identifier id, BlockPos pos, int distance) {
		for (BlockPos other : origins.getOrDefault(id, List.of())) {
			long dx = other.getX() - pos.getX();
			long dz = other.getZ() - pos.getZ();
			if (dx * dx + dz * dz < (long) distance * distance) {
				return true;
			}
		}
		return false;
	}

	public synchronized boolean exists(Identifier id) {
		return origins.containsKey(id);
	}

	public synchronized boolean isFree(BoundingBox box) {
		return structures.stream().noneMatch(structure -> structure.bounds.intersects(box)) && towns.keySet().stream().noneMatch(town -> town.outer().intersects(box));
	}

	public void conquer(Placed structure) {
		replace(structure, new Placed(structure.id, structure.origin, structure.rotation, structure.bounds, structure.built, true, structure.flag));
	}

	/** Remembers where the flag of a structure is, so that it is known in every part of it. */
	public synchronized void foundFlag(BlockPos pos) {
		Placed structure = structureAt(pos);
		if (structure != null && !structure.flag.equals(Optional.of(pos))) {
			replace(structure, new Placed(structure.id, structure.origin, structure.rotation, structure.bounds, structure.built, structure.conquered, Optional.of(pos)));
		}
	}

	private synchronized void replace(Placed structure, Placed changed) {
		int index = structures.indexOf(structure);
		if (index >= 0) {
			structures.set(index, changed);
			setDirty();
		}
	}

	/** The name of the territory that a place belongs to, or null when it was not explored yet. */
	public synchronized @Nullable String territoryAt(BlockPos pos) {
		Territory territory = territories.get(ChunkPos.pack(Math.floorDiv(pos.getX(), TERRITORY_CHUNKS * 16), Math.floorDiv(pos.getZ(), TERRITORY_CHUNKS * 16)));
		return territory == null ? null : territory.name;
	}

	public synchronized Set<Identifier> placedIds() {
		return new HashSet<>(origins.keySet());
	}
}
