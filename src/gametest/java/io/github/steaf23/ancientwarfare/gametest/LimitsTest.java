package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.automation.crafting.AutoCraftingBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.FlywheelStorageBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.HandCrankedGeneratorBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.StirlingGeneratorBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueBlock;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueTier;
import io.github.steaf23.ancientwarfare.automation.warehouse.ItemKey;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseInterfaceBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseStorageBlock;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseStorageBlockEntity;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.crafting.EngineeringStationBlockEntity;
import io.github.steaf23.ancientwarfare.core.crafting.ResearchRecipe;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.research.PlayerResearch;
import io.github.steaf23.ancientwarfare.core.research.ResearchData;
import io.github.steaf23.ancientwarfare.core.research.ResearchGoal;
import io.github.steaf23.ancientwarfare.vehicle.VehicleArmor;
import io.github.steaf23.ancientwarfare.vehicle.VehicleItems;
import io.github.steaf23.ancientwarfare.vehicle.VehicleStats;
import io.github.steaf23.ancientwarfare.vehicle.VehicleType;
import io.github.steaf23.ancientwarfare.vehicle.VehicleUpgrade;
import io.github.steaf23.ancientwarfare.vehicle.WarVehicle;
import io.github.steaf23.ancientwarfare.worksite.core.AbstractWorksiteBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedArea;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedWorksiteBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.core.WorksiteUpgrade;
import io.github.steaf23.ancientwarfare.worksite.upgrade.StandardUpgrade;
import io.github.steaf23.ancientwarfare.worksite.upgrade.WorksiteUpgradeItem;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;

/** Recipes from the first item to the last, full and empty machines, many of them at once, breaking them while they work, and leaving the world. */
class LimitsTest {
	private static final int TESTS = 11;

	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	private final BlockPos ground;
	private final List<String> problems = new ArrayList<>();
	private int count;

	LimitsTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
	}

	void run() {
		if (!SmokeTest.shouldRun("limits")) {
			return;
		}
		game.getServer().runCommand("gamerule spawn_mobs false");
		step("every recipe in the engineering station", this::testStation);
		step("every recipe in a furnace", this::testFurnace);
		step("every recipe in the auto crafting table", this::testAutoCrafting);
		step("the ingredients or the room run out", this::testRunsOut);
		step("nothing is lost when a full block breaks", this::testContents);
		step("upgrades of worksites", this::testWorksiteUpgrades);
		step("upgrades and armor of vehicles", this::testVehicleUpgrades);
		step("flywheel broken while it works", this::testFlywheel);
		step("wheels broken while they work", this::testWheels);
		step("warehouse broken while it works", this::testWarehouse);
		step("many machines at once", this::testMany);
		game.getServer().runCommand("gamerule spawn_mobs true");
		Clicks.log("limits: " + count + " of " + TESTS + " tests, " + problems.size() + " problems");
		check(problems.isEmpty() && count == TESTS, "Limits: " + String.join("\n", problems));
	}

	private void step(String name, Runnable test) {
		clear();
		game.getServer().runCommand("gamemode survival @a");
		game.getServer().runCommand("time set noon");
		game.getServer().runCommand("tp @a %d %d %d 0 30".formatted(ground.getX(), ground.getY() + 1, ground.getZ() - 4));
		context.waitTicks(20);
		try {
			test.run();
			check(game.getServer().computeOnServer(server -> player(server).isAlive()), "The player died");
			Clicks.log("limits: " + name + " ok");
		} catch (Throwable e) {
			problems.add(name + ": " + e.getMessage());
			Clicks.log("limits: " + name + " FAILED: " + e);
			e.printStackTrace(System.out);
			context.takeScreenshot("limits_failed_" + count);
		}
		count++;
	}

	private void clear() {
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			player(server).closeContainer();
			player(server).getInventory().clearContent();
			for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-20, 1, -6), ground.offset(20, 9, 30))) {
				if (!level.getBlockState(pos).isAir()) {
					level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
				}
			}
			removeEntities(level);
		});
	}

	private static void removeEntities(ServerLevel level) {
		List<Entity> entities = new ArrayList<>();
		level.getAllEntities().forEach(entities::add);
		entities.stream().filter(entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
	}

	private static List<ItemStack> dropped(ServerLevel level, BlockPos pos) {
		return level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(8)).stream().map(ItemEntity::getItem).toList();
	}

	private static Map<Item, Integer> counts(Iterable<ItemStack> stacks) {
		Map<Item, Integer> counts = new TreeMap<>(java.util.Comparator.comparing(item -> BuiltInRegistries.ITEM.getKey(item).toString()));
		for (ItemStack stack : stacks) {
			if (!stack.isEmpty()) {
				counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
			}
		}
		return counts;
	}

	private static List<ItemStack> all(Container container) {
		List<ItemStack> stacks = new ArrayList<>();
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			stacks.add(container.getItem(slot));
		}
		return stacks;
	}

	private static ItemStack book(ServerPlayer player) {
		ItemStack book = new ItemStack(AWItems.RESEARCH_BOOK);
		book.set(AWComponents.RESEARCHER, player.nameAndId());
		return book;
	}

	private static void learnEverything(ServerPlayer player) {
		List<Identifier> goals = ResearchGoal.registry(player.registryAccess()).keySet().stream().toList();
		ResearchData.get(player.level().getServer()).update(player.getUUID(), _ -> new PlayerResearch(goals, List.of(), Optional.empty(), 0));
	}

	/** The ingredients where they go in the station, or null when this is not made in a crafting table. */
	private static List<ItemStack> grid(RecipeHolder<?> holder, ServerLevel level) {
		if (holder.value() instanceof ResearchRecipe recipe) {
			return EverythingTest.grid(recipe, level);
		}
		List<ItemStack> stacks = new ArrayList<>(Collections.nCopies(EngineeringStationBlockEntity.SIZE, ItemStack.EMPTY));
		for (RecipeDisplay display : holder.value().display()) {
			int width = display instanceof ShapedCraftingRecipeDisplay shaped ? shaped.width() : 3;
			List<SlotDisplay> ingredients = display instanceof ShapedCraftingRecipeDisplay shaped ? shaped.ingredients()
					: display instanceof ShapelessCraftingRecipeDisplay shapeless ? shapeless.ingredients() : null;
			if (ingredients == null) {
				return null;
			}
			for (int i = 0; i < ingredients.size(); i++) {
				stacks.set(i / width * 3 + i % width, ingredients.get(i).resolveForStacks(SlotDisplayContext.fromLevel(level)).stream().findFirst().map(ItemStack::copy).orElse(ItemStack.EMPTY));
			}
			return stacks;
		}
		return null;
	}

	private static ItemStack result(RecipeHolder<?> holder, ServerLevel level) {
		return holder.value() instanceof ResearchRecipe recipe ? recipe.result().create()
				: holder.value().display().getFirst().result().resolveForStacks(SlotDisplayContext.fromLevel(level)).getFirst();
	}

	private static List<RecipeHolder<?>> recipes(ServerLevel level) {
		List<RecipeHolder<?>> recipes = new ArrayList<>();
		for (RecipeHolder<?> holder : level.recipeAccess().getRecipes()) {
			if (holder.id().identifier().getNamespace().equals(AncientWarfare.MOD_ID)) {
				recipes.add(holder);
			}
		}
		return recipes;
	}

	private static void report(String text, List<String> wrong) {
		Clicks.log("limits: " + text + ", " + wrong.size() + " wrong");
		check(wrong.isEmpty(), wrong.size() + " wrong: " + String.join("; ", wrong.subList(0, Math.min(12, wrong.size()))));
	}

	/** Takes the result with a click, and then there is nothing more to take. */
	private void testStation() {
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			learnEverything(player);
			BlockPos pos = ground.offset(0, 1, -2);
			level.setBlockAndUpdate(pos, AWBlocks.ENGINEERING_STATION.defaultBlockState());
			EngineeringStationBlockEntity station = (EngineeringStationBlockEntity) level.getBlockEntity(pos);
			List<String> wrong = new ArrayList<>();
			int made = 0;
			for (RecipeHolder<?> holder : recipes(level)) {
				String id = holder.id().identifier().getPath();
				List<ItemStack> grid = grid(holder, level);
				if (grid == null) {
					continue;
				}
				station.clearContent();
				player.getInventory().clearContent();
				for (int slot = 0; slot < grid.size(); slot++) {
					station.setItem(slot, grid.get(slot).copy());
				}
				station.setItem(EngineeringStationBlockEntity.BOOK_SLOT, book(player));
				station.setChosenRecipe(holder.id().identifier());
				ItemStack wanted = result(holder, level);
				player.openMenu(station);
				boolean shift = made % 2 == 1;
				player.containerMenu.clicked(0, 0, shift ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP, player);
				if (!shift) {
					player.getInventory().placeItemBackInInventory(player.containerMenu.getCarried().copy(), net.minecraft.util.Prediction.SERVER_ONLY);
					player.containerMenu.setCarried(ItemStack.EMPTY);
				}
				List<ItemStack> got = all(player.getInventory()).stream().filter(stack -> !stack.isEmpty()).toList();
				int amount = got.stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, wanted)).mapToInt(ItemStack::getCount).sum();
				if (amount != wanted.getCount()) {
					wrong.add(id + " gives " + got + " and not " + wanted);
				}
				player.containerMenu.broadcastChanges();
				ItemStack more = player.containerMenu.getSlot(0).getItem();
				Set<Item> used = counts(grid).keySet();
				boolean left = all(station).stream().anyMatch(stack -> !stack.is(AWItems.RESEARCH_BOOK) && used.contains(stack.getItem()) && !stack.isDamageableItem() && stack.getCraftingRemainder() == null);
				if (!more.isEmpty() && left) {
					wrong.add(id + " can be made again with " + all(station));
				}
				player.closeContainer();
				made++;
			}
			report(made + " recipes made with a click", wrong);
			check(made == 299, "There are " + made + " recipes");
		});
	}

	private void testFurnace() {
		List<net.minecraft.world.item.crafting.SmeltingRecipe> all = new ArrayList<>();
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (RecipeHolder<?> holder : recipes(level)) {
				if (holder.value() instanceof net.minecraft.world.item.crafting.SmeltingRecipe recipe) {
					BlockPos pos = ground.offset(all.size() * 2, 1, 2);
					level.setBlockAndUpdate(pos, Blocks.FURNACE.defaultBlockState());
					Container furnace = (Container) level.getBlockEntity(pos);
					furnace.setItem(0, recipe.placementInfo().ingredients().getFirst().display().resolveForStacks(SlotDisplayContext.fromLevel(level)).getFirst().copy());
					furnace.setItem(1, new ItemStack(Items.COAL));
					all.add(recipe);
				}
			}
		});
		context.waitTicks(230);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (int i = 0; i < all.size(); i++) {
				ItemStack wanted = all.get(i).display().getFirst().result().resolveForStacks(SlotDisplayContext.fromLevel(level)).getFirst();
				Container furnace = (Container) level.getBlockEntity(ground.offset(i * 2, 1, 2));
				check(ItemStack.matches(furnace.getItem(2), wanted) && furnace.getItem(0).isEmpty(), "The furnace has " + all(furnace) + " and not " + wanted);
			}
			Clicks.log("limits: " + all.size() + " recipes made in a furnace");
			check(all.size() == 4, "There are " + all.size() + " recipes");
		});
	}

	private static AutoCraftingBlockEntity autoTable(ServerLevel level, BlockPos pos) {
		level.setBlockAndUpdate(pos, AWBlocks.AUTO_CRAFTING.defaultBlockState());
		return (AutoCraftingBlockEntity) level.getBlockEntity(pos);
	}

	private static void work(ServerLevel level, AbstractWorksiteBlockEntity site, int ticks) {
		for (int i = 0; i < ticks; i++) {
			site.addEnergy(150);
			site.serverTick(level);
		}
	}

	/** With ingredients for exactly two, what shows the recipe has to stay. */
	private void testAutoCrafting() {
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			learnEverything(player);
			AutoCraftingBlockEntity table = autoTable(level, ground.offset(0, 1, 0));
			List<String> wrong = new ArrayList<>();
			int made = 0;
			for (RecipeHolder<?> holder : recipes(level)) {
				String id = holder.id().identifier().getPath();
				List<ItemStack> grid = grid(holder, level);
				if (grid == null) {
					continue;
				}
				table.clearContent();
				Map<Item, Integer> pattern = counts(grid.subList(0, 9));
				List<ItemStack> needed = new ArrayList<>();
				for (int round = 0; round < 2; round++) {
					grid.stream().filter(stack -> !stack.isEmpty()).forEach(stack -> needed.add(stack.copy()));
				}
				int slot = AutoCraftingBlockEntity.FIRST_STORAGE_SLOT;
				net.minecraft.world.SimpleContainer storage = new net.minecraft.world.SimpleContainer(64);
				needed.forEach(storage::addItem);
				List<ItemStack> packed = all(storage).stream().filter(stack -> !stack.isEmpty()).toList();
				int rounds = 2;
				if (packed.size() > 18) {
					rounds = 1;
					storage.clearContent();
					grid.forEach(stack -> storage.addItem(stack.copy()));
					packed = all(storage).stream().filter(stack -> !stack.isEmpty()).toList();
				}
				for (ItemStack stack : packed) {
					table.setItem(slot++, stack);
				}
				for (int i = 0; i < 9; i++) {
					table.setItem(i, grid.get(i).copy());
				}
				table.setItem(AutoCraftingBlockEntity.BOOK_SLOT, book(player));
				table.setChosenRecipe(holder.id().identifier());
				work(level, table, 60);
				ItemStack wanted = result(holder, level);
				int amount = 0;
				for (int i = AutoCraftingBlockEntity.FIRST_OUTPUT_SLOT; i < AutoCraftingBlockEntity.SIZE; i++) {
					amount += ItemStack.isSameItemSameComponents(table.getItem(i), wanted) ? table.getItem(i).getCount() : 0;
				}
				if (amount != wanted.getCount() * rounds) {
					wrong.add(id + " made " + amount + " and not " + wanted.getCount() * rounds + " " + wanted);
				}
				List<ItemStack> after = new ArrayList<>();
				for (int i = 0; i < 9; i++) {
					after.add(table.getItem(i));
				}
				if (!counts(after).equals(pattern)) {
					wrong.add(id + " changed what shows the recipe");
				}
				for (int i = AutoCraftingBlockEntity.FIRST_STORAGE_SLOT; i < AutoCraftingBlockEntity.FIRST_OUTPUT_SLOT; i++) {
					ItemStack rest = table.getItem(i);
					if (!rest.isEmpty() && rest.getCraftingRemainder() == null && grid.stream().anyMatch(stack -> stack.is(rest.getItem()))) {
						wrong.add(id + " left " + rest);
						break;
					}
				}
				made++;
			}
			report(made + " recipes made by the auto crafting table", wrong);
			check(made == 299, "There are " + made + " recipes");
		});
	}

	private void testRunsOut() {
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			AutoCraftingBlockEntity table = autoTable(level, ground.offset(0, 1, 0));
			table.setItem(0, new ItemStack(Items.OAK_LOG));
			table.setItem(AutoCraftingBlockEntity.FIRST_STORAGE_SLOT, new ItemStack(Items.OAK_LOG, 20));
			for (int i = AutoCraftingBlockEntity.FIRST_OUTPUT_SLOT; i < AutoCraftingBlockEntity.SIZE; i++) {
				table.setItem(i, i == AutoCraftingBlockEntity.FIRST_OUTPUT_SLOT ? new ItemStack(Items.OAK_PLANKS, 58) : new ItemStack(Items.DIRT, 64));
			}
			work(level, table, 200);
			Map<Item, Integer> full = counts(all(table));
			check(full.get(Items.OAK_PLANKS) == 62 && full.get(Items.OAK_LOG) == 20, "With room for one more it has " + full);
			table.setItem(AutoCraftingBlockEntity.FIRST_OUTPUT_SLOT, ItemStack.EMPTY);
			work(level, table, 200);
			full = counts(all(table));
			check(full.get(Items.OAK_PLANKS) == 64 && full.get(Items.OAK_LOG) == 4, "After taking them out it has " + full);

			// A quarry and a crop farm that are full wait, and lose nothing.
			BlockPos site = ground.offset(6, 1, 0);
			level.setBlockAndUpdate(site, AWBlocks.QUARRY.defaultBlockState());
			BoundedWorksiteBlockEntity quarry = (BoundedWorksiteBlockEntity) level.getBlockEntity(site);
			quarry.setBounds(BoundedArea.of(site.offset(-1, 0, 1), site.offset(1, 0, 3)));
			for (int i = 0; i < quarry.getContainerSize(); i++) {
				quarry.setItem(i, new ItemStack(Items.DIAMOND, 64));
			}
			work(level, quarry, 100);
			check(quarry.countItem(Items.DIAMOND) == 64 * quarry.getContainerSize(), "A full quarry lost diamonds");
			Map<Item, Integer> onGround = counts(dropped(level, site));
			long dug = BlockPos.betweenClosedStream(site.offset(-1, -3, 1), site.offset(1, -1, 3)).filter(pos -> level.getBlockState(pos).isAir()).count();
			Clicks.log("limits: a full quarry dug " + dug + " blocks and dropped " + onGround);
			check(onGround.values().stream().mapToInt(Integer::intValue).sum() == dug, "A full quarry dug " + dug + " blocks, and there is " + onGround + " on the ground");

			// Burns the last coal, and then stops.
			BlockPos burner = ground.offset(-6, 1, 0);
			level.setBlockAndUpdate(burner, AWBlocks.STIRLING_GENERATOR.defaultBlockState());
			((Container) level.getBlockEntity(burner)).setItem(0, new ItemStack(Items.STICK, 1));
		});
		context.waitTicks(140);
		game.getServer().runOnServer(server -> {
			StirlingGeneratorBlockEntity stirling = (StirlingGeneratorBlockEntity) server.overworld().getBlockEntity(ground.offset(-6, 1, 0));
			check(stirling.isEmpty() && stirling.getBurnTime() == 0, "It still burns: " + stirling.getBurnTime() + " " + stirling.getItem(0));
		});
	}

	/** Every block of the mod that has items, with something in every slot. */
	private void testContents() {
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			BlockPos pos = ground.offset(0, 1, 4);
			List<String> wrong = new ArrayList<>();
			List<String> tested = new ArrayList<>();
			for (Block block : BuiltInRegistries.BLOCK) {
				Identifier id = BuiltInRegistries.BLOCK.getKey(block);
				if (!id.getNamespace().equals(AncientWarfare.MOD_ID)) {
					continue;
				}
				level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
				level.setBlockAndUpdate(pos, block.defaultBlockState());
				BlockEntity entity = level.getBlockEntity(pos);
				Map<Item, Integer> put;
				if (entity instanceof WarehouseStorageBlockEntity storage) {
					storage.insert(ItemKey.of(new ItemStack(Items.DIAMOND)), 200);
					storage.insert(ItemKey.of(new ItemStack(Items.IRON_SWORD)), 3);
					put = Map.of(Items.DIAMOND, 200, Items.IRON_SWORD, 3);
				} else if (entity instanceof Container container) {
					for (int slot = 0; slot < container.getContainerSize(); slot++) {
						for (ItemStack stack : List.of(new ItemStack(Items.DIAMOND, 7), new ItemStack(Items.COAL, 5), book(player), new ItemStack(Items.WHEAT, 3), new ItemStack(Items.OAK_SAPLING, 2))) {
							if (container.canPlaceItem(slot, stack)) {
								container.setItem(slot, stack.copy());
								break;
							}
						}
					}
					if (entity instanceof AbstractWorksiteBlockEntity site) {
						site.possibleUpgrades().forEach(upgrade -> site.installUpgrade((WorksiteUpgrade) upgrade));
					}
					put = counts(all(container));
				} else {
					continue;
				}
				List<ItemStack> upgrades = entity instanceof AbstractWorksiteBlockEntity site ? site.installedUpgrades().stream().map(WorksiteUpgradeItem::getStack).toList() : List.of();
				tested.add(id.getPath() + "=" + put.size());
				removeEntities(level);
				player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
				player.gameMode.destroyBlock(pos);
				Map<Item, Integer> got = counts(dropped(level, pos));
				Map<Item, Integer> expected = counts(upgrades);
				put.forEach((item, amount) -> expected.merge(item, amount, Integer::sum));
				got.merge(block.asItem(), -1, Integer::sum);
				got.values().removeIf(amount -> amount == 0);
				if (!got.equals(expected)) {
					wrong.add(id.getPath() + " had " + expected + " and dropped " + got);
				}
			}
			removeEntities(level);
			report(tested.size() + " blocks with items broken: " + tested, wrong);
		});
	}

	private static double energyOfOne(ServerLevel level, BlockPos pos, WorksiteUpgrade... upgrades) {
		AutoCraftingBlockEntity table = autoTable(level, pos);
		for (WorksiteUpgrade upgrade : upgrades) {
			table.installUpgrade(upgrade);
		}
		table.setItem(0, new ItemStack(Items.OAK_LOG));
		table.setItem(AutoCraftingBlockEntity.FIRST_STORAGE_SLOT, new ItemStack(Items.OAK_LOG, 1));
		table.addEnergy(150);
		double before = table.getEnergy();
		table.serverTick(level);
		double used = before - table.getEnergy();
		level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		return used;
	}

	private void testWorksiteUpgrades() {
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			BlockPos pos = ground.offset(0, 1, 0);
			double normal = energyOfOne(level, pos);
			check(normal == 50, "One use takes " + normal);
			Map<StandardUpgrade, Double> saved = Map.of(StandardUpgrade.ENCHANTED_TOOLS_1, 0.05, StandardUpgrade.ENCHANTED_TOOLS_2, 0.1,
					StandardUpgrade.TOOL_QUALITY_1, 0.05, StandardUpgrade.TOOL_QUALITY_2, 0.15, StandardUpgrade.TOOL_QUALITY_3, 0.25);
			saved.forEach((upgrade, part) -> {
				double used = energyOfOne(level, pos, upgrade);
				check(Math.abs(used - normal * (1 - part)) < 0.001, upgrade + " makes it use " + used);
			});

			// Ores that need better tools, and how many more diamonds come out.
			Block[] ores = {Blocks.IRON_ORE, Blocks.DIAMOND_ORE, Blocks.OBSIDIAN};
			WorksiteUpgrade[] tools = {null, StandardUpgrade.TOOL_QUALITY_1, StandardUpgrade.TOOL_QUALITY_2, StandardUpgrade.TOOL_QUALITY_3};
			boolean[][] digs = {{true, false, false}, {true, true, false}, {true, true, true}, {true, true, true}};
			for (int tool = 0; tool < tools.length; tool++) {
				for (int ore = 0; ore < ores.length; ore++) {
					int amount = dig(level, ores[ore], 4, tools[tool]);
					check(amount > 0 == digs[tool][ore], tools[tool] + " gives " + amount + " of " + BuiltInRegistries.BLOCK.getKey(ores[ore]));
				}
			}
			int plain = dig(level, Blocks.COAL_ORE, 600, null);
			int first = dig(level, Blocks.COAL_ORE, 600, StandardUpgrade.ENCHANTED_TOOLS_1);
			int second = dig(level, Blocks.COAL_ORE, 600, StandardUpgrade.ENCHANTED_TOOLS_2);
			Clicks.log("limits: 600 coal ore give " + plain + ", " + first + " and " + second + " coal");
			// Fortune gives 1.33 and 1.75 times as much on average.
			check(plain == 600 && first > 720 && first < 880 && second > 950 && second < 1150, "600 coal ore give " + plain + ", " + first + " and " + second + " coal");

			// The size of every site, and the chunk loader.
			List<String> sizes = new ArrayList<>();
			for (Block block : List.of(AWBlocks.CROP_FARM, AWBlocks.TREE_FARM, AWBlocks.FRUIT_FARM, AWBlocks.ANIMAL_FARM, AWBlocks.FISH_FARM, AWBlocks.QUARRY)) {
				level.setBlockAndUpdate(pos, block.defaultBlockState());
				BoundedWorksiteBlockEntity site = (BoundedWorksiteBlockEntity) level.getBlockEntity(pos);
				boolean quarry = block == AWBlocks.QUARRY;
				List<Integer> widths = new ArrayList<>(List.of(site.getMaxWidth()));
				for (StandardUpgrade upgrade : quarry ? List.of(StandardUpgrade.QUARRY_MEDIUM, StandardUpgrade.QUARRY_LARGE) : List.of(StandardUpgrade.SIZE_MEDIUM, StandardUpgrade.SIZE_LARGE)) {
					check(site.possibleUpgrades().contains(upgrade), BuiltInRegistries.BLOCK.getKey(block) + " does not take " + upgrade);
					site.installUpgrade(upgrade);
					widths.add(site.getMaxWidth());
				}
				sizes.add(BuiltInRegistries.BLOCK.getKey(block).getPath() + widths);
				check(widths.equals(quarry ? List.of(16, 32, 64) : List.of(5, 9, 16)), "The sizes of " + sizes.getLast());
				StandardUpgrade loader = quarry ? StandardUpgrade.QUARRY_CHUNK_LOADER : StandardUpgrade.BASIC_CHUNK_LOADER;
				check(site.possibleUpgrades().contains(loader), BuiltInRegistries.BLOCK.getKey(block) + " does not load chunks");
				level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			}
			Clicks.log("limits: sizes " + sizes);
		});
	}

	/** How many items a quarry gets out of a row of ores, that is put back all the time. */
	private int dig(ServerLevel level, Block ore, int amount, WorksiteUpgrade upgrade) {
		BlockPos site = ground.offset(8, 5, 8);
		level.setBlockAndUpdate(site, AWBlocks.QUARRY.defaultBlockState());
		BoundedWorksiteBlockEntity quarry = (BoundedWorksiteBlockEntity) level.getBlockEntity(site);
		quarry.setBounds(BoundedArea.of(site.offset(0, -1, 1), site.offset(3, -1, 1)));
		if (upgrade != null) {
			quarry.installUpgrade(upgrade);
		}
		int got = 0;
		for (int i = 0; i < amount; i += 4) {
			for (BlockPos pos : BlockPos.betweenClosed(site.offset(0, -1, 1), site.offset(3, -1, 1))) {
				level.setBlock(pos, ore.defaultBlockState(), 2);
			}
			// Changing the area makes it start again.
			quarry.setBounds(BoundedArea.of(site.offset(0, -1, 1), site.offset(3, -1, 1)));
			for (int tick = 0; tick < 30 && !level.getBlockState(site.offset(3, -1, 1)).isAir(); tick++) {
				quarry.addEnergy(150);
				quarry.serverTick(level);
			}
			// Not the ground that it reaches when it can not dig the ore.
			got += all(quarry).stream().filter(stack -> !stack.is(Items.DIRT) && !stack.is(Items.GRASS_BLOCK)).mapToInt(ItemStack::getCount).sum();
			quarry.clearContent();
		}
		for (BlockPos pos : BlockPos.betweenClosed(site.offset(0, -1, 1), site.offset(3, 0, 1))) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
		}
		level.setBlockAndUpdate(site, Blocks.AIR.defaultBlockState());
		return got;
	}

	private void testVehicleUpgrades() {
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			int combinations = 0;
			for (VehicleType type : VehicleType.ALL) {
				for (int material = 0; material < 5; material++) {
					WarVehicle vehicle = WarVehicle.create(level, type, material);
					vehicle.snapTo(ground.getX(), ground.getY() + 1, ground.getZ() + 10);
					level.addFreshEntity(vehicle);
					VehicleStats plain = vehicle.stats();
					for (VehicleUpgrade upgrade : VehicleUpgrade.ALL) {
						if (!type.accepts(upgrade) || type.upgradeSlots == 0) {
							continue;
						}
						vehicle.upgradeItems().setItem(0, new ItemStack(VehicleItems.UPGRADES.get(upgrade)));
						vehicle.tick();
						VehicleStats stats = vehicle.stats();
						boolean better = switch (upgrade) {
							case SPEED -> stats.speed() > plain.speed();
							case AIM -> stats.accuracy() > plain.accuracy() || plain.accuracy() == 1;
							case RELOAD -> stats.reloadTicks() == 90;
							case POWER -> Math.abs(stats.velocity() / plain.velocity() - 1.1) < 0.001;
							case TURRET_PITCH -> stats.maxPitch() == plain.maxPitch() + 3 && stats.minPitch() == plain.minPitch() - 3;
							case PITCH_UP -> stats.maxPitch() == plain.maxPitch() + 3 && stats.minPitch() == plain.minPitch() + 3;
							case PITCH_DOWN -> stats.maxPitch() == plain.maxPitch() - 3 && stats.minPitch() == plain.minPitch() - 3;
						};
						if (!better) {
							problems.add(type + " " + material + " with " + upgrade + " has " + stats + " instead of " + plain);
						}
						combinations++;
						vehicle.upgradeItems().setItem(0, ItemStack.EMPTY);
						vehicle.tick();
						check(vehicle.stats().equals(plain), type + " keeps " + upgrade);
					}
					for (VehicleArmor armor : VehicleArmor.ALL) {
						if (type.armorSlots == 0) {
							continue;
						}
						for (String kind : List.of("generic", "fire", "explosion")) {
							vehicle.armorItems().setItem(0, ItemStack.EMPTY);
							vehicle.tick();
							float without = damage(level, vehicle, kind);
							vehicle.armorItems().setItem(0, new ItemStack(VehicleItems.ARMOR.get(armor)));
							vehicle.tick();
							float with = damage(level, vehicle, kind);
							float part = (kind.equals("fire") ? armor.fire : kind.equals("explosion") ? armor.explosion : armor.general) / 100;
							if (without <= 0 || Math.abs(with / without - (1 - part)) > 0.001) {
								problems.add(type + " with armor of " + armor + " takes " + with + " instead of " + without + " of " + kind);
							}
							combinations++;
						}
						vehicle.armorItems().setItem(0, ItemStack.EMPTY);
					}
					vehicle.discard();
				}
			}
			Clicks.log("limits: " + combinations + " vehicles with one upgrade or armor");
		});
	}

	private static float damage(ServerLevel level, WarVehicle vehicle, String kind) {
		vehicle.setHealth(vehicle.stats().maxHealth());
		float before = vehicle.getHealth();
		try {
			// Otherwise it only takes the first hit.
			java.lang.reflect.Field ticks = WarVehicle.class.getDeclaredField("invulnerableTicks");
			ticks.setAccessible(true);
			ticks.setInt(vehicle, 0);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
		vehicle.hurtServer(level, kind.equals("fire") ? level.damageSources().inFire() : kind.equals("explosion") ? level.damageSources().explosion(null, null) : level.damageSources().generic(), 10);
		return before - vehicle.getHealth();
	}

	private static void put(ServerLevel level, BlockPos pos, Block block, Direction facing) {
		BlockState state = block.defaultBlockState();
		level.setBlockAndUpdate(pos, state.hasProperty(TorqueBlock.FACING) ? state.setValue(TorqueBlock.FACING, facing) : state);
	}

	private void testFlywheel() {
		BlockPos bottom = ground.offset(0, 1, 6);
		TorqueTier tier = TorqueTier.MEDIUM;
		game.getServer().runOnServer(server -> {
			for (BlockPos pos : BlockPos.betweenClosed(bottom.offset(-1, 0, -1), bottom.offset(1, 1, 1))) {
				put(server.overworld(), pos, AWBlocks.FLYWHEEL_STORAGES.get(tier), Direction.NORTH);
			}
			put(server.overworld(), bottom.above(2), AWBlocks.FLYWHEEL_CONTROLLERS.get(tier), Direction.WEST);
		});
		context.waitTicks(5);
		List<String> wrong = new ArrayList<>();
		for (int i = 0; i < 18; i++) {
			BlockPos part = bottom.offset(i % 3 - 1, i / 9, i / 3 % 3 - 1);
			double before = game.getServer().computeOnServer(server -> {
				FlywheelStorageBlockEntity storage = ((FlywheelStorageBlockEntity) server.overworld().getBlockEntity(bottom));
				check(storage.getController() == storage && storage.getWidth() == 3 && storage.getHeight() == 2, "The flywheel is not complete before breaking " + part.subtract(bottom));
				storage.setEnergy(1000);
				player(server).gameMode.destroyBlock(part);
				return 1000.0;
			});
			context.waitTicks(3);
			game.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				int drops = dropped(level, bottom).stream().mapToInt(ItemStack::getCount).sum();
				if (drops != 1) {
					wrong.add("Breaking " + part.subtract(bottom) + " drops " + dropped(level, bottom));
				}
				double left = 0;
				for (BlockPos pos : BlockPos.betweenClosed(bottom.offset(-1, 0, -1), bottom.offset(1, 1, 1))) {
					if (level.getBlockEntity(pos) instanceof FlywheelStorageBlockEntity storage) {
						left += storage.getEnergy();
						if (storage.isFormed()) {
							wrong.add("It still turns without " + part.subtract(bottom));
							break;
						}
					}
				}
				if (left > before || !part.equals(bottom) && left < before * 0.9) {
					wrong.add("Without " + part.subtract(bottom) + " it has " + left + " instead of " + before);
				}
				removeEntities(level);
				put(level, part, AWBlocks.FLYWHEEL_STORAGES.get(tier), Direction.NORTH);
			});
			context.waitTicks(3);
		}
		report("18 parts of a flywheel broken", wrong);
	}

	private boolean makes(BlockPos generator) {
		return game.getServer().computeOnServer(server -> {
			TorqueBlockEntity entity = (TorqueBlockEntity) server.overworld().getBlockEntity(generator);
			return entity.getTorqueStored(Direction.NORTH) > 0;
		});
	}

	/** Without one blade the windmill stops, and with it back it goes on. */
	private void testWheels() {
		BlockPos windmill = ground.offset(0, 6, 8);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (BlockPos pos : BlockPos.betweenClosed(windmill.offset(-2, -2, 1), windmill.offset(2, 2, 1))) {
				put(level, pos, AWBlocks.WINDMILL_BLADE, Direction.NORTH);
			}
			put(level, windmill, AWBlocks.WINDMILL_GENERATOR, Direction.NORTH);
		});
		context.waitTicks(60);
		check(makes(windmill), "The windmill does not turn");
		for (BlockPos blade : List.of(windmill.offset(0, 0, 1), windmill.offset(2, 2, 1), windmill.offset(-2, 0, 1))) {
			game.getServer().runOnServer(server -> player(server).gameMode.destroyBlock(blade));
			context.waitTicks(100);
			game.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				check(dropped(level, blade).stream().mapToInt(ItemStack::getCount).sum() == 1, "The blade drops " + dropped(level, blade));
				removeEntities(level);
			});
			double before = game.getServer().computeOnServer(server -> ((TorqueBlockEntity) server.overworld().getBlockEntity(windmill)).getTorqueStored(Direction.NORTH));
			context.waitTicks(40);
			double after = game.getServer().computeOnServer(server -> ((TorqueBlockEntity) server.overworld().getBlockEntity(windmill)).getTorqueStored(Direction.NORTH));
			check(after <= before, "The windmill makes energy without the blade " + blade.subtract(windmill) + ": " + before + " " + after);
			game.getServer().runOnServer(server -> put(server.overworld(), blade, AWBlocks.WINDMILL_BLADE, Direction.NORTH));
			context.waitTicks(60);
			double again = game.getServer().computeOnServer(server -> ((TorqueBlockEntity) server.overworld().getBlockEntity(windmill)).getTorqueStored(Direction.NORTH));
			check(again > 0, "The windmill does not turn again");
		}
	}

	private void testWarehouse() {
		BlockPos control = ground.offset(0, 1, 1);
		BlockPos storage = ground.offset(1, 1, 3);
		BlockPos door = ground.offset(0, 1, 3);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			level.setBlockAndUpdate(control, AWBlocks.WAREHOUSE_CONTROL.defaultBlockState());
			((BoundedWorksiteBlockEntity) level.getBlockEntity(control)).setBounds(BoundedArea.of(ground.offset(-2, 1, 2), ground.offset(2, 1, 5)));
			level.setBlockAndUpdate(storage, AWBlocks.WAREHOUSE_STORAGES.get(WarehouseStorageBlock.Size.SMALL).defaultBlockState());
			level.setBlockAndUpdate(door, AWBlocks.WAREHOUSE_INTERFACE.defaultBlockState());
			WarehouseBlockEntity warehouse = (WarehouseBlockEntity) level.getBlockEntity(control);
			int capacity = warehouse.getCapacity();
			// More than fits.
			int left = 0;
			for (int i = 0; i < capacity / 64 + 4; i++) {
				left += warehouse.insert(new ItemStack(Items.IRON_INGOT, 64)).getCount();
			}
			check(left == 4 * 64, "A full warehouse gave back " + left);
			WarehouseInterfaceBlockEntity gate = (WarehouseInterfaceBlockEntity) level.getBlockEntity(door);
			gate.getFilters().set(0, new ItemStack(Items.IRON_INGOT), 100);
			gate.setItem(5, new ItemStack(Items.GOLD_INGOT, 64));
			warehouse.addEnergy(150);
		});
		context.waitTicks(100);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			WarehouseBlockEntity warehouse = (WarehouseBlockEntity) level.getBlockEntity(control);
			WarehouseInterfaceBlockEntity gate = (WarehouseInterfaceBlockEntity) level.getBlockEntity(door);
			int capacity = warehouse.getCapacity();
			check(warehouse.count(ItemKey.of(new ItemStack(Items.IRON_INGOT))) + gate.countItem(Items.IRON_INGOT) == capacity
					&& warehouse.count(ItemKey.of(new ItemStack(Items.GOLD_INGOT))) + gate.countItem(Items.GOLD_INGOT) == 64, "Items were lost or doubled in a full warehouse");
			player(server).gameMode.destroyBlock(control);
			check(!(level.getBlockEntity(control) instanceof WarehouseBlockEntity), "It is still there");
			removeEntities(level);
		});
		context.waitTicks(40);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			int capacity = ((WarehouseStorageBlockEntity) level.getBlockEntity(storage)).getCapacity();
			player(server).gameMode.destroyBlock(door);
			player(server).gameMode.destroyBlock(storage);
			Map<Item, Integer> got = counts(dropped(level, storage));
			check(got.getOrDefault(Items.IRON_INGOT, 0) == capacity && got.getOrDefault(Items.GOLD_INGOT, 0) == 64, "Of " + capacity + " iron and 64 gold there is " + got);
		});
	}

	/** Forty crafting tables with their cranks, twenty four farms and eight quarries, all of them at the same time. */
	private void testMany() {
		List<BlockPos> tables = new ArrayList<>();
		List<BlockPos> farms = new ArrayList<>();
		List<BlockPos> quarries = new ArrayList<>();
		for (int i = 0; i < 40; i++) {
			tables.add(ground.offset(i % 10 * 3 - 14, 1, i / 10 * 2));
		}
		for (int i = 0; i < 24; i++) {
			farms.add(ground.offset(i % 8 * 4 - 16, 1, 9 + i / 8 * 5));
		}
		for (int i = 0; i < 8; i++) {
			quarries.add(ground.offset(i * 4 - 16, 1, 25));
		}
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (BlockPos pos : tables) {
				AutoCraftingBlockEntity table = autoTable(level, pos);
				table.setItem(0, new ItemStack(Items.OAK_LOG));
				table.setItem(AutoCraftingBlockEntity.FIRST_STORAGE_SLOT, new ItemStack(Items.OAK_LOG, 32));
				put(level, pos.east(), AWBlocks.HAND_CRANKED_GENERATOR, Direction.WEST);
			}
			for (BlockPos pos : farms) {
				for (BlockPos crop : BlockPos.betweenClosed(pos.offset(0, -1, 1), pos.offset(2, -1, 3))) {
					level.setBlockAndUpdate(crop, Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
					level.setBlockAndUpdate(crop.above(), ((CropBlock) Blocks.WHEAT).getStateForAge(7));
				}
				site(level, pos, AWBlocks.CROP_FARM, BoundedArea.of(pos.offset(0, 0, 1), pos.offset(2, 0, 3)));
			}
			for (BlockPos pos : quarries) {
				site(level, pos, AWBlocks.QUARRY, BoundedArea.of(pos.offset(0, 0, 1), pos.offset(2, 0, 3)));
			}
		});
		List<Long> times = new ArrayList<>();
		for (int i = 0; i < 40; i++) {
			game.getServer().runOnServer(server -> {
				for (List<BlockPos> list : List.of(farms, quarries)) {
					list.forEach(pos -> ((AbstractWorksiteBlockEntity) server.overworld().getBlockEntity(pos)).addEnergy(150));
				}
				tables.forEach(pos -> ((HandCrankedGeneratorBlockEntity) server.overworld().getBlockEntity(pos.east())).addEnergy(150));
			});
			context.waitTicks(10);
			times.add(game.getServer().computeOnServer(server -> server.getAverageTickTimeNanos() / 1000));
			if (i == 20) {
				context.takeScreenshot("limits_many");
			}
		}
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			List<String> wrong = new ArrayList<>();
			int crafted = 0;
			for (BlockPos pos : tables) {
				AutoCraftingBlockEntity table = (AutoCraftingBlockEntity) level.getBlockEntity(pos);
				int planks = table.countItem(Items.OAK_PLANKS);
				crafted += planks;
				if (planks == 0 || planks / 4 + table.countItem(Items.OAK_LOG) != 33) {
					wrong.add("table with " + planks + " planks and " + table.countItem(Items.OAK_LOG) + " logs");
				}
			}
			for (BlockPos pos : farms) {
				if (((Container) level.getBlockEntity(pos)).countItem(Items.WHEAT) < 9) {
					wrong.add("farm with " + counts(all((Container) level.getBlockEntity(pos))));
				}
			}
			for (BlockPos pos : quarries) {
				if (((Container) level.getBlockEntity(pos)).isEmpty()) {
					wrong.add("empty quarry");
				}
			}
			report("72 machines at once made " + crafted + " planks, a tick took at most " + Collections.max(times) + " microseconds", wrong);
			check(Collections.max(times) < 50000, "The game gets slow");
			for (List<BlockPos> list : List.of(tables, farms, quarries)) {
				list.forEach(pos -> level.destroyBlock(pos, true));
			}
			for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-20, -20, 25), ground.offset(20, 0, 30))) {
				if (level.getBlockState(pos).isAir()) {
					level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 2);
				}
			}
		});
	}

	private static BoundedWorksiteBlockEntity site(ServerLevel level, BlockPos pos, Block block, BoundedArea area) {
		level.setBlockAndUpdate(pos, block.defaultBlockState());
		BoundedWorksiteBlockEntity site = (BoundedWorksiteBlockEntity) level.getBlockEntity(pos);
		check(site.canUseBounds(area), "The area was refused");
		site.setBounds(area);
		return site;
	}
}
