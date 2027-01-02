package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.client.core.gui.components.ActionList;
import io.github.steaf23.ancientwarfare.client.core.research.ResearchQueueScreen;
import io.github.steaf23.ancientwarfare.client.core.research.ResearchStationScreen;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.crafting.EngineeringStationBlockEntity;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.research.PlayerResearch;
import io.github.steaf23.ancientwarfare.core.research.ResearchData;
import io.github.steaf23.ancientwarfare.core.research.ResearchGoal;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationBlock;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationBlockEntity;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationMenu;
import io.github.steaf23.ancientwarfare.core.work.HammerItem;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

import java.util.List;

/**
 * Opens a world, places every block of the mod, spawns its npcs and takes screenshots.
 */
public class SmokeTest implements FabricClientGameTest {

	/** The parts to run, separated by commas, or nothing to run everything. */
	private static final String ONLY = System.getenv().getOrDefault("AW_TESTS", "");

	private static final java.util.Set<String> ASKED = new java.util.HashSet<>();

	static boolean shouldRun(String name) {
		boolean run = ONLY.isEmpty() || List.of(ONLY.split(",")).contains(name);
		if (run && ASKED.add(name)) {
			System.out.println("PART " + name);
		}
		return run;
	}

	/** A part that nobody asked for did not run, even when nothing failed. */
	private static void checkParts() {
		List<String> missing = ONLY.isEmpty() ? List.of() : java.util.Arrays.stream(ONLY.split(",")).filter(name -> !ASKED.contains(name) && !name.equals("server") && !name.equals("gallery")).toList();
		check(missing.isEmpty(), "These parts did not run: " + missing);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof PlayerOwnedNpc || entity instanceof ServerPlayer) {
				System.out.println("DEATH " + source.getLocalizedDeathMessage(entity).getString() + " (" + source.type().msgId() + ") at " + entity.blockPosition() + ", time " + entity.level().getGameTime());
			}
		});
		List<Identifier> blocks = BuiltInRegistries.BLOCK.keySet().stream()
				.filter(id -> id.getNamespace().equals(AncientWarfare.MOD_ID))
				.sorted()
				.toList();

		String port = System.getenv("AW_JOIN");
		if (port != null) {
			JoinTest.run(context, port);
			return;
		}
		String language = System.getenv("AW_LANG");
		if (language != null) {
			var reload = context.computeOnClient(client -> {
				client.options.languageCode = language;
				client.getLanguageManager().setSelected(language);
				return client.reloadResourcePacks();
			});
			context.waitFor(_ -> reload.isDone(), 1200);
			context.waitTicks(20);
		}
		context.takeScreenshot("title");
		if (ONLY.equals("photos")) {
			PhotoTest.run(context);
			return;
		}
		if (!ONLY.isEmpty() && !shouldRun("blocks")) {
			try (TestSingleplayerContext game = context.worldBuilder().create()) {
				BlockPos origin = game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
				if (ONLY.contains("gallery")) {
					// Big screenshots, without the hotbar and the chat.
					context.getInput().resizeWindow(1920, 1080);
					context.runOnClient(client -> client.gui.hud.toggle());
				}
				CreativeTest.run(context, game);
				new ClickTest(context, game, origin.offset(-60, -1, 0)).run();
				new EverythingTest(context, game, origin.offset(-60, -1, 60)).run();
				new FactionTest(context, game, origin.offset(-60, -1, 160)).run();
				new OwnedTest(context, game, origin.offset(-60, -1, 260)).run();
				new SpawnerTest(context, game, origin.offset(-60, -1, 360)).run();
				new CommandTest(context, game, origin.offset(-60, -1, 420)).run();
				new LootTest(context, game, origin.offset(-60, -1, 480)).run();
				new DetailTest(context, game, origin.offset(-60, -1, 600)).run();
				new LimitsTest(context, game, origin.offset(-60, -1, 700)).run();
				new ConfigTest(context, game, origin.offset(-60, -1, 540)).run();
				new NpcTest(context, game, origin.offset(0, -1, 40)).fights();
				new NpcJobTest(context, game, origin.offset(40, -1, 0)).run();
				new AutomationTest(context, game, origin.offset(80, -1, 0)).run();
				new StructureTest(context, game, origin.offset(140, -1, 0)).run();
				new EditorTest(context, game, origin.offset(190, -1, 0)).run();
				new VehicleTest(context, game, origin.offset(240, -1, 0)).run();
				new TownTest(context, game, origin.offset(600, -1, 0)).run();
			}
			StructureTest.testWorld(context);
			TownTest.testWorld(context);
			ReopenTest.run(context);
			ConfigTest.testLand(context);
			checkParts();
			return;
		}
		TestWorldSave save;
		UUID worker;
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			save = game.getWorldSave();
			BlockPos origin = game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
			game.getServer().runCommand("gamemode creative @a");

			for (int i = 0; i < blocks.size(); i++) {
				BlockPos pos = origin.offset(i % 24 * 2 - 24, 0, 8 + i / 24 * 3);
				Identifier id = blocks.get(i);
				game.getServer().runCommand("setblock %d %d %d %s".formatted(pos.getX(), pos.getY(), pos.getZ(), id));
				game.getServer().runOnServer(server -> {
					ServerLevel level = server.overworld();
					Identifier placed = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
					if (!placed.equals(id)) {
						throw new AssertionError("Expected " + id + " at " + pos + " but found " + placed);
					}
				});
			}
			game.getServer().runCommand("summon ancientwarfare:player_owned_npc %d %d %d".formatted(origin.getX() - 2, origin.getY(), origin.getZ() + 5));
			game.getServer().runCommand("summon ancientwarfare:faction_npc %d %d %d".formatted(origin.getX() + 2, origin.getY(), origin.getZ() + 5));
			game.getServer().runCommand("tp @a %d %d %d 0 15".formatted(origin.getX(), origin.getY() + 1, origin.getZ() - 3));

			context.waitTicks(100);
			context.takeScreenshot("blocks_and_npcs");
			game.getServer().runOnServer(server -> {
				for (String npc : List.of("player_owned_npc", "faction_npc")) {
					Identifier id = AncientWarfare.id(npc);
					boolean found = false;
					for (Entity entity : server.overworld().getAllEntities()) {
						found |= BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).equals(id);
					}
					check(found, npc + " was not spawned");
				}
			});

			// Otherwise the npcs of the other tests would use these blocks.
			game.getServer().runCommand("fill %d %d %d %d %d %d air".formatted(origin.getX() - 26, origin.getY(), origin.getZ() + 6, origin.getX() + 26, origin.getY() + 4, origin.getZ() + 22));
			CreativeTest.run(context, game);
			testStations(context, game, origin.offset(0, 0, -6));
			testTools(game, origin.offset(6, 0, -6));
			testNotes(game);
			testQueueAndAdjacentInventory(context, game, origin.offset(-6, 0, -6));
			new NpcJobTest(context, game, origin.offset(40, -1, 0)).run();
			new AutomationTest(context, game, origin.offset(80, -1, 0)).run();
			new StructureTest(context, game, origin.offset(140, -1, 0)).run();
			new EditorTest(context, game, origin.offset(190, -1, 0)).run();
			new VehicleTest(context, game, origin.offset(240, -1, 0)).run();
			new TownTest(context, game, origin.offset(600, -1, 0)).run();
			worker = new NpcTest(context, game, origin.offset(0, -1, 40)).run();
		}
		try (TestSingleplayerContext game = save.open()) {
			game.getServer().runOnServer(server -> {
				PlayerResearch research = ResearchData.get(server).of(player(server).getUUID());
				check(research.completed().size() == 5, "The research was not saved: " + research);
			});
			context.waitTicks(20);
			game.getServer().runOnServer(server -> {
				PlayerOwnedNpc npc = NpcTest.find(server, worker);
				check(npc.getOwner() == player(server) && npc.getHome().exists() && npc.getLevel() > 0 && npc.getJobName().equals("researcher"), "The worker was not saved");
				check(npc.getOrderStack().has(AWComponents.WORK_ORDER) && npc.getUpkeepPos() != null, "The orders of the worker were not saved");
			});
		}
	}

	/** Researches invention and engineering in a research station, and uses them to craft a hammer in an engineering station. */
	private void testStations(ClientGameTestContext context, TestSingleplayerContext game, BlockPos pos) {
		Identifier invention = AncientWarfare.id("invention");
		Identifier engineering = AncientWarfare.id("engineering");
		BlockPos craftPos = pos.east(2);

		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			Registry<ResearchGoal> goals = ResearchGoal.registry(level.registryAccess());
			check(goals.size() == 30, "Expected 30 research goals, found " + goals.size());
			long recipes = server.getRecipeManager().getRecipes().stream().filter(r -> r.id().identifier().getNamespace().equals(AncientWarfare.MOD_ID)).count();
			check(recipes == 303, "Expected 303 recipes, found " + recipes);

			level.setBlockAndUpdate(pos, AWBlocks.RESEARCH_STATION.defaultBlockState());
			level.setBlockAndUpdate(craftPos, AWBlocks.ENGINEERING_STATION.defaultBlockState());
			ResearchStationBlockEntity station = (ResearchStationBlockEntity) level.getBlockEntity(pos);
			station.setItem(0, book(player));
			// What invention costs, the resources for engineering are missing on purpose.
			station.setItem(1, new ItemStack(Items.STICK, 12));
			station.setItem(2, new ItemStack(Items.STRING, 3));
			station.setItem(3, new ItemStack(Items.CHARCOAL, 4));
			station.setItem(4, new ItemStack(Items.TORCH, 5));

			ResearchData data = ResearchData.get(server);
			check(!data.of(player.getUUID()).canQueue(engineering, goals), "Engineering can be queued without invention");
			data.update(player.getUUID(), r -> r.enqueue(invention, goals).enqueue(engineering, goals));
			check(data.of(player.getUUID()).queue().size() == 2, "Invention and engineering were not queued");
			check(data.of(player.getUUID()).dequeue(invention, goals).queue().isEmpty(), "Engineering stays queued without invention");
			player.openMenu(station);
		});
		context.waitTicks(100);
		context.takeScreenshot("research_station");
		context.waitTicks(200);
		context.takeScreenshot("research_station_needs");
		game.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			PlayerResearch research = ResearchData.get(server).of(player.getUUID());
			check(research.hasCompleted(invention), "Invention was not researched: " + research);
			check(research.current().isEmpty() && research.queue().equals(List.of(engineering)), "Engineering started without resources: " + research);
			ResearchStationBlockEntity station = (ResearchStationBlockEntity) server.overworld().getBlockEntity(pos);
			check(station.getItem(1).isEmpty() && station.getItem(4).getCount() == 1, "The wrong resources were taken");
			player.closeContainer();

			EngineeringStationBlockEntity crafting = (EngineeringStationBlockEntity) server.overworld().getBlockEntity(craftPos);
			crafting.setItem(EngineeringStationBlockEntity.BOOK_SLOT, book(player));
			for (int slot : new int[]{0, 2}) {
				crafting.setItem(slot, new ItemStack(Items.IRON_INGOT));
			}
			for (int slot : new int[]{1, 4, 7}) {
				crafting.setItem(slot, new ItemStack(Items.STICK));
			}
			// Enough for one more hammer.
			crafting.setItem(EngineeringStationBlockEntity.FIRST_STORAGE_SLOT, new ItemStack(Items.IRON_INGOT, 2));
			crafting.setItem(EngineeringStationBlockEntity.FIRST_STORAGE_SLOT + 1, new ItemStack(Items.STICK, 3));
			check(crafting.findOptions(server.overworld()).all().isEmpty(), "A hammer can be made without research");
			ResearchData.get(server).update(player.getUUID(), r -> r.learn(engineering));
			player.openMenu(crafting);
		});
		context.waitTicks(20);
		context.takeScreenshot("engineering_station");
		game.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.containerMenu.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
			int hammers = player.getInventory().countItem(AWItems.IRON_HAMMER);
			check(hammers == 2, "Expected 2 iron hammers, found " + hammers);
			Container crafting = (Container) server.overworld().getBlockEntity(craftPos);
			check(crafting.countItem(Items.IRON_INGOT) == 0 && crafting.countItem(Items.STICK) == 0, "The hammers were not paid for");
			player.closeContainer();
			player.setItemInHand(InteractionHand.MAIN_HAND, book(player));
			player.getMainHandItem().use(server.overworld(), player, InteractionHand.MAIN_HAND);
		});
		context.waitTicks(20);
		context.takeScreenshot("research_book");
	}

	/** Uses the hammer and the quill on a research station, the way the server does when a player clicks. */
	private void testTools(TestSingleplayerContext game, BlockPos pos) {
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			player.closeContainer();
			player.setGameMode(GameType.SURVIVAL);
			level.setBlockAndUpdate(pos, AWBlocks.RESEARCH_STATION.defaultBlockState());
			ResearchStationBlockEntity station = (ResearchStationBlockEntity) level.getBlockEntity(pos);

			ItemStack hammer = new ItemStack(AWItems.IRON_HAMMER);
			useOn(player, hammer, pos);
			check(level.getBlockState(pos).getValue(ResearchStationBlock.FACING) == Direction.EAST, "The hammer did not rotate the station");
			check(level.getBlockEntity(pos) == station, "Rotating replaced the block entity");

			BlockPos bed = pos.south(3);
			level.setBlockAndUpdate(bed, BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("red_bed")).defaultBlockState());
			BlockState bedState = level.getBlockState(bed);
			useOn(player, hammer, bed);
			check(level.getBlockState(bed).equals(bedState), "The hammer rotated half a bed");

			int before = station.getStatus().energy();
			player.setShiftKeyDown(true);
			player.gameMode.useItem(player, level, hammer, InteractionHand.MAIN_HAND);
			player.setShiftKeyDown(false);
			check(HammerItem.isInWorkMode(hammer), "The hammer did not switch to work mode");
			useOn(player, hammer, pos);
			check(station.getStatus().energy() == before + 50, "The hammer did not give energy");
			check(level.getBlockState(pos).getValue(ResearchStationBlock.FACING) == Direction.EAST, "The hammer rotates in work mode");

			ItemStack quill = new ItemStack(AWItems.IRON_QUILL);
			useOn(player, quill, pos);
			check(station.getStatus().energy() == before + 100, "The quill did not give energy");
			check(quill.getDamageValue() == 1, "The quill was not damaged");
			check(player.containerMenu == player.inventoryMenu, "Using a tool opened the screen of the station");
			useOn(player, quill, pos.below());
			check(quill.getDamageValue() == 1, "The quill was used on dirt");
		});
	}

	/** Learns agriculture from a note, and uses more of them to help with another goal. */
	private void testNotes(TestSingleplayerContext game) {
		Identifier agriculture = AncientWarfare.id("agriculture");
		game.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			ServerLevel level = server.overworld();
			ResearchData data = ResearchData.get(server);
			Registry<ResearchGoal> goals = ResearchGoal.registry(level.registryAccess());
			ItemStack notes = new ItemStack(AWItems.RESEARCH_NOTE, 3);
			notes.set(AWComponents.RESEARCH, agriculture);
			player.setItemInHand(InteractionHand.MAIN_HAND, notes);

			player.gameMode.useItem(player, level, notes, InteractionHand.MAIN_HAND);
			check(data.of(player.getUUID()).hasCompleted(agriculture), "The note did not teach agriculture");
			check(notes.getCount() == 2, "The note was not used up");
			data.update(player.getUUID(), r -> r.dequeue(AncientWarfare.id("engineering"), goals));

			player.gameMode.useItem(player, level, notes, InteractionHand.MAIN_HAND);
			check(notes.getCount() == 2, "A note that does nothing was used up");

			data.update(player.getUUID(), r -> r.enqueue(AncientWarfare.id("leadership"), goals).startNext());
			player.gameMode.useItem(player, level, notes, InteractionHand.MAIN_HAND);
			check(data.of(player.getUUID()).progress() == 50, "The note did not add progress: " + data.of(player.getUUID()));
			check(notes.getCount() == 1, "The second note was not used up");
			// Finished here, so that the station is free for the next test.
			data.update(player.getUUID(), r -> r.learn(AncientWarfare.id("leadership")));
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		});
	}

	/** Queues a goal by clicking in the screens, and pays for it from the chest next to the station. */
	private void testQueueAndAdjacentInventory(ClientGameTestContext context, TestSingleplayerContext game, BlockPos pos) {
		Identifier construction = AncientWarfare.id("construction");
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			level.setBlockAndUpdate(pos, AWBlocks.RESEARCH_STATION.defaultBlockState());
			level.setBlockAndUpdate(pos.north(), Blocks.CHEST.defaultBlockState());
			Container chest = (Container) level.getBlockEntity(pos.north());
			chest.setItem(0, new ItemStack(Items.IRON_PICKAXE));
			chest.setItem(5, new ItemStack(Items.STRING, 4));
			chest.setItem(9, new ItemStack(Items.STICK, 13));
			chest.setItem(26, new ItemStack(Items.IRON_INGOT, 4));
			ResearchStationBlockEntity station = (ResearchStationBlockEntity) level.getBlockEntity(pos);
			station.setItem(0, book(player));
			player.openMenu(station);
		});
		context.waitForScreen(ResearchStationScreen.class);
		context.waitTicks(5);
		context.clickScreenButton("gui.ancientwarfare.research.research_queue");
		context.waitForScreen(ResearchQueueScreen.class);
		context.waitTicks(5);

		clickLine(context, construction);
		context.waitTicks(10);
		context.takeScreenshot("research_queue");
		game.getServer().runOnServer(server -> check(research(server).queue().equals(List.of(construction)), "Clicking did not queue construction: " + research(server)));
		clickLine(context, construction);
		context.waitTicks(10);
		game.getServer().runOnServer(server -> check(research(server).queue().isEmpty(), "Clicking did not remove construction from the queue"));
		clickLine(context, construction);
		context.waitTicks(60);
		game.getServer().runOnServer(server -> check(research(server).queue().size() == 1, "The chest was used while that is turned off"));

		context.clickScreenButton("gui.done");
		context.waitForScreen(ResearchStationScreen.class);
		// The default direction is north, where the chest is.
		context.runOnClient(client -> client.gameMode.handleInventoryButtonClick(client.player.containerMenu.containerId, ResearchStationMenu.BUTTON_USE_ADJACENT));
		context.waitTicks(260);
		context.takeScreenshot("adjacent_inventory");
		game.getServer().runOnServer(server -> {
			check(research(server).hasCompleted(construction), "Construction was not researched: " + research(server));
			Container chest = (Container) server.overworld().getBlockEntity(pos.north());
			check(chest.countItem(Items.STICK) == 1 && chest.countItem(Items.IRON_PICKAXE) == 0 && chest.countItem(Items.STRING) == 0 && chest.countItem(Items.IRON_INGOT) == 0, "The chest did not pay the right amount");
			player(server).closeContainer();
		});
		context.waitTicks(5);
	}

	private static void clickLine(ClientGameTestContext context, Identifier goal) {
		double[] position = context.computeOnClient(client -> {
			String name = ResearchGoal.name(goal).getString();
			for (GuiEventListener widget : client.gui.screen().children()) {
				if (widget instanceof ActionList list) {
					for (ActionList.Line line : list.children()) {
						if (line.getNarration().getString().equals(name)) {
							double scale = client.getWindow().getGuiScale();
							return new double[]{(line.getContentX() + 5) * scale, (line.getContentY() + 4) * scale};
						}
					}
				}
			}
			throw new AssertionError(name + " is not on the screen");
		});
		context.getInput().setCursorPos(position[0], position[1]);
		context.waitTick();
		context.getInput().pressMouse(1);
	}

	static void useOn(ServerPlayer player, ItemStack stack, BlockPos pos) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.gameMode.useItemOn(player, player.level(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static PlayerResearch research(MinecraftServer server) {
		return ResearchData.get(server).of(player(server).getUUID());
	}

	private static ItemStack book(ServerPlayer player) {
		ItemStack book = new ItemStack(AWItems.RESEARCH_BOOK);
		book.set(AWComponents.RESEARCHER, player.nameAndId());
		return book;
	}

	static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
