package io.github.steaf23.ancientwarfare.gametest;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Direction;
import io.github.steaf23.ancientwarfare.client.structure.builder.SaveScanScreen;
import io.github.steaf23.ancientwarfare.client.structure.builder.StructurePreviewRenderer;
import io.github.steaf23.ancientwarfare.client.structure.editor.SoundBlockScreen;
import io.github.steaf23.ancientwarfare.client.structure.editor.StatueScreen;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.sound.SoundBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.statue.StatueBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.statue.StatueInfo;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePayloads;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePlan;
import io.github.steaf23.ancientwarfare.structure.editor.EditorPayloads;
import io.github.steaf23.ancientwarfare.structure.item.ConstructionToolItem;
import io.github.steaf23.ancientwarfare.structure.item.LootPlacerItem;
import io.github.steaf23.ancientwarfare.structure.scanner.ScanSettings;
import io.github.steaf23.ancientwarfare.structure.scanner.ScannerBlock;
import io.github.steaf23.ancientwarfare.structure.scanner.ScannerBlockEntity;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.locale.Language;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

import java.util.List;
import java.util.Optional;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.useOn;

/** Tests the blocks and tools for builders in creative mode. */
class EditorTest {
	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	/** The block that everything stands on. */
	private final BlockPos ground;

	EditorTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
	}

	void run() {
		if (SmokeTest.shouldRun("energy") && FabricLoader.getInstance().isModLoaded("team_reborn_energy")) {
			new EnergyTest(context, game, ground).run();
		}
		if (!SmokeTest.shouldRun("editor")) {
			return;
		}
		look(0, 3, -6, 0, 20);
		testNames();
		testSounds();
		testStatues();
		testScannerBlock();
		testTools();
		testPreview();
	}

	private void look(int x, int y, int z, int yaw, int pitch) {
		game.getServer().runCommand("fill %d %d %d %d %d %d air".formatted(ground.getX() - 20, ground.getY() + 1, ground.getZ() - 8, ground.getX() + 20, ground.getY() + 12, ground.getZ() + 24));
		game.getServer().runCommand("gamemode creative @a");
		game.getServer().runCommand("tp @a %d %d %d %d %d".formatted(ground.getX() + x, ground.getY() + y, ground.getZ() + z, yaw, pitch));
		game.getServer().runOnServer(server -> {
			player(server).getAbilities().flying = true;
			player(server).onUpdateAbilities();
		});
		context.waitTicks(20);
	}

	/** Everything has a name. */
	private void testNames() {
		context.runOnClient(_ -> {
			List<String> missing = BuiltInRegistries.ITEM.stream().filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(AncientWarfare.MOD_ID))
					.map(item -> item.getDescriptionId()).filter(key -> !Language.getInstance().has(key)).toList();
			check(missing.isEmpty(), "Without a name: " + missing);
		});
	}

	private void testSounds() {
		BlockPos pos = ground.offset(0, 1, 0);
		Identifier sound = Identifier.withDefaultNamespace("music_disc.cat");
		game.getServer().runOnServer(server -> {
			server.overworld().setBlockAndUpdate(pos, AWBlocks.SOUND_BLOCK.defaultBlockState());
		});
		context.waitTicks(5);
		game.getServer().runOnServer(server -> {
			EditorPayloads.open(server.overworld(), pos, player(server));
		});
		context.waitForScreen(SoundBlockScreen.class);
		context.runOnClient(client -> ((SoundBlockScreen) client.gui.screen()).add(sound));
		context.waitTicks(2);
		context.takeScreenshot("editor_sounds");
		context.runOnClient(client -> ((SoundBlockScreen) client.gui.screen()).save());
		context.waitTicks(5);
		game.getServer().runOnServer(server -> {
			var sounds = ((SoundBlockEntity) server.overworld().getBlockEntity(pos)).settings().sounds();
			check(sounds.size() == 1 && sounds.getFirst().sound().equals(sound), "The sound was not saved: " + sounds);
			check(Math.abs(sounds.getFirst().length() - 185) < 3, "The disc has " + sounds.getFirst().length() + " seconds");
			server.overworld().removeBlock(pos, false);
		});
	}

	private void testStatues() {
		game.getServer().runOnServer(server -> {
			for (int i = 0; i < StatueInfo.MODELS.size(); i++) {
				BlockPos pos = ground.offset(6 - i * 2, 1, 0);
				server.overworld().setBlockAndUpdate(pos, AWBlocks.STATUE.defaultBlockState());
				((StatueBlockEntity) server.overworld().getBlockEntity(pos)).setInfo(StatueInfo.DEFAULT.withModel(StatueInfo.MODELS.get(i)));
			}
		});
		context.waitTicks(5);
		game.getServer().runOnServer(server -> {
			EditorPayloads.open(server.overworld(), ground.offset(6, 1, 0), player(server));
		});
		context.waitForScreen(StatueScreen.class);
		context.runOnClient(client -> {
			StatueScreen screen = (StatueScreen) client.gui.screen();
			screen.change(screen.info().withPart("Right Arm", part -> part.with(3, -1.5f)).withPart("Head", part -> part.with(3, 0.5f)).withOverall(all -> all.with(6, 1.3f)));
		});
		context.waitTicks(5);
		context.takeScreenshot("editor_statues");
		context.runOnClient(client -> ((StatueScreen) client.gui.screen()).save());
		context.waitTicks(5);
		game.getServer().runOnServer(server -> {
			StatueInfo info = ((StatueBlockEntity) server.overworld().getBlockEntity(ground.offset(6, 1, 0))).info();
			check(info.part("Right Arm").rotX() == -1.5f && info.overall().scale() == 1.3f, "The statue was not saved: " + info);
			ServerPlayNetworking.send(player(server), new EditorPayloads.Highlight(ground.offset(0, 1, 6)));
			// The head of the owner is on the flag.
			BlockPos flag = ground.offset(1, 1, -2);
			server.overworld().setBlockAndUpdate(flag, AWBlocks.PROTECTION_FLAG.defaultBlockState());
			CompoundTag owner = new CompoundTag();
			owner.store("owner", net.minecraft.server.players.NameAndId.CODEC, player(server).nameAndId());
			server.overworld().getBlockEntity(flag).loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), owner));
			server.overworld().sendBlockUpdated(flag, Blocks.AIR.defaultBlockState(), AWBlocks.PROTECTION_FLAG.defaultBlockState(), 2);
		});
		context.waitTicks(10);
		context.takeScreenshot("editor_highlight");
	}

	private void testScannerBlock() {
		look(0, 4, -5, 0, 25);
		BlockPos corner = ground.offset(-1, 1, 2);
		BlockPos block = ground.offset(3, 1, 1);
		Identifier id = StructureLibrary.scannedId("Editor test");
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			for (int i = 0; i < 3; i++) {
				level.setBlockAndUpdate(corner.offset(i, i, 0), Blocks.GOLD_BLOCK.defaultBlockState());
			}
			ItemStack scanner = new ItemStack(AWItems.STRUCTURE_SCANNER);
			useOn(player, scanner, corner);
			useOn(player, scanner, corner.offset(2, 2, 0));
			useOn(player, scanner, corner.offset(1, -1, -1));
			level.setBlockAndUpdate(block, AWBlocks.SCANNER.defaultBlockState());
			((ScannerBlockEntity) level.getBlockEntity(block)).setScanner(scanner);
			check(level.getBlockState(block).getValue(ScannerBlock.READY), "The scanner is not ready");
			StructurePayloads.openScanner(player, (ScannerBlockEntity) level.getBlockEntity(block));
		});
		context.waitForScreen(SaveScanScreen.class);
		context.takeScreenshot("editor_scanner");
		context.clickScreenButton("gui.ancientwarfare.scanner.page.terrain");
		context.waitTicks(2);
		context.takeScreenshot("editor_scanner_terrain");
		context.clickScreenButton("gui.ancientwarfare.scanner.page.biomes");
		context.waitTicks(2);
		context.takeScreenshot("editor_scanner_biomes");
		context.runOnClient(client -> client.gui.screen().onClose());
		scan(block, StructurePayloads.ScanAction.SAVE);
		context.takeScreenshot("editor_scanner_box");
		game.getServer().runOnServer(server -> {
			StructureHeader header = StructureLibrary.header(id);
			check(header != null && header.size().getX() == 3 && header.rules().selection().survival(), "The block did not save: " + header);
			server.overworld().removeBlock(corner, false);
			server.overworld().setBlockAndUpdate(corner.offset(1, 0, 0), Blocks.DIRT.defaultBlockState());
		});
		scan(block, StructurePayloads.ScanAction.RESTORE);
		game.getServer().runOnServer(server -> {
			check(server.overworld().getBlockState(corner).is(Blocks.GOLD_BLOCK) && server.overworld().isEmptyBlock(corner.offset(1, 0, 0)), "The structure was not restored");
			check(((ScannerBlockEntity) server.overworld().getBlockEntity(block)).scanner().has(AWComponents.MARKED_PLACE), "The scanner forgot the structure");
		});
	}

	private void scan(BlockPos block, StructurePayloads.ScanAction action) {
		context.runOnClient(_ -> ClientPlayNetworking.send(new StructurePayloads.SaveScan(Optional.of(block), ScanSettings.of("Editor test", true), true, action)));
		context.waitTicks(10);
	}

	private void testTools() {
		look(0, 4, -5, 0, 25);
		BlockPos pit = ground.offset(8, 0, 8);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			ItemStack tool = new ItemStack(AWItems.CONSTRUCTION_TOOL);
			BlockPos corner = ground.offset(-4, 1, 4);
			tool.set(AWComponents.CONSTRUCTION, new ConstructionToolItem.Settings(ConstructionToolItem.Mode.BOX, Blocks.GLASS.defaultBlockState()));
			tool.set(AWComponents.SELECTED_CORNERS, List.of(corner, corner.offset(2, 2, 2)));
			player.setItemInHand(InteractionHand.MAIN_HAND, tool);
			player.gameMode.useItem(player, level, tool, InteractionHand.MAIN_HAND);
			check(level.getBlockState(corner).is(Blocks.GLASS) && level.isEmptyBlock(corner.offset(1, 1, 1)), "The walls were not made");

			for (BlockPos pos : BlockPos.betweenClosed(pit.offset(0, -1, 0), pit.offset(2, 0, 2))) {
				level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			}
			useOn(player, new ItemStack(AWItems.CONSTRUCTION_TOOL_LAKES), pit.offset(1, -2, 1));
			check(level.getBlockState(pit.offset(0, -1, 0)).is(Blocks.WATER) && level.isEmptyBlock(pit.offset(0, 0, 0)), "The lake was not filled up to where it was used");

			LivingEntity pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
			pig.setPos(ground.getX() + 0.5, ground.getY() + 1, ground.getZ() + 4.5);
			pig.setHealth(3);
			level.addFreshEntity(pig);
			ItemStack placer = new ItemStack(AWItems.SPAWNER_PLACER);
			player.setItemInHand(InteractionHand.MAIN_HAND, placer);
			AWItems.SPAWNER_PLACER.interactLivingEntity(placer, player, pig, InteractionHand.MAIN_HAND);
			check(pig.isRemoved() && placer.has(AWComponents.SPAWNER_SETTINGS), "The pig was not taken");
			BlockPos spawner = ground.offset(0, 1, 6);
			useOn(player, placer, spawner.below());
			check(level.getBlockEntity(spawner) instanceof AdvancedSpawnerBlockEntity be && be.logic().settings().groups().getFirst().entries().getFirst().entity().getPath().equals("pig"), "The spawner was not placed");

			ItemStack loot = new ItemStack(AWItems.LOOT_PLACER);
			LootPlacerItem.choose(loot, Identifier.withDefaultNamespace("chests/simple_dungeon"));
			BlockPos chest = ground.offset(3, 1, 4);
			useOn(player, loot, chest.below());
			check(level.getBlockEntity(chest) instanceof RandomizableContainer container && container.getLootTable() != null, "The chest has no loot");
			player.setItemInHand(InteractionHand.MAIN_HAND, loot);
			StructurePayloads.sendLootTables(player);
		});
		context.waitTicks(10);
		context.takeScreenshot("editor_loot");
		// Spawners don't care about players in creative mode.
		game.getServer().runCommand("gamemode survival @a");
		context.waitTicks(50);
		context.runOnClient(client -> client.gui.screen().onClose());
		game.getServer().runOnServer(server -> {
			var pigs = server.overworld().getEntities(EntityTypes.PIG, pig -> pig.getHealth() == 3);
			check(pigs.size() == 1, "The spawner made " + pigs.size() + " pigs like the one it had");
			for (BlockPos pos : BlockPos.betweenClosed(pit.offset(0, -1, 0), pit.offset(2, 0, 2))) {
				server.overworld().setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
			}
			player(server).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		});
		context.takeScreenshot("editor_tools");
	}

	private void testPreview() {
		look(0, 9, -7, 0, 30);
		game.getServer().runOnServer(server -> {
			StructureHeader header = StructureLibrary.all().stream().filter(entry -> entry.size().getX() <= 14 && entry.size().getX() >= 10 && entry.size().getZ() <= 14 && entry.size().getY() >= 8 && entry.size().getY() <= 14)
					.min(java.util.Comparator.comparing(entry -> entry.id().toString())).orElseThrow();
			ItemStack builder = new ItemStack(AWItems.STRUCTURE_BUILDER);
			builder.set(AWComponents.STRUCTURE_PLAN, StructurePlan.of(header));
			builder.set(AWComponents.MARKED_PLACE, new StructurePlan.Place(ground.offset(0, 1, 2), net.minecraft.core.Direction.SOUTH));
			player(server).setItemInHand(InteractionHand.MAIN_HAND, builder);
		});
		context.waitTicks(20);
		context.takeScreenshot("editor_preview");
		// The other way that the game has to draw what is transparent.
		context.runOnClient(client -> client.options.improvedTransparency().set(true));
		context.waitTicks(10);
		context.takeScreenshot("editor_preview_improved");
		context.runOnClient(client -> client.options.improvedTransparency().set(false));
		int shown = context.computeOnClient(_ -> StructurePreviewRenderer.size());
		check(shown > 50, "The preview has " + shown + " blocks");
		game.getServer().runOnServer(server -> player(server).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
	}
}
