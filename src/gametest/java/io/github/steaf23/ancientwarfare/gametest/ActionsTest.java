package io.github.steaf23.ancientwarfare.gametest;

import java.util.List;
import io.github.steaf23.ancientwarfare.client.automation.warehouse.WarehouseInterfaceScreen;
import io.github.steaf23.ancientwarfare.client.automation.warehouse.StockSignScreen;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseStorageBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseInterfaceBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockLinkerBlockEntity;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.steaf23.ancientwarfare.automation.warehouse.StoredItemsMenu;
import io.github.steaf23.ancientwarfare.client.automation.warehouse.WarehouseStorageScreen;
import io.github.steaf23.ancientwarfare.client.core.research.ResearchStationScreen;
import io.github.steaf23.ancientwarfare.client.npc.gui.ItemWidget;
import io.github.steaf23.ancientwarfare.client.npc.gui.OrderScreen;
import io.github.steaf23.ancientwarfare.client.npc.gui.PlayerOwnedNpcScreen;
import io.github.steaf23.ancientwarfare.client.structure.gui.AdvancedSpawnerScreen;
import io.github.steaf23.ancientwarfare.client.vehicle.SelectAmmoScreen;
import io.github.steaf23.ancientwarfare.client.vehicle.VehicleScreen;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationBlockEntity;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.item.CommandBaton;
import io.github.steaf23.ancientwarfare.npc.order.RoutingOrder;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerBlockEntity;
import io.github.steaf23.ancientwarfare.vehicle.VehicleItems;
import io.github.steaf23.ancientwarfare.vehicle.WarVehicle;
import io.github.steaf23.ancientwarfare.vehicle.Ammo;
import io.github.steaf23.ancientwarfare.vehicle.VehicleType;
import io.github.steaf23.ancientwarfare.worksite.farm.PlotWorksiteBlockEntity;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;

/** Does things in the screens that need more than one button, and uses every key, only with the mouse and the keyboard. */
class ActionsTest {
	private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
	private static final int RIGHT = InputConstants.MOUSE_BUTTON_RIGHT;

	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	private final BlockPos ground;
	/** Two blocks in front of the player. */
	private final BlockPos front;
	private final Clicks clicks;
	private final TestInput input;

	ActionsTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground, Clicks clicks) {
		this.context = context;
		this.game = game;
		this.ground = ground;
		this.front = ground.above();
		this.clicks = clicks;
		this.input = context.getInput();
	}

	void run() {
		game.getServer().runCommand("gamemode creative @a");
		step("storage", this::testStorage);
		step("linker", this::testLinker);
		step("requests", this::testRequests);
		step("search", this::testSearch);
		step("order", this::testOrder);
		step("chunks", this::testChunkLoader);
		step("area", this::testArea);
		step("manual", this::testManual);
		step("spawner", this::testSpawner);
		step("research", this::testResearch);
		step("choice", this::testRecipeChoice);
		step("trade", this::testTrade);
		step("setup", this::testTradeSetup);
		step("stake", this::testStake);
		step("gate", this::testGate);
		step("npc", this::testNpc);
		step("baton", this::testBaton);
		step("drive", this::testVehicle);
		System.out.println("ACTION PROBLEMS " + clicks.problems);
		check(clicks.problems.isEmpty(), "Actions: " + clicks.problems);
	}

	private void step(String name, Runnable test) {
		String only = System.getenv().getOrDefault("AW_ONLY", "");
		if (!only.isEmpty() && !only.contains(name)) {
			return;
		}
		game.getServer().runCommand("clear @a");
		game.getServer().runCommand("kill @e[type=!player]");
		game.getServer().runCommand("fill %d %d %d %d %d %d air".formatted(ground.getX() - 12, ground.getY() + 1, ground.getZ() - 8, ground.getX() + 12, ground.getY() + 6, ground.getZ() + 12));
		look(0, -2, 0, 45);
		try {
			test.run();
			System.out.println("ACTION " + name + " works");
		} catch (AssertionError | RuntimeException e) {
			context.takeScreenshot("failed_" + name);
			clicks.problem(name + ": " + e.getMessage());
			e.printStackTrace(System.out);
		}
		context.setScreen(() -> null);
		game.getServer().runOnServer(server -> player(server).closeContainer());
		context.waitTicks(3);
	}

	private void look(double x, double z, int yaw, int pitch) {
		game.getServer().runCommand(String.format(Locale.ROOT, "tp @a %.2f %d %.2f %d %d", ground.getX() + 0.5 + x, ground.getY() + 1, ground.getZ() + 0.5 + z, yaw, pitch));
		context.waitTicks(5);
	}

	private void place(String block) {
		game.getServer().runCommand("setblock %d %d %d ancientwarfare:%s".formatted(front.getX(), front.getY(), front.getZ(), block));
		context.waitTicks(3);
	}

	private void hand(ItemStack stack) {
		game.getServer().runOnServer(server -> player(server).setItemInHand(InteractionHand.MAIN_HAND, stack));
		context.waitTicks(3);
	}

	private void use() {
		input.pressKey(options -> options.keyUse);
		context.waitTicks(5);
	}

	private <T> T server(Function<MinecraftServer, T> function) {
		return game.getServer().computeOnServer(function::apply);
	}

	private void at(int x, int y, int button) {
		int[] corner = corner();
		clicks.click(corner[0] + x, corner[1] + y, button);
		context.waitTicks(4);
	}

	/** Where the screen starts. */
	private int[] corner() {
		return context.computeOnClient(client -> {
			Screen screen = client.gui.screen();
			Class<?> type = screen.getClass();
			while (type != null) {
				for (String[] names : new String[][]{{"leftPos", "topPos"}, {"left", "top"}}) {
					try {
						var left = type.getDeclaredField(names[0]);
						var top = type.getDeclaredField(names[1]);
						left.setAccessible(true);
						top.setAccessible(true);
						return new int[]{left.getInt(screen), top.getInt(screen)};
					} catch (ReflectiveOperationException e) {
						// In the class above it.
					}
				}
				type = type.getSuperclass();
			}
			throw new AssertionError(screen + " has no corner");
		});
	}

	private void slot(int inventorySlot, int button) {
		int[] at = context.computeOnClient(client -> {
			for (Slot slot : ((AbstractContainerScreen<?>) client.gui.screen()).getMenu().slots) {
				if (slot.container == client.player.getInventory() && slot.getContainerSlot() == inventorySlot) {
					return new int[]{slot.x + 8, slot.y + 8};
				}
			}
			throw new AssertionError("No slot " + inventorySlot);
		});
		at(at[0], at[1], button);
	}

	private void stored(int expected, int carried, String when) {
		int stored = context.computeOnClient(client -> java.util.stream.StreamSupport.stream(((StoredItemsMenu) client.player.containerMenu).getEntries().spliterator(), false).mapToInt(entry -> entry.count()).sum());
		int hand = server(server -> player(server).containerMenu.getCarried().getCount());
		check(stored == expected && hand == carried, when + ": there are " + stored + " in the storage and " + hand + " on the cursor, not " + expected + " and " + carried);
	}

	private void testStorage() {
		place("small_warehouse_storage");
		use();
		context.waitForScreen(WarehouseStorageScreen.class);
		game.getServer().runOnServer(server -> player(server).getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 64)));
		context.waitTicks(5);
		slot(0, LEFT);
		stored(0, 64, "Taking from the inventory");
		at(17, 43, LEFT);
		stored(64, 0, "Storing with the left button");
		at(17, 43, RIGHT);
		stored(32, 32, "Taking half with the right button");
		at(17, 43, RIGHT);
		stored(33, 31, "Storing one with the right button");
		at(17, 43, LEFT);
		stored(64, 0, "Storing the rest");
		at(17, 43, LEFT);
		stored(0, 64, "Taking all");
		at(17, 43, LEFT);
		clicks.shiftClick(corner()[0] + 17, corner()[1] + 43, LEFT);
		stored(0, 0, "Taking with shift");
		check(server(server -> player(server).getInventory().countItem(Items.COBBLESTONE)) == 64, "Shift did not put them in the inventory");
		// The letter of the inventory is only a letter in there.
		clicks.press("Search");
		input.pressKey(options -> options.keyInventory);
		input.typeChars("e");
		context.waitTicks(3);
		check(context.computeOnClient(client -> client.gui.screen() instanceof WarehouseStorageScreen), "Typing an e closes the storage");
	}

	private void type(String digits) {
		for (char digit : digits.toCharArray()) {
			input.pressKey(digit == '0' ? InputConstants.KEY_0 : InputConstants.KEY_1 + digit - '1');
			context.waitTicks(3);
		}
	}

	/** Puts what is in the first slot of the inventory in a filter, and keeps the mouse there. */
	private void filter(int x, int y) {
		slot(0, LEFT);
		at(x, y, LEFT);
		slot(0, LEFT);
		int[] corner = corner();
		double scale = context.computeOnClient(client -> (double) client.getWindow().getGuiScale());
		input.setCursorPos((corner[0] + x) * scale, (corner[1] + y) * scale);
		context.waitTicks(3);
	}

	private void testLinker() {
		place("warehouse_stock_linker");
		look(0, -2, 0, 65);
		game.getServer().runOnServer(server -> {
			server.overworld().setBlockAndUpdate(front.north(2).below(), server.overworld().getBlockState(front.below()));
			player(server).getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 5));
		});
		context.waitTicks(3);
		game.getServer().runOnServer(server -> player(server).openMenu((StockLinkerBlockEntity) server.overworld().getBlockEntity(front)));
		context.waitForScreen(StockSignScreen.class);
		filter(16, 28);
		check(linker().getFilters().getAmount(0) == 5, "The filter has the amount " + linker().getFilters().getAmount(0) + " and not 5");
		type("250");
		check(linker().getFilters().getAmount(0) == 250, "Typing 250 makes " + linker().getFilters().getAmount(0));
		context.takeScreenshot("action_linker");
		input.pressKey(InputConstants.KEY_BACKSPACE);
		context.waitTicks(3);
		check(linker().getFilters().getAmount(0) == 25, "Backspace makes " + linker().getFilters().getAmount(0));
		type("99999");
		check(linker().getFilters().getAmount(0) == 9999, "The most is " + linker().getFilters().getAmount(0));
		at(157, 28, RIGHT);
		check(linker().getComparison(0) == StockLinkerBlockEntity.Comparison.AT_MOST, "The right button goes to " + linker().getComparison(0));
		at(157, 28, LEFT);
		at(157, 28, LEFT);
		check(linker().getComparison(0) == StockLinkerBlockEntity.Comparison.MORE, "The left button goes to " + linker().getComparison(0));
	}

	private StockLinkerBlockEntity linker() {
		return server(server -> (StockLinkerBlockEntity) server.overworld().getBlockEntity(front));
	}

	private void testRequests() {
		place("warehouse_interface");
		use();
		context.waitForScreen(WarehouseInterfaceScreen.class);
		game.getServer().runOnServer(server -> player(server).getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 5)));
		context.waitTicks(3);
		filter(16 + 18, 37);
		type("130");
		check(server(server -> ((WarehouseInterfaceBlockEntity) server.overworld().getBlockEntity(front)).getFilters().getAmount(1)) == 130, "Typing 130 does not ask for 130");
		context.takeScreenshot("action_requests");
	}

	private void testSearch() {
		place("small_warehouse_storage");
		game.getServer().runOnServer(server -> {
			WarehouseStorageBlockEntity storage = (WarehouseStorageBlockEntity) server.overworld().getBlockEntity(front);
			storage.insert(new ItemStack(Items.COBBLESTONE, 500));
			storage.insert(new ItemStack(Items.DIAMOND_SWORD));
			storage.insert(new ItemStack(AWItems.MANUAL));
		});
		use();
		context.waitForScreen(WarehouseStorageScreen.class);
		clicks.press("Search");
		shows("", "3", null);
		shows("@ancient", "1", null);
		shows("@minecraft diam", "1", null);
		// In the tooltip and not in the name.
		shows(context.computeOnClient(_ -> net.minecraft.network.chat.Component.translatable("attribute.name.attack_damage").getString()), "1", null);
		shows("nothing like this", "0", null);
		shows("", "3", "action_storage_part");
		game.getServer().runOnServer(server -> ((WarehouseStorageBlockEntity) server.overworld().getBlockEntity(front)).insert(new ItemStack(Items.COBBLESTONE, 74)));
		shows("", "3", "action_storage_full");
	}

	private void shows(String text, String count, String picture) {
		int shown = context.computeOnClient(client -> {
			try {
				var search = io.github.steaf23.ancientwarfare.client.automation.warehouse.StoredItemsScreen.class.getDeclaredField("search");
				search.setAccessible(true);
				((net.minecraft.client.gui.components.EditBox) search.get(client.gui.screen())).setValue("");
				return 0;
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
		input.typeChars(text);
		context.waitTicks(5);
		shown += context.computeOnClient(client -> {
			try {
				var list = io.github.steaf23.ancientwarfare.client.automation.warehouse.StoredItemsScreen.class.getDeclaredField("shown");
				list.setAccessible(true);
				return ((java.util.List<?>) list.get(client.gui.screen())).size();
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
		if (picture != null) {
			context.takeScreenshot(picture);
		}
		check(String.valueOf(shown).equals(count), "Searching \"" + text + "\" shows " + shown + " and not " + count);
	}

	private void testOrder() {
		game.getServer().runOnServer(server -> {
			server.overworld().setBlockAndUpdate(front, Blocks.CHEST.defaultBlockState());
		});
		hand(new ItemStack(AWItems.ROUTING_ORDER));
		// Adds the chest by using it on it.
		use();
		check(server(server -> order(server).points().size()) == 1, "Using the order on a chest does not add it");
		game.getServer().runOnServer(server -> player(server).getInventory().setItem(9, new ItemStack(Items.DIAMOND, 3)));
		look(0, -2, 180, -60);
		use();
		context.waitForScreen(OrderScreen.class);
		clicks.press("...");
		context.waitTicks(4);
		clickItem(true, LEFT);
		int before = count();
		clickItem(false, LEFT);
		check(count() == before + 1, "The left button changes " + before + " to " + count());
		clickItem(false, RIGHT);
		check(count() == before, "The right button changes " + (before + 1) + " to " + count());
		var item = clicks.targets().stream().filter(target -> target.object() instanceof ItemWidget && target.active()).findFirst().orElseThrow();
		clicks.shiftClick(item.x(), item.y(), LEFT);
		check(count() == before + 10, "Shift changes " + before + " to " + count());
		context.takeScreenshot("action_order");
	}

	private static RoutingOrder order(MinecraftServer server) {
		return player(server).getMainHandItem().get(AWComponents.ROUTING_ORDER);
	}

	private int count() {
		return server(server -> order(server).points().getFirst().items().isEmpty() ? 0 : order(server).points().getFirst().items().getFirst().count());
	}

	/** The first item that can be clicked on is the one of the order, when there is one. */
	private void clickItem(boolean last, int button) {
		var items = clicks.targets().stream().filter(target -> target.object() instanceof ItemWidget && target.active() && target.name().contains("Diamond")).toList();
		check(!items.isEmpty(), "There are no diamonds");
		var item = last ? items.getLast() : items.getFirst();
		clicks.click(item.x(), item.y(), button);
		context.waitTicks(5);
	}

	private void testChunkLoader() {
		place("chunk_loader_deluxe");
		use();
		String before = map();
		at(16 + 8, 42 + 8, LEFT);
		String after = map();
		check(!before.equals(after), "Clicking on a chunk changes nothing");
		at(16 + 8, 42 + 8, LEFT);
		check(before.equals(map()), "Clicking again does not change it back");
	}

	private String map() {
		return context.computeOnClient(client -> {
			var menu = (io.github.steaf23.ancientwarfare.automation.chunkloader.ChunkLoaderMenu) client.player.containerMenu;
			StringBuilder result = new StringBuilder();
			for (int i = 0; i < 25; i++) {
				result.append(menu.isLoaded(i % 5, i / 5) ? 1 : 0);
			}
			return result.toString();
		});
	}

	private void testArea() {
		place("crop_farm");
		use();
		clicks.press("Work area");
		context.waitTicks(4);
		context.takeScreenshot("action_area");
		int before = server(server -> ((PlotWorksiteBlockEntity) server.overworld().getBlockEntity(front)).getExcluded().cardinality());
		for (int i = 0; i < 3; i++) {
			at(75 + i * 20, 87, LEFT);
		}
		int after = server(server -> ((PlotWorksiteBlockEntity) server.overworld().getBlockEntity(front)).getExcluded().cardinality());
		check(after > before, "Clicking on the map leaves out " + after);
	}

	private void testManual() {
		hand(new ItemStack(AWItems.MANUAL));
		look(0, -2, 180, -60);
		use();
		String before = context.computeOnClient(ActionsTest::state);
		context.takeScreenshot("action_manual");
		at(60, 60, LEFT);
		String chapter = context.computeOnClient(ActionsTest::state);
		context.takeScreenshot("action_manual_link");
		check(!before.equals(chapter), "The links of the manual do nothing " + chapter);
		input.scroll(-1);
		context.waitTicks(3);
		check(!chapter.equals(context.computeOnClient(ActionsTest::state)), "The wheel does not turn the page");
	}

	/** The numbers and texts in the fields of the screen. */
	private static String state(net.minecraft.client.Minecraft client) {
		StringBuilder result = new StringBuilder();
		Screen screen = client.gui.screen();
		for (var field : screen.getClass().getDeclaredFields()) {
			if (!java.lang.reflect.Modifier.isStatic(field.getModifiers()) && (field.getType() == int.class || field.getType() == String.class)) {
				try {
					field.setAccessible(true);
					result.append(field.getName()).append('=').append(field.get(screen)).append(' ');
				} catch (ReflectiveOperationException e) {
					throw new AssertionError(e);
				}
			}
		}
		return result.toString();
	}

	private void testSpawner() {
		place("advanced_spawner");
		use();
		context.waitForScreen(AdvancedSpawnerScreen.class);
		clicks.press("Pig");
		context.waitTicks(3);
		var filter = clicks.targets().stream().filter(target -> target.object() instanceof net.minecraft.client.gui.components.EditBox).findFirst().orElseThrow();
		clicks.click(filter.x(), filter.y(), LEFT);
		for (char c : "zombie".toCharArray()) {
			input.typeChar(c);
			context.waitTick();
		}
		context.takeScreenshot("action_spawner");
		clicks.press("Zombie");
		context.waitTicks(3);
		clicks.press("Light Sensitive");
		input.pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
		game.getServer().runOnServer(server -> {
			var settings = ((AdvancedSpawnerBlockEntity) server.overworld().getBlockEntity(front)).logic().settings();
			check(settings.groups().toString().contains("minecraft:zombie"), "The spawner has " + settings.groups());
			check(player(server).containerMenu == player(server).inventoryMenu, "The spawner stays open on the server");
		});
		hand(new ItemStack(Items.DIAMOND));
		check(context.computeOnClient(client -> client.player.getMainHandItem().is(Items.DIAMOND)), "The inventory is not updated any more after the spawner");
	}

	private void testResearch() {
		place("research_station");
		game.getServer().runOnServer(server -> {
			ItemStack book = new ItemStack(AWItems.RESEARCH_BOOK);
			book.set(AWComponents.RESEARCHER, player(server).nameAndId());
			((ResearchStationBlockEntity) server.overworld().getBlockEntity(front)).setItem(0, book);
		});
		use();
		context.waitForScreen(ResearchStationScreen.class);
		context.waitTicks(5);
		clicks.press("Research queue");
		context.waitTicks(5);
		context.takeScreenshot("action_queue");
		var line = clicks.targets().stream().filter(target -> target.name().startsWith("line")).findFirst().orElseThrow(() -> new AssertionError("Nothing to research"));
		clicks.click(line.x(), line.y(), LEFT);
		context.waitTicks(5);
		context.takeScreenshot("action_queue_added");
		int queued = context.computeOnClient(client -> {
			var research = ((io.github.steaf23.ancientwarfare.core.research.ResearchStationMenu) client.player.containerMenu).getStatus().research();
			return research.queue().size() + (research.current().isPresent() ? 1 : 0);
		});
		check(queued == 1, "Clicking on a goal puts " + queued + " in the queue");
	}

	/** Stone shot of every size is made of clay casings, the buttons choose which one. */
	private void testRecipeChoice() {
		for (String block : (System.getenv().getOrDefault("AW_ONLY", "").contains("choice2") ? new String[]{"auto_crafting"} : new String[]{"engineering_station", "auto_crafting"})) {
			place(block);
			game.getServer().runOnServer(server -> {
				var data = io.github.steaf23.ancientwarfare.core.research.ResearchData.get(server);
				io.github.steaf23.ancientwarfare.core.research.ResearchGoal.registry(server.registryAccess()).keySet().forEach(goal -> data.update(player(server).getUUID(), research -> research.hasCompleted(goal) ? research : research.learn(goal)));
				ItemStack book = new ItemStack(AWItems.RESEARCH_BOOK);
				book.set(AWComponents.RESEARCHER, player(server).nameAndId());
				var station = (net.minecraft.world.Container) server.overworld().getBlockEntity(front);
				station.setItem(9, book);
				var casing = BuiltInRegistries.ITEM.getValue(AncientWarfare.id("clay_casing"));
				station.setItem(4, new ItemStack(casing, block.equals("auto_crafting") ? 1 : 4));
				station.setItem(10, new ItemStack(casing, 20));
			});
			use();
			context.waitTicks(5);
			java.util.Set<String> seen = new java.util.LinkedHashSet<>();
			String first = result();
			context.takeScreenshot("action_choice_" + block);
			for (int i = 0; i < 6; i++) {
				seen.add(result());
				clicks.press(">");
				context.waitTicks(4);
			}
			System.out.println("ACTION " + block + " starts with " + first + " and makes " + seen);
			check(seen.size() >= 4, "Only " + seen + " can be chosen");
			check(block.equals("auto_crafting") || first.contains("ammo_stone_shot_30"), "Four casings make " + first);
			for (int i = 0; i < 10 && !result().contains("ammo_stone_shot_45"); i++) {
				clicks.press("<");
				context.waitTicks(4);
			}
			clicks.audit(block);
			if (block.equals("engineering_station")) {
				at(142, 34, LEFT);
				check(server(server -> player(server).containerMenu.getCarried().toString()).contains("ammo_stone_shot_45"), "The chosen recipe is not made");
				check(server(server -> ((net.minecraft.world.Container) server.overworld().getBlockEntity(front)).getItem(10).getCount()) == 14, "It uses the wrong amount");
			} else {
				game.getServer().runOnServer(server -> {
					var station = (io.github.steaf23.ancientwarfare.automation.crafting.AutoCraftingBlockEntity) server.overworld().getBlockEntity(front);
					station.addEnergy(100000);
				});
				context.waitTicks(60);
				String made = server(server -> ((net.minecraft.world.Container) server.overworld().getBlockEntity(front)).getItem(io.github.steaf23.ancientwarfare.automation.crafting.AutoCraftingBlockEntity.FIRST_OUTPUT_SLOT).toString());
				check(made.contains("ammo_stone_shot_45"), "The automatic one made " + made);
			}
			context.setScreen(() -> null);
			game.getServer().runOnServer(server -> player(server).closeContainer());
			context.waitTicks(3);
			game.getServer().runCommand("setblock %d %d %d air".formatted(front.getX(), front.getY(), front.getZ()));
			game.getServer().runCommand("kill @e[type=item]");
			game.getServer().runCommand("clear @a");
		}
	}

	private String result() {
		return context.computeOnClient(client -> client.player.containerMenu.slots.stream().filter(slot -> slot.container instanceof net.minecraft.world.inventory.ResultContainer).findFirst().orElseThrow().getItem().toString());
	}

	private PlayerOwnedNpc npc(MinecraftServer server) {
		return NpcTest.all(server.overworld()).getFirst();
	}

	/** Buys something from a trader of a faction. */
	private void testTrade() {
		game.getServer().runOnServer(server -> {
			var level = server.overworld();
			var data = io.github.steaf23.ancientwarfare.core.registry.AWResources.npcs().stream().filter(npc -> npc.id().getPath().equals("guild/trader")).findFirst().orElseThrow();
			SmokeTest.useOn(player(server), io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc.itemFromNpcData(level.registryAccess(), data), ground);
			for (var entity : level.getAllEntities()) {
				if (entity instanceof io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc npc) {
					npc.setNoAi(true);
					player(server).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
					npc.getOffers().getFirst().trade().input().forEach(item -> player(server).getInventory().add(item.item().create().copyWithCount(item.count())));
				}
			}
		});
		look(0, -2, 0, 10);
		use();
		context.waitForScreen(io.github.steaf23.ancientwarfare.client.npc.gui.TradeScreen.class);
		context.waitTicks(4);
		context.takeScreenshot("action_trade");
		clicks.audit("trade");
		String before = server(server -> player(server).getInventory().getNonEquipmentItems().toString());
		var button = clicks.targets().stream().filter(target -> target.object() instanceof net.minecraft.client.gui.components.Button && target.active()).findFirst().orElseThrow(() -> new AssertionError("No trade can be made"));
		clicks.click(button.x(), button.y(), LEFT);
		context.waitTicks(5);
		check(!before.equals(server(server -> player(server).getInventory().getNonEquipmentItems().toString())), "The button " + button.name() + " does not trade");
	}

	private io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc factionNpc(MinecraftServer server) {
		return (io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc) java.util.stream.StreamSupport.stream(server.overworld().getAllEntities().spliterator(), false)
				.filter(entity -> entity instanceof io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc).findFirst().orElseThrow(() -> new AssertionError("The trader is gone"));
	}

	private void pick(String item) {
		var target = clicks.targets().stream().filter(t -> t.object() instanceof io.github.steaf23.ancientwarfare.client.npc.gui.ItemWidget && t.active() && t.name().equals(item)).toList().getLast();
		clicks.click(target.x(), target.y(), LEFT);
		context.waitTicks(3);
	}

	private void number(String name, String value) {
		var box = clicks.targets().stream().filter(t -> t.object() instanceof net.minecraft.client.gui.components.EditBox && t.name().equals(name)).findFirst().orElseThrow(() -> new AssertionError("No field " + name));
		clicks.click(box.x(), box.y(), LEFT);
		input.pressKey(InputConstants.KEY_END);
		for (int i = 0; i < 9; i++) {
			input.pressKey(InputConstants.KEY_BACKSPACE);
		}
		input.typeChars(value);
		context.waitTicks(3);
	}

	/** Makes a trade for a trader of a faction, keeps the list, and buys until nothing is left. */
	private void testTradeSetup() {
		// The trader of the step before is still falling over.
		context.waitTicks(25);
		game.getServer().runOnServer(server -> {
			var level = server.overworld();
			var data = io.github.steaf23.ancientwarfare.core.registry.AWResources.npc(io.github.steaf23.ancientwarfare.core.AncientWarfare.id("guild/trader"));
			SmokeTest.useOn(player(server), io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc.itemFromNpcData(level.registryAccess(), data), ground);
			var npc = factionNpc(server);
			npc.setNoAi(true);
			npc.setShop(new io.github.steaf23.ancientwarfare.npc.faction.FactionShop(List.of()));
			player(server).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			player(server).getInventory().setItem(1, new ItemStack(Items.EMERALD, 3));
			player(server).getInventory().setItem(2, new ItemStack(Items.APPLE, 5));
		});
		var setup = io.github.steaf23.ancientwarfare.client.npc.gui.TradeSetupScreen.class;
		var shop = io.github.steaf23.ancientwarfare.client.npc.gui.TradeScreen.class;
		look(0, -2, 0, 10);
		use();
		context.waitForScreen(shop);
		clicks.press("Trade setup");
		context.waitForScreen(setup);
		clicks.press("New trade");
		pick("Emerald");
		clicks.press("Player gets");
		pick("Apple");
		number("Trades until it is sold out", "2");
		number("Ticks until one more (-1: never)", "200");
		context.takeScreenshot("action_trade_edit");
		clicks.audit("trade edit");
		clicks.press("Back");
		context.takeScreenshot("action_trade_list");
		clicks.audit("trade list");
		clicks.press("Save as list");
		number("Name of the list", "Apples 1");
		clicks.press("Only for this faction: OFF");
		context.takeScreenshot("action_trade_save");
		clicks.press("Save as list");
		context.waitTicks(5);
		var id = io.github.steaf23.ancientwarfare.core.AncientWarfare.id("guild/apples_1");
		check(server(server -> io.github.steaf23.ancientwarfare.core.registry.AWResources.tradeLists().containsKey(id)), "The list was not kept");
		check(server(server -> java.nio.file.Files.exists(server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("aw_trade_lists/guild/apples_1.json"))), "The list has no file");
		// Another list, and then this one again.
		game.getServer().runOnServer(server -> factionNpc(server).setShop(new io.github.steaf23.ancientwarfare.npc.faction.FactionShop(List.of())));
		clicks.press("Use a list");
		context.waitTicks(3);
		input.typeChars("apples_1");
		context.waitTicks(3);
		context.takeScreenshot("action_trade_choose");
		var line = clicks.targets().stream().filter(t -> t.object() instanceof net.minecraft.client.gui.components.ObjectSelectionList.Entry<?>).findFirst().orElseThrow(() -> new AssertionError("The list can't be found"));
		clicks.click(line.x(), line.y(), LEFT);
		context.waitTicks(5);
		context.waitForScreen(setup);
		clicks.press("Done");
		context.waitTicks(5);
		check(server(server -> {
			var trades = factionNpc(server).getShop().trades();
			return trades.size() == 1 && trades.getFirst().maxTrades() == 2 && trades.getFirst().refillTime() == 200 && trades.getFirst().trade().input().getFirst().count() == 3 && trades.getFirst().trade().output().getFirst().count() == 5;
		}), "The trader sells " + server(server -> factionNpc(server).getShop().trades()));

		game.getServer().runOnServer(server -> {
			player(server).getInventory().clearContent();
			player(server).getInventory().setItem(1, new ItemStack(Items.EMERALD, 10));
		});
		use();
		context.waitForScreen(shop);
		for (int left = 1; left >= 0; left--) {
			clicks.press("\u2192");
			context.waitTicks(5);
			int expected = left;
			check(server(server -> factionNpc(server).getOffers().getFirst().left()) == expected, "There are " + server(server -> factionNpc(server).getOffers().getFirst().left()) + " left, not " + left);
		}
		context.takeScreenshot("action_trade_sold_out");
		check(server(server -> player(server).getInventory().countItem(Items.APPLE)) == 10 && server(server -> player(server).getInventory().countItem(Items.EMERALD)) == 4, "The player has " + server(server -> player(server).getInventory().getNonEquipmentItems()));
		check(!server(server -> factionNpc(server).getOffers().getFirst().available()), "It is not sold out");
		context.waitTicks(200);
		check(server(server -> factionNpc(server).getOffers().getFirst().available()), "There is no new one after the time");
		context.takeScreenshot("action_trade_refilled");
	}

	/** Ties a creature to a stake, sets everything on fire and lets it burn out. */
	private void testStake() {
		// The trader of the part before is still falling over where the stake goes.
		context.waitTicks(25);
		hand(new ItemStack(io.github.steaf23.ancientwarfare.structure.block.decor.AWDecorBlocks.STAKE));
		look(0, -2, 0, 45);
		use();
		BlockPos pos = server(server -> BlockPos.betweenClosedStream(ground.offset(-2, 1, -2), ground.offset(2, 1, 2)).map(BlockPos::immutable)
				.filter(at -> server.overworld().getBlockEntity(at) instanceof io.github.steaf23.ancientwarfare.structure.block.decor.StakeBlockEntity).findFirst().orElseThrow(() -> new AssertionError("There is no stake")));
		check(stakeLit(pos), "A new stake does not burn");
		hand(ItemStack.EMPTY);
		look(pos.getX() - ground.getX(), pos.getZ() - ground.getZ() - 2, 0, 35);
		use();
		context.waitForScreen(io.github.steaf23.ancientwarfare.client.structure.editor.StakeScreen.class);
		clicks.press("Show Entity: OFF");
		clicks.press("Zombie");
		context.waitTicks(3);
		var filter = clicks.targets().stream().filter(target -> target.object() instanceof net.minecraft.client.gui.components.EditBox).findFirst().orElseThrow();
		clicks.click(filter.x(), filter.y(), LEFT);
		input.typeChars("witch");
		context.waitTicks(3);
		clicks.press("Witch");
		context.waitTicks(3);
		clicks.press("Entity On Fire: OFF");
		clicks.press("Burns: ON");
		context.takeScreenshot("action_stake");
		clicks.audit("stake");
		clicks.press("Done");
		context.waitTicks(5);
		var victim = server(server -> ((io.github.steaf23.ancientwarfare.structure.block.decor.StakeBlockEntity) server.overworld().getBlockEntity(pos)).victim());
		check(victim.burns() && victim.entity().isPresent() && victim.entity().get().getPath().equals("witch") && !stakeLit(pos), "The stake has " + victim);
		check(context.computeOnClient(client -> ((io.github.steaf23.ancientwarfare.structure.block.decor.StakeBlockEntity) client.level.getBlockEntity(pos)).victim()).equals(victim), "The client sees something else");
		check(server(server -> server.overworld().getBlockState(pos.above()).getLightEmission()) == 15, "The witch does not shine");
		look(pos.getX() - ground.getX(), pos.getZ() - ground.getZ() - 4, 0, 0);
		context.waitTicks(10);
		context.takeScreenshot("action_stake_witch");
		// Every creature can be drawn there.
		int drawn = 0;
		for (net.minecraft.world.entity.EntityType<?> type : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE) {
			var id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type);
			game.getServer().runOnServer(server -> ((io.github.steaf23.ancientwarfare.structure.block.decor.StakeBlockEntity) server.overworld().getBlockEntity(pos))
					.set(new io.github.steaf23.ancientwarfare.structure.block.decor.StakeBlockEntity.Victim(java.util.Optional.of(id), true), false));
			context.waitTicks(3);
			check(context.computeOnClient(client -> ((io.github.steaf23.ancientwarfare.structure.block.decor.StakeBlockEntity) client.level.getBlockEntity(pos)).victim().entity().orElseThrow()).equals(id), "The client does not see " + id);
			drawn++;
		}
		Clicks.log("stake: drew " + drawn + " creatures");
		// Only builders can change it.
		game.getServer().runCommand("gamemode survival @a");
		look(pos.getX() - ground.getX(), pos.getZ() - ground.getZ() - 2, 0, 35);
		use();
		check(context.computeOnClient(client -> client.gui.screen() == null), "The screen opens in survival mode");
		game.getServer().runCommand("gamemode creative @a");
	}

	private boolean stakeLit(BlockPos pos) {
		return server(server -> server.overworld().getBlockState(pos).getValue(io.github.steaf23.ancientwarfare.structure.block.decor.FireDecorBlock.LIT));
	}

	private io.github.steaf23.ancientwarfare.structure.gate.GateEntity gate(MinecraftServer server) {
		return (io.github.steaf23.ancientwarfare.structure.gate.GateEntity) java.util.stream.StreamSupport.stream(server.overworld().getAllEntities().spliterator(), false)
				.filter(entity -> entity instanceof io.github.steaf23.ancientwarfare.structure.gate.GateEntity).findFirst().orElseThrow(() -> new AssertionError("There is no gate"));
	}

	private void sneakUse() {
		input.holdKey(options -> options.keyShift);
		context.waitTicks(3);
		use();
		input.releaseKey(options -> options.keyShift);
		context.waitTicks(3);
	}

	/** Gives a gate to someone else and takes it back, as everybody who may or may not do that. */
	private void testGate() {
		var screen = io.github.steaf23.ancientwarfare.client.structure.gate.GateScreen.class;
		String me = server(server -> player(server).nameAndId().name());
		game.getServer().runOnServer(server -> server.overworld().addFreshEntity(io.github.steaf23.ancientwarfare.structure.gate.GateEntity.create(server.overworld(),
				io.github.steaf23.ancientwarfare.structure.gate.GateType.SINGLE_WOOD, ground.offset(-1, 1, 1), ground.offset(1, 3, 1), net.minecraft.core.Direction.SOUTH, player(server).nameAndId())));
		context.waitTicks(5);
		look(0, -2, 0, 0);
		sneakUse();
		context.waitForScreen(screen);
		context.takeScreenshot("action_gate");
		clicks.audit("gate");
		number("Owner", "Somebody");
		clicks.press("Done");
		context.waitTicks(5);
		check(server(server -> gate(server).owner().name()).equals("Somebody"), "The gate belongs to " + server(server -> gate(server).owner()));
		game.getServer().runCommand("gamemode survival @a");
		context.waitTicks(3);
		sneakUse();
		check(context.computeOnClient(client -> client.gui.screen() == null), "The gate of somebody else has a screen");
		use();
		check(server(server -> gate(server).isClosed()), "The gate of somebody else opens");
		game.getServer().runCommand("gamemode creative @a");
		context.waitTicks(3);
		sneakUse();
		context.waitForScreen(screen);
		number("Owner", me);
		clicks.press("Done");
		context.waitTicks(5);
		check(server(server -> gate(server).owner().equals(player(server).nameAndId())), "The gate belongs to " + server(server -> gate(server).owner()));
		game.getServer().runCommand("gamemode survival @a");
		context.waitTicks(3);
		sneakUse();
		context.waitForScreen(screen);
		context.takeScreenshot("action_gate_survival");
		check(clicks.targets().stream().noneMatch(target -> target.name().equals("Owner")), "The owner can be changed in survival mode");
		clicks.press("Repack Gate");
		context.waitTicks(30);
		check(server(server -> player(server).getInventory().countItem(io.github.steaf23.ancientwarfare.core.registry.AWItems.GATES.get(io.github.steaf23.ancientwarfare.structure.gate.GateType.SINGLE_WOOD))
				+ server.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(ground).inflate(8)).size()) == 1, "The gate was not repacked");
		check(server(server -> server.overworld().getBlockState(ground.offset(0, 1, 1)).isAir()), "Something of the gate is left");
		game.getServer().runCommand("gamemode creative @a");
	}

	private void testNpc() {
		context.setScreen(() -> null);
		game.getServer().runCommand("kill @e[type=!player]");
		context.waitTicks(25);
		game.getServer().runOnServer(server -> {
			PlayerOwnedNpc npc = NpcTest.hire(player(server), NpcRole.BARD, ground);
			npc.setNoAi(true);
		});
		hand(ItemStack.EMPTY);
		look(0, -2, 0, 10);
		use();
		context.waitForScreen(PlayerOwnedNpcScreen.class);
		var name = clicks.targets().stream().filter(target -> target.object() instanceof net.minecraft.client.gui.components.EditBox).findFirst().orElseThrow();
		clicks.click(name.x(), name.y(), LEFT);
		input.pressKey(InputConstants.KEY_END);
		for (int i = 0; i < 20; i++) {
			input.pressKey(InputConstants.KEY_BACKSPACE);
		}
		for (char c : "Bee Gee".toCharArray()) {
			if (c == 'e') {
				input.pressKey(options -> options.keyInventory);
			}
			input.typeChar(c);
			context.waitTick();
		}
		context.waitTicks(10);
		context.takeScreenshot("action_npc");
		check(context.computeOnClient(client -> client.gui.screen() instanceof PlayerOwnedNpcScreen), "Typing the name closes the screen");
		String saved = server(server -> npc(server).getName().getString());
		check(saved.contains("Bee Gee"), "The npc is called " + saved);
		clicks.press("\u266b");
		context.waitTicks(3);
		clicks.audit("songs");
		var toggle = clicks.targets().getFirst();
		String before = server(server -> npc(server).getSongs().toString());
		clicks.click(toggle.x(), toggle.y(), LEFT);
		context.waitTicks(5);
		context.takeScreenshot("action_songs");
		check(!before.equals(server(server -> npc(server).getSongs().toString())), "The songs don't change");
	}

	private void testBaton() {
		game.getServer().runOnServer(server -> NpcTest.hire(player(server), NpcRole.COMBAT, ground));
		hand(new ItemStack(BuiltInRegistries.ITEM.getValue(AncientWarfare.id("iron_command_baton"))));
		context.waitTicks(10);
		Vec3 at = server(server -> npc(server).position());
		look(at.x - ground.getX() - 0.5, at.z - ground.getZ() - 0.5 - 2, 0, 15);
		use();
		check(server(server -> CommandBaton.getCommandedNpcs(server.overworld(), player(server).getMainHandItem()).size()) == 1, "Using the baton on the soldier does not select it");
		for (int i = 0; i < 10 && server(server -> CommandBaton.getMode(player(server).getMainHandItem())) != CommandBaton.Mode.MOVE; i++) {
			input.holdKey(options -> options.keyShift);
			context.waitTicks(2);
			use();
			input.releaseKey(options -> options.keyShift);
			context.waitTicks(2);
		}
		check(server(server -> CommandBaton.getMode(player(server).getMainHandItem())) == CommandBaton.Mode.MOVE, "Sneaking and using does not change the order");
		look(6, 0, 0, 30);
		Vec3 target = server(server -> CommandBaton.playerRaycast(player(server), CommandBaton.RANGE, 1, 0.5f, false).getLocation());
		input.pressKey(InputConstants.KEY_Z);
		context.waitTicks(3);
		check(server(server -> npc(server).getCurrentCommand() != null), "Z gave no order");
		double nearest = at.distanceTo(target);
		StringBuilder way = new StringBuilder();
		for (int i = 0; i < 20 && nearest > 3; i++) {
			context.waitTicks(5);
			Vec3 on = server(server -> npc(server).position());
			nearest = Math.min(nearest, on.distanceTo(target));
			String place = server(server -> " %.1f,%.1f %s".formatted(on.x, on.z, npc(server).getCurrentCommand() == null ? "done" : "going"));
			way.append(place);
		}
		context.takeScreenshot("action_baton");
		Vec3 now = server(server -> npc(server).position());
		double close = nearest;
		check(at.distanceTo(target) > 3 && close < 3.5, "The soldier did not go where Z told it: from " + at + " to " + now + " and not " + target + ", way:" + way);
	}

	private void testVehicle() {
		UUID id = server(server -> {
			WarVehicle vehicle = WarVehicle.create(server.overworld(), VehicleType.CATAPULT_MOBILE_TURRET, 2);
			vehicle.snapTo(new Vec3(front.getX() + 0.5, front.getY(), front.getZ() + 3.5), 0, 0);
			server.overworld().addFreshEntity(vehicle);
			vehicle.setOwner(player(server).nameAndId());
			vehicle.ammoItems().setItem(0, new ItemStack(VehicleItems.AMMO.get(Ammo.byName("ammo_stone_shot_10")), 20));
			vehicle.ammoItems().setItem(1, new ItemStack(VehicleItems.AMMO.get(Ammo.byName("ammo_explosive_shot_10")), 7));
			return vehicle.getUUID();
		});
		context.waitTicks(20);
		look(0, 0, 0, 10);
		hand(ItemStack.EMPTY);
		input.holdKey(options -> options.keyShift);
		context.waitTicks(3);
		use();
		input.releaseKey(options -> options.keyShift);
		context.waitForScreen(VehicleScreen.class);
		context.waitTicks(3);
		clicks.audit("vehicle");
		context.takeScreenshot("action_vehicle");
		input.pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
		use();
		check(server(server -> player(server).getVehicle() instanceof WarVehicle), "Using the vehicle does not get in");
		context.waitTicks(5);

		boolean mouse = server(server -> vehicle(server, id).isMouseAiming());
		input.pressKey(InputConstants.KEY_M);
		context.waitTicks(5);
		check(server(server -> vehicle(server, id).isMouseAiming()) != mouse, "M does not change how it aims");
		if (!mouse) {
			input.pressKey(InputConstants.KEY_M);
			context.waitTicks(5);
		}
		for (int key : new int[]{InputConstants.KEY_UP, InputConstants.KEY_DOWN, InputConstants.KEY_LEFT, InputConstants.KEY_RIGHT}) {
			String before = server(server -> aim(vehicle(server, id)));
			input.holdKeyFor(key, 15);
			context.waitTicks(10);
			String after = server(server -> aim(vehicle(server, id)));
			System.out.println("ACTION key " + key + " aims from " + before + " to " + after);
			check(!before.equals(after), "The arrow " + key + " does not aim: " + after);
		}
		input.pressKey(InputConstants.KEY_H);
		context.waitTicks(5);
		check(server(server -> vehicle(server, id).ammoCount()) == 7, "H does not take the next ammunition");
		input.pressKey(InputConstants.KEY_B);
		context.waitTicks(5);
		check(server(server -> vehicle(server, id).ammoCount()) == 20, "B does not take the previous ammunition");
		input.pressKey(InputConstants.KEY_V);
		context.waitForScreen(SelectAmmoScreen.class);
		context.waitTicks(3);
		clicks.audit("ammunition");
		context.takeScreenshot("action_ammo");
		// The explosive one is the ninth.
		clicks.click(clicks.targets().getFirst().x(), clicks.targets().getFirst().y() + 8 * 14, LEFT);
		context.waitTicks(5);
		check(server(server -> vehicle(server, id).ammoCount()) == 7, "Clicking on an ammunition does not choose it");
		context.setScreen(() -> null);
		// The key of the inventory opens the one of the vehicle.
		input.pressKey(options -> options.keyInventory);
		context.waitForScreen(VehicleScreen.class);
		input.pressKey(options -> options.keyInventory);
		context.waitTicks(3);
		input.holdKeyFor(options -> options.keyJump, 5);
		context.waitTicks(40);
		check(server(server -> vehicle(server, id).ammoCount()) == 6, "Jumping does not shoot");
		for (Function<net.minecraft.client.Options, net.minecraft.client.KeyMapping> key : java.util.List.<Function<net.minecraft.client.Options, net.minecraft.client.KeyMapping>>of(o -> o.keyUp, o -> o.keyDown)) {
			Vec3 before = server(server -> vehicle(server, id).position());
			input.holdKeyFor(key, 40);
			check(server(server -> vehicle(server, id).position()).distanceTo(before) > 0.5, "It does not drive");
		}
		input.holdKeyFor(options -> options.keyShift, 5);
		context.waitTicks(5);
		check(server(server -> player(server).getVehicle() == null), "Sneaking does not get out");
	}

	private static String aim(WarVehicle vehicle) {
		return String.format(Locale.ROOT, "%.1f %.1f %.1f", vehicle.turretPitch(), vehicle.turretRotation(), vehicle.power());
	}

	private static WarVehicle vehicle(MinecraftServer server, UUID id) {
		return (WarVehicle) server.overworld().getEntity(id);
	}
}
