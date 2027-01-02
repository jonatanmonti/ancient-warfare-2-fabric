package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.client.structure.LootLabelOverlay;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.steaf23.ancientwarfare.client.structure.editor.ChooseScreen;
import io.github.steaf23.ancientwarfare.client.structure.gui.EntityDataScreen;
import io.github.steaf23.ancientwarfare.client.structure.gui.LootPlacerScreen;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.structure.block.decor.LootDecorBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.wardedblock.WardedBlockEntity;
import io.github.steaf23.ancientwarfare.structure.item.LootPlacerItem;
import io.github.steaf23.ancientwarfare.structure.loot.LootSettings;
import io.github.steaf23.ancientwarfare.structure.loot.RolledLoot;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;

/** The item that places loot, with all that it can place, and chests that are filled several times. */
class LootTest {
	private static final int TESTS = 10;
	private static final Identifier TABLE = Identifier.withDefaultNamespace("chests/simple_dungeon");

	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	private final BlockPos ground;
	/** The block that the player looks at. */
	private final BlockPos front;
	private final Clicks clicks;
	private final List<String> problems = new ArrayList<>();
	private int count;

	LootTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
		this.front = ground.offset(0, 0, 2);
		this.clicks = new Clicks(context, game.getServer());
	}

	void run() {
		if (!SmokeTest.shouldRun("loot")) {
			return;
		}
		command("difficulty normal");
		command("gamerule spawn_mobs false");
		command("tp @a %d %d %d 0 45".formatted(ground.getX(), ground.getY() + 1, ground.getZ()));
		context.waitTicks(40);
		step("every table", this::testTables);
		step("names of rolled tables", this::testNames);
		step("several times", this::testRolls);
		step("screen", this::testScreen);
		step("every container", this::testContainers);
		step("fill what is there", this::testFill);
		step("trap", this::testTrap);
		step("trap in creative mode", this::testCreativeTrap);
		step("copy and forget", this::testCopy);
		step("survival", this::testSurvival);
		command("gamerule spawn_mobs true");
		Clicks.log("loot: " + count + " of " + TESTS + " tests, " + problems.size() + " problems");
		check(problems.isEmpty() && count == TESTS, "Loot: " + String.join("\n", problems));
	}

	private void command(String command) {
		game.getServer().runCommand(command);
	}

	private void step(String name, Runnable test) {
		command("time set noon");
		command("weather clear");
		context.runOnClient(client -> client.setScreenAndShow(null));
		clear();
		mode(GameType.CREATIVE);
		try {
			test.run();
			check(game.getServer().computeOnServer(server -> player(server).isAlive()), "The player died");
			Clicks.log("loot: " + name + " ok");
		} catch (Throwable e) {
			problems.add(name + ": " + e.getMessage());
			Clicks.log("loot: " + name + " FAILED: " + e);
			e.printStackTrace(System.out);
			context.takeScreenshot("loot_failed_" + count);
		}
		count++;
	}

	private void clear() {
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-8, 1, -8), ground.offset(8, 6, 12))) {
				if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
					chest.setLootTable(null);
					chest.clearContent();
				}
				if (!level.getBlockState(pos).isAir()) {
					level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
				}
			}
			List<Entity> entities = new ArrayList<>();
			level.getAllEntities().forEach(entities::add);
			entities.stream().filter(entity -> !(entity instanceof Player)).forEach(Entity::discard);
		});
		context.waitTicks(2);
		game.getServer().runOnServer(server -> {
			List<Entity> entities = new ArrayList<>();
			server.overworld().getAllEntities().forEach(entities::add);
			entities.stream().filter(entity -> !(entity instanceof Player)).forEach(Entity::discard);
			player(server).setHealth(20);
			player(server).removeAllEffects();
			player(server).getInventory().clearContent();
			player(server).teleportTo(ground.getX() + 0.5, ground.getY() + 1, ground.getZ() + 0.5);
		});
		context.waitTicks(3);
	}

	private void mode(GameType mode) {
		game.getServer().runOnServer(server -> player(server).setGameMode(mode));
		context.waitTicks(2);
	}

	private void look(int pitch) {
		command("tp @a %.1f %d %.1f 0 %d".formatted(ground.getX() + 0.5, ground.getY() + 1, ground.getZ() + 0.5, pitch).replace(',', '.'));
		context.waitTicks(4);
	}

	private void hold(ItemStack stack) {
		game.getServer().runOnServer(server -> player(server).setItemInHand(InteractionHand.MAIN_HAND, stack));
		context.waitTicks(3);
	}

	private void use(boolean sneaking) {
		if (sneaking) {
			context.getInput().holdKey(options -> options.keyShift);
			context.waitTicks(3);
		}
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(5);
		if (sneaking) {
			context.getInput().releaseKey(options -> options.keyShift);
			context.waitTicks(2);
		}
	}

	private static ItemStack placer(LootSettings settings, Item container) {
		ItemStack stack = new ItemStack(AWItems.LOOT_PLACER);
		stack.set(AWComponents.LOOT_SETTINGS, settings);
		stack.set(AWComponents.LOOT_CONTAINER, container);
		return stack;
	}

	private static LootSettings loot(int rolls) {
		return new LootSettings(Optional.of(TABLE), rolls, Optional.empty(), new CompoundTag(), List.of(), "");
	}

	private static LootSettings trapped() {
		CompoundTag data = new CompoundTag();
		data.putFloat("Health", 7);
		return new LootSettings(Optional.of(TABLE), 3, Optional.of(EntityTypes.HUSK), data, List.of(new MobEffectInstance(MobEffects.POISON, 200, 0), new MobEffectInstance(MobEffects.SLOWNESS, 300, 1)), "It was a trap");
	}

	private void testNames() {
		for (int rolls : new int[]{1, 2, 20, 64}) {
			for (Identifier table : List.of(TABLE, Identifier.fromNamespaceAndPath("ancientwarfare", "chests/inject/a_b"))) {
				RolledLoot loot = new RolledLoot(table, rolls);
				check(RolledLoot.of(loot.id()).equals(loot), loot.id() + " is read as " + RolledLoot.of(loot.id()));
			}
		}
		for (String wrong : List.of("rolls/x/minecraft/a", "rolls/3/minecraft", "rolls/3", "rolls/300/minecraft/a")) {
			check(RolledLoot.parse(Identifier.fromNamespaceAndPath("ancientwarfare", wrong)) == null, wrong + " is a table");
		}
	}

	/** How many items a chest gets on average. */
	private double average(int rolls) {
		return game.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			BlockPos pos = ground.offset(4, 1, 4);
			int items = 0;
			for (int i = 0; i < 150; i++) {
				level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
				ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(pos);
				chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, new RolledLoot(TABLE, rolls).id()));
				chest.unpackLootTable(player(server));
				for (int slot = 0; slot < chest.getContainerSize(); slot++) {
					items += chest.getItem(slot).getCount();
				}
				chest.clearContent();
				level.removeBlock(pos, false);
			}
			return items / 150.0;
		});
	}

	private void testRolls() {
		double once = average(1);
		for (int rolls : new int[]{2, 3, 5}) {
			double several = average(rolls);
			Clicks.log("loot: " + rolls + " times gives " + several / once + " times as much");
			check(Math.abs(several / once / rolls - 1) < 0.15, rolls + " times gives " + several + " items, once gives " + once);
		}
		// Not everything fits into a chest then, but it has to be a lot more.
		double many = average(20);
		check(many > once * 8, "20 times gives " + many + ", once " + once);
	}

	private void testScreen() {
		hold(new ItemStack(AWItems.LOOT_PLACER));
		look(-60);
		use(false);
		check(context.computeOnClient(client -> client.gui.screen() instanceof LootPlacerScreen), "The screen did not open");
		context.takeScreenshot("loot_screen_empty");
		clicks.audit("loot placer");
		clicks.press(name(LootPlacerItem.containers().get(7)));
		clicks.press("Loot: none");
		choose("minecraft:chests/simple_dungeon");
		clicks.press("+");
		clicks.press("+");
		context.waitTicks(2);
		context.takeScreenshot("loot_screen_loot");
		clicks.press("Trap");
		context.waitTicks(2);
		clicks.press("Creature: none");
		choose("minecraft:husk");
		clicks.press("...");
		context.waitForScreen(EntityDataScreen.class);
		context.waitTicks(2);
		var box = clicks.targets().stream().filter(target -> target.object() instanceof MultiLineEditBox).findFirst().orElseThrow();
		clicks.click(box.x(), box.y(), InputConstants.MOUSE_BUTTON_LEFT);
		context.getInput().typeChars("{Health:7f}");
		context.waitTicks(2);
		clicks.press("Done");
		context.waitForScreen(LootPlacerScreen.class);
		context.waitTicks(2);
		var message = clicks.targets().stream().filter(target -> target.object() instanceof EditBox).findFirst().orElseThrow();
		clicks.click(message.x(), message.y(), InputConstants.MOUSE_BUTTON_LEFT);
		context.getInput().typeChars("Boo");
		for (int i = 0; i < 5; i++) {
			clicks.press("Add effect");
			context.waitTicks(2);
		}
		clicks.audit("loot placer trap");
		clicks.press("Poison");
		choose("minecraft:weakness");
		clicks.press("x");
		context.waitTicks(2);
		check(clicks.targets().stream().filter(target -> target.name().equals("Poison")).count() == 4, "The first effect was not removed");
		clicks.press("Poison");
		choose("minecraft:slowness");
		context.waitTicks(2);
		context.takeScreenshot("loot_screen_trap");
		clicks.press("Done");
		context.waitTicks(4);
		check(clicks.problems.isEmpty(), String.join("\n", clicks.problems));
		game.getServer().runOnServer(server -> {
			ItemStack stack = player(server).getMainHandItem();
			LootSettings settings = LootPlacerItem.settings(stack);
			check(LootPlacerItem.container(stack) == LootPlacerItem.containers().get(7), "The container is " + LootPlacerItem.container(stack));
			check(settings.lootTable().equals(Optional.of(TABLE)) && settings.rolls() == 3, "The loot is " + settings);
			check(settings.entity().equals(Optional.of(EntityTypes.HUSK)) && settings.entityData().getFloatOr("Health", 0) == 7, "The creature is " + settings);
			check(settings.message().equals("Boo") && settings.effects().size() == 4 && settings.effects().getFirst().is(MobEffects.SLOWNESS) && settings.effects().get(1).is(MobEffects.POISON), "The trap is " + settings);
		});
		// What was chosen is there again, and can be taken away.
		look(-60);
		use(false);
		clicks.press("Remove");
		clicks.press("Trap");
		context.waitTicks(2);
		clicks.press("Remove");
		context.waitTicks(2);
		clicks.press("Done");
		context.waitTicks(4);
		check(game.getServer().computeOnServer(server -> LootPlacerItem.settings(player(server).getMainHandItem()).lootTable().isEmpty() && LootPlacerItem.settings(player(server).getMainHandItem()).entity().isEmpty()), "The loot or the creature was not removed");
	}

	private String text(net.minecraft.network.chat.Component text) {
		return context.computeOnClient(_ -> text.getString());
	}

	private String name(Item item) {
		return context.computeOnClient(_ -> Texts.english(new ItemStack(item).getHoverName()));
	}

	private void choose(String text) {
		context.waitForScreen(ChooseScreen.class);
		context.waitTicks(2);
		context.getInput().typeChars(text);
		context.waitTicks(2);
		clicks.press("line 1");
		context.waitForScreen(LootPlacerScreen.class);
		context.waitTicks(2);
	}

	/** Places every container with a click, opens or breaks it, and gets the loot. */
	private void testContainers() {
		int tested = 0;
		for (Item container : LootPlacerItem.containers()) {
			clear();
			mode(GameType.CREATIVE);
			hold(placer(loot(4), container));
			look(45);
			use(false);
			String name = BuiltInRegistries.ITEM.getKey(container).getPath();
			context.takeScreenshot("loot_placed_" + name);
			BlockPos main = game.getServer().computeOnServer(server -> BlockPos.betweenClosedStream(ground.offset(-6, 1, -6), ground.offset(6, 5, 8)).map(BlockPos::immutable)
					.filter(pos -> server.overworld().getBlockEntity(pos) != null).findFirst().orElse(null));
			check(main != null, name + " was not placed");
			hold(ItemStack.EMPTY);
			mode(GameType.SURVIVAL);
			if (container == Items.CHEST) {
				use(false);
				context.waitForScreen(ContainerScreen.class);
				int items = game.getServer().computeOnServer(server -> {
					ChestBlockEntity chest = (ChestBlockEntity) server.overworld().getBlockEntity(main);
					int found = 0;
					for (int slot = 0; slot < chest.getContainerSize(); slot++) {
						found += chest.getItem(slot).getCount();
					}
					return found;
				});
				check(items > 15, "The chest has " + items + " items");
				context.getInput().pressKey(InputConstants.KEY_ESCAPE);
				context.waitTicks(3);
			} else {
				game.getServer().runOnServer(server -> check(server.overworld().getBlockEntity(main) instanceof LootDecorBlockEntity decor && decor.loot().equals(loot(4)), name + " does not have the loot"));
				use(false);
				context.waitTicks(70);
				if (dropped() == 0) {
					game.getServer().runOnServer(server -> player(server).gameMode.destroyBlock(main));
					context.waitTicks(5);
				}
				check(dropped() > 15, name + " gives " + dropped() + " items");
			}
			tested++;
		}
		Clicks.log("loot: " + tested + " containers");
		check(tested == 21, "Only " + tested + " containers");
	}

	/** Also what the player took from the ground already. */
	private int dropped() {
		return game.getServer().computeOnServer(server -> {
			int items = 0;
			for (Entity entity : server.overworld().getAllEntities()) {
				items += entity instanceof ItemEntity item ? item.getItem().getCount() : 0;
			}
			for (int slot = 0; slot < player(server).getInventory().getContainerSize(); slot++) {
				items += player(server).getInventory().getItem(slot).getCount();
			}
			return items;
		});
	}

	private void setChest(ItemStack inside) {
		game.getServer().runOnServer(server -> {
			server.overworld().setBlockAndUpdate(front.above(), Blocks.CHEST.defaultBlockState());
			((ChestBlockEntity) server.overworld().getBlockEntity(front.above())).setItem(3, inside);
		});
		context.waitTicks(3);
	}

	private void testFill() {
		setChest(ItemStack.EMPTY);
		hold(placer(loot(5), Items.CHEST));
		look(30);
		use(false);
		check(context.computeOnClient(client -> client.gui.screen() == null), "The chest opened instead of taking the loot");
		game.getServer().runOnServer(server -> check(new RolledLoot(TABLE, 5).id().equals(((ChestBlockEntity) server.overworld().getBlockEntity(front.above())).getLootTable().identifier()), "The chest has other loot"));
		// A trap without loot leaves the things in the chest.
		setChest(new ItemStack(Items.DIAMOND, 5));
		hold(placer(new LootSettings(Optional.empty(), 1, Optional.empty(), new CompoundTag(), List.of(), "Hello"), Items.CHEST));
		use(false);
		check(dropped() == 1, "The chest lost what it had");
		mode(GameType.SURVIVAL);
		hold(ItemStack.EMPTY);
		use(false);
		game.getServer().runOnServer(server -> check(server.overworld().getBlockEntity(front.above()) instanceof ChestBlockEntity chest && chest.getItem(3).getCount() == 5, "The diamonds are gone"));
	}

	private void placeTrap() {
		hold(placer(trapped(), Items.CHEST));
		look(45);
		use(false);
		context.waitTicks(3);
		game.getServer().runOnServer(server -> check(server.overworld().getBlockEntity(front.above()) instanceof WardedBlockEntity ward && ward.settings().equals(trapped()), "The trap is not there"));
		context.takeScreenshot("loot_trap");
	}

	private void checkSprung() {
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			check(level.getBlockState(front.above()).is(Blocks.CHEST), "There is " + level.getBlockState(front.above()));
			check(((ChestBlockEntity) level.getBlockEntity(front.above())).getLootTable() != null, "The chest has no loot");
			var husks = level.getEntities(EntityTypes.HUSK, LivingEntity::isAlive);
			check(husks.size() == 1 && husks.getFirst().getHealth() <= 7, "There are " + husks.size() + " husks");
		});
	}

	private void testTrap() {
		placeTrap();
		mode(GameType.SURVIVAL);
		hold(ItemStack.EMPTY);
		use(false);
		checkSprung();
		context.waitTicks(20);
		check(game.getServer().computeOnServer(server -> player(server).hasEffect(MobEffects.POISON) && player(server).hasEffect(MobEffects.SLOWNESS)), "The potion did not hit the player");
		mode(GameType.CREATIVE);
	}

	private void testCreativeTrap() {
		placeTrap();
		hold(ItemStack.EMPTY);
		use(false);
		checkSprung();
	}

	/** What is written above the container that the player looks at. */
	private void checkLabel(String name, String... texts) {
		context.waitTicks(5);
		String label = context.computeOnClient(_ -> LootLabelOverlay.lines().stream().map(line -> line.getString()).toList().toString());
		for (String text : texts) {
			check(label.contains(text), "The label of " + name + " has no " + text + ": " + label);
		}
	}

	private void testCopy() {
		placeTrap();
		hold(new ItemStack(AWItems.LOOT_PLACER));
		look(22);
		checkLabel("the trap", TABLE.toString(), text(EntityTypes.HUSK.getDescription()), text(MobEffects.POISON.value().getDisplayName()), text(MobEffects.SLOWNESS.value().getDisplayName()), trapped().message());
		context.takeScreenshot("loot_label");
		mode(GameType.SURVIVAL);
		context.waitTicks(3);
		check(context.computeOnClient(_ -> LootLabelOverlay.lines()).isEmpty(), "Everybody sees what is in the chest");
		mode(GameType.CREATIVE);
		use(true);
		check(game.getServer().computeOnServer(server -> LootPlacerItem.settings(player(server).getMainHandItem())).equals(trapped()), "The trap was not copied");
		for (Item container : LootPlacerItem.containers()) {
			clear();
			hold(placer(loot(4), container));
			look(45);
			use(false);
			hold(new ItemStack(AWItems.LOOT_PLACER));
			look(22);
			checkLabel(container.toString(), TABLE.toString());
			use(true);
			game.getServer().runOnServer(server -> {
				ItemStack stack = player(server).getMainHandItem();
				check(LootPlacerItem.settings(stack).equals(loot(4)) && LootPlacerItem.container(stack) == container, "Copying " + container + " gives " + LootPlacerItem.container(stack) + " with " + LootPlacerItem.settings(stack));
			});
		}
		look(-60);
		use(true);
		check(game.getServer().computeOnServer(server -> !player(server).getMainHandItem().has(AWComponents.LOOT_SETTINGS) && !player(server).getMainHandItem().has(AWComponents.LOOT_CONTAINER)), "Nothing was forgotten");
	}

	/** Rolls all of the tables many times: everything that is written in them has to come out, with its data. */
	private void testTables() {
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			var victim = net.minecraft.world.entity.EntityTypes.VILLAGER.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
					.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(front));
			var chest = params.create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
			var death = params.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, victim)
					.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(player(server)))
					.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.LAST_DAMAGE_PLAYER, player(server))
					.create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
			List<String> wrong = new ArrayList<>();
			int tables = 0;
			int written = 0;
			for (var file : server.getResourceManager().listResources("loot_table", id -> id.getNamespace().equals("ancientwarfare") && !id.getPath().contains("/blocks/")).entrySet()) {
				String path = file.getKey().getPath().replaceAll("^loot_table/|\\.json$", "");
				String text;
				try (var reader = file.getValue().openAsReader()) {
					text = reader.lines().collect(java.util.stream.Collectors.joining());
				} catch (java.io.IOException e) {
					throw new AssertionError(e);
				}
				java.util.Set<String> expected = new java.util.TreeSet<>();
				var names = java.util.regex.Pattern.compile("\"name\"\\s*:\\s*\"([a-z_]+:[a-z_0-9/]+)\"").matcher(text);
				while (names.find()) {
					expected.add(names.group(1));
				}
				written += expected.size();
				var table = server.reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath("ancientwarfare", path)));
				java.util.Set<String> bad = new java.util.TreeSet<>();
				for (int i = 0; i < 6000 && (i < 300 || !expected.isEmpty()); i++) {
					for (ItemStack stack : table.getRandomItems(path.startsWith("entities/") ? death : chest)) {
						String name = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
						expected.remove(name);
						if (stack.getCount() > stack.getMaxStackSize()) {
							bad.add(stack + " in one stack");
						}
						var potion = stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
						if (name.matches("minecraft:(splash_|lingering_)?potion") && (potion == null || potion.equals(net.minecraft.world.item.alchemy.PotionContents.EMPTY))) {
							bad.add("empty " + name);
						}
						if (name.equals("minecraft:enchanted_book") && !stack.has(net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS)) {
							bad.add("book without enchantment");
						}
					}
				}
				expected.forEach(name -> bad.add(name + " never comes out"));
				if (!bad.isEmpty()) {
					wrong.add(path + ": " + bad);
				}
				tables++;
			}
			Clicks.log("loot: " + tables + " tables rolled, " + written + " items written in them");
			check(wrong.isEmpty(), wrong.size() + " wrong tables: " + String.join("; ", wrong));
			check(tables == 183, "There are " + tables + " tables");
		});
	}

	private void testSurvival() {
		mode(GameType.SURVIVAL);
		hold(placer(loot(4), Items.CHEST));
		look(-60);
		use(false);
		check(context.computeOnClient(client -> client.gui.screen() == null), "The screen opens in survival mode");
		look(45);
		use(false);
		check(game.getServer().computeOnServer(server -> server.overworld().getBlockState(front.above()).isAir()), "It places chests in survival mode");
		setChest(ItemStack.EMPTY);
		look(30);
		use(false);
		check(context.computeOnClient(client -> client.gui.screen() instanceof ContainerScreen), "The chest does not open");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(3);
		check(game.getServer().computeOnServer(server -> ((ChestBlockEntity) server.overworld().getBlockEntity(front.above())).getLootTable() == null), "It fills chests in survival mode");
	}
}
