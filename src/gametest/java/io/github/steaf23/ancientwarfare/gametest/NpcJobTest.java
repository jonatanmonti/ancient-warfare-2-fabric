package io.github.steaf23.ancientwarfare.gametest;

import java.util.Optional;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.Horse;
import io.github.steaf23.ancientwarfare.npc.command.NpcCommand;
import io.github.steaf23.ancientwarfare.core.util.CoinMetal;
import io.github.steaf23.ancientwarfare.core.util.CountedItem;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.ItemStackTemplate;
import io.github.steaf23.ancientwarfare.client.npc.gui.OrderScreen;
import io.github.steaf23.ancientwarfare.client.npc.gui.PlayerOwnedNpcScreen;
import io.github.steaf23.ancientwarfare.client.npc.gui.SongScreen;
import io.github.steaf23.ancientwarfare.client.npc.gui.TownHallScreen;
import io.github.steaf23.ancientwarfare.client.npc.gui.TradeScreen;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.backpack.BackpackContainer;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import io.github.steaf23.ancientwarfare.npc.block.entity.TownHallBlockEntity;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.faction.Faction;
import io.github.steaf23.ancientwarfare.npc.faction.FactionReputation;
import io.github.steaf23.ancientwarfare.npc.order.NpcOrder;
import io.github.steaf23.ancientwarfare.npc.order.RoutingOrder;
import io.github.steaf23.ancientwarfare.npc.order.TradeOrder;
import io.github.steaf23.ancientwarfare.npc.trade.TradeMenu;
import io.github.steaf23.ancientwarfare.npc.trade.TradeOffer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;

import static io.github.steaf23.ancientwarfare.gametest.NpcTest.find;
import static io.github.steaf23.ancientwarfare.gametest.NpcTest.hire;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.useOn;

/**
 * Tests the couriers, traders, priests and bards, the backpacks and shields, and what factions think of the player.
 */
class NpcJobTest {

	static final int FOOD = 24000;

	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	/** The block that everything stands on. */
	private final BlockPos ground;

	NpcJobTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
	}

	void run() {
		step("items", this::testItems);
		step("courier", this::testCourier);
		step("trader", this::testTrader);
		step("priest", this::testPriest);
		step("bard", this::testBard);
		step("shield", this::testShield);
		step("faction", this::testFaction);
		step("horse", this::testHorse);
	}

	private void step(String name, Runnable test) {
		if (SmokeTest.shouldRun(name)) {
			// Every part starts at the same place, looking at the npcs.
			game.getServer().runCommand("tp @a %d %d %d 0 30".formatted(ground.getX(), ground.getY() + 1, ground.getZ() - 5));
			context.waitTicks(20);
			test.run();
		}
	}

	/** A soldier gets on a horse, rides far away and gets off again. */
	private void testHorse() {
		UUID[] ids = new UUID[2];
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			PlayerOwnedNpc rider = NpcTest.hire(player(server), NpcRole.COMBAT, ground.offset(0, 1, 0));
			rider.upkeep().add(FOOD);
			ids[0] = rider.getUUID();
			Horse horse = EntityTypes.HORSE.create(level, EntitySpawnReason.MOB_SUMMONED);
			horse.snapTo(ground.getX() + 4.5, ground.getY() + 1, ground.getZ() + 2.5, 0, 0);
			level.addFreshEntity(horse);
			ids[1] = horse.getUUID();
			rider.handlePlayerCommand(new NpcCommand(NpcCommand.Type.GUARD, Optional.empty(), Optional.of(ids[1])));
		});
		context.waitTicks(100);
		context.takeScreenshot("npc_on_horse");
		game.getServer().runOnServer(server -> {
			PlayerOwnedNpc rider = (PlayerOwnedNpc) server.overworld().getEntity(ids[0]);
			check(rider.getVehicle() == server.overworld().getEntity(ids[1]), "The soldier is not on the horse");
			rider.handlePlayerCommand(new NpcCommand(NpcCommand.Type.MOVE, Optional.of(ground.offset(0, 0, 45)), Optional.empty()));
		});
		// Once it is there the order is done, and it may walk around again.
		double[] closest = {Double.MAX_VALUE};
		for (int i = 0; i < 40 && closest[0] >= 30; i++) {
			context.waitTicks(5);
			game.getServer().runOnServer(server -> closest[0] = Math.min(closest[0], server.overworld().getEntity(ids[0]).blockPosition().distSqr(ground.offset(0, 1, 45))));
		}
		check(closest[0] < 30, "The soldier did not ride there, the closest was " + Math.sqrt(closest[0]) + " blocks away");
		game.getServer().runOnServer(server -> {
			PlayerOwnedNpc rider = (PlayerOwnedNpc) server.overworld().getEntity(ids[0]);
			check(rider.getVehicle() != null, "The soldier lost the horse");
			rider.handlePlayerCommand(new NpcCommand(NpcCommand.Type.GUARD, Optional.empty(), Optional.of(ids[1])));
		});
		context.waitTicks(20);
		game.getServer().runOnServer(server -> {
			check(!server.overworld().getEntity(ids[0]).isPassenger(), "The soldier did not get off");
			check(((Horse) server.overworld().getEntity(ids[1])).getAttribute(Attributes.MOVEMENT_SPEED).getModifiers().isEmpty(), "The horse is still faster");
			server.overworld().getEntity(ids[0]).discard();
			server.overworld().getEntity(ids[1]).discard();
		});
	}

	/** Shows all the new items, and opens a backpack. */
	private void testItems() {
		game.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			List<Item> items = new ArrayList<>(AWItems.WEAPONS);
			items.addAll(AWItems.INSTRUMENTS);
			for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
				player.getInventory().setItem(i, i < items.size() ? new ItemStack(items.get(i)) : ItemStack.EMPTY);
			}
			ItemStack backpack = new ItemStack(AWItems.LARGE_BACKPACK);
			BackpackContainer contents = BackpackContainer.of(backpack);
			List<Item> others = new ArrayList<>(AWItems.SHIELDS);
			others.addAll(AWItems.BACKPACKS);
			others.add(AWItems.ROUTING_ORDER);
			others.add(AWItems.TRADE_ORDER);
			for (int i = 0; i < others.size(); i++) {
				contents.setItem(i, new ItemStack(others.get(i)));
			}
			player.setItemInHand(InteractionHand.MAIN_HAND, backpack);
			player.gameMode.useItem(player, player.level(), backpack, InteractionHand.MAIN_HAND);
			check(player.containerMenu != player.inventoryMenu, "The backpack did not open");
			player.containerMenu.getSlot(35).set(new ItemStack(Items.DIAMOND, 7));
		});
		context.waitTicks(10);
		context.takeScreenshot("backpack");
		game.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.closeContainer();
			check(BackpackContainer.of(player.getMainHandItem()).countItem(Items.DIAMOND) == 7, "The backpack did not keep its contents");
			player.getInventory().clearContent();
		});
	}

	private void testCourier() {
		BlockPos from = ground.offset(4, 1, 3);
		BlockPos to = ground.offset(-5, 1, 3);
		UUID id = game.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			level.setBlockAndUpdate(from, Blocks.CHEST.defaultBlockState());
			level.setBlockAndUpdate(to, Blocks.CHEST.defaultBlockState());
			((Container) level.getBlockEntity(from)).setItem(3, new ItemStack(Items.DIAMOND, 10));
			((Container) level.getBlockEntity(from)).setItem(4, new ItemStack(Items.DIRT, 5));

			ServerPlayer player = player(server);
			ItemStack stack = new ItemStack(AWItems.ROUTING_ORDER);
			// Without sneaking.
			useOn(player, stack, from);
			check(player.containerMenu == player.inventoryMenu, "Writing an order opened the chest");
			useOn(player, stack, to);
			RoutingOrder order = stack.get(AWComponents.ROUTING_ORDER);
			check(order != null && order.points().size() == 2, "The routing order was not written: " + order);
			order = setType(order, 0, RoutingOrder.Type.WITHDRAW_ALL_OF).apply(new NpcOrder.Edit(NpcOrder.Action.ADD_ITEM, 0, 0, 0, 0), new ItemStack(Items.DIAMOND));
			order = setType(order, 1, RoutingOrder.Type.DEPOSIT_ALL_EXCEPT);
			stack.set(AWComponents.ROUTING_ORDER, order);

			PlayerOwnedNpc npc = hire(player, NpcRole.COURIER, ground);
			npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AWItems.SMALL_BACKPACK));
			npc.getItems().setItem(PlayerOwnedNpc.ORDER_SLOT, stack.copy());
			npc.upkeep().add(FOOD);
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			return npc.getUUID();
		});
		openOrder();
		context.takeScreenshot("routing_order");
		context.clickScreenButton("...");
		context.waitTicks(5);
		context.takeScreenshot("routing_order_items");
		context.clickScreenButton("gui.back");
		context.clickScreenButton("gui.done");
		waitUntil(id, 800, npc -> ((Container) npc.level().getBlockEntity(to)).countItem(Items.DIAMOND) == 10, "The courier did not deliver the diamonds");
		game.getServer().runOnServer(server -> {
			check(((Container) server.overworld().getBlockEntity(from)).countItem(Items.DIRT) == 5, "The courier took dirt");
			checkExperience(find(server, id), "courier");
			find(server, id).discard();
		});
	}

	private static RoutingOrder setType(RoutingOrder order, int index, RoutingOrder.Type type) {
		for (int i = 0; order.points().get(index).type() != type; i++) {
			check(i < RoutingOrder.Type.values().length, "The type can't be changed to " + type);
			order = order.apply(new NpcOrder.Edit(NpcOrder.Action.NEXT_TYPE, index, 0), ItemStack.EMPTY);
		}
		return order;
	}

	/** Looks at the sky, using the order on a block would add that. */
	private void openOrder() {
		game.getServer().runCommand("tp @a ~ ~ ~ 180 -60");
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(OrderScreen.class);
		context.waitTicks(5);
	}

	private void testTrader() {
		BlockPos chest = ground.offset(4, 1, 3);
		BlockPos stop = ground.offset(-3, 0, 6);
		game.getServer().runOnServer(server -> {
			server.overworld().setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
			Container goods = (Container) server.overworld().getBlockEntity(chest);
			goods.clearContent();
			goods.setItem(0, new ItemStack(Items.DIAMOND, 3));
			ServerPlayer player = player(server);
			player.getInventory().clearContent();
			ItemStack stack = new ItemStack(AWItems.TRADE_ORDER);
			useOn(player, stack, chest);
			useOn(player, stack, stop);
			TradeOrder order = stack.get(AWComponents.TRADE_ORDER);
			check(order != null && order.stops().size() == 1 && order.restock().size() == 1, "The trade order was not written: " + order);
			player.getInventory().setItem(9, new ItemStack(Items.EMERALD, 5));
			player.getInventory().setItem(10, new ItemStack(Items.DIAMOND, 1));
		});
		openOrder();
		context.clickScreenButton("gui.ancientwarfare.order.add_trade");
		context.waitTicks(10);
		context.clickScreenButton("...");
		context.waitTicks(5);
		clickItem(Items.EMERALD);
		context.clickScreenButton("gui.ancientwarfare.order.output");
		context.waitTicks(5);
		clickItem(Items.DIAMOND);
		context.takeScreenshot("trade_order_items");
		context.clickScreenButton("gui.back");
		context.waitTicks(5);
		context.takeScreenshot("trade_order");
		context.clickScreenButton("gui.ancientwarfare.order.stops");
		context.waitTicks(5);
		context.takeScreenshot("trade_order_stops");
		context.clickScreenButton("gui.done");

		UUID id = game.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			ItemStack stack = player.getMainHandItem();
			TradeOrder order = stack.get(AWComponents.TRADE_ORDER);
			check(order.trades().size() == 1 && order.trades().getFirst().isValid(), "The screen did not make a trade: " + order.trades());
			check(order.trades().getFirst().input().getFirst().count() == 5, "The trade has the wrong price: " + order.trades());
			RoutingOrder.Point restock = new RoutingOrder(order.restock()).points().getFirst();
			RoutingOrder route = setType(new RoutingOrder(List.of(restock)), 0, RoutingOrder.Type.WITHDRAW_ALL_OF)
					.apply(new NpcOrder.Edit(NpcOrder.Action.ADD_ITEM, 0, 0, 0, 0), new ItemStack(Items.DIAMOND));
			stack.set(AWComponents.TRADE_ORDER, new TradeOrder(order.trades(), order.stops(), route.points()));

			PlayerOwnedNpc npc = hire(player, NpcRole.TRADER, ground);
			npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AWItems.TRAVEL_BACKPACK));
			npc.getItems().setItem(PlayerOwnedNpc.ORDER_SLOT, stack);
			npc.upkeep().add(FOOD);
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			return npc.getUUID();
		});
		waitUntil(id, 600, npc -> npc.getOffers().getFirst().available(), "The trader did not get its goods");
		waitUntil(id, 600, npc -> npc.blockPosition().closerThan(stop.above(), 2.5), "The trader did not go to its stop");
		game.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			PlayerOwnedNpc npc = find(server, id);
			player.setGameMode(GameType.SURVIVAL);
			player.teleportTo(npc.getX() + 1.5, npc.getY(), npc.getZ() - 1.5);
			TradeMenu.open(player, npc);
		});
		context.waitForScreen(TradeScreen.class);
		context.waitTicks(10);
		context.takeScreenshot("trade");
		context.clickScreenButton("\u2192");
		context.waitTicks(10);
		game.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			PlayerOwnedNpc npc = find(server, id);
			check(player.getInventory().countItem(Items.DIAMOND) == 2 && player.getInventory().countItem(Items.EMERALD) == 0, "The player did not get what they paid for");
			check(npc.getBackpack().countItem(Items.EMERALD) == 5 && npc.getBackpack().countItem(Items.DIAMOND) == 2, "The trader has the wrong items after the trade");
			checkExperience(npc, "trader");
			player.containerMenu.clickMenuButton(player, 0);
			check(player.getInventory().countItem(Items.DIAMOND) == 2, "The trader gives things away");
			player.closeContainer();
			player.setGameMode(GameType.CREATIVE);
			player.getInventory().clearContent();
			npc.discard();
		});
	}

	private static void checkExperience(PlayerOwnedNpc npc, String job) {
		var learned = npc.item().get(net.minecraft.core.component.DataComponents.ENTITY_DATA).copyTagWithoutId().getCompoundOrEmpty("experience_by_type").getCompoundOrEmpty(job);
		check(learned.getIntOr("xp", 0) + learned.getIntOr("level", 0) > 0, "The " + job + " learned nothing: " + learned);
	}

	private void clickItem(Item item) {
		double[] position = context.computeOnClient(client -> client.gui.screen().children().stream()
				.filter(io.github.steaf23.ancientwarfare.client.npc.gui.ItemWidget.class::isInstance)
				.map(io.github.steaf23.ancientwarfare.client.npc.gui.ItemWidget.class::cast)
				.filter(widget -> widget.active && widget.getMessage().getString().equals(new ItemStack(item).getHoverName().getString()))
				// The inventory of the player is below the rest.
				.max(java.util.Comparator.comparingInt(widget -> widget.getY()))
				.map(widget -> new double[]{(widget.getX() + 9) * client.getWindow().getGuiScale(), (widget.getY() + 9) * client.getWindow().getGuiScale()})
				.orElseThrow(() -> new AssertionError(item + " is not on the screen")));
		context.getInput().setCursorPos(position[0], position[1]);
		context.waitTick();
		context.getInput().pressMouse(1);
		context.waitTicks(10);
	}

	/** A soldier dies near a town hall, and the priest brings it back. */
	private void testPriest() {
		BlockPos hall = ground.offset(6, 1, 8);
		UUID[] ids = game.getServer().computeOnServer(server -> {
			player(server).getInventory().clearContent();
			server.overworld().setBlockAndUpdate(hall, AWBlocks.TOWN_HALL.defaultBlockState());
			PlayerOwnedNpc soldier = hire(player(server), NpcRole.COMBAT, ground.offset(3, 0, 8));
			soldier.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
			soldier.setNpcName("Lazarus");
			return new UUID[]{soldier.getUUID(), null};
		});
		waitUntil(ids[0], 160, npc -> npc.getTownHallPos() != null, "The town hall did not find the soldier");
		game.getServer().runOnServer(server -> {
			find(server, ids[0]).kill(server.overworld());
			TownHallBlockEntity townHall = (TownHallBlockEntity) server.overworld().getBlockEntity(hall);
			check(townHall.hasDeaths(), "The town hall did not notice the death");
			player(server).teleportTo(hall.getX() + 0.5, hall.getY(), hall.getZ() - 2.5);
			player(server).openMenu(townHall);
		});
		context.waitForScreen(TownHallScreen.class);
		context.waitTicks(10);
		context.takeScreenshot("town_hall_deaths");
		// Otherwise the soldier may take its sword again.
		game.getServer().runCommand("kill @e[type=item]");
		UUID priest = game.getServer().computeOnServer(server -> {
			player(server).closeContainer();
			PlayerOwnedNpc npc = hire(player(server), NpcRole.PRIEST, ground.offset(0, 0, 8));
			npc.upkeep().add(FOOD);
			return npc.getUUID();
		});
		waitUntil(priest, 800, npc -> lazarus((ServerLevel) npc.level()) != null, "The priest did not bring the soldier back");
		game.getServer().runOnServer(server -> {
			PlayerOwnedNpc soldier = lazarus(server.overworld());
			check(soldier.getOwner() == player(server) && soldier.getRole() == NpcRole.COMBAT && soldier.getMainHandItem().isEmpty(), "The soldier came back wrong");
			check(soldier.isAlive() && soldier.getHealth() <= soldier.getMaxHealth() / 2 + 1, "The soldier has " + soldier.getHealth() + " health");
			check(!((TownHallBlockEntity) server.overworld().getBlockEntity(hall)).hasDeaths(), "The soldier can come back twice");
			soldier.discard();
			find(server, priest).discard();
			server.overworld().setBlockAndUpdate(hall, Blocks.AIR.defaultBlockState());
		});
	}

	private static PlayerOwnedNpc lazarus(ServerLevel level) {
		for (var entity : level.getAllEntities()) {
			if (entity instanceof PlayerOwnedNpc npc && npc.isAlive() && npc.getNpcName().equals("Lazarus")) {
				return npc;
			}
		}
		return null;
	}

	private void testBard() {
		AtomicBoolean heard = new AtomicBoolean();
		SoundEventListener listener = (sound, _, _, _) -> {
			if (sound.getIdentifier().getNamespace().equals(AncientWarfare.MOD_ID) && sound.getIdentifier().getPath().startsWith("bard.")) {
				heard.set(true);
			}
		};
		context.runOnClient(client -> client.getSoundManager().addListener(listener));
		UUID id = game.getServer().computeOnServer(server -> {
			PlayerOwnedNpc npc = hire(player(server), NpcRole.BARD, ground);
			npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AWItems.LUTE));
			npc.upkeep().add(FOOD);
			player(server).teleportTo(npc.getX() + 1.5, npc.getY(), npc.getZ() - 1.5);
			player(server).openMenu(npc);
			return npc.getUUID();
		});
		context.waitForScreen(PlayerOwnedNpcScreen.class);
		context.waitTicks(40);
		context.runOnClient(client -> client.getSoundManager().removeListener(listener));
		check(heard.get(), "The bard is silent");
		context.clickScreenButton("\u266b");
		context.waitForScreen(SongScreen.class);
		context.clickScreenButton("+");
		context.waitTicks(10);
		context.takeScreenshot("songs");
		game.getServer().runOnServer(server -> {
			PlayerOwnedNpc npc = find(server, id);
			check(npc.getSongs().pause() == 70, "The screen did not change the songs: " + npc.getSongs());
			player(server).closeContainer();
			npc.discard();
		});
		context.waitTicks(5);
	}

	private void testShield() {
		UUID[] ids = game.getServer().computeOnServer(server -> {
			PlayerOwnedNpc npc = hire(player(server), NpcRole.COMBAT, ground.offset(0, 0, 4));
			npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AWItems.HALBERDS.get(2)));
			npc.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AWItems.SHIELDS.get(2)));
			// Hungry soldiers look for food before they fight.
			npc.upkeep().add(FOOD);
			Mob husk = EntityTypes.HUSK.spawn(server.overworld(), ground.offset(0, 1, 10), EntitySpawnReason.COMMAND);
			husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(40);
			husk.setHealth(40);
			return new UUID[]{npc.getUUID(), husk.getUUID()};
		});
		game.getServer().runCommand("tp @a %d %d %d 0 30".formatted(ground.getX(), ground.getY() + 1, ground.getZ()));
		waitUntil(ids[0], 600, PlayerOwnedNpc::isBlocking, "The soldier does not use its shield");
		context.waitTicks(3);
		context.takeScreenshot("shield");
		waitUntil(ids[0], 1600, npc -> npc.level().getEntity(ids[1]) == null, "The soldier with a shield did not win");
		game.getServer().runOnServer(server -> find(server, ids[0]).discard());
	}

	/** Trades with a faction, and makes it angry. */
	private void testFaction() {
		UUID[] ids = game.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			UUID[] result = new UUID[2];
			String[] types = {"trader", "soldier"};
			for (int i = 0; i < types.length; i++) {
				String type = types[i];
				var data = AWResources.npcs().stream().filter(npc -> npc.id().getPath().equals("guild/" + type)).findFirst().orElseThrow(() -> new AssertionError("The guild has no " + type));
				ServerPlayer player = player(server);
				List<UUID> before = factionNpcs(level).stream().map(FactionNpc::getUUID).toList();
				useOn(player, FactionNpc.itemFromNpcData(level.registryAccess(), data), ground.offset(i * 4, 0, 5));
				FactionNpc npc = factionNpcs(level).stream().filter(other -> !before.contains(other.getUUID())).findFirst().orElseThrow(() -> new AssertionError("The " + type + " was not spawned"));
				npc.setNoAi(true);
				result[i] = npc.getUUID();
			}
			return result;
		});
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			player.setGameMode(GameType.SURVIVAL);
			FactionNpc trader = (FactionNpc) level.getEntity(ids[0]);
			FactionNpc soldier = (FactionNpc) level.getEntity(ids[1]);
			Faction guild = AWResources.faction(AncientWarfare.id("guild"));
			check(!trader.getOffers().isEmpty() && trader.getOffers().stream().allMatch(TradeOffer::available), "The trader of the guild has nothing to sell");
			check(!soldier.isHostileTowards(player), "The guild should like the player");

			for (Item item : List.of(AWItems.COINS, Items.WHEAT)) {
				ItemStackTemplate gold = item == AWItems.COINS ? new ItemStackTemplate(item, DataComponentPatch.builder().set(AWComponents.COIN_METAL, CoinMetal.GOLD).build()) : new ItemStackTemplate(item);
				check(new CountedItem(gold, 1).matches(gold.create()), "A trade does not accept its own " + item);
			}
			player.getInventory().clearContent();
			trader.getOffers().getFirst().trade().input().forEach(item -> {
				for (int left = item.count(); left > 0; left -= item.stack().getMaxStackSize()) {
					player.getInventory().add(item.stack().copyWithCount(Math.min(left, item.stack().getMaxStackSize())));
				}
			});
			player.teleportTo(trader.getX(), trader.getY(), trader.getZ() - 2);
			player.interactOn(trader, InteractionHand.MAIN_HAND, trader.position());
			check(player.containerMenu instanceof TradeMenu, "The trader did not show its trades");
			int before = FactionReputation.get(server).get(player.getUUID(), guild);
			check(player.containerMenu.clickMenuButton(player, 0), "The trade with the guild failed: " + trader.getOffers().getFirst());
			int change = guild.reputationModifiers().getOrDefault(FactionReputation.TRADE, 0);
			check(change > 0 && FactionReputation.get(server).get(player.getUUID(), guild) == before + change, "The trade did not change the reputation");
		});
		context.waitForScreen(TradeScreen.class);
		context.waitTicks(10);
		context.takeScreenshot("faction_trade");
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			player.closeContainer();
			Faction guild = AWResources.faction(AncientWarfare.id("guild"));
			int before = FactionReputation.get(server).get(player.getUUID(), guild);
			FactionNpc trader = (FactionNpc) level.getEntity(ids[0]);
			trader.hurtServer(level, level.damageSources().playerAttack(player), 10000);
			check(FactionReputation.get(server).get(player.getUUID(), guild) < before, "Killing a trader did not change the reputation");
		});
		game.getServer().runCommand("awfaction set @a ancientwarfare:guild -5");
		game.getServer().runCommand("awfaction get @a");
		game.getServer().runOnServer(server -> {
			FactionNpc soldier = (FactionNpc) server.overworld().getEntity(ids[1]);
			check(soldier.isHostileTowards(player(server)), "The guild should be angry");
			soldier.discard();
			player(server).setGameMode(GameType.CREATIVE);
			player(server).getInventory().clearContent();
		});
		context.waitTicks(5);
		context.takeScreenshot("faction_command");
	}

	private static List<FactionNpc> factionNpcs(ServerLevel level) {
		List<FactionNpc> result = new ArrayList<>();
		level.getAllEntities().forEach(entity -> {
			if (entity instanceof FactionNpc npc) {
				result.add(npc);
			}
		});
		return result;
	}

	private void waitUntil(UUID id, int ticks, Predicate<PlayerOwnedNpc> condition, String message) {
		NpcTest.waitUntil(context, game, id, ticks, condition, message);
	}
}
