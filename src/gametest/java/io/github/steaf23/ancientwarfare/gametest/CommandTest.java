package io.github.steaf23.ancientwarfare.gametest;

import java.nio.file.Files;
import java.io.IOException;
import net.fabricmc.loader.api.FabricLoader;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.client.structure.gui.AdvancedSpawnerScreen;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.steaf23.ancientwarfare.client.structure.StructureBoxOverlay;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import io.github.steaf23.ancientwarfare.core.research.PlayerResearch;
import io.github.steaf23.ancientwarfare.core.research.ResearchData;
import io.github.steaf23.ancientwarfare.core.research.ResearchGoal;
import io.github.steaf23.ancientwarfare.npc.faction.FactionReputation;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePlan;
import io.github.steaf23.ancientwarfare.structure.level.StructureMap;
import io.github.steaf23.ancientwarfare.structure.scanner.ScanSettings;
import io.github.steaf23.ancientwarfare.structure.scanner.ScannerBlockEntity;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;

/** Every command, sent by the player. */
class CommandTest {
	private static final int TESTS = 15;
	private static final String NAME = "Command Test House";

	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	private final BlockPos ground;
	private final List<String> problems = new ArrayList<>();
	private int count;

	CommandTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
	}

	void run() {
		if (!SmokeTest.shouldRun("commands")) {
			return;
		}
		setOperator(true);
		game.getServer().runCommand("tp @a %d %d %d 0 30".formatted(ground.getX(), ground.getY() + 1, ground.getZ()));
		context.waitTicks(40);
		step("research add", this::testAdd);
		step("research remove", this::testRemove);
		step("research fill and clear", this::testFill);
		step("faction set, setall and get", this::testFactions);
		step("structure save", this::testSave);
		step("structure build and name", this::testBuild);
		step("structure boxes", this::testBoxes);
		step("structure nearest", this::testNearest);
		step("scanner teleport", this::testTeleport);
		step("scanners again", this::testExport);
		step("structure delete", this::testDelete);
		step("wrong names", this::testWrong);
		step("key for spawners", this::testSpawnerKey);
		step("key for work areas", this::testWorkBounds);
		step("only for operators", this::testPermission);
		setOperator(false);
		Clicks.log("commands: " + count + " of " + TESTS + " tests, " + problems.size() + " problems");
		check(problems.isEmpty() && count == TESTS, "Commands: " + String.join("\n", problems));
	}

	private void setOperator(boolean operator) {
		game.getServer().runOnServer(server -> {
			if (operator) {
				server.getPlayerList().op(player(server).nameAndId());
			} else {
				server.getPlayerList().deop(player(server).nameAndId());
			}
		});
		context.waitTicks(3);
	}

	private void step(String name, Runnable test) {
		try {
			context.runOnClient(client -> client.setScreenAndShow(null));
			context.waitTick();
			test.run();
			check(game.getServer().computeOnServer(server -> player(server).isAlive()), "The player died");
			Clicks.log("commands: " + name + " ok");
		} catch (Throwable e) {
			problems.add(name + ": " + e.getMessage());
			Clicks.log("commands: " + name + " FAILED: " + e);
		}
		count++;
	}

	/** Like typing it in the chat. */
	private void type(String command) {
		context.runOnClient(client -> client.player.connection.sendCommand(command.replace("Player0", client.player.getGameProfile().name())));
		context.waitTicks(5);
	}

	private PlayerResearch research() {
		return game.getServer().computeOnServer(server -> ResearchData.get(server).of(player(server).getUUID()));
	}

	private static Identifier id(String path) {
		return AncientWarfare.id(path);
	}

	private Identifier goalWithNeeds() {
		return game.getServer().computeOnServer(server -> ResearchGoal.registry(server.registryAccess()).entrySet().stream()
				.filter(entry -> !entry.getValue().dependencies().isEmpty()).map(entry -> entry.getKey().identifier()).sorted().findFirst().orElseThrow());
	}

	private void testAdd() {
		type("awresearch clear Player0");
		Identifier goal = goalWithNeeds();
		type("awresearch add Player0 " + goal);
		check(research().completed().equals(List.of(goal)), "Expected only " + goal + ", got " + research());
	}

	private void testRemove() {
		Identifier goal = goalWithNeeds();
		type("awresearch add Player0 " + goal);
		type("awresearch remove Player0 " + goal);
		check(!research().hasCompleted(goal), "Still knows " + goal);
		// What needs something that was forgotten can't stay in the queue.
		type("awresearch fill Player0");
		type("awresearch remove Player0 " + goal);
		Identifier need = game.getServer().computeOnServer(server -> ResearchGoal.registry(server.registryAccess()).getValue(goal).dependencies().iterator().next());
		game.getServer().runOnServer(server -> ResearchData.get(server).update(player(server).getUUID(), research -> research.enqueue(goal, ResearchGoal.registry(server.registryAccess()))));
		check(research().queue().equals(List.of(goal)), "Could not queue " + goal);
		type("awresearch remove Player0 " + need);
		check(research().queue().isEmpty(), "Still going to research " + research().queue());
	}

	private void testFill() {
		type("awresearch fill Player0");
		int goals = game.getServer().computeOnServer(server -> ResearchGoal.registry(server.registryAccess()).size());
		check(research().completed().size() == goals, "Knows " + research().completed().size() + " of " + goals);
		type("awresearch clear Player0");
		check(research().equals(PlayerResearch.EMPTY), "Still knows " + research());
	}

	private void testFactions() {
		List<Integer> before = reputations();
		type("awfaction setall Player0 37");
		List<Integer> after = reputations();
		List<Boolean> changes = AWResources.factions().stream().sorted((a, b) -> a.id().compareTo(b.id())).map(faction -> faction.reputationCanChange()).toList();
		check(changes.contains(true) && changes.contains(false), "All factions are the same");
		for (int i = 0; i < after.size(); i++) {
			check(after.get(i).equals(changes.get(i) ? Integer.valueOf(37) : before.get(i)), "Faction " + i + " has " + after.get(i));
		}
		type("awfaction set Player0 ancientwarfare:elf -20");
		check(game.getServer().computeOnServer(server -> FactionReputation.get(server).get(player(server).getUUID(), AWResources.faction(id("elf")))) == -20, "set did nothing");
		// These never change their mind.
		type("awfaction set Player0 ancientwarfare:pirate -20");
		check(game.getServer().computeOnServer(server -> FactionReputation.get(server).get(player(server).getUUID(), AWResources.faction(id("pirate")))) == -1000, "set changed the pirates");
		type("awfaction get Player0");
		type("awfaction setall Player0 0");
	}

	private List<Integer> reputations() {
		return game.getServer().computeOnServer(server -> AWResources.factions().stream().sorted((a, b) -> a.id().compareTo(b.id()))
				.map(faction -> FactionReputation.get(server).get(player(server).getUUID(), faction)).toList());
	}

	private BlockPos house() {
		return ground.offset(6, 1, 6);
	}

	private ItemStack scanner(String name) {
		ItemStack stack = new ItemStack(AWItems.STRUCTURE_SCANNER);
		stack.set(AWComponents.SELECTED_CORNERS, List.of(house(), house().offset(2, 2, 2)));
		stack.set(AWComponents.MARKED_PLACE, new StructurePlan.Place(house().offset(1, 0, -1), Direction.SOUTH));
		stack.set(AWComponents.SCAN_SETTINGS, ScanSettings.of(name, false));
		return stack;
	}

	private void hold(ItemStack stack) {
		game.getServer().runOnServer(server -> {
			player(server).setGameMode(GameType.CREATIVE);
			player(server).setItemInHand(InteractionHand.MAIN_HAND, stack);
		});
		context.waitTicks(3);
	}

	private void testSave() {
		game.getServer().runOnServer(server -> {
			for (BlockPos pos : BlockPos.betweenClosed(house(), house().offset(2, 2, 2))) {
				server.overworld().setBlockAndUpdate(pos, Blocks.GOLD_BLOCK.defaultBlockState());
			}
		});
		hold(ItemStack.EMPTY);
		type("awstructure save " + NAME);
		check(!exists(NAME), "Saved without a scanner");
		hold(scanner(""));
		type("awstructure save");
		type("awstructure save " + NAME);
		check(exists(NAME), "Not saved with the name of the command");
		hold(scanner(NAME + " 2"));
		type("awstructure save");
		check(exists(NAME + " 2"), "Not saved with the name of the scanner");
	}

	private boolean exists(String name) {
		return game.getServer().computeOnServer(_ -> StructureLibrary.header(StructureLibrary.scannedId(name)) != null);
	}

	private void testBuild() {
		BlockPos place = ground.offset(-8, 1, 6);
		type("awstructure build %s %d %d %d south".formatted(StructureLibrary.scannedId(NAME), place.getX(), place.getY(), place.getZ()));
		int gold = game.getServer().computeOnServer(server -> {
			int found = 0;
			for (BlockPos pos : BlockPos.betweenClosed(place.offset(-5, -2, -5), place.offset(5, 5, 5))) {
				found += server.overworld().getBlockState(pos).is(Blocks.GOLD_BLOCK) ? 1 : 0;
			}
			return found;
		});
		check(gold == 27, "Built " + gold + " blocks of 27");
		StructureMap.Placed structure = placed();
		check(structure != null, "The world doesn't know the structure");
		BlockPos center = structure.bounds().getCenter();
		game.getServer().runOnServer(server -> {
			BlockPos.betweenClosedStream(structure.bounds()).forEach(pos -> server.overworld().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
			player(server).teleportTo(center.getX() + 0.5, structure.bounds().minY(), center.getZ() + 0.5);
		});
		context.waitTicks(5);
		String answer = answer("awstructure name");
		check(answer.contains(StructureLibrary.scannedId(NAME).toString()), "Said " + answer);
	}

	private StructureMap.Placed placed() {
		return game.getServer().computeOnServer(server -> StructureMap.get(server.overworld()).all().stream()
				.filter(structure -> structure.id().equals(StructureLibrary.scannedId(NAME))).findFirst().orElse(null));
	}

	/** What the chat shows after a command. */
	private String answer(String command) {
		StringBuilder heard = new StringBuilder();
		game.getServer().runOnServer(server -> {
			var source = player(server).createCommandSourceStack().withSource(new net.minecraft.commands.CommandSource() {
				@Override
				public void sendSystemMessage(net.minecraft.network.chat.Component message) {
					heard.append(message.getString()).append('\n');
				}

				@Override
				public boolean acceptsSuccess() {
					return true;
				}

				@Override
				public boolean acceptsFailure() {
					return true;
				}

				@Override
				public boolean shouldInformAdmins() {
					return false;
				}
			});
			server.getCommands().performPrefixedCommand(source, command);
		});
		context.waitTicks(2);
		return heard.toString();
	}

	private void testBoxes() {
		type("awstructure showBoundingBoxes");
		context.waitTicks(5);
		StructureMap.Placed structure = placed();
		check(context.computeOnClient(_ -> StructureBoxOverlay.boxes()).contains(structure.bounds()), "The box is not shown");
		game.getServer().runCommand("tp @a %d %d %d -45 20".formatted(ground.getX() - 14, ground.getY() + 3, ground.getZ()));
		context.waitTicks(25);
		context.takeScreenshot("commands_boxes");
		game.getServer().runCommand("tp @a %d %d %d".formatted(ground.getX() + 1000, ground.getY() + 3, ground.getZ()));
		context.waitTicks(45);
		check(!context.computeOnClient(_ -> StructureBoxOverlay.boxes()).contains(structure.bounds()), "Shows a box that is 1000 blocks away");
		game.getServer().runCommand("tp @a %d %d %d -45 20".formatted(ground.getX() - 14, ground.getY() + 3, ground.getZ()));
		context.waitTicks(45);
		check(context.computeOnClient(_ -> StructureBoxOverlay.boxes()).contains(structure.bounds()), "The box didn't come back");
		type("awstructure hideBoundingBoxes");
		context.waitTicks(30);
		check(context.computeOnClient(_ -> StructureBoxOverlay.boxes()).isEmpty(), "The boxes are still shown");
	}

	private void testNearest() {
		String answer = answer("awstructure nearest");
		check(!answer.isBlank() && !answer.contains("command.ancientwarfare"), "Said " + answer);
		answer = answer("awstructure town nearest");
		check(!answer.isBlank() && !answer.contains("command.ancientwarfare"), "Said " + answer);
	}

	private BlockPos scannerBlock() {
		return ground.offset(3, 1, 12);
	}

	private void testTeleport() {
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			level.setBlockAndUpdate(scannerBlock(), AWBlocks.SCANNER.defaultBlockState());
			((ScannerBlockEntity) level.getBlockEntity(scannerBlock())).setScanner(scanner(NAME));
			player(server).teleportTo(ground.getX(), ground.getY() + 1, ground.getZ());
		});
		context.waitTicks(3);
		type("awstructure scannerTp " + NAME);
		check(game.getServer().computeOnServer(server -> player(server).blockPosition()).equals(scannerBlock().above()), "Not on the scanner");
	}

	private void testExport() {
		game.getServer().runOnServer(server -> server.overworld().setBlockAndUpdate(house(), Blocks.DIAMOND_BLOCK.defaultBlockState()));
		String answer = answer("awstructure scannersReexport");
		check(answer.contains("1"), "Said " + answer);
		context.waitTicks(10);
		check(game.getServer().computeOnServer(_ -> StructureLibrary.get(StructureLibrary.scannedId(NAME)).toString()) != null, "Gone");
		BlockPos place = ground.offset(-8, 1, 14);
		type("awstructure build %s %d %d %d south".formatted(StructureLibrary.scannedId(NAME), place.getX(), place.getY(), place.getZ()));
		check(count(Blocks.DIAMOND_BLOCK, place) == 1, "The structure was not saved again");
		// Without a scanner nothing is left to go to.
		game.getServer().runOnServer(server -> server.overworld().removeBlock(scannerBlock(), false));
		context.waitTicks(3);
		answer = answer("awstructure scannersReexport true");
		check(answer.contains("0"), "Said " + answer);
		answer = answer("awstructure scannerTp " + NAME);
		check(answer.contains("no scanner"), "Said " + answer);
	}

	private int count(Block block, BlockPos around) {
		return game.getServer().computeOnServer(server -> (int) BlockPos.betweenClosedStream(around.offset(-5, -2, -5), around.offset(5, 5, 5))
				.filter(pos -> server.overworld().getBlockState(pos).is(block)).count());
	}

	private void testDelete() {
		type("awstructure delete " + StructureLibrary.scannedId(NAME));
		type("awstructure delete " + StructureLibrary.scannedId(NAME + " 2"));
		check(!exists(NAME) && !exists(NAME + " 2"), "Still there");
	}

	private void testWrong() {
		for (String command : List.of("awresearch add Player0 ancientwarfare:nothing", "awfaction set Player0 ancientwarfare:nothing 1", "awstructure build ancientwarfare:nothing ~ ~ ~",
				"awstructure delete ancientwarfare:nothing", "awstructure scannerTp nothing", "awstructure save x y")) {
			hold(ItemStack.EMPTY);
			String answer = answer(command);
			check(!answer.isBlank() && !answer.contains("command.ancientwarfare") && !answer.contains("unexpected"), command + " said " + answer);
		}
	}

	private void testPermission() {
		type("awresearch clear Player0");
		setOperator(false);
		game.getServer().runOnServer(server -> {
			var nobody = player(server).createCommandSourceStack().withPermission(net.minecraft.server.permissions.PermissionSet.NO_PERMISSIONS);
			server.getCommands().performPrefixedCommand(nobody, "awresearch fill " + player(server).getGameProfile().name() + "");
			server.getCommands().performPrefixedCommand(nobody, "awfaction setall " + player(server).getGameProfile().name() + " 99");
			server.getCommands().performPrefixedCommand(nobody, "awstructure showBoundingBoxes");
		});
		context.waitTicks(30);
		check(research().completed().isEmpty() && !reputations().contains(99) && context.computeOnClient(_ -> StructureBoxOverlay.boxes()).isEmpty(), "Everybody can use the commands");
	}

	private void testSpawnerKey() {
		hold(new ItemStack(AWBlocks.ADVANCED_SPAWNER));
		context.getInput().pressKey(InputConstants.KEY_Z);
		context.waitTicks(5);
		check(context.computeOnClient(client -> client.gui.screen() instanceof AdvancedSpawnerScreen), "Z does not open the settings of the spawner");
		Clicks clicks = new Clicks(context, game.getServer());
		clicks.press(net.minecraft.network.chat.Component.translatable("gui.ancientwarfare.spawner.add_group").getString());
		context.waitTicks(3);
		clicks.audit("spawner item");
		check(clicks.problems.isEmpty(), String.join("\n", clicks.problems));
		context.takeScreenshot("commands_spawner_item");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
		check(context.computeOnClient(client -> client.gui.screen() == null), "Escape does not close it");
		int groups = game.getServer().computeOnServer(server -> {
			var settings = player(server).getMainHandItem().get(AWComponents.SPAWNER_SETTINGS);
			return settings == null ? 0 : settings.groups().size();
		});
		check(groups >= 1, "The item has " + groups + " groups");
		// One that has no creature yet has nothing to change.
		hold(new ItemStack(AWItems.SPAWNER_PLACER));
		context.getInput().pressKey(InputConstants.KEY_Z);
		context.waitTicks(5);
		check(context.computeOnClient(client -> client.gui.screen() == null), "An empty spawner placer has settings");
		// Only for creative mode.
		hold(new ItemStack(AWBlocks.ADVANCED_SPAWNER));
		game.getServer().runOnServer(server -> player(server).setGameMode(GameType.SURVIVAL));
		context.waitTicks(3);
		context.getInput().pressKey(InputConstants.KEY_Z);
		context.waitTicks(5);
		check(context.computeOnClient(client -> client.gui.screen() == null), "Z works in survival mode too");
		hold(ItemStack.EMPTY);
	}

	private void testWorkBounds() {
		check(AWConfig.renderWorkBounds, "The areas are hidden at first");
		context.getInput().pressKey(InputConstants.KEY_F8);
		context.waitTicks(3);
		check(!AWConfig.renderWorkBounds, "F8 does nothing");
		check(configFile().contains("render_work_bounds=false"), "The choice is not saved");
		context.getInput().pressKey(InputConstants.KEY_F8);
		context.waitTicks(3);
		check(AWConfig.renderWorkBounds && configFile().contains("render_work_bounds=true"), "F8 does not show them again");
	}

	private static String configFile() {
		try {
			return Files.readString(FabricLoader.getInstance().getConfigDir().resolve("ancientwarfare.properties"));
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}
}
