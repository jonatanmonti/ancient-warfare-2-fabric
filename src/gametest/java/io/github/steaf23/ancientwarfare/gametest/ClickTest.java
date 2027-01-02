package io.github.steaf23.ancientwarfare.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.List;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;

/** Every screen of the mod and every key, with the mouse and the keyboard. */
class ClickTest {
	private static final List<String> BLOCKS = List.of("research_station", "engineering_station", "auto_crafting", "crop_farm", "animal_farm", "tree_farm", "fruit_farm", "fish_farm", "quarry", "stirling_generator",
			"warehouse_control", "small_warehouse_storage", "warehouse_interface", "warehouse_crafting", "warehouse_stock_viewer", "warehouse_stock_linker", "mailbox", "chunk_loader_deluxe", "town_hall", "drafting_station", "sound_block", "statue", "stake", "advanced_spawner");
	private static final List<String> ITEMS = List.of("manual", "research_book", "small_backpack", "work_order", "upkeep_order", "combat_order", "routing_order", "trade_order", "town_builder", "structure_builder", "large_backpack", "loot_placer");

	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	private final BlockPos ground;
	private final Clicks clicks;

	ClickTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
		this.clicks = new Clicks(context, game.getServer());
	}

	void run() {
		if (SmokeTest.shouldRun("keys")) {
			testKeyList();
		}
		if (SmokeTest.shouldRun("actions")) {
			new ActionsTest(context, game, ground, clicks).run();
		}
		if (SmokeTest.shouldRun("clicks")) {
			game.getServer().runCommand("gamemode creative @a");
			String only = System.getenv().getOrDefault("AW_ONLY", "");
			for (String block : BLOCKS) {
				if (only.isEmpty() || only.contains(block)) {
					testBlock(block);
				}
			}
			for (String item : ITEMS) {
				if (only.isEmpty() || only.contains(item)) {
					testItem(item);
				}
			}
			System.out.println("CLICK PROBLEMS " + clicks.problems.size());
			clicks.problems.forEach(problem -> System.out.println("CLICK - " + problem));
			SmokeTest.check(clicks.problems.isEmpty(), "Clicks: " + clicks.problems);
		}
	}

	private void hold(String item) {
		game.getServer().runCommand("clear @a");
		if (!item.isEmpty()) {
			check(BuiltInRegistries.ITEM.containsKey(AncientWarfare.id(item)), "There is no item " + item);
			game.getServer().runCommand("item replace entity @a weapon.mainhand with ancientwarfare:" + item);
		}
		context.waitTicks(3);
	}

	private void use() {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(5);
	}

	private void look(double x, double y, double z, int yaw, int pitch) {
		game.getServer().runCommand(String.format(java.util.Locale.ROOT, "tp @a %.2f %.2f %.2f %d %d", ground.getX() + 0.5 + x, ground.getY() + 1 + y, ground.getZ() + 0.5 + z, yaw, pitch));
		context.waitTicks(5);
	}

	/** Places the block like a player, and opens it with an empty hand. */
	private void testBlock(String block) {
		if (!BuiltInRegistries.ITEM.containsKey(AncientWarfare.id(block))) {
			clicks.problem("There is no block " + block + ", only " + BuiltInRegistries.ITEM.keySet().stream().filter(id -> id.getNamespace().equals(AncientWarfare.MOD_ID) && id.getPath().contains(block.split("_")[0])).toList());
			return;
		}
		game.getServer().runCommand("fill %d %d %d %d %d %d air".formatted(ground.getX() - 8, ground.getY() + 1, ground.getZ() - 8, ground.getX() + 8, ground.getY() + 6, ground.getZ() + 8));
		hold(block);
		look(0, 0, -2, 0, 50);
		use();
		context.setScreen(() -> null);
		hold("");
		clicks.explore(block, () -> {
			look(0, 0, -2, 0, block.contains("_stock_") ? 32 : 45);
			use();
		});
		context.setScreen(() -> null);
	}

	private void testItem(String item) {
		if (!BuiltInRegistries.ITEM.containsKey(AncientWarfare.id(item))) {
			clicks.problem("There is no item " + item);
			return;
		}
		clicks.explore(item, () -> {
			hold(item);
			game.getServer().runOnServer(server -> {
				ItemStack stack = player(server).getItemInHand(InteractionHand.MAIN_HAND);
				if (item.equals("research_book")) {
					stack.set(AWComponents.RESEARCHER, player(server).nameAndId());
				}
			});
			look(0, 0, -2, 180, -60);
			use();
		});
		context.setScreen(() -> null);
	}

	/** They are in the list of the options, can be changed there, and are not used by the game. */
	private void testKeyList() {
		List<KeyMapping> ours = context.computeOnClient(client -> Arrays.stream(client.options.keyMappings).filter(key -> key.getName().contains("ancientwarfare")).toList());
		check(ours.size() == 10, "The mod has " + ours.size() + " keys in the options");
		context.runOnClient(client -> {
			for (KeyMapping key : ours) {
				List<String> same = Arrays.stream(client.options.keyMappings).filter(other -> other != key && !other.getName().contains("key.debug") && other.getDefaultKey().equals(key.getDefaultKey())).map(KeyMapping::getName).toList();
				System.out.println("KEY " + key.getName() + " " + key.getDefaultKey().getName() + " also " + same);
				// The game tells every mod that has the key. Its own names have no mod in them, like key.jump and key.hotbar.1.
				List<String> game = same.stream().filter(name -> !name.contains("flansmod") && !name.contains("tconstruct") && !name.contains("mantle")).toList();
				check(game.isEmpty(), key.getName() + " has the key of " + game);
			}
		});
		context.setScreen(() -> new KeyBindsScreen(null, net.minecraft.client.Minecraft.getInstance().options));
		context.waitTicks(5);
		for (KeyMapping key : ours) {
			InputConstants.Key old = key.getDefaultKey();
			clickChange(key);
			context.getInput().pressKey(InputConstants.KEY_J);
			context.waitTicks(2);
			check(key.matches(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_J)), key.getName() + " can't be changed, it is " + key.saveString());
			clickChange(key);
			context.getInput().pressKey(old);
			context.waitTicks(2);
			check(key.isDefault(), key.getName() + " can't be changed back");
		}
		context.takeScreenshot("keys");
		context.setScreen(() -> null);
		System.out.println("KEY all " + ours.size() + " can be changed");
	}

	private void clickChange(KeyMapping key) {
		double[] at = context.computeOnClient(client -> {
			for (GuiEventListener child : client.gui.screen().children()) {
				if (child instanceof KeyBindsList list) {
					String name = net.minecraft.network.chat.Component.translatable(key.getName()).getString();
					for (KeyBindsList.Entry entry : list.children()) {
						for (GuiEventListener button : ((ContainerEventHandler) entry).children()) {
							if (button instanceof net.minecraft.client.gui.components.Button widget && field(entry) == key) {
								list.setScrollAmount(list.scrollAmount() + entry.getY() - list.getY() - 40);
								return new double[]{widget.getWidth(), list.children().indexOf(entry)};
							}
						}
					}
				}
			}
			throw new AssertionError(key.getName() + " is not in the list");
		});
		context.waitTicks(2);
		double[] position = context.computeOnClient(client -> {
			for (GuiEventListener child : client.gui.screen().children()) {
				if (child instanceof KeyBindsList list) {
					var button = (net.minecraft.client.gui.components.Button) ((ContainerEventHandler) list.children().get((int) at[1])).children().getFirst();
					return new double[]{button.getX() + button.getWidth() / 2.0, button.getY() + button.getHeight() / 2.0};
				}
			}
			throw new AssertionError();
		});
		clicks.click(position[0], position[1], InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
	}

	private static Object field(Object entry) {
		for (var field : entry.getClass().getDeclaredFields()) {
			if (KeyMapping.class.isAssignableFrom(field.getType())) {
				try {
					field.setAccessible(true);
					return field.get(entry);
				} catch (ReflectiveOperationException e) {
					throw new AssertionError(e);
				}
			}
		}
		return null;
	}
}
