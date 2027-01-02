package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import java.util.UUID;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.automation.warehouse.ItemKey;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockLinkerBlock;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockLinkerBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockSignMenu;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockViewerBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.StoredItemsMenu;
import io.github.steaf23.ancientwarfare.automation.warehouse.StoredItemsPayload;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseCraftingBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseCraftingMenu;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseInterfaceBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseInterfaceMenu;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseMenu;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseStorageBlock;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseStorageBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseStorageMenu;
import io.github.steaf23.ancientwarfare.automation.mail.MailData;
import io.github.steaf23.ancientwarfare.automation.mail.MailboxBlockEntity;
import io.github.steaf23.ancientwarfare.automation.mail.MailboxMenu;
import io.github.steaf23.ancientwarfare.automation.chunkloader.ChunkLoaderMenu;
import io.github.steaf23.ancientwarfare.client.automation.mail.MailboxNamesScreen;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.util.ChunkLoaders;
import io.github.steaf23.ancientwarfare.core.util.SidedContainer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.level.block.entity.BlockEntity;
import io.github.steaf23.ancientwarfare.automation.crafting.AutoCraftingBlockEntity;
import io.github.steaf23.ancientwarfare.automation.crafting.AutoCraftingMenu;
import io.github.steaf23.ancientwarfare.automation.torque.FlywheelStorageBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.HandCrankedGeneratorBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.StirlingGeneratorBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.StirlingGeneratorMenu;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueBlock;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueTier;
import io.github.steaf23.ancientwarfare.automation.torque.WaterwheelGeneratorBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.WindmillGeneratorBlockEntity;
import io.github.steaf23.ancientwarfare.client.worksite.core.WorksiteBoundsScreen;
import io.github.steaf23.ancientwarfare.client.worksite.core.WorksiteScreen;
import io.github.steaf23.ancientwarfare.client.worksite.core.WorksiteSidesScreen;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedArea;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedWorksiteBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.menu.WorksiteMenu;
import io.github.steaf23.ancientwarfare.worksite.upgrade.StandardUpgrade;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.function.Function;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.useOn;

/**
 * Tests the worksites and the machines.
 */
class AutomationTest {

	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	/** The block that everything stands on. */
	private final BlockPos ground;

	AutomationTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
	}

	void run() {
		step("farms", this::testFarms);
		step("trees", this::testTrees);
		step("workers", this::testWorkers);
		step("torque", this::testTorque);
		step("warehouse", this::testWarehouse);
		step("mail", this::testMail);
	}

	private void step(String name, Runnable test) {
		if (SmokeTest.shouldRun(name)) {
			game.getServer().runCommand("fill %d %d %d %d %d %d air".formatted(ground.getX() - 16, ground.getY() + 1, ground.getZ() - 2, ground.getX() + 16, ground.getY() + 9, ground.getZ() + 18));
			game.getServer().runCommand("kill @e[type=!player]");
			look(0, 6, -7, 0, 35);
			context.waitTicks(20);
			test.run();
		}
	}

	private void look(int x, int y, int z, int yaw, int pitch) {
		game.getServer().runCommand("gamemode creative @a");
		game.getServer().runCommand("tp @a %d %d %d %d %d".formatted(ground.getX() + x, ground.getY() + y, ground.getZ() + z, yaw, pitch));
		game.getServer().runOnServer(server -> {
			player(server).getAbilities().flying = true;
			player(server).onUpdateAbilities();
		});
		context.waitTicks(10);
	}

	private static BoundedWorksiteBlockEntity place(ServerLevel level, BlockPos pos, Block block, BlockPos min, BlockPos max) {
		level.setBlockAndUpdate(pos, block.defaultBlockState());
		BoundedWorksiteBlockEntity site = (BoundedWorksiteBlockEntity) level.getBlockEntity(pos);
		BoundedArea area = BoundedArea.of(min, max);
		check(site.canUseBounds(area), "The work area of " + BuiltInRegistries.BLOCK.getKey(block) + " was refused");
		site.setBounds(area);
		return site;
	}

	private static void give(BoundedWorksiteBlockEntity site, ItemStack stack) {
		// The output comes first, and takes everything.
		for (int slot = site.getContainerSize() - 1; slot >= 0; slot--) {
			if (site.getItem(slot).isEmpty() && site.canPlaceItem(slot, stack)) {
				site.setItem(slot, stack);
				return;
			}
		}
		check(false, "There is no slot for " + stack);
	}

	/** Every kind of tree, all at once and each with its own farm. Nothing of them may stay in the air, and nothing of the others may be taken. */
	private void testTrees() {
		record Kind(String feature, Block soil, List<Item> wood) {
		}
		List<Kind> kinds = List.of(
				new Kind("oak", Blocks.GRASS_BLOCK, List.of(Items.OAK_LOG)), new Kind("fancy_oak", Blocks.GRASS_BLOCK, List.of(Items.OAK_LOG)),
				new Kind("birch", Blocks.GRASS_BLOCK, List.of(Items.BIRCH_LOG)), new Kind("spruce", Blocks.GRASS_BLOCK, List.of(Items.SPRUCE_LOG)),
				new Kind("mega_spruce", Blocks.GRASS_BLOCK, List.of(Items.SPRUCE_LOG)), new Kind("jungle_tree", Blocks.GRASS_BLOCK, List.of(Items.JUNGLE_LOG)),
				new Kind("mega_jungle_tree", Blocks.GRASS_BLOCK, List.of(Items.JUNGLE_LOG)), new Kind("acacia", Blocks.GRASS_BLOCK, List.of(Items.ACACIA_LOG)),
				new Kind("dark_oak", Blocks.GRASS_BLOCK, List.of(Items.DARK_OAK_LOG)), new Kind("cherry", Blocks.GRASS_BLOCK, List.of(Items.CHERRY_LOG)),
				new Kind("mangrove", Blocks.GRASS_BLOCK, List.of(Items.MANGROVE_LOG)), new Kind("pale_oak", Blocks.GRASS_BLOCK, List.of(Items.PALE_OAK_LOG)),
				new Kind("azalea_tree", Blocks.GRASS_BLOCK, List.of(Items.OAK_LOG)), new Kind("crimson_fungus_planted", Blocks.CRIMSON_NYLIUM, List.of(Items.CRIMSON_STEM)),
				new Kind("warped_fungus_planted", Blocks.WARPED_NYLIUM, List.of(Items.WARPED_STEM)), new Kind("huge_red_mushroom", Blocks.MYCELIUM, List.of(Items.RED_MUSHROOM)),
				new Kind("huge_brown_mushroom", Blocks.MYCELIUM, List.of(Items.BROWN_MUSHROOM)), new Kind("chorus_plant", Blocks.END_STONE, List.of(Items.CHORUS_FLOWER)));
		// High above the rest, so that nothing else is in the way.
		Function<Integer, BlockPos> place = i -> ground.offset(-75 + i % 6 * 30, 60, -30 + i / 6 * 30);
		game.getServer().runCommand("gamerule random_tick_speed 0");
		game.getServer().runCommand("forceload add %d %d %d %d".formatted(ground.getX() - 95, ground.getZ() - 50, ground.getX() + 95, ground.getZ() + 50));
		context.waitTicks(100);
		int[] parts = new int[kinds.size()];
		for (int i = 0; i < kinds.size(); i++) {
			BlockPos soil = place.apply(i);
			Kind kind = kinds.get(i);
			game.getServer().runOnServer(server -> {
				for (BlockPos pos : BlockPos.betweenClosed(soil.offset(-4, -2, -4), soil.offset(4, 0, 4))) {
					server.overworld().setBlockAndUpdate(pos, kind.soil.defaultBlockState());
				}
			});
			// Some features depend on luck and refuse now and then.
			// And a tree where the farm goes would be cut in two by it.
			for (int attempt = 0; attempt < 60 && (parts(soil) == 0 || !game.getServer().computeOnServer(server -> server.overworld().getBlockState(soil.offset(0, 1, -2)).isAir())); attempt++) {
				game.getServer().runOnServer(server -> BlockPos.betweenClosed(soil.offset(-14, 1, -14), soil.offset(14, 40, 14))
						.forEach(pos -> server.overworld().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS)));
				game.getServer().runCommand("place feature minecraft:%s %d %d %d".formatted(kind.feature, soil.getX(), soil.getY() + 1, soil.getZ()));
			}
			parts[i] = parts(soil);
			check(game.getServer().computeOnServer(server -> server.overworld().getBlockState(soil.offset(0, 1, -2)).isAir()), "There is no room for the farm of " + kind.feature);
			check(parts[i] > 0, "There is no " + kind.feature);
			game.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos site = soil.offset(0, 1, -2);
				level.setBlockAndUpdate(site, Blocks.AIR.defaultBlockState());
				place(level, site, AWBlocks.TREE_FARM, soil.offset(-1, 1, -1), soil.offset(2, 1, 2));
			});
		}
		game.getServer().runCommand("tp @a %d %d %d 0 45".formatted(ground.getX(), ground.getY() + 95, ground.getZ() - 60));
		context.waitTicks(40);
		context.takeScreenshot("trees");
		for (int round = 0; round < 400; round++) {
			game.getServer().runOnServer(server -> {
				for (int i = 0; i < kinds.size(); i++) {
					((BoundedWorksiteBlockEntity) server.overworld().getBlockEntity(place.apply(i).offset(0, 1, -2))).addEnergy(150);
				}
			});
			context.waitTicks(5);
			if (round % 20 == 0 && java.util.stream.IntStream.range(0, kinds.size()).allMatch(i -> parts(place.apply(i)) == 0)) {
				break;
			}
		}
		context.takeScreenshot("trees_later");
		StringBuilder problems = new StringBuilder();
		for (int i = 0; i < kinds.size(); i++) {
			BlockPos soil = place.apply(i);
			Kind kind = kinds.get(i);
			String had = parts[i] + " blocks";
			int left = parts(soil);
			String found = game.getServer().computeOnServer(server -> contents((Container) server.overworld().getBlockEntity(soil.offset(0, 1, -2))));
			boolean wood = game.getServer().computeOnServer(server -> kind.wood.stream().allMatch(item -> ((Container) server.overworld().getBlockEntity(soil.offset(0, 1, -2))).countItem(item) > 0));
			String line = kind.feature + ": " + had + ", " + left + " left, " + found;
			System.out.println("TREE " + line);
			// Some of the warts below the cap of a fungus grow without touching anything.
			boolean loose = kind.feature.contains("fungus") && left <= 6;
			if (left > 0 && !loose || !wood && !kind.feature.contains("mushroom") && !kind.feature.contains("chorus")) {
				problems.append(line).append(left > 0 ? " " + game.getServer().computeOnServer(server -> partsAt(server.overworld(), soil).limit(6).map(pos -> pos.subtract(soil) + " " + server.overworld().getBlockState(pos)).toList().toString()) : "").append('\n');
			}
		}
		game.getServer().runCommand("forceload remove all");
		game.getServer().runCommand("gamerule random_tick_speed 3");
		check(problems.isEmpty(), "Trees:\n" + problems);
	}

	private static java.util.stream.Stream<BlockPos> partsAt(ServerLevel level, BlockPos soil) {
		return BlockPos.betweenClosedStream(soil.offset(-14, 1, -14), soil.offset(14, 40, 14)).map(BlockPos::immutable).filter(pos -> {
			BlockState state = level.getBlockState(pos);
			return state.is(net.minecraft.tags.BlockTags.LOGS) || state.is(net.minecraft.tags.BlockTags.LEAVES) || state.is(net.minecraft.tags.BlockTags.WART_BLOCKS) || state.is(Blocks.SHROOMLIGHT)
					|| state.is(Blocks.MUSHROOM_STEM) || state.is(Blocks.RED_MUSHROOM_BLOCK) || state.is(Blocks.BROWN_MUSHROOM_BLOCK) || state.is(Blocks.CHORUS_PLANT)
					// The farm plants those on the ground again.
					|| state.is(Blocks.CHORUS_FLOWER) && pos.getY() > soil.getY() + 1 || state.is(Blocks.MANGROVE_ROOTS);
		});
	}

	private int parts(BlockPos soil) {
		return game.getServer().computeOnServer(server -> (int) partsAt(server.overworld(), soil).count());
	}

	/** Hired workers do all the work here, nothing else gives energy. */
	private void testWorkers() {
		BlockPos crops = ground.offset(-8, 0, 2);
		BlockPos quarry = ground.offset(6, 0, 2);
		BlockPos farm = crops.offset(1, 1, -1);
		BlockPos digger = quarry.offset(1, 1, -1);
		List<UUID> workers = game.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			for (BlockPos pos : BlockPos.betweenClosed(crops, crops.offset(3, 0, 3))) {
				level.setBlockAndUpdate(pos, Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
				level.setBlockAndUpdate(pos.above(), ((CropBlock) Blocks.WHEAT).getStateForAge(7));
			}
			place(level, farm, AWBlocks.CROP_FARM, crops.above(), crops.offset(3, 1, 3));
			place(level, digger, AWBlocks.QUARRY, quarry.above(), quarry.offset(3, 1, 3));
			return List.of(hireFor(level, farm, Items.IRON_HOE, "farmer"), hireFor(level, digger, Items.IRON_PICKAXE, "miner"));
		});
		NpcTest.waitUntil(context, game, workers.get(0), 3000, npc -> ((Container) npc.level().getBlockEntity(farm)).countItem(Items.WHEAT) >= 5, "The farmer did not harvest");
		context.takeScreenshot("workers");
		NpcTest.waitUntil(context, game, workers.get(1), 3000, npc -> ((Container) npc.level().getBlockEntity(digger)).countItem(Items.DIRT) >= 5, "The miner did not dig");
		context.takeScreenshot("workers_later");
	}

	static UUID hireFor(ServerLevel level, BlockPos site, Item tool, String job) {
		ServerPlayer player = player(level.getServer());
		PlayerOwnedNpc npc = NpcTest.hire(player, NpcRole.WORKER, site.offset(4, -1, -2));
		npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tool));
		check(npc.getJobName().equals(job), "A worker with " + tool + " is a " + npc.getJobName());
		ItemStack order = new ItemStack(AWItems.WORK_ORDER);
		player.setShiftKeyDown(true);
		useOn(player, order, site);
		player.setShiftKeyDown(false);
		player.closeContainer();
		check(order.has(AWComponents.WORK_ORDER), "The work order was not written");
		npc.getItems().setItem(PlayerOwnedNpc.ORDER_SLOT, order);
		npc.upkeep().add(24000);
		return npc.getUUID();
	}

	private void testFarms() {
		BlockPos crops = ground.offset(-14, 0, 0);
		BlockPos trees = ground.offset(-8, 0, 0);
		BlockPos fruit = ground.offset(-2, 0, 0);
		BlockPos animals = ground.offset(4, 0, 0);
		BlockPos fish = ground.offset(10, 0, 0);
		BlockPos quarry = ground.offset(-14, 0, 8);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (BlockPos pos : BlockPos.betweenClosed(crops, crops.offset(3, 0, 3))) {
				level.setBlockAndUpdate(pos, Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
				level.setBlockAndUpdate(pos.above(), ((CropBlock) Blocks.WHEAT).getStateForAge(7));
			}
			place(level, crops.offset(1, 1, -1), AWBlocks.CROP_FARM, crops.above(), crops.offset(3, 1, 3));

			for (int y = 1; y <= 5; y++) {
				level.setBlockAndUpdate(trees.offset(1, y, 1), Blocks.OAK_LOG.defaultBlockState());
			}
			give(place(level, trees.offset(1, 1, -1), AWBlocks.TREE_FARM, trees.above(), trees.offset(3, 1, 3)), new ItemStack(Items.OAK_SAPLING, 8));

			level.setBlockAndUpdate(fruit.offset(2, 1, 2), Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(BlockStateProperties.AGE_3, 3));
			place(level, fruit.offset(1, 1, -1), AWBlocks.FRUIT_FARM, fruit.above(), fruit.offset(3, 1, 3));

			for (BlockPos pos : BlockPos.betweenClosed(animals.offset(-1, 1, -1), animals.offset(4, 1, 4))) {
				if (pos.getX() == animals.getX() - 1 || pos.getX() == animals.getX() + 4 || pos.getZ() == animals.getZ() - 1 || pos.getZ() == animals.getZ() + 4) {
					level.setBlockAndUpdate(pos, Blocks.OAK_FENCE.defaultBlockState());
				}
			}
			for (int i = 0; i < 2; i++) {
				EntityTypes.COW.spawn(level, animals.offset(1 + i, 1, 1), EntitySpawnReason.COMMAND);
			}
			give(place(level, animals.offset(1, 1, -1), AWBlocks.ANIMAL_FARM, animals.above(), animals.offset(3, 1, 3)), new ItemStack(Items.WHEAT, 16));

			// So that no cow jumps out over the block.
			level.setBlockAndUpdate(animals.offset(1, 2, -1), Blocks.OAK_FENCE.defaultBlockState());

			for (BlockPos pos : BlockPos.betweenClosed(fish.below(2), fish.offset(3, 0, 3))) {
				level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
			}
			// Without ink.
			place(level, fish.offset(1, 1, -1), AWBlocks.FISH_FARM, fish.above(), fish.offset(3, 1, 3)).changeSetting(1, 0);

			BoundedWorksiteBlockEntity digger = place(level, quarry.offset(1, 1, -1), AWBlocks.QUARRY, quarry.above(), quarry.offset(3, 1, 3));
			check(digger.possibleUpgrades().contains(StandardUpgrade.QUARRY_MEDIUM), "A quarry can't be made bigger");
		});
		BlockPos[] sites = {crops, trees, fruit, animals, fish, quarry};
		for (int i = 0; i < 40; i++) {
			game.getServer().runOnServer(server -> {
				for (BlockPos pos : sites) {
					((BoundedWorksiteBlockEntity) server.overworld().getBlockEntity(pos.offset(1, 1, -1))).addEnergy(150);
				}
			});
			context.waitTicks(10);
			if (i == 0) {
				context.takeScreenshot("farms");
			}
		}
		context.takeScreenshot("farms_later");
		// How long fishing takes depends on luck.
		for (int i = 0; i < 300 && game.getServer().computeOnServer(server -> ((Container) server.overworld().getBlockEntity(fish.offset(1, 1, -1))).isEmpty()); i++) {
			game.getServer().runOnServer(server -> ((BoundedWorksiteBlockEntity) server.overworld().getBlockEntity(fish.offset(1, 1, -1))).addEnergy(150));
			context.waitTicks(20);
		}
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			Function<BlockPos, BoundedWorksiteBlockEntity> site = pos -> (BoundedWorksiteBlockEntity) level.getBlockEntity(pos.offset(1, 1, -1));
			StringBuilder report = new StringBuilder();
			for (BlockPos pos : sites) {
				report.append(level.getBlockState(pos.offset(1, 1, -1)).getBlock().getDescriptionId()).append(": ").append(contents(site.apply(pos))).append('\n');
			}
			System.out.println("Worksites: " + report);
			check(site.apply(crops).countItem(Items.WHEAT) >= 10, "The crop farm did not harvest\n" + report);
			check(level.getBlockState(crops.above()).is(Blocks.WHEAT), "The crop farm did not plant again");
			check(site.apply(trees).countItem(Items.OAK_LOG) == 5, "The tree farm did not harvest\n" + report);
			check(site.apply(trees).countItem(Items.OAK_SAPLING) < 8, "The tree farm did not plant\n" + report);
			// It plants the berries again.
			check(site.apply(fruit).countItem(Items.SWEET_BERRIES) > 0 || BlockPos.betweenClosedStream(fruit.above(), fruit.offset(3, 1, 3)).filter(pos -> level.getBlockState(pos).is(Blocks.SWEET_BERRY_BUSH)).count() > 1, "The fruit farm did not harvest\n" + report);
			check(level.getEntitiesOfClass(Cow.class, new AABB(animals).inflate(32)).size() > 2 || site.apply(animals).countItem(Items.BEEF) > 0, "The animal farm did not breed\n" + report);
			check(!site.apply(fish).isEmpty(), "The fish farm did not catch anything\n" + report);
			check(site.apply(quarry).countItem(Items.DIRT) > 0, "The quarry did not dig\n" + report);
		});
		// Close enough to keep the screen open.
		look(-13, 3, -4, 0, 25);
		open(crops.offset(1, 1, -1), WorksiteMenu.class, "worksite_screen");
		for (Class<?> screen : List.of(WorksiteSidesScreen.class, WorksiteBoundsScreen.class)) {
			context.clickScreenButton(screen == WorksiteSidesScreen.class ? "gui.ancientwarfare.worksite.sides" : "gui.ancientwarfare.worksite.bounds");
			context.waitForScreen((Class) screen);
			context.takeScreenshot(screen.getSimpleName());
			context.runOnClient(client -> client.gui.screen().onClose());
			context.waitForScreen((Class) WorksiteScreen.class);
		}
		game.getServer().runOnServer(server -> player(server).closeContainer());
	}

	private static String contents(Container container) {
		StringBuilder text = new StringBuilder();
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			if (!container.getItem(slot).isEmpty()) {
				text.append(container.getItem(slot)).append(", ");
			}
		}
		return text.toString();
	}

	private static void put(ServerLevel level, BlockPos pos, Block block, Direction facing) {
		BlockState state = block.defaultBlockState();
		level.setBlockAndUpdate(pos, state.hasProperty(TorqueBlock.FACING) ? state.setValue(TorqueBlock.FACING, facing) : state);
	}

	/** Power from a crank and a steam engine goes through a flywheel to a crafting table. */
	private void testTorque() {
		BlockPos line = ground.offset(4, 3, 2);
		BlockPos wheel = ground.offset(-8, 3, 4);
		BlockPos windmill = ground.offset(-2, 4, 6);
		// West is on the right, because we look to the south.
		Direction along = Direction.WEST;
		// Every part fills up before the flywheel does, so that these are small.
		TorqueTier tier = TorqueTier.LIGHT;
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			put(level, line, AWBlocks.HAND_CRANKED_GENERATOR, along);
			put(level, line.relative(along, 1), AWBlocks.TORQUE_SHAFTS.get(TorqueTier.LIGHT), along);
			put(level, line.relative(along, 2), AWBlocks.TORQUE_SHAFTS.get(TorqueTier.LIGHT), along);
			put(level, line.relative(along, 3), AWBlocks.TORQUE_JUNCTIONS.get(tier), along);
			put(level, line.relative(along, 3).north(), AWBlocks.STIRLING_GENERATOR, Direction.SOUTH);
			put(level, line.relative(along, 4), AWBlocks.FLYWHEEL_CONTROLLERS.get(tier), along);
			for (BlockPos pos : BlockPos.betweenClosed(line.relative(along, 4).offset(-1, -2, -1), line.relative(along, 4).offset(1, -1, 1))) {
				put(level, pos, AWBlocks.FLYWHEEL_STORAGES.get(tier), along);
			}
			put(level, line.relative(along, 5), AWBlocks.TORQUE_DISTRIBUTORS.get(tier), along);
			put(level, line.relative(along, 5).above(), AWBlocks.TORQUE_SHAFTS.get(tier), Direction.UP);
			put(level, line.relative(along, 6), AWBlocks.AUTO_CRAFTING, along);
			((Container) level.getBlockEntity(line.relative(along, 3).north())).setItem(0, new ItemStack(Items.COAL, 4));
			AutoCraftingBlockEntity table = (AutoCraftingBlockEntity) level.getBlockEntity(line.relative(along, 6));
			table.setItem(0, new ItemStack(Items.OAK_LOG));
			table.setItem(AutoCraftingBlockEntity.FIRST_STORAGE_SLOT, new ItemStack(Items.OAK_LOG, 3));

			put(level, wheel, AWBlocks.WATERWHEEL_GENERATOR, Direction.NORTH);
			// The glass keeps the water in a single column.
			BlockPos source = wheel.south().east().above(2);
			for (Direction side : Direction.Plane.HORIZONTAL) {
				level.setBlockAndUpdate(source.relative(side), Blocks.GLASS.defaultBlockState());
			}
			level.setBlockAndUpdate(source, Blocks.WATER.defaultBlockState());

			for (BlockPos pos : BlockPos.betweenClosed(windmill.offset(-3, -3, 1), windmill.offset(3, 3, 1))) {
				put(level, pos, AWBlocks.WINDMILL_BLADE, Direction.NORTH);
			}
			put(level, windmill, AWBlocks.WINDMILL_GENERATOR, Direction.NORTH);
		});
		for (int i = 0; i < 20; i++) {
			game.getServer().runOnServer(server -> ((HandCrankedGeneratorBlockEntity) server.overworld().getBlockEntity(line)).addEnergy(50));
			context.waitTicks(10);
		}
		look(0, 6, -4, 0, 25);
		context.takeScreenshot("torque");
		look(4, 5, 0, 60, 20);
		context.takeScreenshot("torque_close");
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			AutoCraftingBlockEntity table = (AutoCraftingBlockEntity) level.getBlockEntity(line.relative(along, 6));
			FlywheelStorageBlockEntity flywheel = ((FlywheelStorageBlockEntity) level.getBlockEntity(line.relative(along, 4).below())).getController();
			check(flywheel != null && flywheel.getWidth() == 3 && flywheel.getHeight() == 2, "The flywheel was not complete");
			StirlingGeneratorBlockEntity stirling = (StirlingGeneratorBlockEntity) level.getBlockEntity(line.relative(along, 3).north());
			WaterwheelGeneratorBlockEntity waterwheel = (WaterwheelGeneratorBlockEntity) level.getBlockEntity(wheel);
			WindmillGeneratorBlockEntity mill = (WindmillGeneratorBlockEntity) level.getBlockEntity(windmill);
			String report = "table " + table.getEnergy() + " " + contents(table) + " flywheel " + flywheel.getEnergy() + " stirling " + stirling.getStatus().getString()
					+ " wheel " + waterwheel.getStatus().getString() + " mill " + mill.getStatus().getString();
			System.out.println("Torque: " + report);
			check(table.countItem(Items.OAK_PLANKS) == 12, "The crafting table did not work: " + report);
			check(table.countItem(Items.OAK_LOG) == 1, "The crafting table used the wrong items: " + report);
			check(flywheel.getEnergy() > 0, "The flywheel is empty: " + report);
			check(stirling.getBurnTime() > 0, "The stirling generator does not burn: " + report);
			check(waterwheel.hasWheel() && waterwheel.getTorqueStored(Direction.NORTH) > 0, "The waterwheel does not work: " + report);
			check(mill.getTorqueStored(Direction.NORTH) > 0, "The windmill does not work: " + report);
			useOn(player(server), ItemStack.EMPTY, line.relative(along, 6));
			check(player(server).containerMenu instanceof AutoCraftingMenu, "The crafting table did not open");
		});
		context.waitTicks(10);
		context.takeScreenshot("auto_crafting");
		game.getServer().runOnServer(server -> {
			player(server).closeContainer();
			useOn(player(server), ItemStack.EMPTY, line.relative(along, 3).north());
			check(player(server).containerMenu instanceof StirlingGeneratorMenu, "The stirling generator did not open");
		});
		context.waitTicks(10);
		context.takeScreenshot("stirling");
		game.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.closeContainer();
			int slot = 0;
			for (Block block : List.of(AWBlocks.TORQUE_SHAFTS.get(TorqueTier.LIGHT), AWBlocks.TORQUE_JUNCTIONS.get(TorqueTier.HEAVY), AWBlocks.FLYWHEEL_CONTROLLERS.get(tier),
					AWBlocks.FLYWHEEL_STORAGES.get(TorqueTier.LIGHT), AWBlocks.HAND_CRANKED_GENERATOR, AWBlocks.STIRLING_GENERATOR, AWBlocks.WATERWHEEL_GENERATOR, AWBlocks.WINDMILL_GENERATOR, AWBlocks.WINDMILL_BLADE)) {
				player.getInventory().setItem(slot++, new ItemStack(block));
			}
		});
		look(-8, 5, 0, 0, 15);
		context.takeScreenshot("generators");
		game.getServer().runOnServer(server -> player(server).getInventory().clearContent());
	}

	private static <T extends BlockEntity> T at(ServerLevel level, BlockPos pos, Class<T> type) {
		return type.cast(level.getBlockEntity(pos));
	}

	private void open(BlockPos pos, Class<?> menu, String screenshot) {
		game.getServer().runOnServer(server -> {
			player(server).closeContainer();
			useOn(player(server), ItemStack.EMPTY, pos);
			check(menu.isInstance(player(server).containerMenu), "The wrong screen opened for " + screenshot + ": " + player(server).containerMenu);
		});
		context.waitTicks(10);
		context.takeScreenshot(screenshot);
	}

	private void testWarehouse() {
		BlockPos control = ground.offset(0, 1, 1);
		BlockPos small = ground.offset(-1, 1, 3);
		BlockPos large = ground.offset(1, 1, 3);
		BlockPos door = ground.offset(0, 1, 3);
		BlockPos viewer = ground.offset(-1, 1, 2);
		BlockPos linker = ground.offset(6, 1, 3);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			place(level, control, AWBlocks.WAREHOUSE_CONTROL, ground.offset(-2, 1, 2), ground.offset(2, 1, 5));
			level.setBlockAndUpdate(small, AWBlocks.WAREHOUSE_STORAGES.get(WarehouseStorageBlock.Size.SMALL).defaultBlockState());
			level.setBlockAndUpdate(large, AWBlocks.WAREHOUSE_STORAGES.get(WarehouseStorageBlock.Size.LARGE).defaultBlockState());
			level.setBlockAndUpdate(door, AWBlocks.WAREHOUSE_INTERFACE.defaultBlockState());
			level.setBlockAndUpdate(control.above(), AWBlocks.WAREHOUSE_CRAFTING.defaultBlockState());
			level.setBlockAndUpdate(viewer, AWBlocks.WAREHOUSE_STOCK_VIEWER.defaultBlockState());
			level.setBlockAndUpdate(linker.south(), Blocks.STONE.defaultBlockState());

			ItemStack link = new ItemStack(AWBlocks.WAREHOUSE_STOCK_LINKER);
			useOn(player, link, control);
			check(link.has(AWComponents.LINKED_WAREHOUSE) && link.getCount() == 1, "The linker was not linked");
			level.setBlockAndUpdate(linker, AWBlocks.WAREHOUSE_STOCK_LINKER.defaultBlockState());
			at(level, linker, StockLinkerBlockEntity.class).applyComponentsFromItemStack(link);
			level.setBlockAndUpdate(linker.south().above(), Blocks.REDSTONE_LAMP.defaultBlockState());

			at(level, small, WarehouseStorageBlockEntity.class).getFilters().set(0, new ItemStack(Items.IRON_INGOT), 1);
			WarehouseBlockEntity warehouse = at(level, control, WarehouseBlockEntity.class);
			check(warehouse.getMaxWidth() == 5, "The area of a warehouse without upgrades can be " + warehouse.getMaxWidth() + " wide");
			warehouse.installUpgrade(StandardUpgrade.SIZE_MEDIUM);
			check(warehouse.getMaxWidth() == 9, "The area of a warehouse with the medium upgrade can be " + warehouse.getMaxWidth() + " wide");
			warehouse.installUpgrade(StandardUpgrade.SIZE_LARGE);
			check(warehouse.getMaxWidth() == 16, "The area of a warehouse with the large upgrade can be " + warehouse.getMaxWidth() + " wide");
			warehouse.removeUpgrade(StandardUpgrade.SIZE_LARGE);
			warehouse.removeUpgrade(StandardUpgrade.SIZE_MEDIUM);
			warehouse.addEnergy(150);
			check(warehouse.insert(new ItemStack(Items.IRON_INGOT, 64)).isEmpty(), "The warehouse did not take iron");
			check(warehouse.insert(new ItemStack(Items.OAK_PLANKS, 64)).isEmpty(), "The warehouse did not take planks");
			check(at(level, small, WarehouseStorageBlockEntity.class).getContents().size() == 1, "The filter of the storage does not work");
			check(warehouse.getCapacity() == 4 * 9 * 64, "The capacity is " + warehouse.getCapacity());

			WarehouseInterfaceBlockEntity gate = at(level, door, WarehouseInterfaceBlockEntity.class);
			gate.setItem(3, new ItemStack(Items.COBBLESTONE, 32));
			gate.getFilters().set(0, new ItemStack(Items.IRON_INGOT), 10);
			at(level, viewer, StockViewerBlockEntity.class).getFilters().set(0, new ItemStack(Items.IRON_INGOT), 1);
			at(level, viewer, StockViewerBlockEntity.class).getFilters().set(1, new ItemStack(Items.OAK_PLANKS), 1);
			StockLinkerBlockEntity sign = at(level, linker, StockLinkerBlockEntity.class);
			sign.getFilters().set(0, new ItemStack(Items.IRON_INGOT), 60);
			sign.cycleComparison(0, false);
			sign.cycleComparison(0, false);
		});
		context.waitTicks(40);
		look(0, 3, -2, 0, 25);
		context.takeScreenshot("warehouse");
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			WarehouseBlockEntity warehouse = at(level, control, WarehouseBlockEntity.class);
			WarehouseInterfaceBlockEntity gate = at(level, door, WarehouseInterfaceBlockEntity.class);
			check(gate.countItem(Items.IRON_INGOT) == 10 && gate.countItem(Items.COBBLESTONE) == 0, "The interface has " + contents(gate));
			check(warehouse.count(ItemKey.of(new ItemStack(Items.COBBLESTONE))) == 32 && warehouse.count(ItemKey.of(new ItemStack(Items.IRON_INGOT))) == 54, "The warehouse has the wrong items");
			check(at(level, viewer, StockViewerBlockEntity.class).getCount(0) == 54, "The viewer shows " + at(level, viewer, StockViewerBlockEntity.class).getCount(0));
			check(level.getBlockState(linker).getValue(StockLinkerBlock.LIT), "The linker gives no signal for less than 60 iron");
			// What a courier does.
			SidedContainer view = SidedContainer.at(level, control, Direction.UP);
			SimpleContainer backpack = new SimpleContainer(9);
			check(view.moveTo(SidedContainer.of(backpack), stack -> stack.is(Items.OAK_PLANKS), 20) == 20 && warehouse.count(ItemKey.of(new ItemStack(Items.OAK_PLANKS))) == 44, "A courier could not take planks");
			check(SidedContainer.at(level, control, Direction.UP).insert(new ItemStack(Items.OAK_PLANKS, 20)).isEmpty() && warehouse.count(ItemKey.of(new ItemStack(Items.OAK_PLANKS))) == 64, "A courier could not bring planks");

			WarehouseCraftingBlockEntity table = at(level, control.above(), WarehouseCraftingBlockEntity.class);
			for (int slot : new int[]{0, 1, 3, 4}) {
				table.setItem(slot, new ItemStack(Items.OAK_PLANKS));
			}
		});
		open(control.above(), WarehouseCraftingMenu.class, "warehouse_crafting");
		game.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.containerMenu.clicked(0, 0, ContainerInput.PICKUP, player);
			check(player.containerMenu.getCarried().is(Items.CRAFTING_TABLE), "The table did not craft");
			player.containerMenu.setCarried(ItemStack.EMPTY);
			check(at(server.overworld(), control, WarehouseBlockEntity.class).count(ItemKey.of(new ItemStack(Items.OAK_PLANKS))) == 60, "The table did not use the warehouse");
		});
		open(control, WarehouseMenu.class, "warehouse_screen");
		context.runOnClient(client -> {
			StoredItemsMenu menu = (StoredItemsMenu) client.player.containerMenu;
			int id = -1;
			for (StoredItemsPayload.Entry entry : menu.getEntries()) {
				id = entry.item().is(Items.COBBLESTONE) ? entry.id() : id;
			}
			check(id >= 0 && menu.getStoredCount() == 54 + 60 + 32, "The list is wrong: " + menu.getStoredCount());
			menu.sendDataToServer(StoredItemsMenu.CLICK, new StoredItemsMenu.Click(id, true, false));
		});
		context.waitTicks(5);
		context.runOnClient(client -> check(client.player.containerMenu.getCarried().is(Items.COBBLESTONE) && client.player.containerMenu.getCarried().getCount() == 16, "Half a stack was not taken"));
		context.runOnClient(client -> ((StoredItemsMenu) client.player.containerMenu).sendDataToServer(StoredItemsMenu.CLICK, new StoredItemsMenu.Click(-1, false, false)));
		context.waitTicks(5);
		context.runOnClient(client -> check(client.player.containerMenu.getCarried().isEmpty() && ((StoredItemsMenu) client.player.containerMenu).getStoredCount() == 146, "The items were not put back"));
		open(small, WarehouseStorageMenu.class, "warehouse_storage");
		open(door, WarehouseInterfaceMenu.class, "warehouse_interface");
		open(linker, StockSignMenu.class, "stock_linker");
		game.getServer().runOnServer(server -> player(server).closeContainer());
	}

	private void testMail() {
		BlockPos from = ground.offset(-1, 1, 1);
		BlockPos to = ground.offset(1, 1, 1);
		BlockPos loader = ground.offset(3, 1, 1);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			MailData mail = MailData.get(server);
			mail.addName(null, "Castle");
			mail.addName(null, "Farm");
			for (BlockPos pos : List.of(from, to)) {
				level.setBlockAndUpdate(pos, AWBlocks.MAILBOX.defaultBlockState());
				at(level, pos, MailboxBlockEntity.class).setOwner(player(server).getUUID());
			}
			at(level, from, MailboxBlockEntity.class).setName(false, "Castle");
			at(level, from, MailboxBlockEntity.class).setName(true, "Farm");
			at(level, to, MailboxBlockEntity.class).setName(false, "Farm");
			check(SidedContainer.at(level, from, Direction.UP).insert(new ItemStack(Items.BREAD, 5)).isEmpty(), "The mailbox did not take the bread");
			level.setBlockAndUpdate(loader, AWBlocks.CHUNK_LOADER_DELUXE.defaultBlockState());
			level.setBlockAndUpdate(loader.east(), AWBlocks.CHUNK_LOADER_SIMPLE.defaultBlockState());
			check(ChunkLoaders.get(level).of(loader).size() == 1 && ChunkLoaders.get(level).of(loader.east()).size() == 9, "The chunk loaders don't load chunks");
			level.removeBlock(loader.east(), false);
			check(ChunkLoaders.get(level).of(loader.east()).isEmpty(), "The chunk loader still works without the block");
		});
		context.waitTicks(10);
		game.getServer().runOnServer(server -> check(at(server.overworld(), to, MailboxBlockEntity.class).isEmpty(), "The mail was too fast"));
		context.waitTicks(20);
		game.getServer().runOnServer(server -> check(SidedContainer.at(server.overworld(), to, Direction.DOWN).count(stack -> stack.is(Items.BREAD)) == 5, "The bread did not arrive"));
		look(0, 3, -3, 0, 25);
		open(to, MailboxMenu.class, "mailbox");
		context.clickScreenButton("gui.ancientwarfare.worksite.sides");
		context.waitForScreen((Class) WorksiteSidesScreen.class);
		context.runOnClient(client -> client.gui.screen().onClose());
		context.clickScreenButton("Farm");
		context.waitForScreen((Class) MailboxNamesScreen.class);
		context.waitTicks(3);
		context.takeScreenshot("mailbox_names");
		open(loader, ChunkLoaderMenu.class, "chunk_loader_before");
		context.runOnClient(client -> client.gameMode.handleInventoryButtonClick(client.player.containerMenu.containerId, 0));
		context.waitTicks(5);
		context.takeScreenshot("chunk_loader");
		game.getServer().runOnServer(server -> {
			check(ChunkLoaders.get(server.overworld()).of(loader).size() == 2, "The chunk was not chosen");
			player(server).closeContainer();
			server.overworld().removeBlock(loader, false);
		});
	}
}
