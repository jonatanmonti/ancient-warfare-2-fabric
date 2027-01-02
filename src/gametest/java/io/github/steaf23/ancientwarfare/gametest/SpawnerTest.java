package io.github.steaf23.ancientwarfare.gametest;

import net.minecraft.world.level.block.Rotation;
import io.github.steaf23.ancientwarfare.structure.template.StructurePlacer;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.steaf23.ancientwarfare.client.structure.gui.AdvancedSpawnerScreen;
import io.github.steaf23.ancientwarfare.client.structure.gui.EntityDataScreen;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.npc.faction.FactionNpcData;
import io.github.steaf23.ancientwarfare.npc.faction.FactionReputation;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerSettings;
import io.github.steaf23.ancientwarfare.structure.level.StructureMap;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.TagValueInput;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.UnaryOperator;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;

/** The spawners of the structures, and what structures do to the land that they stand on. */
class SpawnerTest {
	private static final int TESTS = 22;

	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	private final BlockPos ground;
	private final BlockPos spawner;
	private final Clicks clicks;
	private final List<String> problems = new ArrayList<>();
	private int count;

	SpawnerTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
		this.spawner = ground.offset(0, 1, 4);
		this.clicks = new Clicks(context, game.getServer());
	}

	void run() {
		if (!SmokeTest.shouldRun("spawners")) {
			return;
		}
		command("difficulty normal");
		command("gamerule spawn_mobs false");
		command("gamerule advance_time false");
		command("gamerule advance_weather false");
		command("tp @a %d %d %d 0 30".formatted(ground.getX(), ground.getY() + 1, ground.getZ()));
		context.waitTicks(40);

		step("limit of creatures nearby", this::testNearby);
		step("no limit", this::testNoLimit);
		step("total", this::testTotal);
		step("total is saved", this::testSaved);
		step("creative and debug", this::testDebug);
		step("range of the player", this::testRange);
		step("light", this::testLight);
		step("redstone", this::testRedstone);
		step("redstone pulse", this::testPulse);
		step("under a ceiling", this::testCeiling);
		step("equipment", this::testEquipment);
		step("data", this::testData);
		step("disappearing creatures", this::testRespawn);
		step("peaceful", this::testPeaceful);
		step("friends of the faction", this::testFriends);
		step("experience", this::testExperience);
		step("item", this::testItem);
		step("screen", this::testScreen);
		step("breaking blocks", this::testBreaking);
		step("no monsters in structures", this::testPeacefulStructures);
		step("land turns into another biome", this::testBiome);
		step("blocks of the biome", this::testAdapts);
		command("time set day");
		command("difficulty normal");
		command("gamerule spawn_mobs true");
		command("gamerule advance_time true");
		command("gamerule advance_weather true");
		Clicks.log("spawners: " + count + " of " + TESTS + " tests, " + problems.size() + " problems");
		check(problems.isEmpty() && count == TESTS, "Spawners: " + String.join("\n", problems));
	}

	private void command(String command) {
		game.getServer().runCommand(command);
	}

	private void step(String name, Runnable test) {
		command("time set noon");
		command("weather clear");
		game.getServer().runOnServer(server -> {
			clearEntities(server.overworld());
			player(server).setGameMode(GameType.SURVIVAL);
			player(server).setHealth(20);
			player(server).getInventory().clearContent();
			for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-15, 1, -8), ground.offset(15, 6, 20))) {
				if (!server.overworld().getBlockState(pos).isAir()) {
					server.overworld().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
				}
			}
			clearEntities(server.overworld());
			player(server).teleportTo(ground.getX() + 0.5, ground.getY() + 1, ground.getZ() + 0.5);
		});
		context.waitTicks(3);
		try {
			test.run();
			check(game.getServer().computeOnServer(server -> player(server).isAlive()), "The player died");
			Clicks.log("spawners: " + name + " ok");
		} catch (Throwable e) {
			context.takeScreenshot("spawners_failed_" + name.replaceAll("[^a-z]", "_"));
			problems.add(name + ": " + e.getMessage());
			Clicks.log("spawners: " + name + " FAILED: " + e);
		}
		context.runOnClient(client -> {
			if (client.gui.screen() != null) {
				client.player.closeContainer();
				client.setScreenAndShow(null);
			}
		});
		count++;
	}

	private static void clearEntities(ServerLevel level) {
		List<Entity> all = new ArrayList<>();
		level.getAllEntities().forEach(all::add);
		all.stream().filter(e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(e -> e.remove(Entity.RemovalReason.CHANGED_DIMENSION));
	}

	private static AdvancedSpawnerSettings settings(EntityType<?> type, int total, UnaryOperator<AdvancedSpawnerSettings.Builder> changes) {
		return settings(type, total, new CompoundTag(), changes);
	}

	private static AdvancedSpawnerSettings settings(EntityType<?> type, int total, CompoundTag data, UnaryOperator<AdvancedSpawnerSettings.Builder> changes) {
		return changes.apply(AdvancedSpawnerSettings.builder().minDelayTicks(10).maxDelayTicks(10).playerRange(16).mobRange(10).spawnRange(3)
				.groups(List.of(new AdvancedSpawnerSettings.SpawnGroup(1, List.of(new AdvancedSpawnerSettings.SpawnEntry(1, 1, total, BuiltInRegistries.ENTITY_TYPE.getKey(type), data)))))).build();
	}

	private void place(AdvancedSpawnerSettings settings) {
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			level.setBlockAndUpdate(spawner, AWBlocks.ADVANCED_SPAWNER.defaultBlockState());
			AdvancedSpawnerBlockEntity.updateSettings(level, spawner, level.getBlockState(spawner), (AdvancedSpawnerBlockEntity) level.getBlockEntity(spawner), settings);
		});
	}

	private int living(EntityType<?> type) {
		return game.getServer().computeOnServer(server -> {
			int found = 0;
			for (Entity entity : server.overworld().getAllEntities()) {
				found += entity.getType() == type && entity.isAlive() ? 1 : 0;
			}
			return found;
		});
	}

	private boolean isThere() {
		return game.getServer().computeOnServer(server -> server.overworld().getBlockState(spawner).is(AWBlocks.ADVANCED_SPAWNER));
	}

	private void expect(EntityType<?> type, int least, int most, String when) {
		int found = living(type);
		check(found >= least && found <= most, "There are " + found + " of " + type.toShortString() + " " + when + ", expected " + least + " to " + most);
	}

	private void testNearby() {
		place(settings(EntityTypes.PIG, 0, builder -> builder.maximumAllowedNearbyEntities(3)));
		context.waitTicks(150);
		// The player counts too, like in the original.
		expect(EntityTypes.PIG, 2, 2, "with room for 3 creatures");
	}

	private void testNoLimit() {
		place(settings(EntityTypes.PIG, 0, builder -> builder.maximumAllowedNearbyEntities(0)));
		context.waitTicks(150);
		expect(EntityTypes.PIG, 8, 16, "without a limit");
	}

	private void testTotal() {
		place(settings(EntityTypes.PIG, 3, builder -> builder));
		context.waitTicks(100);
		expect(EntityTypes.PIG, 3, 3, "from a spawner of 3");
		check(!isThere(), "The spawner stays after it is done");
	}

	private void testSaved() {
		place(settings(EntityTypes.PIG, 3, builder -> builder.maxDelayTicks(40).minDelayTicks(40)));
		for (int i = 0; i < 200 && living(EntityTypes.PIG) == 0; i++) {
			context.waitTick();
		}
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			CompoundTag saved = level.getBlockEntity(spawner).saveWithFullMetadata(level.registryAccess());
			level.setBlockAndUpdate(spawner, Blocks.AIR.defaultBlockState());
			level.setBlockAndUpdate(spawner, AWBlocks.ADVANCED_SPAWNER.defaultBlockState());
			level.getBlockEntity(spawner).loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
		});
		context.waitTicks(200);
		expect(EntityTypes.PIG, 3, 3, "after the world was opened again");
		check(!isThere(), "The spawner stays after it is done");
	}

	private void testDebug() {
		command("gamemode creative @a");
		place(settings(EntityTypes.PIG, 0, builder -> builder));
		context.waitTicks(60);
		expect(EntityTypes.PIG, 0, 0, "near a player in creative mode");
		place(settings(EntityTypes.PIG, 0, builder -> builder.debugMode(true)));
		context.waitTicks(60);
		expect(EntityTypes.PIG, 2, 8, "near a player in creative mode with the debug mode");
	}

	private void testRange() {
		place(settings(EntityTypes.PIG, 0, builder -> builder.playerRange(2)));
		context.waitTicks(60);
		expect(EntityTypes.PIG, 0, 0, "far away from the player");
		game.getServer().runOnServer(server -> player(server).teleportTo(spawner.getX() + 0.5, spawner.getY(), spawner.getZ() - 1.5));
		context.waitTicks(60);
		expect(EntityTypes.PIG, 2, 8, "next to the player");
	}

	private void testLight() {
		place(settings(EntityTypes.PIG, 0, builder -> builder.lightSensitive(true)));
		context.waitTicks(60);
		expect(EntityTypes.PIG, 0, 0, "in the light");
		command("time set midnight");
		context.waitTicks(80);
		expect(EntityTypes.PIG, 2, 10, "in the dark");
	}

	private void power(boolean on) {
		game.getServer().runOnServer(server -> server.overworld().setBlockAndUpdate(spawner.east(), (on ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState()));
	}

	private void testRedstone() {
		place(settings(EntityTypes.PIG, 0, builder -> builder.redstoneSensitive(true)));
		context.waitTicks(60);
		expect(EntityTypes.PIG, 0, 0, "without power");
		power(true);
		context.waitTicks(60);
		expect(EntityTypes.PIG, 3, 8, "with power");
	}

	private void testPulse() {
		place(settings(EntityTypes.PIG, 0, builder -> builder.redstoneSensitive(true).redstonePulse(true)));
		context.waitTicks(40);
		expect(EntityTypes.PIG, 0, 0, "without power");
		for (int i = 1; i <= 3; i++) {
			power(true);
			context.waitTicks(40);
			expect(EntityTypes.PIG, i, i, "after " + i + " pulses");
			power(false);
			context.waitTicks(5);
		}
	}

	private void testCeiling() {
		game.getServer().runOnServer(server -> BlockPos.betweenClosed(spawner.offset(-1, -1, -1), spawner.offset(1, 1, 1)).forEach(pos -> server.overworld().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState())));
		place(settings(EntityTypes.PIG, 1, builder -> builder.spawnRange(0)));
		context.waitTicks(40);
		expect(EntityTypes.PIG, 1, 1, "from a spawner in a wall");
	}

	private void testEquipment() {
		place(settings(EntityTypes.SKELETON, 1, builder -> builder));
		context.waitTicks(30);
		game.getServer().runOnServer(server -> {
			var found = server.overworld().getEntities(EntityTypes.SKELETON, _ -> true);
			check(found.size() == 1 && found.getFirst().getMainHandItem().is(Items.BOW), "The skeleton has " + (found.isEmpty() ? "not appeared" : found.getFirst().getMainHandItem()));
		});
	}

	private void testData() {
		CompoundTag data = new CompoundTag();
		data.putFloat("Health", 3);
		data.putString("CustomName", "Bob");
		place(settings(EntityTypes.PIG, 1, data, builder -> builder));
		context.waitTicks(30);
		game.getServer().runOnServer(server -> {
			var found = server.overworld().getEntities(EntityTypes.PIG, _ -> true);
			check(found.size() == 1 && found.getFirst().getHealth() == 3 && found.getFirst().getName().getString().equals("Bob"), "The pig is " + found);
		});
	}

	private void testRespawn() {
		AdvancedSpawnerSettings zombie = settings(EntityTypes.HUSK, 1, builder -> builder.xpToDrop(5));
		place(zombie);
		context.waitTicks(30);
		expect(EntityTypes.HUSK, 1, 1, "from a spawner of one");
		check(!isThere(), "The spawner stays after it is done");
		command("gamemode creative @a");
		game.getServer().runOnServer(server -> server.overworld().getEntities(EntityTypes.HUSK, _ -> true).forEach(Entity::discard));
		context.waitTicks(3);
		check(isThere(), "The spawner did not come back with the creature that disappeared");
		game.getServer().runOnServer(server -> check(((AdvancedSpawnerBlockEntity) server.overworld().getBlockEntity(spawner)).logic().settings().equals(zombie), "The spawner came back with other settings"));
		command("gamemode survival @a");
		context.waitTicks(30);
		expect(EntityTypes.HUSK, 1, 1, "from a spawner that came back");
		command("kill @e[type=husk]");
		context.waitTicks(30);
		check(!isThere(), "The spawner came back after the creature died");
	}

	private void testPeaceful() {
		command("difficulty peaceful");
		place(settings(EntityTypes.HUSK, 1, builder -> builder));
		context.waitTicks(40);
		check(isThere(), "The spawner used itself up in peaceful");
		command("difficulty normal");
		context.waitTicks(40);
		expect(EntityTypes.HUSK, 1, 1, "after peaceful");
	}

	private void testFriends() {
		Identifier id = AWResources.npcEntries().keySet().stream().sorted()
				.filter(each -> each.getPath().endsWith("/soldier") && AWResources.faction(AWResources.npc(each).faction().identifier()).reputationCanChange()).findFirst().orElseThrow();
		FactionNpcData npc = AWResources.npc(id);
		EntityType<?> type = io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities.FACTION_NPC;
		CompoundTag data = new CompoundTag();
		data.putString("npc_data", id.toString());
		reputation(npc, 100);
		place(settings(type, 5, data, builder -> builder));
		context.waitTicks(50);
		expect(type, 0, 0, "near a friend");
		command("gamemode spectator @a");
		reputation(npc, -100);
		command("gamemode survival @a");
		context.waitTicks(30);
		int found = living(type);
		reputation(npc, 100);
		command("effect give @a instant_health 1 10");
		check(found > 0, id + " does not come for an enemy");
		game.getServer().runOnServer(server -> clearEntities(server.overworld()));
		place(settings(type, 1, data, builder -> builder));
		context.waitTicks(40);
		expect(type, 1, 1, "from a spawner of one near a friend");
	}

	private void reputation(FactionNpcData npc, int reputation) {
		game.getServer().runOnServer(server -> FactionReputation.get(server).set(player(server).getUUID(), AWResources.faction(npc.faction().identifier()), reputation));
	}

	private void testExperience() {
		place(settings(EntityTypes.PIG, 0, builder -> builder.xpToDrop(37).playerRange(1)));
		game.getServer().runOnServer(server -> {
			player(server).teleportTo(ground.getX() + 0.5, ground.getY() + 1, ground.getZ() - 6);
			server.overworld().destroyBlock(spawner, true, player(server));
			int xp = 0;
			for (Entity entity : server.overworld().getAllEntities()) {
				if (entity instanceof ExperienceOrb orb) {
					CompoundTag tag = save(orb);
					xp += orb.getValue() * Math.max(1, tag.getIntOr("Count", 1));
				}
				check(!(entity instanceof ItemEntity), "The spawner drops itself");
			}
			check(xp == 37, "The spawner drops " + xp + " experience");
		});
	}

	private static CompoundTag save(Entity entity) {
		var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
		entity.saveWithoutId(output);
		return output.buildResult();
	}

	private void lookAtSpawner() {
		command("tp @a %d %d %d 0 35".formatted(spawner.getX(), spawner.getY(), spawner.getZ() - 2));
		context.waitTicks(5);
	}

	private void testItem() {
		command("gamemode creative @a");
		AdvancedSpawnerSettings settings = settings(EntityTypes.COW, 7, builder -> builder.xpToDrop(3).transparent(true));
		place(settings);
		lookAtSpawner();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_MIDDLE);
		context.waitTicks(5);
		game.getServer().runOnServer(server -> {
			ItemStack stack = player(server).getMainHandItem();
			check(settings.equals(stack.get(AWComponents.SPAWNER_SETTINGS)), "The item of the spawner has " + stack);
			String text = stack.getTooltipLines(Item.TooltipContext.of(server.overworld()), player(server), TooltipFlag.NORMAL).toString();
			check(text.contains("spawner.entry.total") && text.contains("cow"), "The item says " + text);
			server.overworld().setBlockAndUpdate(spawner, Blocks.AIR.defaultBlockState());
		});
		context.waitTicks(3);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(5);
		game.getServer().runOnServer(server -> {
			AdvancedSpawnerBlockEntity placed = null;
			for (BlockPos pos : BlockPos.betweenClosed(spawner.offset(-2, -1, -3), spawner.offset(2, 2, 3))) {
				placed = server.overworld().getBlockEntity(pos) instanceof AdvancedSpawnerBlockEntity found ? found : placed;
			}
			check(placed != null, "The spawner was not placed");
			check(placed.logic().settings().equals(settings), "The spawner that was placed has " + placed.logic().settings());
			check(placed.getBlockState().getValue(io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerBlock.TRANSPARENT), "The spawner that was placed can be seen");
		});
	}

	private void testScreen() {
		command("gamemode creative @a");
		var pig = new AdvancedSpawnerSettings.SpawnEntry(1, 1, 20, Identifier.withDefaultNamespace("pig"), new CompoundTag());
		var cow = new AdvancedSpawnerSettings.SpawnEntry(2, 3, 0, Identifier.withDefaultNamespace("cow"), new CompoundTag());
		place(settings(EntityTypes.PIG, 1, builder -> builder.groups(List.of(new AdvancedSpawnerSettings.SpawnGroup(1, List.of(pig, cow))))));
		lookAtSpawner();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitForScreen(AdvancedSpawnerScreen.class);
		context.waitTicks(3);
		context.takeScreenshot("spawners_screen");
		clicks.press("Redstone Pulse");
		clicks.press("Pig");
		context.waitTicks(3);
		var filter = clicks.targets().stream().filter(target -> target.object() instanceof EditBox).findFirst().orElseThrow();
		clicks.click(filter.x(), filter.y(), InputConstants.MOUSE_BUTTON_LEFT);
		context.getInput().typeChars("empire/soldier");
		context.waitTicks(3);
		context.takeScreenshot("spawners_types");
		String soldier = context.computeOnClient(_ -> {
			CompoundTag data = new CompoundTag();
			data.putString("npc_data", "ancientwarfare:empire/soldier");
			return Texts.english(net.minecraft.network.chat.Component.translatable(FactionNpc.getNpcDescriptionIdFromData(data)));
		});
		clicks.press(soldier);
		context.waitTicks(3);
		clicks.press("...");
		context.waitForScreen(EntityDataScreen.class);
		context.waitTicks(3);
		var box = clicks.targets().stream().filter(target -> target.object() instanceof MultiLineEditBox).findFirst().orElseThrow();
		clicks.click(box.x(), box.y(), InputConstants.MOUSE_BUTTON_LEFT);
		context.runOnClient(_ -> ((MultiLineEditBox) box.object()).setValue("{", true));
		context.waitTicks(2);
		context.takeScreenshot("spawners_data_wrong");
		check(clicks.targets().stream().anyMatch(target -> target.name().equals("Done") && !target.active()), "Something that is not valid can be accepted");
		context.runOnClient(_ -> ((MultiLineEditBox) box.object()).setValue("", true));
		context.getInput().typeChars("{npc_data:\"ancientwarfare:empire/soldier\",CustomName:\"Bob\"}");
		context.waitTicks(2);
		context.takeScreenshot("spawners_data");
		clicks.press("Done");
		context.waitForScreen(AdvancedSpawnerScreen.class);
		context.waitTicks(3);
		context.takeScreenshot("spawners_screen_changed");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
		game.getServer().runOnServer(server -> {
			var settings = ((AdvancedSpawnerBlockEntity) server.overworld().getBlockEntity(spawner)).logic().settings();
			var entries = settings.groups().getFirst().entries();
			check(settings.redstonePulse(), "The mode of the redstone was not saved");
			check(entries.size() == 2 && entries.getFirst().entity().getPath().equals("faction_npc") && entries.getFirst().total() == 20, "The first creature is " + entries);
			check(entries.getFirst().entityData().getStringOr("CustomName", "").equals("Bob"), "The data is " + entries.getFirst().entityData());
			check(entries.get(1).equals(cow), "The second creature changed to " + entries.get(1));
		});
	}

	/** Nothing breaks in an instant without a reason, and everything that takes a while has a tool. */
	private void testBreaking() {
		Set<String> instant = new TreeSet<>();
		Set<String> noTool = new TreeSet<>();
		int[] checked = new int[1];
		game.getServer().runOnServer(server -> {
			for (Block block : BuiltInRegistries.BLOCK) {
				Identifier id = BuiltInRegistries.BLOCK.getKey(block);
				if (!id.getNamespace().equals(AncientWarfare.MOD_ID)) {
					continue;
				}
				checked[0]++;
				BlockState state = block.defaultBlockState();
				float hardness = state.getDestroySpeed(server.overworld(), spawner);
				if (hardness == 0) {
					instant.add(id.getPath());
				} else if (hardness > 0 && !state.is(BlockTags.MINEABLE_WITH_AXE) && !state.is(BlockTags.MINEABLE_WITH_PICKAXE) && !state.is(BlockTags.MINEABLE_WITH_SHOVEL)
						&& !state.is(BlockTags.MINEABLE_WITH_HOE) && !state.is(BlockTags.WOOL)) {
					noTool.add(id.getPath());
				}
			}
		});
		Clicks.log("spawners: " + checked[0] + " blocks, in an instant " + instant + ", without a tool " + noTool);
		instant.removeAll(Set.of("invalid_conversion", "worksite_marker", "survey_stake"));
		// Like candles and flower pots, these are as fast by hand.
		noTool.removeIf(name -> name.endsWith("altar_candle") || name.equals("urn"));
		check(checked[0] >= 189 && instant.isEmpty() && noTool.isEmpty(), "Of " + checked[0] + " blocks these break in an instant: " + instant + " and these have no tool: " + noTool);
	}

	private static StructureHeader small(java.util.function.Predicate<StructureHeader> filter) {
		return StructureLibrary.all().stream().filter(filter).filter(header -> Math.max(header.size().getX(), header.size().getZ()) <= 24 && header.size().getY() <= 30)
				.findFirst().orElseThrow(() -> new AssertionError("No structure like that"));
	}

	private BoundingBox build(ServerLevel level, StructureHeader header, BlockPos origin) {
		level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack(),
				"awstructure build %s %d %d %d south".formatted(header.id(), origin.getX(), origin.getY(), origin.getZ()));
		return StructureMap.get(level).all().stream().filter(placed -> placed.id().equals(header.id()) && placed.origin().equals(origin)).findFirst()
				.orElseThrow(() -> new AssertionError(header.id() + " was not built")).bounds();
	}

	/** Forces the chunks, players are far away. */
	private BlockPos farAway(int index) {
		BlockPos far = ground.offset(index * 64, 1, 700);
		command("forceload add %d %d %d %d".formatted(far.getX() - 40, far.getZ() - 40, far.getX() + 40, far.getZ() + 40));
		context.waitTicks(20);
		return far;
	}

	private static int spawnable(ServerLevel level, BoundingBox box) {
		int found = 0;
		for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			if (SpawnPlacements.isSpawnPositionOk(EntityTypes.ZOMBIE, level, pos) && SpawnPlacements.checkSpawnRules(EntityTypes.ZOMBIE, level, EntitySpawnReason.NATURAL, pos.immutable(), level.getRandom())) {
				found++;
			}
		}
		return found;
	}

	private void testPeacefulStructures() {
		BlockPos far = farAway(0);
		command("time set midnight");
		context.waitTicks(5);
		List<StructureMap.Placed> placed = new ArrayList<>();
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			int peaceful = (int) StructureLibrary.all().stream().filter(header -> header.rules().land().peaceful()).count();
			int adapts = (int) StructureLibrary.all().stream().filter(header -> header.rules().land().adapts()).count();
			int biomes = (int) StructureLibrary.all().stream().filter(header -> header.rules().land().biome().isPresent()).count();
			Clicks.log("spawners: " + peaceful + " structures without monsters, " + adapts + " like the biome, " + biomes + " change the biome");
			check(peaceful >= 630 && adapts >= 43 && biomes >= 155, "Few structures change the land: " + peaceful + ", " + adapts + ", " + biomes);
			// Like those of the world, not like the ones that players build.
			// Several, because some are so well lit that nothing would appear there anyway.
			for (BlockPos corner : List.of(far.offset(-20, 0, -20), far.offset(20, 0, -20), far.offset(-20, 0, 20), far.offset(20, 0, 20))) {
				StructureHeader header = small(each -> each.rules().land().peaceful() && each.size().getX() >= 12 && !each.rules().terrain().keepsTerrain()
						&& placed.stream().noneMatch(other -> other.id().equals(each.id())));
				StructurePlacer placer = new StructurePlacer(StructureLibrary.get(header.id()), corner, Rotation.NONE);
				placer.place(level, placer.bounds());
				placed.add(StructureMap.Placed.of(header, corner, Rotation.NONE, false));
				StructureMap.get(level).add(placed.getLast());
			}
		});
		context.waitTicks(100);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			StructureMap map = StructureMap.get(level);
			int after = 0;
			for (StructureMap.Placed structure : placed) {
				BoundingBox box = structure.bounds();
				int before = spawnable(level, box);
				check(before == 0, "Monsters can appear in " + before + " places of " + structure.id() + ", that has to be safe");
				map.conquer(map.structureAt(box.getCenter()));
				int now = spawnable(level, box);
				Clicks.log("spawners: " + structure.id() + " has " + now + " places for monsters after it is conquered");
				after += now;
			}
			check(after > 0, "No monster can appear in any of " + placed.size() + " structures after they are conquered, so this proves nothing");
		});
	}

	private void testBiome() {
		BlockPos far = farAway(1);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			StructureHeader header = small(each -> each.rules().land().biome().isPresent() && each.size().getX() >= 12);
			Identifier biome = header.rules().land().biome().get();
			BoundingBox box = build(level, header, far);
			int changed = 0;
			int all = 0;
			for (int x = box.minX() + 4; x <= box.maxX() - 4; x++) {
				for (int z = box.minZ() + 4; z <= box.maxZ() - 4; z++) {
					all++;
					changed += level.getBiome(new BlockPos(x, far.getY(), z)).is(biome) ? 1 : 0;
				}
			}
			check(changed > all / 2, "Only " + changed + " of " + all + " blocks of " + header.id() + " turned into " + biome);
			check(!level.getBiome(new BlockPos(box.minX() - 8, far.getY(), box.minZ() - 8)).is(biome), "The land around it changed too");
		});
	}

	private void testAdapts() {
		BlockPos far = farAway(2);
		command("fillbiome %d %d %d %d %d %d minecraft:desert".formatted(far.getX() - 15, far.getY() - 3, far.getZ() - 15, far.getX() + 15, far.getY() + 20, far.getZ() + 15));
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			check(level.getBiome(far).is(Identifier.withDefaultNamespace("desert")), "The biome of the test is wrong");
			StructureHeader header = small(each -> each.rules().land().adapts() && StructureLibrary.get(each.id()).palette().stream().anyMatch(entry -> entry.state().is(Blocks.OAK_PLANKS) || entry.state().is(Blocks.OAK_LOG)));
			BoundingBox box = build(level, header, far);
			int wood = 0;
			int sandstone = 0;
			for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
				BlockState state = level.getBlockState(pos);
				wood += state.is(BlockTags.PLANKS) || state.is(BlockTags.LOGS) ? 1 : 0;
				sandstone += state.is(Blocks.SANDSTONE) || state.is(Blocks.CUT_SANDSTONE) ? 1 : 0;
			}
			check(wood == 0 && sandstone > 0, header.id() + " in the desert has " + wood + " blocks of wood and " + sandstone + " of sandstone");
		});
	}
}
