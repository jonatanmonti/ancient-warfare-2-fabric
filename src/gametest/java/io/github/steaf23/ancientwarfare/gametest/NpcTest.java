package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.client.npc.NpcCommandKey;
import io.github.steaf23.ancientwarfare.client.npc.gui.OrderScreen;
import io.github.steaf23.ancientwarfare.client.npc.gui.PlayerOwnedNpcScreen;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.item.CommandBaton;
import io.github.steaf23.ancientwarfare.npc.item.NpcSpawnerItem;
import io.github.steaf23.ancientwarfare.npc.order.CombatOrder;
import io.github.steaf23.ancientwarfare.npc.order.WorkOrder;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.useOn;

/**
 * Hires npcs and lets them eat, work, fight, patrol, listen and sleep.
 */
class NpcTest {

	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	/** The block that everything stands on. */
	private final BlockPos ground;

	NpcTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
	}

	/** Many times the same, as who wins is partly luck. */
	void fights() {
		if (!SmokeTest.shouldRun("fights")) {
			return;
		}
		game.getServer().runCommand("time set noon");
		game.getServer().runCommand("tp @a %d %d %d 0 30".formatted(ground.getX(), ground.getY() + 1, ground.getZ() - 6));
		context.waitTicks(20);
		for (int i = 0; i < 8; i++) {
			testCombat(Items.IRON_SWORD, "soldier");
			testCombat(Items.BOW, "archer");
		}
	}

	/** Returns the worker, which has an owner, a home and an order. */
	UUID run() {
		game.getServer().runCommand("tp @a %d %d %d 0 30".formatted(ground.getX(), ground.getY() + 1, ground.getZ() - 6));
		// What the other tests left behind, and the monsters of the night, would join the fights.
		game.getServer().runCommand("time set noon");
		game.getServer().runCommand("weather clear");
		game.getServer().runCommand("kill @e[type=!player,distance=..100,type=!ancientwarfare:player_owned_npc]");
		context.waitTicks(20);
		UUID worker = testWorker();
		testScreens(worker);
		testBaton(worker);
		testCombat(Items.IRON_SWORD, "soldier");
		testCombat(Items.BOW, "archer");
		testPatrol();
		testSleep(worker);
		return worker;
	}

	private UUID testWorker() {
		BlockPos chest = ground.offset(3, 1, 2);
		BlockPos station = ground.offset(-6, 1, 3);
		UUID id = game.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
			((Container) level.getBlockEntity(chest)).setItem(0, new ItemStack(Items.BREAD, 3));
			level.setBlockAndUpdate(station, AWBlocks.RESEARCH_STATION.defaultBlockState());

			PlayerOwnedNpc npc = hire(player(server), NpcRole.WORKER, ground);
			check(npc.getMainHandItem().isEmpty() && npc.getJobName().equals("worker"), "A new worker already has a job");
			npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AWItems.IRON_QUILL));
			check(npc.getJobName().equals("researcher"), "A worker with a quill is a " + npc.getJobName());

			// Written the way a player does it.
			ServerPlayer player = player(server);
			ItemStack upkeep = new ItemStack(AWItems.UPKEEP_ORDER);
			useOn(player, upkeep, station.below());
			check(!upkeep.has(AWComponents.UPKEEP_ORDER), "Dirt is accepted as a place to get food");
			// Sneaking, because these blocks have a screen of their own.
			player.setShiftKeyDown(true);
			useOn(player, upkeep, chest);
			ItemStack work = new ItemStack(AWItems.WORK_ORDER);
			useOn(player, work, station);
			player.setShiftKeyDown(false);
			player.closeContainer();
			check(upkeep.get(AWComponents.UPKEEP_ORDER).positions().equals(List.of(GlobalPos.of(level.dimension(), chest))), "The upkeep order was not written");
			check(work.get(AWComponents.WORK_ORDER).positions().equals(List.of(GlobalPos.of(level.dimension(), station))), "The work order was not written");
			npc.getItems().setItem(PlayerOwnedNpc.ORDER_SLOT, work);
			npc.getItems().setItem(PlayerOwnedNpc.UPKEEP_ORDER_SLOT, upkeep);
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			return npc.getUUID();
		});
		waitUntil(id, 200, npc -> !npc.upkeep().isHungry(), "The worker did not eat");
		game.getServer().runOnServer(server -> {
			int left = ((Container) server.overworld().getBlockEntity(chest)).countItem(Items.BREAD);
			check(left == 1, "The worker should eat two breads, but left " + left);
		});
		// Every use of the station gives one experience, sixteen are needed for a level.
		waitUntil(id, 400, npc -> npc.position().distanceTo(Vec3.atBottomCenterOf(station)) < 3.5, "The worker did not go to its site");
		waitUntil(id, 1000, npc -> npc.getLevel() == 1, "The worker did not work");
		return id;
	}

	private void testScreens(UUID worker) {
		game.getServer().runOnServer(server -> {
			PlayerOwnedNpc npc = find(server, worker);
			ServerPlayer player = player(server);
			player.teleportTo(npc.getX() + 1.5, npc.getY(), npc.getZ() - 1.5);
			player.openMenu(npc);
		});
		context.waitForScreen(PlayerOwnedNpcScreen.class);
		context.waitTicks(10);
		context.takeScreenshot("npc_menu");
		game.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.closeContainer();
			player.setItemInHand(InteractionHand.MAIN_HAND, find(server, worker).getOrderStack().copy());
		});
		// Looks at the sky, using the order on a block would add that.
		game.getServer().runCommand("tp @a ~ ~ ~ 180 -60");
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(OrderScreen.class);
		context.waitTicks(5);
		context.clickScreenButton("gui.ancientwarfare.order.priority.route");
		context.waitTicks(10);
		context.clickScreenButton("gui.ancientwarfare.order.shift.day");
		context.waitTicks(10);
		context.takeScreenshot("work_order");
		game.getServer().runOnServer(server -> {
			WorkOrder order = player(server).getMainHandItem().get(AWComponents.WORK_ORDER);
			check(order.priority() == WorkOrder.Priority.TIMED && order.nightShift(), "The screen did not change the order: " + order);
		});
		context.clickScreenButton("gui.done");
		context.waitTicks(5);
	}

	/** Selects the worker with a click and sends it somewhere with the command key. */
	private void testBaton(UUID worker) {
		game.getServer().runOnServer(server -> {
			PlayerOwnedNpc npc = find(server, worker);
			ServerPlayer player = player(server);
			ItemStack baton = new ItemStack(AWItems.IRON_COMMAND_BATON);
			baton.set(AWComponents.BATON_MODE, CommandBaton.Mode.MOVE);
			player.setItemInHand(InteractionHand.MAIN_HAND, baton);
			AWItems.IRON_COMMAND_BATON.interactLivingEntity(baton, player, npc, InteractionHand.MAIN_HAND);
			check(CommandBaton.getSelectedEntities(baton).equals(List.of(worker)), "The baton did not select the worker");
		});
		// Looks down at the ground a few blocks to the south.
		game.getServer().runCommand("tp @a %d %d %d 0 25".formatted(ground.getX() + 8, ground.getY() + 1, ground.getZ() + 2));
		context.waitTicks(10);
		context.takeScreenshot("baton");
		context.getInput().pressKey(NpcCommandKey.KEY);
		waitUntil(worker, 20, npc -> npc.getCurrentCommand() != null, "The command did not arrive");
		waitUntil(worker, 400, npc -> npc.getCurrentCommand() == null, "The worker did not finish the command");
		game.getServer().runOnServer(server -> check(find(server, worker).getX() > ground.getX() + 4, "The worker did not go where it was sent: " + find(server, worker).position()));
	}

	private void testCombat(Item weapon, String job) {
		UUID[] ids = game.getServer().computeOnServer(server -> {
			PlayerOwnedNpc npc = hire(player(server), NpcRole.COMBAT, ground.offset(0, 0, 12));
			npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weapon));
			// A hungry one goes to eat first, also when it is attacked, as in the original.
			npc.upkeep().add(6000);
			check(npc.getJobName().equals(job), "A fighter with " + weapon + " is a " + npc.getJobName());
			Mob husk = EntityTypes.HUSK.spawn(server.overworld(), ground.offset(0, 1, 24), EntitySpawnReason.COMMAND);
			return new UUID[]{npc.getUUID(), husk.getUUID()};
		});
		waitUntil(ids[0], 800, npc -> npc.level().getEntity(ids[1]) == null, "The " + job + " did not kill the husk");
		game.getServer().runOnServer(server -> {
			PlayerOwnedNpc npc = find(server, ids[0]);
			System.out.println("FIGHT " + job + " has " + npc.getHealth() + " of " + npc.getMaxHealth() + " left");
			check(npc.getAttributeBaseValue(Attributes.MAX_HEALTH) == 30 + npc.getBaseLevel(), "A fighter should have 30 health and more for its level");
			npc.discard();
		});
	}

	private void testPatrol() {
		BlockPos first = ground.offset(8, 0, 12);
		BlockPos second = ground.offset(-4, 0, 12);
		UUID id = game.getServer().computeOnServer(server -> {
			PlayerOwnedNpc npc = hire(player(server), NpcRole.COMBAT, ground.offset(0, 0, 12));
			ItemStack order = new ItemStack(AWItems.COMBAT_ORDER);
			useOn(player(server), order, first);
			useOn(player(server), order, second);
			check(order.getOrDefault(AWComponents.COMBAT_ORDER, CombatOrder.EMPTY).positions().size() == 2, "The combat order was not written");
			npc.getItems().setItem(PlayerOwnedNpc.ORDER_SLOT, order);
			npc.upkeep().add(6000);
			return npc.getUUID();
		});
		waitUntil(id, 200, npc -> npc.blockPosition().closerThan(first, 3), "The patrol did not reach its first point");
		waitUntil(id, 300, npc -> npc.blockPosition().closerThan(second, 3), "The patrol did not reach its second point");
		waitUntil(id, 300, npc -> npc.blockPosition().closerThan(first, 3), "The patrol did not return to its first point");
		game.getServer().runOnServer(server -> find(server, id).discard());
	}

	/** The worker goes to its bed at night, and gets up in the morning. */
	private void testSleep(UUID worker) {
		BlockPos home = ground.offset(3, 1, 6);
		game.getServer().runCommand("setblock %d %d %d minecraft:red_bed[part=foot,facing=south]".formatted(home.getX() + 2, home.getY(), home.getZ()));
		game.getServer().runCommand("setblock %d %d %d minecraft:red_bed[part=head,facing=south]".formatted(home.getX() + 2, home.getY(), home.getZ() + 1));
		game.getServer().runOnServer(server -> {
			PlayerOwnedNpc npc = find(server, worker);
			npc.getHome().set(home);
			npc.upkeep().add(24000);
		});
		game.getServer().runCommand("time set midnight");
		waitUntil(worker, 500, PlayerOwnedNpc::isSleeping, "The worker did not go to bed");
		context.takeScreenshot("npc_sleeping");
		game.getServer().runCommand("time set noon");
		waitUntil(worker, 60, npc -> !npc.isSleeping(), "The worker did not get up");
	}

	private void waitUntil(UUID id, int ticks, Predicate<PlayerOwnedNpc> condition, String message) {
		waitUntil(context, game, id, ticks, condition, message);
	}

	static void waitUntil(ClientGameTestContext context, TestSingleplayerContext game, UUID id, int ticks, Predicate<PlayerOwnedNpc> condition, String message) {
		for (int waited = 0; waited < ticks; waited += 5) {
			if (game.getServer().computeOnServer(server -> condition.test(find(server, id)))) {
				return;
			}
			context.waitTicks(5);
		}
		String state = game.getServer().computeOnServer(server -> {
			PlayerOwnedNpc npc = find(server, id);
			return npc.position() + ", target " + npc.getTarget() + ", food " + npc.upkeep().getTicksRemaining() + ", level " + npc.getLevel() + ", walking to " + npc.getNavigation().getTargetPos() + ", home " + npc.getHome().getPosition();
		});
		context.takeScreenshot("npc_failure");
		throw new AssertionError(message + ". It is at " + state);
	}

	static PlayerOwnedNpc find(MinecraftServer server, UUID id) {
		if (server.overworld().getEntity(id) instanceof PlayerOwnedNpc npc) {
			return npc;
		}
		throw new AssertionError("The npc is gone");
	}

	static List<PlayerOwnedNpc> all(ServerLevel level) {
		List<PlayerOwnedNpc> result = new ArrayList<>();
		level.getAllEntities().forEach(entity -> {
			if (entity instanceof PlayerOwnedNpc npc) {
				result.add(npc);
			}
		});
		return result;
	}

	/** Places a spawner, the way a player does. */
	static PlayerOwnedNpc hire(ServerPlayer player, NpcRole role, BlockPos pos) {
		ServerLevel level = player.level();
		player.setGameMode(GameType.SURVIVAL);
		ItemStack stack = NpcSpawnerItem.forRole(role);
		List<PlayerOwnedNpc> before = all(level);
		useOn(player, stack, pos);
		check(stack.isEmpty(), "The spawner was not used up");
		player.setGameMode(GameType.CREATIVE);
		List<PlayerOwnedNpc> added = all(level).stream().filter(npc -> !before.contains(npc)).toList();
		check(added.size() == 1 && added.getFirst().getRole() == role, "Placing a " + role + " made " + added);
		check(added.getFirst().getOwner() == player, "The npc does not belong to the player who placed it");
		return added.getFirst();
	}
}
