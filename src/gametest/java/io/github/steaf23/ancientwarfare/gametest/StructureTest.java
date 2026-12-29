package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.client.structure.builder.DraftingStationScreen;
import io.github.steaf23.ancientwarfare.client.structure.builder.SaveScanScreen;
import io.github.steaf23.ancientwarfare.client.structure.builder.SelectStructureScreen;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.structure.builder.BuildMaterials;
import io.github.steaf23.ancientwarfare.structure.builder.DraftingStationBlockEntity;
import io.github.steaf23.ancientwarfare.structure.builder.StructureBuilderBlockEntity;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePlan;
import io.github.steaf23.ancientwarfare.structure.gate.GateEntity;
import io.github.steaf23.ancientwarfare.structure.gate.GateType;
import io.github.steaf23.ancientwarfare.structure.level.StructureMap;
import io.github.steaf23.ancientwarfare.structure.protection.ProtectionFlagBlockEntity;
import io.github.steaf23.ancientwarfare.structure.scanner.ScanSettings;
import io.github.steaf23.ancientwarfare.structure.scanner.StructureScannerItem;
import io.github.steaf23.ancientwarfare.structure.template.StructureData;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import io.github.steaf23.ancientwarfare.structure.template.StructurePlacer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.useOn;

/** Tests what builds, saves and protects structures. */
class StructureTest {
	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	/** The block that everything stands on. */
	private final BlockPos ground;

	StructureTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
	}

	void run() {
		step("structures", this::testLibrary);
		step("gates", this::testGates);
		step("scanner", this::testScannerAndBuilder);
		step("flag", this::testFlag);
	}

	private void step(String name, Runnable test) {
		if (SmokeTest.shouldRun(name)) {
			game.getServer().runCommand("fill %d %d %d %d %d %d air".formatted(ground.getX() - 24, ground.getY() + 1, ground.getZ() - 4, ground.getX() + 24, ground.getY() + 12, ground.getZ() + 28));
			game.getServer().runCommand("kill @e[type=!player]");
			look(0, 8, -9, 0, 30);
			test.run();
		}
	}

	private void look(int x, int y, int z, int yaw, int pitch) {
		look(ground.offset(x, y, z), yaw, pitch);
	}

	private void look(BlockPos pos, int yaw, int pitch) {
		game.getServer().runCommand("gamemode creative @a");
		game.getServer().runCommand("tp @a %d %d %d %d %d".formatted(pos.getX(), pos.getY(), pos.getZ(), yaw, pitch));
		game.getServer().runOnServer(server -> {
			player(server).getAbilities().flying = true;
			player(server).onUpdateAbilities();
		});
		context.waitTicks(20);
	}

	/** Every structure can be read, and one of them is built in each direction. */
	private void testLibrary() {
		game.getServer().runOnServer(server -> {
			check(StructureLibrary.all().size() == 1471, "Expected 1471 structures, found " + StructureLibrary.all().size());
			List<String> missing = new ArrayList<>();
			for (StructureHeader header : StructureLibrary.all()) {
				StructureData data = StructureLibrary.get(header.id());
				check(data != null, header.id() + " can't be read");
				for (StructureData.Entry entry : data.palette()) {
					if (entry.data() != null) {
						entry.data().getString("LootTable").ifPresent(table -> {
							var key = ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(table));
							if (server.reloadableRegistries().getLootTable(key) == LootTable.EMPTY && !missing.contains(table)) {
								missing.add(table);
							}
						});
					}
				}
			}
			check(missing.isEmpty(), "Structures use loot tables that don't exist: " + missing);
		});
		// Far away from the other tests, they are big.
		BlockPos far = ground.offset(0, 30, 400);
		look(far.offset(0, 50, -60), 0, 40);
		context.waitTicks(100);
		List<Direction> directions = List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			List<StructureHeader> found = StructureLibrary.all().stream()
					.filter(header -> header.rules().selection().survival() && Math.max(header.size().getX(), header.size().getZ()) <= 24 && header.size().getX() >= 14 && header.size().getY() >= 12)
					.limit(4).toList();
			check(found.size() == 4, "There are no structures of the right size");
			for (int i = 0; i < 4; i++) {
				StructureHeader header = found.get(i);
				BlockPos origin = far.offset(i * 40 - 60, 0, 0);
				server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
						"awstructure build %s %d %d %d %s".formatted(header.id(), origin.getX(), origin.getY(), origin.getZ(), directions.get(i).getSerializedName()));
				StructurePlacer placer = new StructurePlacer(StructureLibrary.get(header.id()), origin, StructurePlan.rotation(directions.get(i)));
				BoundingBox box = placer.bounds();
				int wrong = 0;
				for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
					if (!placer.stateAt(pos).isAir() && !level.getBlockState(pos).is(placer.stateAt(pos).getBlock())) {
						wrong++;
					}
				}
				check(wrong == 0, wrong + " blocks of " + header.id() + " are not there");
				check(StructureMap.get(level).structureAt(origin) != null || !box.isInside(origin), header.id() + " is not on the map");
			}
		});
		context.waitTicks(100);
		context.takeScreenshot("structures");
	}

	private void testGates() {
		GateType[] types = GateType.values();
		look(0, 5, -8, 0, 20);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			for (int i = 0; i < types.length; i++) {
				BlockPos first = ground.offset(i * 6 - 19, 1, 0);
				ItemStack stack = new ItemStack(AWItems.GATES.get(types[i]));
				stack.set(AWComponents.SELECTED_CORNERS, List.of(first, first.offset(3, 3, 0)));
				player.setPos(first.getX() + 1, first.getY() + 1, first.getZ() - 4);
				player.setYRot(0);
				player.setItemInHand(InteractionHand.MAIN_HAND, stack);
				player.gameMode.useItem(player, level, stack, InteractionHand.MAIN_HAND);
				check(GateEntity.at(level, first) != null, "The gate " + types[i] + " was not built");
			}
		});
		look(0, 5, -8, 0, 20);
		context.waitTicks(30);
		game.getServer().runOnServer(server -> {
			for (int i = 0; i < types.length; i++) {
				BlockPos first = ground.offset(i * 6 - 19, 1, 0);
				check(server.overworld().getBlockState(first.above()).is(AWBlocks.GATE_PROXY) && !server.overworld().getBlockState(first.above()).getCollisionShape(server.overworld(), first.above()).isEmpty(),
						"The closed gate " + types[i] + " lets everyone through");
			}
		});
		context.takeScreenshot("gates_closed");
		game.getServer().runOnServer(server -> {
			for (int i = 0; i < types.length; i++) {
				GateEntity.at(server.overworld(), ground.offset(i * 6 - 19, 1, 0)).activate(server.overworld());
			}
		});
		context.waitTicks(60);
		context.takeScreenshot("gates_half_open");
		context.waitTicks(200);
		game.getServer().runOnServer(server -> {
			for (int i = 0; i < types.length; i++) {
				BlockPos inside = ground.offset(i * 6 - 18, 2, 0);
				check(server.overworld().getBlockState(inside).getCollisionShape(server.overworld(), inside).isEmpty(), "The open gate " + types[i] + " still blocks the way");
			}
		});
		context.takeScreenshot("gates_open");
	}

	/** Something small, where it is easy to see if it was turned. */
	private static void placeHut(ServerLevel level, BlockPos corner) {
		for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(4, 0, 2))) {
			level.setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState());
		}
		level.setBlockAndUpdate(corner.offset(0, 1, 0), Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
		level.setBlockAndUpdate(corner.offset(1, 1, 1), Blocks.GOLD_BLOCK.defaultBlockState());
		level.setBlockAndUpdate(corner.offset(1, 1, 0), Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.NORTH));
		level.setBlockAndUpdate(corner.offset(3, 1, 1), Blocks.CHEST.defaultBlockState());
		level.setBlockAndUpdate(corner.offset(4, 1, 1), AWBlocks.TOWN_HALL.defaultBlockState());
		level.setBlockAndUpdate(corner.offset(4, 1, 2), Blocks.DIRT.defaultBlockState());
	}

	private void testScannerAndBuilder() {
		Identifier id = StructureLibrary.scannedId("Test hut");
		BlockPos corner = ground.offset(-10, 1, 4);
		look(corner.offset(2, 2, -3).subtract(ground).getX(), 2, 1, 0, 30);
		game.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			placeHut(server.overworld(), corner);
			ItemStack scanner = new ItemStack(AWItems.STRUCTURE_SCANNER);
			useOn(player, scanner, corner);
			useOn(player, scanner, corner.offset(4, 1, 2));
			useOn(player, scanner, corner.offset(2, -1, -1));
			check(scanner.has(AWComponents.MARKED_PLACE), "The scanner did not remember the three places");
			player.gameMode.useItem(player, player.level(), scanner, InteractionHand.MAIN_HAND);
		});
		context.waitForScreen(SaveScanScreen.class);
		context.takeScreenshot("scanner");
		context.runOnClient(client -> client.gui.screen().onClose());
		BlockPos copy = ground.offset(2, 1, 4);
		game.getServer().runOnServer(server -> {
			StructureScannerItem.save(player(server), ScanSettings.of("Test hut", true));
			StructureHeader header = StructureLibrary.header(id);
			check(header != null, "The structure was not saved");
			server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "awstructure build %s %d %d %d south".formatted(id, copy.getX(), copy.getY(), copy.getZ()));
			checkHut(server.overworld(), copy.offset(-2, 0, 1), true);
			server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "awstructure build %s %d %d %d north".formatted(id, copy.getX() + 8, copy.getY(), copy.getZ() + 6));
			BlockState turned = server.overworld().getBlockState(copy.offset(8 + 2, 1, 6 - 1));
			check(turned.is(Blocks.OAK_STAIRS) && turned.getValue(StairBlock.FACING) == Direction.WEST, "The structure was not turned, there is " + turned);
		});

		// The drafting station turns materials into the block that builds it.
		BlockPos station = ground.offset(-2, 1, 0);
		game.getServer().runOnServer(server -> {
			server.overworld().setBlockAndUpdate(station, AWBlocks.DRAFTING_STATION.defaultBlockState());
			player(server).openMenu((DraftingStationBlockEntity) server.overworld().getBlockEntity(station));
		});
		context.waitForScreen(DraftingStationScreen.class);
		context.runOnClient(client -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new io.github.steaf23.ancientwarfare.structure.builder.StructurePayloads.RequestList()));
		context.waitForScreen(SelectStructureScreen.class);
		context.takeScreenshot("structure_list");
		context.runOnClient(client -> {
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new io.github.steaf23.ancientwarfare.structure.builder.StructurePayloads.Choose(id));
			client.gui.screen().onClose();
		});
		context.waitTicks(10);
		context.takeScreenshot("drafting_station");
		context.runOnClient(client -> ((io.github.steaf23.ancientwarfare.structure.builder.DraftingStationMenu) client.player.containerMenu)
				.sendDataToServer(io.github.steaf23.ancientwarfare.structure.builder.DraftingStationMenu.WORK, true));
		context.waitTicks(5);
		game.getServer().runOnServer(server -> {
			DraftingStationBlockEntity drafting = (DraftingStationBlockEntity) server.overworld().getBlockEntity(station);
			check(drafting.isStarted() && drafting.getTotal() == 21, "The station needs " + drafting.getTotal() + " blocks: " + drafting.getMissing());
			int slot = 0;
			for (BuildMaterials.Material material : drafting.getMissing()) {
				drafting.setItem(slot++, new ItemStack(material.item(), material.count()));
			}
		});
		context.waitTicks(40);
		context.runOnClient(client -> client.player.closeContainer());
		BlockPos builderPos = ground.offset(-1, 1, 14);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ItemStack builder = ((DraftingStationBlockEntity) level.getBlockEntity(station)).getItem(DraftingStationBlockEntity.OUTPUT);
			check(builder.is(AWItems.STRUCTURE_BUILDER_BLOCK) && builder.has(AWComponents.STRUCTURE_PLAN), "The drafting station made " + builder);
			level.setBlockAndUpdate(builderPos.offset(0, 0, 2), Blocks.DIRT.defaultBlockState());
			player(server).setYRot(0);
			useOn(player(server), builder.copy(), builderPos.below());
			check(level.getBlockEntity(builderPos) instanceof StructureBuilderBlockEntity, "The builder was not placed");
			for (int i = 0; i < 10; i++) {
				((StructureBuilderBlockEntity) level.getBlockEntity(builderPos)).addEnergy(50);
			}
		});
		look(0, 5, 7, 0, 30);
		context.takeScreenshot("structure_builder");
		for (int i = 0; i < 60; i++) {
			game.getServer().runOnServer(server -> {
				if (server.overworld().getBlockEntity(builderPos) instanceof StructureBuilderBlockEntity builder) {
					builder.addEnergy(50);
				}
			});
			context.waitTicks(1);
		}
		game.getServer().runOnServer(server -> {
			check(server.overworld().isEmptyBlock(builderPos), "The builder did not finish");
			checkHut(server.overworld(), builderPos.offset(-2, 0, 1), false);
		});
		context.takeScreenshot("structure_finished");
	}

	private static void checkHut(ServerLevel level, BlockPos corner, boolean south) {
		BlockState stairs = level.getBlockState(corner.offset(0, 1, 0));
		check(stairs.is(Blocks.OAK_STAIRS) && stairs.getValue(StairBlock.FACING) == Direction.EAST, "The stairs are wrong: " + stairs);
		check(level.getBlockState(corner.offset(1, 1, 1)).is(Blocks.GOLD_BLOCK), "The gold is not there");
		check(level.getBlockState(corner.offset(1, 1, 0)).is(Blocks.WALL_TORCH), "The torch is not there");
		check(level.getBlockState(corner.offset(3, 1, 1)).is(Blocks.CHEST), "The chest is not there");
		check(level.getBlockState(corner.offset(4, 1, 1)).is(AWBlocks.TOWN_HALL), "The town hall is not there");
	}

	/** Digging and opening chests doesn't work until the flag is claimed. */
	private void testFlag() {
		BlockPos flag = ground.offset(0, 1, 2);
		BlockPos chest = ground.offset(2, 1, 2);
		BlockPos wall = ground.offset(-2, 1, 2);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			BoundingBox box = BoundingBox.fromCorners(ground.offset(-6, 0, 0), ground.offset(6, 6, 8));
			StructureMap.get(level).add(new StructureMap.Placed(AncientWarfare.id("test"), ground.above(), net.minecraft.world.level.block.Rotation.NONE, box, true, false, java.util.Optional.empty()));
			level.setBlockAndUpdate(flag, AWBlocks.PROTECTION_FLAG.defaultBlockState());
			level.setBlockAndUpdate(wall, Blocks.DIRT.defaultBlockState());
			level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
			((RandomizableContainer) level.getBlockEntity(chest)).setLootTable(ResourceKey.create(Registries.LOOT_TABLE, AncientWarfare.id("chests/castle_treasury_high_value")), 1);
			net.minecraft.nbt.CompoundTag soldier = new net.minecraft.nbt.CompoundTag();
			soldier.putString("npc_data", "ancientwarfare:brigand/soldier");
			soldier.putBoolean("NoAI", true);
			level.addFreshEntity(net.minecraft.world.entity.EntityType.loadEntityRecursive(io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities.FACTION_NPC, soldier, level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE, npc -> {
				npc.snapTo(flag.getX() - 0.5, flag.getY(), flag.getZ() + 2.5, 180, 0);
				return npc;
			}));
		});
		look(0, 3, -4, 0, 25);
		game.getServer().runCommand("gamemode survival @a");
		context.waitTicks(20);
		context.takeScreenshot("protection_flag");
		float slow = context.computeOnClient(client -> client.level.getBlockState(wall).getDestroyProgress(client.player, client.level, wall));
		game.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			ServerLevel level = server.overworld();
			check(level.getBlockState(flag).getDestroyProgress(player, level, flag) == 0, "The flag can be broken");
			check(use(player, chest) == InteractionResult.FAIL, "The chest can be opened before the flag is claimed");
			use(player, flag);
			check(((ProtectionFlagBlockEntity) level.getBlockEntity(flag)).owner() == null,
					"The flag was claimed with an enemy there");
			level.getEntitiesOfClass(io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc.class, new AABB(flag).inflate(8)).forEach(npc -> npc.discard());
			use(player, flag);
			check(((ProtectionFlagBlockEntity) level.getBlockEntity(flag)).owner() != null, "The flag was not claimed");
		});
		context.waitTicks(20);
		float fast = context.computeOnClient(client -> client.level.getBlockState(wall).getDestroyProgress(client.player, client.level, wall));
		check(slow > 0 && fast > slow * 50, "Digging was not slower: " + slow + " and " + fast);
		game.getServer().runOnServer(server -> check(use(player(server), chest) != InteractionResult.FAIL, "The chest can't be opened after the flag was claimed"));
		context.waitTicks(20);
		context.takeScreenshot("treasure");
		context.runOnClient(client -> client.player.closeContainer());
	}

	private static InteractionResult use(ServerPlayer player, BlockPos pos) {
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		return player.gameMode.useItemOn(player, player.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	/** A world like the ones that people play in. */
	static void testWorld(ClientGameTestContext context) {
		if (!SmokeTest.shouldRun("world")) {
			return;
		}
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).create()) {
			game.getServer().runCommand("gamemode spectator @a");
			context.waitTicks(100);
			List<StructureMap.Placed> found = List.of();
			for (int i = 0; i < 12 && found.size() < 3; i++) {
				int distance = i * 400;
				game.getServer().runCommand("tp @a %d 150 %d".formatted(distance, distance));
				context.waitTicks(100);
				found = game.getServer().computeOnServer(server -> StructureMap.get(server.overworld()).all());
			}
			check(!found.isEmpty(), "No structure appeared in the world");
			int number = 0;
			for (StructureMap.Placed structure : found.subList(0, Math.min(4, found.size()))) {
				BoundingBox box = structure.bounds();
				BlockPos center = box.getCenter();
				int away = Math.max(box.getXSpan(), box.getZSpan()) / 2 + 20;
				game.getServer().runCommand("tp @a %d %d %d 0 35".formatted(center.getX(), box.maxY() + 15, center.getZ() - away));
				game.getServer().runCommand("time set noon");
				context.waitTicks(300);
				String result = game.getServer().computeOnServer(server -> {
					ServerLevel level = server.overworld();
					StructureData data = StructureLibrary.get(structure.id());
					StructurePlacer placer = new StructurePlacer(data, structure.origin(), structure.rotation());
					int right = 0;
					int all = 0;
					for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
						Block expected = placer.stateAt(pos).getBlock();
						if (level.isLoaded(pos) && !placer.stateAt(pos).isAir()) {
							all++;
							right += level.getBlockState(pos).is(expected) ? 1 : 0;
						}
					}
					return structure.id() + " at " + structure.origin().toShortString() + " has " + right + " of " + all + " blocks";
				});
				System.out.println("[world] " + result);
				context.takeScreenshot("world_structure_" + number++);
			}
		}
	}
}
