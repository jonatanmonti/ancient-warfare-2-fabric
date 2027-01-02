package io.github.steaf23.ancientwarfare.gametest;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import io.github.steaf23.ancientwarfare.npc.order.RoutingOrder;
import io.github.steaf23.ancientwarfare.npc.order.TradeOrder;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueTile;
import io.github.steaf23.ancientwarfare.core.util.OwnedBlockEntity;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.steaf23.ancientwarfare.client.npc.gui.CreativeNpcScreen;
import io.github.steaf23.ancientwarfare.client.npc.gui.DeathListScreen;
import io.github.steaf23.ancientwarfare.client.npc.gui.PlayerOwnedNpcScreen;
import io.github.steaf23.ancientwarfare.client.npc.gui.SkinScreen;
import io.github.steaf23.ancientwarfare.client.npc.gui.TownHallScreen;
import io.github.steaf23.ancientwarfare.client.npc.render.entity.NpcModels;
import io.github.steaf23.ancientwarfare.client.npc.render.item.OrderOverlay;
import io.github.steaf23.ancientwarfare.client.structure.editor.ChooseScreen;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.npc.block.entity.TownHallBlockEntity;
import io.github.steaf23.ancientwarfare.npc.entity.NpcOverrides;
import io.github.steaf23.ancientwarfare.npc.entity.NpcSkin;
import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.item.CommandBaton;
import io.github.steaf23.ancientwarfare.npc.order.CombatOrder;
import io.github.steaf23.ancientwarfare.npc.order.UpkeepOrder;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static io.github.steaf23.ancientwarfare.gametest.NpcTest.find;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;

/** What the npcs of players do besides their job, and everything that can be changed about them. */
class OwnedTest {

	private static final int FOOD = 100_000;
	private static final int TESTS = 22;

	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	private final BlockPos ground;
	private final List<String> problems = new ArrayList<>();
	private int count;

	OwnedTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
	}

	void run() {
		if (!SmokeTest.shouldRun("owned")) {
			return;
		}
		command("gamemode creative @a");
		command("difficulty normal");
		command("weather clear");
		command("gamerule spawn_mobs false");
		command("gamerule advance_time false");
		command("gamerule advance_weather false");
		movePlayer();
		context.waitTicks(40);
		int y = ground.getY();
		command("fill %d %d %d %d %d %d stone".formatted(ground.getX() - 30, y, ground.getZ() - 20, ground.getX() + 30, y, ground.getZ() + 40));
		command("fill %d %d %d %d %d %d air".formatted(ground.getX() - 30, y + 1, ground.getZ() - 20, ground.getX() + 30, y + 5, ground.getZ() + 40));

		step("tasks", this::testTasks);
		step("skin", this::testSkin);
		step("creative controls", this::testCreative);
		step("standing ground", this::testStandsGround);
		step("shot from far away", this::testFarShot);
		step("alarm", this::testAlarm);
		step("distress", this::testDistress);
		step("town hall", this::testTownHall);
		step("owner of the town hall", this::testTownHallOwner);
		step("deaths", this::testDeaths);
		step("patrol goes on", this::testProgress);
		step("baton wheel", this::testBatonWheel);
		step("order overlay", this::testOverlay);
		step("enemies", this::testEnemies);
		step("food", this::testFood);
		step("healing", this::testHealing);
		step("experience", this::testExperience);
		step("picking up", this::testPickUp);
		step("rain", this::testRain);
		step("home", this::testHome);
		step("shelter of a trader", this::testTraderShelter);
		step("owners of blocks", this::testBlockOwners);
		command("time set day");
		command("gamerule spawn_mobs true");
		command("gamerule advance_time true");
		command("gamerule advance_weather true");
		Clicks.log("owned npcs: " + count + " of " + TESTS + " tests, " + problems.size() + " problems");
		check(problems.isEmpty() && count == TESTS, "Owned npcs: " + String.join("\n", problems));
	}

	private void command(String command) {
		game.getServer().runCommand(command);
	}

	private void movePlayer() {
		command("tp @a %d %d %d 0 25".formatted(ground.getX(), ground.getY() + 6, ground.getZ() - 12));
	}

	private void step(String name, Runnable test) {
		clear();
		try {
			test.run();
			check(game.getServer().computeOnServer(server -> player(server).isAlive()), "The player died");
			Clicks.log("owned: " + name + " ok");
		} catch (Throwable e) {
			context.takeScreenshot("owned_failed_" + name.replaceAll("[^a-z]", "_"));
			problems.add(name + ": " + e.getMessage());
			Clicks.log("owned: " + name + " FAILED: " + e);
		}
		closeScreen();
		count++;
	}

	private void closeScreen() {
		context.runOnClient(client -> {
			if (client.gui.screen() != null) {
				client.player.closeContainer();
				client.setScreenAndShow(null);
			}
		});
		context.waitTicks(2);
	}

	private void clear() {
		game.getServer().runOnServer(server -> {
			List<Entity> all = new ArrayList<>();
			server.overworld().getAllEntities().forEach(all::add);
			all.stream().filter(e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
			player(server).setGameMode(GameType.CREATIVE);
			player(server).getInventory().clearContent();
			for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-30, 1, -20), ground.offset(30, 5, 40))) {
				if (!server.overworld().getBlockState(pos).isAir()) {
					server.overworld().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
				}
			}
		});
		command("time set noon");
		command("weather clear");
		movePlayer();
		context.waitTicks(3);
	}

	private UUID hire(NpcRole role, int x, int z) {
		return game.getServer().computeOnServer(server -> {
			PlayerOwnedNpc npc = NpcTest.hire(player(server), role, ground.offset(x, 0, z));
			npc.upkeep().add(FOOD);
			player(server).getInventory().clearContent();
			return npc.getUUID();
		});
	}

	private void with(UUID id, Consumer<PlayerOwnedNpc> test) {
		game.getServer().runOnServer(server -> test.accept(find(server, id)));
	}

	private boolean is(UUID id, Predicate<PlayerOwnedNpc> test) {
		return game.getServer().computeOnServer(server -> test.test(find(server, id)));
	}

	private UUID spawn(EntityType<? extends Mob> type, int x, int z) {
		return game.getServer().computeOnServer(server -> {
			Mob mob = type.spawn(server.overworld(), ground.offset(x, 1, z), EntitySpawnReason.COMMAND);
			mob.setPersistenceRequired();
			mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
			return mob.getUUID();
		});
	}

	private void waitFor(int ticks, BooleanSupplier condition, String message) {
		for (int i = 0; i < ticks; i += 5) {
			if (condition.getAsBoolean()) {
				return;
			}
			context.waitTicks(5);
		}
		throw new AssertionError(message + ": " + game.getServer().computeOnServer(server -> NpcTest.all(server.overworld()).stream()
				.map(npc -> npc.getSubtype() + " " + npc.position() + " health " + npc.getHealth() + " tasks " + npc.getTasks() + " target " + npc.getTarget() + " town " + npc.getTownHallPos() + " home " + npc.getHome().getPosition()).toList().toString()));
	}

	private static ServerLevel level(MinecraftServer server) {
		return server.overworld();
	}

	private boolean isNear(UUID id, BlockPos pos, double range) {
		return is(id, npc -> npc.position().distanceTo(Vec3.atBottomCenterOf(pos)) < range);
	}

	private void openNpc(UUID id) {
		game.getServer().runOnServer(server -> {
			PlayerOwnedNpc npc = find(server, id);
			player(server).teleportTo(npc.getX() + 1.5, npc.getY(), npc.getZ() - 1.5);
			player(server).openMenu(npc);
		});
		context.waitForScreen(PlayerOwnedNpcScreen.class);
		context.waitTicks(5);
	}

	private PlayerOwnedNpc onClient(UUID id) {
		return context.computeOnClient(client -> (PlayerOwnedNpc) client.level.getEntity(id));
	}

	private void type(int box, String text) {
		context.runOnClient(client -> {
			EditBox field = client.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).toList().get(box);
			field.setValue("");
			client.gui.screen().setFocused(field);
			field.setFocused(true);
		});
		context.getInput().typeChars(text);
		context.waitTicks(3);
	}

	private void testTasks() {
		UUID soldier = hire(NpcRole.COMBAT, 0, 0);
		UUID worker = hire(NpcRole.WORKER, 4, 0);
		with(soldier, npc -> {
			npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
			npc.followPlayer(player(npc.level().getServer()), true);
		});
		waitFor(100, () -> is(soldier, npc -> npc.getTasks().contains(NpcTask.FOLLOW)), "A soldier that follows does not say so");
		context.waitTicks(5);
		check(context.computeOnClient(_ -> onClient(soldier).getTasks().contains(NpcTask.FOLLOW)), "The client doesn't know what the soldier does");
		with(worker, npc -> npc.upkeep().add(-npc.upkeep().getTicksRemaining()));
		waitFor(200, () -> is(worker, npc -> npc.getTasks().contains(NpcTask.IDLE_HUNGRY)), "A hungry worker does not say so");
		check(context.computeOnClient(client -> onClient(worker).canBeCommandedBy(client.player)), "The client doesn't know the owner");
		context.takeScreenshot("owned_tasks");
	}

	private void testSkin() {
		UUID id = hire(NpcRole.WORKER, 0, 0);
		with(id, npc -> {
			npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_HOE));
			// The screen closes when it walks more than 8 blocks away, as in the original.
			npc.setNoAi(true);
		});
		openNpc(id);
		context.takeScreenshot("owned_screen");
		context.clickScreenButton("gui.ancientwarfare.skin");
		context.waitForScreen(SkinScreen.class);
		context.takeScreenshot("owned_skin_default");
		new Clicks(context, game.getServer()).press("- Another NPC");
		context.waitTicks(3);
		context.clickScreenButton("gui.ancientwarfare.skin.choose_type");
		context.waitForScreen(ChooseScreen.class);
		type(0, "elf/archer");
		context.takeScreenshot("owned_skin_types");
		Identifier type = AncientWarfare.id("elf/archer");
		check(context.computeOnClient(_ -> NpcModels.getTypes().contains(type) && NpcModels.getTypes().size() > 600), "The kinds of npcs are missing");
		clickLine();
		context.waitForScreen(SkinScreen.class);
		context.waitTicks(5);
		check(is(id, npc -> npc.getSkin().type() == NpcSkin.Type.NPC && npc.getSkin().npcType() != null && npc.getSkin().npcType().getPath().startsWith("elf/archer")), "The skin was not changed");
		context.clickScreenButton("gui.ancientwarfare.skin.random");
		context.waitForScreen(ChooseScreen.class);
		clickLine();
		context.waitForScreen(SkinScreen.class);
		context.waitTicks(5);
		check(is(id, npc -> npc.getSkin().texture() != null), "No texture was chosen");
		context.runOnClient(client -> check(NpcModels.getChosenSkin(onClient(id), onClient(id).getSkin()).equals(onClient(id).getSkin().texture()), "The npc shows another texture"));
		context.takeScreenshot("owned_skin_npc");
		new Clicks(context, game.getServer()).press("- Skin of a player");
		context.waitTicks(3);
		type(0, "Player0");
		String box = context.computeOnClient(client -> client.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).map(EditBox::getValue).toList().toString());
		try {
			waitFor(100, () -> is(id, npc -> npc.getSkin().type() == NpcSkin.Type.PLAYER && npc.getSkin().player().equals("Player0")), "The name of the player was not saved");
		} catch (AssertionError e) {
			context.takeScreenshot("owned_skin_not_saved");
			throw new AssertionError(e.getMessage() + ", typed " + box + ", saved " + game.getServer().computeOnServer(server -> find(server, id).getSkin().toString()));
		}
		context.takeScreenshot("owned_skin_player");
		with(id, npc -> {
			npc.setSkin(npc.getSkin().withSlim(true));
			CompoundTag saved = save(npc);
			npc.setSkin(NpcSkin.DEFAULT);
			load(npc, saved);
			check(npc.getSkin().player().equals("Player0") && npc.getSkin().slim(), "The skin is lost after saving");
		});
		context.clickScreenButton("gui.done");
		context.waitForScreen(PlayerOwnedNpcScreen.class);
	}

	private void clickToggle() {
		int[] pos = context.computeOnClient(client -> client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.CycleButton.class::isInstance)
				.map(net.minecraft.client.gui.components.CycleButton.class::cast).map(button -> new int[]{button.getX() + 8, button.getY() + 8}).findFirst().orElseThrow());
		new Clicks(context, game.getServer()).click(pos[0], pos[1], InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
	}

	/** Clicks on the first line of a list. */
	private void clickLine() {
		context.waitTicks(2);
		int[] pos = context.computeOnClient(client -> client.gui.screen().children().stream()
				.filter(io.github.steaf23.ancientwarfare.client.core.gui.components.ActionList.class::isInstance)
				.map(io.github.steaf23.ancientwarfare.client.core.gui.components.ActionList.class::cast)
				.map(list -> new int[]{list.getX() + 20, list.getY() + 10}).findFirst().orElseThrow());
		new Clicks(context, game.getServer()).click(pos[0], pos[1], InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
	}

	private static CompoundTag save(PlayerOwnedNpc npc) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, npc.registryAccess());
		npc.saveWithoutId(output);
		return output.buildResult();
	}

	private static void load(PlayerOwnedNpc npc, CompoundTag tag) {
		npc.load(TagValueInput.create(ProblemReporter.DISCARDING, npc.registryAccess(), tag));
	}

	private void testCreative() {
		UUID id = hire(NpcRole.COMBAT, 0, 0);
		openNpc(id);
		context.clickScreenButton("gui.ancientwarfare.npc.creative");
		context.waitForScreen(CreativeNpcScreen.class);
		context.takeScreenshot("owned_creative");
		check(context.computeOnClient(client -> client.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow().getValue())
				.equals(game.getServer().computeOnServer(server -> player(server).nameAndId().name())), "The name of the owner is not there");
		type(1, "55");
		type(2, "7");
		type(3, "12");
		clickToggle();
		context.clickScreenButton("gui.done");
		context.waitTicks(10);
		with(id, npc -> {
			check(npc.getOverrides().equals(new NpcOverrides(55, 7, 12, false)), "The npc has " + npc.getOverrides());
			check(npc.getMaxHealth() == 55 && npc.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) == 7 && npc.getArmorValue() == 12, "The numbers do nothing");
			CompoundTag saved = save(npc);
			npc.setOverrides(NpcOverrides.NONE);
			check(npc.getMaxHealth() == 30, "The health does not go back, it is " + npc.getMaxHealth());
			load(npc, saved);
			check(npc.getMaxHealth() == 55 && !npc.getOverrides().canMove(), "The numbers are lost after saving");
			npc.followPlayer(player(npc.level().getServer()), true);
			player(npc.level().getServer()).teleportTo(npc.getX() + 12, npc.getY(), npc.getZ());
		});
		closeScreen();
		Vec3 before = game.getServer().computeOnServer(server -> find(server, id).position());
		context.waitTicks(60);
		check(is(id, npc -> npc.position().distanceTo(before) < 0.5), "It moves");
		with(id, npc -> npc.setOverrides(new NpcOverrides(-1, -1, -1, true)));
		waitFor(100, () -> is(id, npc -> npc.position().distanceTo(before) > 3), "It does not move again");
	}

	private void testStandsGround() {
		UUID id = hire(NpcRole.COMBAT, 0, 0);
		with(id, npc -> npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW)));
		context.waitTicks(10);
		openNpc(id);
		context.takeScreenshot("owned_archer_screen");
		clickToggle();
		context.waitTicks(5);
		with(id, npc -> {
			check(npc.standsGround(), "The button does nothing");
			CompoundTag saved = save(npc);
			npc.setStandsGround(false);
			load(npc, saved);
			check(npc.standsGround(), "It is lost after saving");
		});
		closeScreen();
		Vec3 before = game.getServer().computeOnServer(server -> find(server, id).position());
		UUID zombie = spawn(EntityTypes.ZOMBIE, 0, 25);
		waitFor(600, () -> game.getServer().computeOnServer(server -> !(level(server).getEntity(zombie) instanceof LivingEntity mob) || !mob.isAlive() || mob.getHealth() < mob.getMaxHealth()), "The archer does not shoot");
		check(is(id, npc -> npc.position().distanceTo(before) < 3), "The archer walked to the enemy");
	}

	private void testFarShot() {
		UUID id = hire(NpcRole.COMBAT, 0, -10);
		UUID husk = spawn(EntityTypes.HUSK, 0, 35);
		with(id, npc -> {
			Mob target = (Mob) level(npc.level().getServer()).getEntity(husk);
			target.setNoAi(true);
			npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
			npc.setStandsGround(true);
			npc.setTarget(target);
		});
		waitFor(1200, () -> game.getServer().computeOnServer(server -> !(level(server).getEntity(husk) instanceof LivingEntity mob) || mob.getHealth() < mob.getMaxHealth()), "The arrows don't get that far");
		check(is(id, npc -> npc.getZ() < ground.getZ() - 7), "The archer walked to the enemy");
	}

	private TownHallBlockEntity placeTownHall(MinecraftServer server, BlockPos pos) {
		SmokeTest.useOn(player(server), new ItemStack(AWBlocks.TOWN_HALL), pos.below());
		player(server).getInventory().clearContent();
		if (level(server).getBlockEntity(pos) instanceof TownHallBlockEntity townHall) {
			return townHall;
		}
		throw new AssertionError("The town hall was not placed, there is " + level(server).getBlockState(pos));
	}

	private void testAlarm() {
		BlockPos hall = ground.offset(0, 1, 20);
		UUID worker = hire(NpcRole.WORKER, 0, 0);
		UUID soldier = hire(NpcRole.COMBAT, 4, 0);
		game.getServer().runOnServer(server -> placeTownHall(server, hall));
		waitFor(AWConfig.townHallTicks + 40, () -> is(worker, npc -> hall.equals(npc.getTownHallPos())) && is(soldier, npc -> hall.equals(npc.getTownHallPos())), "The town hall did not find them 20 blocks away");
		check(!is(worker, PlayerOwnedNpc::isAlarmed), "There is an alarm without a signal");
		command("setblock %d %d %d redstone_block".formatted(hall.getX(), hall.getY(), hall.getZ() + 1));
		waitFor(500, () -> isNear(worker, hall, 6) && isNear(soldier, hall, 6), "They don't come during an alarm");
		check(is(worker, npc -> npc.getTasks().contains(NpcTask.ALARM)), "The worker does not show the alarm");
		context.takeScreenshot("owned_alarm");
		command("setblock %d %d %d air".formatted(hall.getX(), hall.getY(), hall.getZ() + 1));
		waitFor(AWConfig.townHallTicks + 40, () -> !is(worker, PlayerOwnedNpc::isAlarmed), "The alarm does not end");
	}

	private void testDistress() {
		UUID worker = hire(NpcRole.WORKER, 0, 0);
		UUID soldier = hire(NpcRole.COMBAT, 12, 0);
		with(soldier, npc -> {
			npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
			// Too short sighted to notice the enemy by itself.
			npc.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(3);
		});
		UUID zombie = spawn(EntityTypes.ZOMBIE, -8, 0);
		waitFor(200, () -> is(worker, npc -> npc.getTasks().contains(NpcTask.FLEE)), "The worker does not flee");
		waitFor(400, () -> is(soldier, npc -> npc.getDistressedNpc() != null || npc.getTarget() != null), "The soldier does not come to help");
		waitFor(800, () -> game.getServer().computeOnServer(server -> level(server).getEntity(zombie) == null), "The soldier does not save the worker");
	}

	private void openHall(BlockPos hall) {
		command("tp @a %d %d %d 0 30".formatted(hall.getX(), hall.getY(), hall.getZ() - 2));
		context.waitTicks(5);
		context.getInput().lookAt(hall);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(8);
	}

	private void testTownHall() {
		BlockPos hall = ground.offset(0, 1, 0);
		game.getServer().runOnServer(server -> placeTownHall(server, hall));
		openHall(hall);
		context.waitForScreen(TownHallScreen.class);
		type(0, "Rivendell e");
		type(1, "10");
		context.waitTicks(5);
		check(context.computeOnClient(client -> client.gui.screen() instanceof TownHallScreen), "Writing the name closed the screen");
		context.takeScreenshot("owned_town_hall");
		game.getServer().runOnServer(server -> {
			TownHallBlockEntity townHall = (TownHallBlockEntity) level(server).getBlockEntity(hall);
			check(townHall.getTownName().equals("Rivendell e") && townHall.getRange() == 10, "The town hall has " + townHall.getTownName() + ", " + townHall.getRange());
			check(townHall.getOwner() != null && townHall.getOwner().id().equals(player(server).getUUID()), "The town hall has no owner");
			CompoundTag tag = townHall.saveWithFullMetadata(server.registryAccess());
			var copy = (TownHallBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(hall, level(server).getBlockState(hall), tag, server.registryAccess());
			check(copy.getTownName().equals("Rivendell e") && copy.getRange() == 10 && townHall.getOwner().equals(copy.getOwner()), "The town hall forgets its settings");
		});
		closeScreen();
		UUID close = hire(NpcRole.WORKER, 0, 8);
		UUID far = hire(NpcRole.WORKER, 0, 14);
		// Otherwise it can walk out of the range just before the town hall looks.
		with(close, npc -> npc.setNoAi(true));
		with(far, npc -> npc.setNoAi(true));
		waitFor(AWConfig.townHallTicks + 40, () -> is(close, npc -> hall.equals(npc.getTownHallPos())), "The town hall does not find who is close");
		check(is(far, npc -> npc.getTownHallPos() == null), "The town hall reaches farther than its range");
	}

	private void testTownHallOwner() {
		BlockPos hall = ground.offset(0, 1, 0);
		UUID id = hire(NpcRole.WORKER, 0, 4);
		game.getServer().runOnServer(server -> {
			TownHallBlockEntity townHall = placeTownHall(server, hall);
			CompoundTag tag = townHall.saveWithFullMetadata(server.registryAccess());
			tag.store("owner", NameAndId.CODEC, new NameAndId(new UUID(1, 2), "Sauron"));
			townHall.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), tag));
			check(townHall.getOwner().name().equals("Sauron") && !townHall.canUse(player(server)), "Anyone can use the town hall");
		});
		openHall(hall);
		check(context.computeOnClient(client -> client.gui.screen() == null), "The town hall of somebody else opened");
		context.waitTicks(AWConfig.townHallTicks + 20);
		check(is(id, npc -> npc.getTownHallPos() == null), "The npc went to the town hall of somebody else");
	}

	private void testDeaths() {
		BlockPos hall = ground.offset(0, 1, 6);
		UUID soldier = hire(NpcRole.COMBAT, 0, 0);
		BlockPos point = ground.offset(3, 0, 3);
		game.getServer().runOnServer(server -> {
			placeTownHall(server, hall);
			PlayerOwnedNpc npc = find(server, soldier);
			npc.setNpcName("Boromir");
			ItemStack order = new ItemStack(AWItems.COMBAT_ORDER);
			order.set(AWComponents.COMBAT_ORDER, new CombatOrder(List.of(GlobalPos.of(level(server).dimension(), point))));
			npc.getItems().setItem(PlayerOwnedNpc.ORDER_SLOT, order);
		});
		waitFor(AWConfig.townHallTicks + 40, () -> is(soldier, npc -> npc.getTownHallPos() != null), "The town hall did not find the soldier");
		game.getServer().runOnServer(server -> find(server, soldier).kill(level(server)));
		context.waitTicks(5);
		game.getServer().runOnServer(server -> {
			TownHallBlockEntity townHall = (TownHallBlockEntity) level(server).getBlockEntity(hall);
			check(townHall.getDeaths().size() == 1 && townHall.getDeaths().getFirst().name().getString().equals("Boromir"), "The list of deaths has " + townHall.getDeaths());
			check(level(server).getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(hall).inflate(20)).stream().noneMatch(item -> item.getItem().is(AWItems.COMBAT_ORDER)), "The order was dropped and kept");
		});
		openHall(hall);
		context.waitForScreen(TownHallScreen.class);
		new Clicks(context, game.getServer()).press("Dead NPCs: 1");
		context.waitForScreen(DeathListScreen.class);
		context.takeScreenshot("owned_deaths");
		closeScreen();
		game.getServer().runOnServer(server -> {
			PlayerOwnedNpc priest = NpcTest.hire(player(server), NpcRole.PRIEST, hall.offset(4, -1, 0));
			priest.upkeep().add(FOOD);
			player(server).getInventory().clearContent();
		});
		waitFor(1000, () -> game.getServer().computeOnServer(server -> NpcTest.all(level(server)).stream().anyMatch(npc -> npc.getNpcName().equals("Boromir") && npc.isAlive())), "The priest does not bring Boromir back");
		game.getServer().runOnServer(server -> {
			PlayerOwnedNpc npc = NpcTest.all(level(server)).stream().filter(other -> other.getNpcName().equals("Boromir") && other.isAlive()).findFirst().orElseThrow();
			check(npc.getOrderStack().is(AWItems.COMBAT_ORDER), "Boromir lost his order");
			TownHallBlockEntity townHall = (TownHallBlockEntity) level(server).getBlockEntity(hall);
			check(townHall.getDeaths().size() == 1 && townHall.getDeaths().getFirst().isResurrected() && !townHall.hasDeaths(), "The list does not say that Boromir is back");
		});
		openHall(hall);
		context.waitForScreen(TownHallScreen.class);
		new Clicks(context, game.getServer()).press("Dead NPCs: 1");
		context.waitForScreen(DeathListScreen.class);
		context.takeScreenshot("owned_deaths_resurrected");
		context.clickScreenButton("gui.ancientwarfare.town_hall.clear_deaths");
		context.waitTicks(5);
		check(game.getServer().computeOnServer(server -> ((TownHallBlockEntity) level(server).getBlockEntity(hall)).getDeaths().isEmpty()), "The list was not cleared");
	}

	private void testProgress() {
		UUID id = hire(NpcRole.COMBAT, 0, 0);
		with(id, npc -> {
			ItemStack order = new ItemStack(AWItems.COMBAT_ORDER);
			List<GlobalPos> points = new ArrayList<>();
			for (int i = 0; i < 4; i++) {
				points.add(GlobalPos.of(npc.level().dimension(), ground.offset(i * 4, 0, 3)));
			}
			order.set(AWComponents.COMBAT_ORDER, new CombatOrder(points));
			npc.getItems().setItem(PlayerOwnedNpc.ORDER_SLOT, order);
		});
		waitFor(600, () -> is(id, npc -> npc.orderProgress().index == 2), "The soldier does not patrol");
		UUID copy = game.getServer().computeOnServer(server -> {
			PlayerOwnedNpc npc = find(server, id);
			CompoundTag saved = save(npc);
			npc.discard();
			PlayerOwnedNpc loaded = (PlayerOwnedNpc) npc.getType().create(level(server), EntitySpawnReason.LOAD);
			load(loaded, saved);
			UUID uuid = UUID.randomUUID();
			loaded.setUUID(uuid);
			level(server).addFreshEntity(loaded);
			return uuid;
		});
		context.waitTicks(20);
		check(is(copy, npc -> npc.orderProgress().index >= 2), "The patrol starts again after the world was loaded, at " + game.getServer().computeOnServer(server -> find(server, copy).orderProgress().index));
	}

	private void testBatonWheel() {
		game.getServer().runOnServer(server -> player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AWItems.COMMAND_BATONS[0])));
		context.waitTicks(5);
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(5);
		context.getInput().scroll(-1);
		context.waitTicks(5);
		CommandBaton.Mode forward = mode();
		context.getInput().scroll(1);
		context.waitTicks(5);
		CommandBaton.Mode back = mode();
		context.getInput().scroll(1);
		context.waitTicks(5);
		CommandBaton.Mode last = mode();
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(3);
		check(forward == CommandBaton.Mode.ATTACK && back == CommandBaton.Mode.CLEAR_COMMAND && last == CommandBaton.Mode.CLEAR_UPKEEP, "The wheel chose " + forward + ", " + back + ", " + last);
		context.getInput().scroll(-1);
		context.waitTicks(5);
		check(game.getServer().computeOnServer(server -> player(server).getInventory().getSelectedSlot()) == 1, "The wheel does not change the item without sneaking");
		context.getInput().scroll(1);
		context.waitTicks(3);
	}

	private CommandBaton.Mode mode() {
		return game.getServer().computeOnServer(server -> CommandBaton.getMode(player(server).getMainHandItem()));
	}

	private void testOverlay() {
		List<BlockPos> points = List.of(ground.offset(-4, 0, 0), ground.offset(0, 0, 4), ground.offset(5, 0, 1));
		game.getServer().runOnServer(server -> {
			ItemStack order = new ItemStack(AWItems.COMBAT_ORDER);
			order.set(AWComponents.COMBAT_ORDER, new CombatOrder(points.stream().map(pos -> GlobalPos.of(level(server).dimension(), pos)).toList()));
			player(server).setItemInHand(InteractionHand.OFF_HAND, order);
		});
		context.waitTicks(10);
		check(context.computeOnClient(client -> OrderOverlay.getPoints(client.player)).equals(points), "The points of the order are not shown");
		context.takeScreenshot("owned_order_overlay");
		game.getServer().runOnServer(server -> player(server).setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY));
	}

	private void testEnemies() {
		UUID soldier = hire(NpcRole.COMBAT, 0, 0);
		UUID trader = hire(NpcRole.TRADER, 4, 0);
		game.getServer().runOnServer(server -> {
			PlayerOwnedNpc npc = find(server, soldier);
			for (EntityType<? extends Mob> type : List.of(EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.CAVE_SPIDER, EntityTypes.WITCH, EntityTypes.SLIME, EntityTypes.HUSK, EntityTypes.STRAY,
					EntityTypes.VINDICATOR, EntityTypes.EVOKER, EntityTypes.VEX, EntityTypes.BLAZE, EntityTypes.MAGMA_CUBE, EntityTypes.SILVERFISH, EntityTypes.ENDERMITE, EntityTypes.GUARDIAN, EntityTypes.WITHER_SKELETON, EntityTypes.ZOMBIE_VILLAGER)) {
				Mob mob = type.create(level(server), EntitySpawnReason.COMMAND);
				check(npc.isHostileTowards(mob), "A soldier does not fight " + type);
				check(!find(server, trader).isHostileTowards(mob), "A trader is an enemy of " + type);
			}
			for (EntityType<? extends Mob> type : List.of(EntityTypes.CREEPER, EntityTypes.ENDERMAN, EntityTypes.WARDEN, EntityTypes.COW, EntityTypes.VILLAGER, EntityTypes.IRON_GOLEM)) {
				check(!npc.isHostileTowards(type.create(level(server), EntitySpawnReason.COMMAND)), "A soldier fights " + type);
			}
			check(!npc.isHostileTowards(player(server)), "The soldier is an enemy of its owner");
			check(!npc.canAttack(EntityTypes.PHANTOM.create(level(server), EntitySpawnReason.COMMAND)), "A soldier with a sword runs after phantoms");
		});
	}

	private void testFood() {
		UUID id = hire(NpcRole.WORKER, 0, 0);
		with(id, npc -> {
			check(npc.upkeep().getValue(new ItemStack(Items.APPLE)) == 3000, "An apple is worth " + npc.upkeep().getValue(new ItemStack(Items.APPLE)));
			check(npc.upkeep().getValue(new ItemStack(Items.STONE)) == 0, "A stone is food");
			check(npc.upkeep().getValue(new ItemStack(Items.COOKED_BEEF)) >= 8 * AWConfig.foodMultiplier, "Beef is worth " + npc.upkeep().getValue(new ItemStack(Items.COOKED_BEEF)));
		});
		BlockPos chest = ground.offset(6, 1, 0);
		game.getServer().runOnServer(server -> {
			level(server).setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
			((net.minecraft.world.Container) level(server).getBlockEntity(chest)).setItem(0, new ItemStack(Items.APPLE, 10));
			PlayerOwnedNpc npc = find(server, id);
			npc.upkeep().add(-npc.upkeep().getTicksRemaining());
			ItemStack order = new ItemStack(AWItems.UPKEEP_ORDER);
			order.set(AWComponents.UPKEEP_ORDER, new UpkeepOrder(Optional.of(GlobalPos.of(level(server).dimension(), chest)), Direction.UP, 6000));
			npc.getItems().setItem(PlayerOwnedNpc.UPKEEP_ORDER_SLOT, order);
		});
		waitFor(400, () -> is(id, npc -> npc.upkeep().getTicksRemaining() > 5000), "It does not eat until it has enough");
		check(game.getServer().computeOnServer(server -> ((net.minecraft.world.Container) level(server).getBlockEntity(chest)).getItem(0).getCount()) == 8, "It ate the wrong amount");
	}

	private void testHealing() {
		UUID fed = hire(NpcRole.WORKER, 0, 0);
		UUID hungry = hire(NpcRole.WORKER, 6, 0);
		with(fed, npc -> npc.setHealth(5));
		with(hungry, npc -> {
			npc.setHealth(5);
			npc.upkeep().add(-npc.upkeep().getTicksRemaining());
		});
		waitFor(600, () -> is(fed, npc -> npc.getHealth() > 5), "It does not heal");
		check(is(hungry, npc -> npc.getHealth() == 5), "A hungry one heals too");
	}

	private void testExperience() {
		UUID id = hire(NpcRole.COMBAT, 0, 0);
		with(id, npc -> {
			npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
			npc.addExperience(1_000_000);
			check(npc.getLevel() == AWConfig.npcCombatMaxLevel, "The level is " + npc.getLevel());
			check(Math.abs(npc.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) - (1 + npc.getLevel() * AWConfig.npcDamagePerLevel)) < 0.001, "The damage does not grow with the level");
			check(npc.getMaxHealth() == 30 + npc.getBaseLevel(), "The health does not grow with the level");
		});
	}

	private void testPickUp() {
		UUID empty = hire(NpcRole.COMBAT, 0, 0);
		UUID armed = hire(NpcRole.COMBAT, 6, 0);
		with(armed, npc -> npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD)));
		with(empty, npc -> check(npc.wantsToPickUp((ServerLevel) npc.level(), new ItemStack(Items.DIAMOND_SWORD)), "It leaves a sword with an empty hand"));
		with(armed, npc -> check(!npc.wantsToPickUp((ServerLevel) npc.level(), new ItemStack(Items.DIAMOND_SWORD)), "It changes the sword that the player gave to it"));
		with(empty, npc -> check(!npc.wantsToPickUp((ServerLevel) npc.level(), new ItemStack(Items.DIRT)), "It picks up dirt"));
	}

	private void testRain() {
		UUID id = hire(NpcRole.WORKER, 0, 0);
		BlockPos home = ground.offset(15, 1, 0);
		with(id, npc -> npc.getHome().set(home));
		command("weather rain");
		waitFor(500, () -> isNear(id, home, 5), "It does not go home when it rains");
		check(is(id, npc -> npc.getTasks().contains(NpcTask.RAIN)), "It does not show that it waits for the rain");
	}

	private void testHome() {
		UUID id = hire(NpcRole.WORKER, 0, 0);
		BlockPos home = ground.offset(10, 1, 0);
		with(id, npc -> npc.getHome().set(home));
		command("time set midnight");
		waitFor(500, () -> isNear(id, home, 5) && is(id, npc -> npc.getTasks().contains(NpcTask.SLEEP)), "It does not go home at night");
		with(id, npc -> {
			npc.getHome().clear();
			CompoundTag saved = save(npc);
			load(npc, saved);
			check(npc.getHome().exists(), "An npc without a home does not get one when it is saved");
			check(voice(npc).equals("npc.human"), "The voice is " + voice(npc));
			npc.setSkin(new NpcSkin(NpcSkin.Type.PLAYER, "Player0", null, null, true));
			check(voice(npc).equals("npc.human_female"), "The voice with slim arms is " + voice(npc));
		});
	}

	private void testTraderShelter() {
		UUID id = hire(NpcRole.TRADER, 0, 0);
		BlockPos near = ground.offset(4, 0, 0);
		BlockPos far = ground.offset(-18, 0, 0);
		with(id, npc -> {
			npc.getHome().set(ground.offset(20, 1, 20));
			ItemStack order = new ItemStack(AWItems.TRADE_ORDER);
			order.set(AWComponents.TRADE_ORDER, new TradeOrder(List.of(), List.of(
					new TradeOrder.Stop(GlobalPos.of(Level.OVERWORLD, near), 20, false),
					new TradeOrder.Stop(GlobalPos.of(Level.OVERWORLD, far), 12000, false)), List.of()));
			npc.getItems().setItem(PlayerOwnedNpc.ORDER_SLOT, order);
		});
		waitFor(400, () -> isNear(id, near.above(), 2.5), "The trader does not go to its first stop");
		waitFor(200, () -> !isNear(id, near.above(), 4), "The trader does not leave its first stop");
		command("time set midnight");
		waitFor(400, () -> isNear(id, near.above(), 2.5) && is(id, npc -> npc.getTasks().contains(NpcTask.HOME)), "The trader does not wait at the closest stop");
		command("time set noon");
		waitFor(600, () -> isNear(id, far.above(), 3), "The trader does not go on in the morning");
	}

	private void testBlockOwners() {
		BlockPos farm = ground.offset(4, 1, 4);
		BlockPos crank = ground.offset(6, 1, 4);
		BlockPos farCrank = ground.offset(12, 1, 4);
		NameAndId stranger = NameAndId.createOffline("Stranger");
		for (BlockPos pos : List.of(farm, crank)) {
			game.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(pos == farm ? AWBlocks.AUTO_CRAFTING : AWBlocks.HAND_CRANKED_GENERATOR));
				player.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() - 1.5);
			});
			context.runOnClient(client -> client.player.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() - 1.5, 0, 40));
			context.waitTicks(3);
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
			context.waitTicks(3);
			game.getServer().runOnServer(server -> check(level(server).getBlockEntity(pos) instanceof OwnedBlockEntity owned && player(server).nameAndId().equals(owned.getOwner()),
					"What the player placed does not belong to them: " + level(server).getBlockState(pos)));
		}
		game.getServer().runOnServer(server -> {
			player(server).getInventory().clearContent();
			BlockEntity old = level(server).getBlockEntity(farm);
			BlockEntity loaded = BlockEntity.loadStatic(farm, old.getBlockState(), old.saveWithFullMetadata(server.registryAccess()), server.registryAccess());
			check(player(server).nameAndId().equals(((OwnedBlockEntity) loaded).getOwner()), "The owner is not saved");
		});
		context.runOnClient(client -> client.player.snapTo(farm.getX() + 0.5, farm.getY(), farm.getZ() - 1.5, 0, 40));
		context.waitTicks(3);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(10);
		check(context.computeOnClient(client -> client.gui.screen() != null), "The owner can't open the block");
		closeScreen();
		game.getServer().runOnServer(server -> ((OwnedBlockEntity) level(server).getBlockEntity(farm)).setOwner(stranger));
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(10);
		check(context.computeOnClient(client -> client.gui.screen() == null), "The player opened the block of someone else");
		context.takeScreenshot("owned_block_of_stranger");

		// The signs of a warehouse have an owner too.
		BlockPos sign = ground.offset(-6, 1, -4);
		game.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
			level(server).setBlockAndUpdate(sign.south(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
			for (net.minecraft.world.level.block.Block block : List.of(AWBlocks.WAREHOUSE_STOCK_VIEWER, AWBlocks.WAREHOUSE_STOCK_LINKER)) {
				level(server).setBlockAndUpdate(sign, block.defaultBlockState());
				block.setPlacedBy(level(server), sign, level(server).getBlockState(sign), player, new ItemStack(block));
				OwnedBlockEntity owned = (OwnedBlockEntity) level(server).getBlockEntity(sign);
				check(player.nameAndId().equals(owned.getOwner()), "The sign has the owner " + owned.getOwner());
				var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(sign), Direction.NORTH, sign, false);
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				player.teleportTo(sign.getX() + 0.5, sign.getY(), sign.getZ() - 2);
				player.gameMode.useItemOn(player, level(server), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
				check(player.containerMenu != player.inventoryMenu, "The owner can't open " + block);
				player.closeContainer();
				owned.setOwner(stranger);
				player.gameMode.useItemOn(player, level(server), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
				check(player.containerMenu == player.inventoryMenu, "The player opened the sign of a stranger: " + block);
				level(server).setBlockAndUpdate(sign, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
			}
			level(server).setBlockAndUpdate(sign.south(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
		});
		context.waitTicks(5);

		// A trader without a backpack says why it has nothing.
		UUID poor = hire(NpcRole.TRADER, -6, -4);
		with(poor, npc -> {
			npc.setNoAi(true);
			npc.setOwner(stranger);
		});
		game.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			PlayerOwnedNpc npc = NpcTest.find(server, poor);
			player.interactOn(npc, InteractionHand.MAIN_HAND, npc.position());
			check(player.containerMenu == player.inventoryMenu, "The trader without a backpack trades");
		});
		context.waitTicks(5);
		context.takeScreenshot("owned_trader_no_backpack");
		with(poor, npc -> npc.discard());

		// The one of the stranger is closer.
		game.getServer().runOnServer(server -> {
			level(server).setBlockAndUpdate(farCrank, AWBlocks.HAND_CRANKED_GENERATOR.defaultBlockState());
			((OwnedBlockEntity) level(server).getBlockEntity(crank)).setOwner(stranger);
			((OwnedBlockEntity) level(server).getBlockEntity(farCrank)).setOwner(player(server).nameAndId());
		});
		UUID worker = hire(NpcRole.WORKER, 4, 7);
		with(worker, npc -> npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AWItems.IRON_HAMMER)));
		waitFor(900, () -> energy(farCrank) > 0, "The worker does not work for its owner");
		check(energy(crank) == 0, "The worker works for a stranger");

		// A research station has an inventory and an owner.
		game.getServer().runOnServer(server -> {
			for (int i = 0; i < 2; i++) {
				BlockPos pos = ground.offset(-4 - i * 3, 1, 4);
				level(server).setBlockAndUpdate(pos, AWBlocks.RESEARCH_STATION.defaultBlockState());
				((Container) level(server).getBlockEntity(pos)).setItem(1, new ItemStack(Items.DIAMOND, 5));
				((OwnedBlockEntity) level(server).getBlockEntity(pos)).setOwner(i == 0 ? stranger : player(server).nameAndId());
			}
		});
		UUID courier = hire(NpcRole.COURIER, -4, 7);
		with(courier, npc -> {
			npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AWItems.TRAVEL_BACKPACK));
			ItemStack order = new ItemStack(AWItems.ROUTING_ORDER);
			order.set(AWComponents.ROUTING_ORDER, new RoutingOrder(List.of(0, 1).stream().map(i -> new RoutingOrder.Point(GlobalPos.of(Level.OVERWORLD, ground.offset(-4 - i * 3, 1, 4)),
					Direction.UP, RoutingOrder.Type.WITHDRAW_ALL_EXCEPT, false, false, List.of())).toList()));
			npc.getItems().setItem(PlayerOwnedNpc.ORDER_SLOT, order);
		});
		waitFor(600, () -> count(ground.offset(-7, 1, 4)) == 0, "The courier does not take from its owner");
		waitFor(200, () -> isNear(courier, ground.offset(-4, 1, 4), 4), "The courier does not go on");
		check(count(ground.offset(-4, 1, 4)) == 5, "The courier takes from a stranger");
	}

	private double energy(BlockPos pos) {
		return game.getServer().computeOnServer(server -> ((TorqueTile) level(server).getBlockEntity(pos)).getTorqueStored(Direction.UP));
	}

	private int count(BlockPos pos) {
		return game.getServer().computeOnServer(server -> ((Container) level(server).getBlockEntity(pos)).countItem(Items.DIAMOND));
	}

	private static String voice(PlayerOwnedNpc npc) {
		String path = npc.getSounds().hurt().location().getPath();
		return path.substring(0, path.lastIndexOf('.'));
	}
}
