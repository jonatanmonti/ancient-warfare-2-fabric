package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.structure.level.StructureMap;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import io.github.steaf23.ancientwarfare.structure.template.StructurePlacer;
import io.github.steaf23.ancientwarfare.structure.template.StructureRules;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.util.RandomSource;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Takes pictures of structures that world generation puts in the biomes that they are made for.
 * AW_PHOTOS has the structures, separated by commas: part of the name, and maybe :time and :angles after it.
 */
class PhotoTest {
	private static final int TERRITORY = StructureMap.TERRITORY_CHUNKS * 16;

	private record Spot(BlockPos origin, Rotation rotation, int fault) {
	}

	static void run(ClientGameTestContext context) {
		if (!SmokeTest.shouldRun("photos")) {
			return;
		}
		int distance = Integer.parseInt(System.getenv().getOrDefault("AW_DISTANCE", "0"));
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> settings.setSeed("ancientwarfare")).create()) {
			game.getServer().runCommand("gamemode spectator @a");
			game.getServer().runCommand("gamerule advance_time false");
			game.getServer().runCommand("gamerule advance_weather false");
			game.getServer().runCommand("weather clear");
			context.getInput().resizeWindow(1920, 1080);
			context.runOnClient(client -> {
				client.gui.hud.toggle();
				client.options.fov().set(50);
			});
			Set<Long> used = new HashSet<>();
			for (String wanted : System.getenv().getOrDefault("AW_PHOTOS", "empirecity").split(",")) {
				String[] parts = wanted.split(":");
				BoundingBox box = game.getServer().computeOnServer(server -> {
					BoundingBox place = put(server.overworld(), parts[0], used, false);
					// Some are only for biomes of other mods.
					return place != null ? place : put(server.overworld(), parts[0], used, true);
				});
				if (box == null) {
					System.out.println("[photo] nothing for " + wanted);
					continue;
				}
				game.getServer().runCommand("time set " + (parts.length > 1 && !parts[1].isEmpty() ? parts[1] : "5000"));
				String angles = parts.length > 2 ? parts[2] : "0213";
				int ground = game.getServer().computeOnServer(server -> bottom(StructureMap.get(server.overworld()), box, server.overworld().getSeaLevel()));
				int tall = box.maxY() - ground;
				int wide = Math.max(box.getXSpan(), box.getZSpan());
				BlockPos center = box.getCenter();
				// Without another distance, just enough to see all of it.
				int view = distance > 0 ? distance : Math.clamp((int) (Math.max(wide * 0.95, tall * 1.25) + wide * 0.7) / 16 + 2, 12, 32);
				context.runOnClient(client -> {
					client.options.renderDistance().set(view);
					client.options.broadcastOptions();
				});
				for (char angle : angles.toCharArray()) {
					// From two corners over it, and from the two others closer to the ground.
					int corner = angle - '0';
					boolean low = corner % 2 == 1;
					double away = Math.max(wide * (low ? 0.8 : 0.95), tall * 1.25) + 8;
					double direction = Math.toRadians(45 + corner * 90 + (low ? 15 : 0));
					double x = center.getX() + Math.cos(direction) * away;
					double z = center.getZ() + Math.sin(direction) * away;
					double lookY = ground + tall * (low ? 0.45 : 0.35);
					// The land has to be there to know how high it is.
					game.getServer().runCommand(String.format(Locale.ROOT, "tp @a %.1f %d %.1f", x, 200, z));
					context.waitTicks(10);
					waitForLand(context, view);
					double y = game.getServer().computeOnServer(server -> {
						int land = ground;
						for (int step = 0; step < 8; step++) {
							int px = (int) (x + (center.getX() - x) * step / 24);
							int pz = (int) (z + (center.getZ() - z) * step / 24);
							land = Math.max(land, server.overworld().getHeight(Heightmap.Types.WORLD_SURFACE, px, pz));
						}
						return Math.max(land + (low ? 9 : 6), low ? ground + tall * 0.2 + 8 : ground + tall * 0.6 + away * 0.3);
					});
					double yaw = Math.toDegrees(Math.atan2(center.getZ() - z, center.getX() - x)) - 90;
					double pitch = Math.toDegrees(Math.atan2(y - lookY, away));
					game.getServer().runCommand(String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f %.1f %.1f", x, y, z, yaw, pitch));
					context.waitTicks(20);
					waitForLand(context, view);
					context.waitTicks(20);
					context.takeScreenshot("photo_" + parts[0] + "_" + corner);
				}
				System.out.println("[photo] " + parts[0] + " done");
			}
		}
	}

	/** Where the part starts that can be seen, which is in the air for some. */
	private static int bottom(StructureMap map, BoundingBox box, int sea) {
		StructureMap.Placed placed = map.all().stream().filter(entry -> entry.bounds().equals(box)).findFirst().orElseThrow();
		StructurePlacer placer = new StructurePlacer(StructureLibrary.get(placed.id()), placed.origin(), placed.rotation());
		int start = Math.max(sea, box.minY());
		int[] blocks = new int[box.maxY() - start + 1];
		int all = 0;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = start; y <= box.maxY(); y++) {
			for (int x = box.minX(); x <= box.maxX(); x += 2) {
				for (int z = box.minZ(); z <= box.maxZ(); z += 2) {
					if (!placer.stateAt(pos.set(x, y, z)).isAir()) {
						blocks[y - start]++;
						all++;
					}
				}
			}
		}
		int below = 0;
		for (int i = 0; i < blocks.length; i++) {
			below += blocks[i];
			if (below > all / 20) {
				return i > 30 ? start + i : start;
			}
		}
		return start;
	}

	/** Until no more land arrives, and all of it is drawn. */
	private static void waitForLand(ClientGameTestContext context, int distance) {
		long start = System.currentTimeMillis();
		int before = -1;
		int quiet = 0;
		int waited = 0;
		for (; quiet < 4 && waited < 220; waited++) {
			context.waitTicks(10);
			int now = context.computeOnClient(client -> client.level.getChunkSource().getLoadedChunksCount());
			boolean drawn = context.computeOnClient(client -> client.levelRenderer.hasRenderedAllSections());
			// The view is about a circle.
			quiet = now == before && drawn && now > 4.2 * distance * distance ? quiet + 1 : 0;
			before = now;
		}
		System.out.println("[photo] " + before + " chunks in " + (System.currentTimeMillis() - start) + " ms" + (quiet < 4 ? ", not finished" : ""));
	}

	/** Tells world generation to build it in a part of the world that was not planned yet. */
	private static BoundingBox put(ServerLevel level, String name, Set<Long> used, boolean anyBiome) {
		StructureHeader header = StructureLibrary.all().stream().filter(entry -> entry.id().getPath().endsWith("/" + name)).findFirst()
				.or(() -> StructureLibrary.all().stream().filter(entry -> entry.id().getPath().contains(name)).findFirst()).orElse(null);
		if (header == null) {
			return null;
		}
		StructureMap map = StructureMap.get(level);
		RandomSource random = RandomSource.create(name.hashCode());
		ChunkGenerator generator = level.getChunkSource().getGenerator();
		RandomState state = level.getChunkSource().randomState();
		var biomes = generator.getBiomeSource().createUncachedResolver(state);
		int sea = generator.getSeaLevel();
		Spot best = null;
		int tried = 0;
		for (int i = 0; i < 6000 && tried < 250 && (best == null || best.fault > 0); i++) {
			int reach = 4 + i / 150;
			int tx = random.nextIntBetweenInclusive(-reach, reach);
			int tz = random.nextIntBetweenInclusive(-reach, reach);
			int x = tx * TERRITORY + TERRITORY / 2 + random.nextIntBetweenInclusive(-60, 60);
			int z = tz * TERRITORY + TERRITORY / 2 + random.nextIntBetweenInclusive(-60, 60);
			Identifier biome = biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(sea + 5), QuartPos.fromBlock(z)).unwrapKey().orElseThrow().identifier();
			if (!anyBiome && !header.rules().location().allowsBiome(biome) || isUsed(map, used, x, z)) {
				continue;
			}
			StructureRules.Terrain terrain = header.rules().terrain();
			boolean island = terrain.type() == StructureRules.Type.ISLAND || terrain.type() == StructureRules.Type.WATER;
			int floor = height(generator, level, state, x, z);
			if (island != floor < sea) {
				continue;
			}
			tried++;
			BlockPos origin = new BlockPos(x, Math.max(floor, sea), z);
			Rotation rotation = Rotation.getRandom(random);
			BoundingBox box = header.bounds(origin, rotation);
			BoundingBox outer = box.inflatedBy(terrain.border(), 0, terrain.border());
			if (Math.floorDiv(outer.minX(), TERRITORY) != tx || Math.floorDiv(outer.maxX(), TERRITORY) != tx || Math.floorDiv(outer.minZ(), TERRITORY) != tz || Math.floorDiv(outer.maxZ(), TERRITORY) != tz
					|| box.maxY() > level.getMaxY()) {
				continue;
			}
			int lowest = island ? 0 : Math.max(sea, origin.getY() - terrain.fill());
			int highest = island ? sea - Math.min(terrain.minWaterDepth(), 12) : origin.getY() + terrain.leveling() + 1;
			int fault = 0;
			for (int a = 0; a <= 8 && (best == null || fault < best.fault); a++) {
				for (int b = 0; b <= 8; b++) {
					if (a % 8 == 0 || b % 8 == 0) {
						int h = height(generator, level, state, outer.minX() + (outer.getXSpan() - 1) * a / 8, outer.minZ() + (outer.getZSpan() - 1) * b / 8);
						fault = Math.max(fault, Math.max(lowest - h, h - highest));
					}
				}
			}
			if (best == null || fault < best.fault) {
				best = new Spot(origin, rotation, fault);
			}
		}
		if (best == null) {
			return null;
		}
		StructureMap.Placed placed = StructureMap.Placed.of(header, best.origin, best.rotation, false);
		map.add(placed);
		used.add(key(best.origin.getX(), best.origin.getZ()));
		System.out.println("[photo] " + header.id() + " " + header.rules().terrain().type() + " at " + best.origin.toShortString() + " " + placed.bounds() + ", land is off by " + best.fault + " after " + tried);
		return placed.bounds();
	}

	private static int height(ChunkGenerator generator, ServerLevel level, RandomState state, int x, int z) {
		return generator.getFirstFreeHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, state);
	}

	private static long key(int x, int z) {
		return BlockPos.asLong(Math.floorDiv(x, TERRITORY), 0, Math.floorDiv(z, TERRITORY));
	}

	/** Neither this part of the world nor the ones around it can have been seen. */
	private static boolean isUsed(StructureMap map, Set<Long> used, int x, int z) {
		return used.contains(key(x, z)) || map.territoryAt(new BlockPos(x, 64, z)) != null;
	}
}
