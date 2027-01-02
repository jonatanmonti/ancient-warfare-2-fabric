package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.client.structure.builder.SelectStructureScreen;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.structure.level.StructureMap;
import io.github.steaf23.ancientwarfare.structure.template.StructureData;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import io.github.steaf23.ancientwarfare.structure.template.StructurePlacer;
import io.github.steaf23.ancientwarfare.structure.town.Town;
import io.github.steaf23.ancientwarfare.structure.town.TownBuilder;
import io.github.steaf23.ancientwarfare.structure.town.TownBuilderItem;
import io.github.steaf23.ancientwarfare.structure.town.TownLibrary;
import io.github.steaf23.ancientwarfare.structure.town.TownPlanner;
import io.github.steaf23.ancientwarfare.structure.town.TownTemplate;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;

/** Tests the towns: their plans, the item that builds them and the ones that appear in the world. */
class TownTest {
	private static final int KINDS = 10;

	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	private final BlockPos ground;

	TownTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
	}

	void run() {
		if (SmokeTest.shouldRun("towns")) {
			testEveryTown();
		}
		if (!SmokeTest.shouldRun("town")) {
			return;
		}
		game.getServer().runOnServer(server -> testPlans());
		testBuilder();
	}

	/** Every kind in every size, nothing may overlap or lie outside. */
	private static void testPlans() {
		check(TownLibrary.all().size() == KINDS, "There are " + TownLibrary.all().size() + " kinds of towns");
		for (Map.Entry<Identifier, TownTemplate> entry : TownLibrary.all()) {
			TownTemplate template = entry.getValue();
			for (int size = template.selection().minSize(); size <= template.selection().maxSize() + 1; size++) {
				Town town = new Town(entry.getKey(), -size / 2, 3, -size / 2 + size - 1, 3 + size - 1, 70, true);
				List<StructureMap.Placed> buildings = TownPlanner.buildings(town, template);
				check(buildings.equals(TownPlanner.buildings(town, template)), town + " is not the same twice");
				Set<Identifier> kinds = new HashSet<>();
				int lamps = 0;
				BoundingBox land = town.bounds();
				Set<Long> used = new HashSet<>();
				for (StructureMap.Placed building : buildings) {
					kinds.add(building.id());
					if (template.lamp().filter(building.id()::equals).isPresent()) {
						lamps++;
						continue;
					}
					BoundingBox box = building.bounds();
					check(box.minX() >= land.minX() && box.maxX() <= land.maxX() && box.minZ() >= land.minZ() && box.maxZ() <= land.maxZ(), building.id() + " is outside of " + town + ": " + box + " " + land);
					// The corners of the graveyards are thicker than their walls, but there is nothing in that part.
					if (template.walls().corners().contains(building.id())) {
						continue;
					}
					for (int x = box.minX(); x <= box.maxX(); x++) {
						for (int z = box.minZ(); z <= box.maxZ(); z++) {
							check(used.add(BlockPos.asLong(x, 0, z)), building.id() + " overlaps in " + town);
						}
					}
				}
				List<TownPlanner.Area> roads = TownPlanner.roads(town, template);
				for (int x = land.minX(); x <= land.maxX(); x++) {
					checkRoad(roads, x, town.centerZ(), town);
				}
				for (int z = land.minZ(); z <= land.maxZ(); z++) {
					checkRoad(roads, town.centerX(), z, town);
				}
				System.out.println("[town] " + entry.getKey() + " size " + size + ": " + buildings.size() + " buildings of " + kinds.size() + " kinds, " + lamps + " lamps, "
						+ used.size() * 100 / (land.getXSpan() * land.getZSpan()) + "% of the land");
				check(kinds.size() > 5, "Hardly anything in " + town);
			}
		}
	}

	/** The two main streets are four blocks wide and go all the way. */
	private static void checkRoad(List<TownPlanner.Area> roads, int x, int z, Town town) {
		check(roads.stream().anyMatch(area -> x >= area.minX() && x <= area.maxX() && z >= area.minZ() && z <= area.maxZ()), "No main street at " + x + " " + z + " in " + town);
	}

	private void testBuilder() {
		game.getServer().runCommand("gamemode creative @a");
		game.getServer().runOnServer(server -> {
			player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AWItems.TOWN_BUILDER));
			AWItems.TOWN_BUILDER.use(server.overworld(), player(server), InteractionHand.MAIN_HAND);
		});
		context.waitForScreen(SelectStructureScreen.class);
		context.waitTicks(10);
		context.takeScreenshot("town_select");
		context.setScreen(() -> null);

		Identifier id = AncientWarfare.id("norska_walled_town");
		game.getServer().runCommand("gamemode spectator @a");
		Town town = game.getServer().computeOnServer(server -> {
			Town planned = TownBuilderItem.area(id, ground, Direction.SOUTH, 12);
			check(TownBuilder.start(server.overworld(), planned), "The town was not started");
			return planned;
		});
		for (int i = 0; i < 60 && game.getServer().computeOnServer(server -> TownBuilder.isWorking()); i++) {
			context.waitTicks(20);
		}
		check(!game.getServer().computeOnServer(server -> TownBuilder.isWorking()), "The town was not finished");
		look(context, game, town, "town_built");
		verify(context, game, town);
	}

	/** Builds one of every kind, far away from each other. */
	private void testEveryTown() {
		List<String> problems = new java.util.ArrayList<>();
		int number = 0;
		for (Map.Entry<Identifier, TownTemplate> entry : TownLibrary.all()) {
			number++;
			BlockPos place = ground.offset(number * 800, 0, 0);
			game.getServer().runCommand("gamemode spectator @a");
			Town town = game.getServer().computeOnServer(server -> {
				Town planned = TownBuilderItem.area(entry.getKey(), place, Direction.SOUTH, entry.getValue().selection().minSize());
				check(TownBuilder.start(server.overworld(), planned), "The town was not started");
				return planned;
			});
			game.getServer().runCommand("time set noon");
			game.getServer().runCommand("tp @a %d %d %d 0 50".formatted(town.centerX(), town.surface() + 70, town.bounds().minZ() - 10));
			for (int i = 0; i < 120 && game.getServer().computeOnServer(_ -> TownBuilder.isWorking()); i++) {
				context.waitTicks(20);
			}
			if (game.getServer().computeOnServer(_ -> TownBuilder.isWorking())) {
				problems.add(entry.getKey() + " was not finished");
			}
			context.runOnClient(client -> client.options.renderDistance().set(12));
			context.waitTicks(200);
			context.takeScreenshot("towns_" + entry.getKey().getPath());
			try {
				verify(context, game, town);
			} catch (AssertionError | RuntimeException e) {
				problems.add(entry.getKey() + ": " + e.getMessage());
			}
			game.getServer().runCommand("kill @e[type=!player]");
			check(game.getServer().computeOnServer(server -> player(server).isAlive()), "The player died in " + entry.getKey());
		}
		problems.forEach(problem -> System.out.println("[town] PROBLEM " + problem));
		System.out.println("[town] TOWNS " + number + " built, " + problems.size() + " problems");
		check(number == KINDS && problems.isEmpty(), "Towns: " + problems);
	}

	private static void look(ClientGameTestContext context, TestSingleplayerContext game, Town town, String name) {
		BoundingBox box = town.bounds();
		BlockPos center = town.center();
		game.getServer().runCommand("time set noon");
		context.runOnClient(client -> client.options.renderDistance().set(14));
		game.getServer().runCommand("tp @a %d %d %d 0 50".formatted(center.getX(), town.surface() + 90, box.minZ() - 10));
		context.waitTicks(400);
		context.takeScreenshot(name + "_above");
		game.getServer().runCommand("tp @a %d %d %d 0 15".formatted(center.getX(), town.surface() + 8, center.getZ() - 40));
		context.waitTicks(60);
		context.takeScreenshot(name + "_street");
		game.getServer().runCommand("tp @a %d %d %d 0 20".formatted(center.getX(), town.surface() + 25, box.minZ() - 45));
		context.waitTicks(60);
		context.takeScreenshot(name + "_gate");
		game.getServer().runCommand("tp @a %d %d %d 0 0".formatted(center.getX(), town.surface() + 20, box.maxZ() - 40));
		context.waitTicks(60);
		context.takeScreenshot(name + "_south");
		game.getServer().runCommand("tp @a %d %d %d 180 30".formatted(center.getX(), town.surface() + 60, box.maxZ() + 90));
		context.waitTicks(200);
		context.takeScreenshot(name + "_outside");
	}

	/** Compares what stands there with the plan. */
	private static void verify(ClientGameTestContext context, TestSingleplayerContext game, Town town) {
		// The people come out of spawners when somebody who isn't only watching is near.
		game.getServer().runCommand("tp @a %d %d %d 0 15".formatted(town.centerX(), town.surface() + 1, town.centerZ()));
		game.getServer().runCommand("gamemode survival @a");
		game.getServer().runCommand("effect give @a minecraft:resistance infinite 5 true");
		context.waitTicks(400);
		context.takeScreenshot("town_people");
		String result = game.getServer().computeOnServer(server -> compare(server, town));
		context.runOnClient(client -> client.options.renderDistance().set(5));
		System.out.println("[town] " + result);
	}

	private static String compare(MinecraftServer server, Town town) {
		ServerLevel level = server.overworld();
		TownTemplate template = TownLibrary.get(town.id());
		List<StructureMap.Placed> buildings = TownPlanner.buildings(town, template);
		int right = 0;
		int all = 0;
		for (StructureMap.Placed building : buildings) {
			StructureData data = StructureLibrary.get(building.id());
			StructurePlacer placer = new StructurePlacer(data, building.origin(), building.rotation());
			BoundingBox box = building.bounds();
			for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
				BlockState expected = placer.stateAt(pos);
				if (!expected.isAir() && pos.getY() >= level.getMinY()) {
					all++;
					right += level.getBlockState(pos).is(expected.getBlock()) ? 1 : 0;
				}
			}
		}
		Set<Block> roadBlocks = new HashSet<>();
		template.roads().forEach(state -> roadBlocks.add(state.getBlock()));
		int road = 0;
		int allRoad = 0;
		for (TownPlanner.Area area : TownPlanner.roads(town, template)) {
			for (int x = area.minX(); x <= area.maxX(); x++) {
				for (int z = area.minZ(); z <= area.maxZ(); z++) {
					int roadX = x;
					int roadZ = z;
					// The gates stand on the main streets.
					if (buildings.stream().anyMatch(building -> building.bounds().isInside(roadX, building.bounds().minY(), roadZ))) {
						continue;
					}
					allRoad++;
					road += roadBlocks.contains(level.getBlockState(new BlockPos(x, town.surface(), z)).getBlock()) ? 1 : 0;
				}
			}
		}
		int floating = 0;
		// The branches of the trees around the town do reach into it.
		BoundingBox land = town.bounds().inflatedBy(-6, 0, -6);
		for (int x = land.minX(); x <= land.maxX(); x++) {
			for (int z = land.minZ(); z <= land.maxZ(); z++) {
				BlockPos column = new BlockPos(x, town.surface(), z);
				if (buildings.stream().noneMatch(building -> building.bounds().isInside(column.getX(), building.bounds().minY(), column.getZ()))) {
					BlockPos highest = column.atY(level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1);
					if (highest.getY() > town.surface() + 2) {
						floating++;
						if (floating < 20) {
							System.out.println("[town] over the ground: " + highest.toShortString() + " " + level.getBlockState(highest));
						}
					}
				}
			}
		}
		int people = level.getEntitiesOfClass(FactionNpc.class, AABB.of(town.bounds())).size();
		boolean safe = !SpawnPlacements.checkSpawnRules(EntityTypes.ZOMBIE, level, EntitySpawnReason.NATURAL, town.center().above(), level.getRandom());
		String biome = level.getBiome(town.center()).getRegisteredName();
		String result = town + " with " + buildings.size() + " buildings has " + right + " of " + all + " blocks, " + road + " of " + allRoad + " road, " + people + " people, " + floating + " floating, biome " + biome + ", safe " + safe;
		check(right > all * 0.9, "The buildings are not complete: " + result);
		check(allRoad > 0 && road > allRoad * 0.99, "The roads are not complete: " + result);
		check(floating < 5, "Something floats over the town: " + result);
		check(people > 0, "Nobody lives there: " + result);
		check(!template.selection().peaceful() || safe, "Monsters appear: " + result);
		return result;
	}

	/** Without what happens to the buildings later, like being conquered. */
	private static List<String> places(StructureMap map, Town town) {
		return map.buildingsOf(town).stream().map(building -> building.id() + " " + building.origin() + " " + building.rotation() + " " + building.bounds()).toList();
	}

	/** Looks for a town in a normal world. */
	static void testWorld(ClientGameTestContext context) {
		if (!SmokeTest.shouldRun("townworld")) {
			return;
		}
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).create()) {
			game.getServer().runCommand("gamemode spectator @a");
			Town town = null;
			long start = System.currentTimeMillis();
			int territories = 0;
			for (int ring = 1; ring < 12 && town == null; ring++) {
				for (int side = -ring; side < ring && town == null; side++) {
					int[][] places = {{side, -ring}, {ring, side}, {-side, ring}, {-ring, -side}};
					town = game.getServer().computeOnServer(server -> {
						for (int[] place : places) {
							// Planning is all that this needs.
							server.overworld().getChunk(place[0] * 32 + 16, place[1] * 32 + 16, ChunkStatus.STRUCTURE_STARTS);
						}
						return StructureMap.get(server.overworld()).towns().stream().findFirst().orElse(null);
					});
					territories += places.length;
				}
			}
			long time = System.currentTimeMillis() - start;
			System.out.println("[town] " + territories + " territories in " + time + " ms, found " + town);
			check(town != null, "No town in " + territories + " territories");
			look(context, game, town, "town_world");
			verify(context, game, town);
			Town found = town;
			game.getServer().runOnServer(server -> {
				StructureMap map = StructureMap.get(server.overworld());
				StructureMap loaded = StructureMap.CODEC.parse(NbtOps.INSTANCE, StructureMap.CODEC.encodeStart(NbtOps.INSTANCE, map).getOrThrow()).getOrThrow();
				check(loaded.towns().equals(map.towns()), "The towns are not saved");
				check(!map.buildingsOf(found).isEmpty() && places(loaded, found).equals(places(map, found)), "The buildings of the town are not saved in order");
			});
		}
	}
}
