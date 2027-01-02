package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.client.core.research.ResearchScreen;
import io.github.steaf23.ancientwarfare.client.core.research.ResearchStationScreen;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.research.ResearchData;
import io.github.steaf23.ancientwarfare.core.research.ResearchGoal;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationBlockEntity;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationMenu;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.vehicle.WarVehicle;
import io.github.steaf23.ancientwarfare.vehicle.VehicleType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Joins a dedicated server and researches something there, to check that everything the client needs is sent to it.
 */
public class DedicatedServerTest implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!SmokeTest.shouldRun("server") || System.getenv("AW_JOIN") != null) {
			return;
		}
		Identifier invention = AncientWarfare.id("invention");
		java.util.Properties properties = new java.util.Properties();
		properties.setProperty("max-players", "2");
		try (TestDedicatedServerContext server = context.worldBuilder().createServer(properties); TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksDownload();
			context.runOnClient(client -> check(ResearchGoal.registry(client.level.registryAccess()).size() == 30, "The research goals were not sent to the client"));

			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				BlockPos pos = player.blockPosition().north(2);
				player.level().setBlockAndUpdate(pos, AWBlocks.RESEARCH_STATION.defaultBlockState());
				ResearchStationBlockEntity station = (ResearchStationBlockEntity) player.level().getBlockEntity(pos);
				ItemStack book = new ItemStack(AWItems.RESEARCH_BOOK);
				book.set(AWComponents.RESEARCHER, player.nameAndId());
				station.setItem(0, book.copy());
				station.setItem(1, new ItemStack(Items.STICK, 12));
				station.setItem(2, new ItemStack(Items.STRING, 3));
				station.setItem(3, new ItemStack(Items.CHARCOAL, 4));
				station.setItem(4, new ItemStack(Items.TORCH, 4));
				player.setItemInHand(InteractionHand.MAIN_HAND, book);
				player.openMenu(station);
			});
			context.waitForScreen(ResearchStationScreen.class);
			context.runOnClient(client -> ((ResearchStationMenu) client.player.containerMenu).sendDataToServer(ResearchStationMenu.ENQUEUE, invention));
			context.waitTicks(300);
			context.runOnClient(client -> check(((ResearchStationMenu) client.player.containerMenu).getStatus().research().hasCompleted(invention), "The client was not told that invention is complete"));
			context.takeScreenshot("dedicated_server");

			server.runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				check(ResearchData.get(s).of(player.getUUID()).hasCompleted(invention), "Invention was not researched");
				player.closeContainer();
				player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
			});
			context.waitForScreen(ResearchScreen.class);
			context.setScreen(() -> null);
			if (System.getenv("AW_SECOND") != null) {
				testSecondPlayer(context, server);
			}
		}
	}

	/** Needs a second game, that joins this server on its own. */
	private static void testSecondPlayer(ClientGameTestContext context, TestDedicatedServerContext server) {
		// The server only exists during this test, and nobody else is expected here.
		server.runOnServer(s -> s.getPlayerList().getWhiteList().add(new net.minecraft.server.players.UserWhiteListEntry(net.minecraft.server.players.NameAndId.createOffline("Second"))));
		System.out.println("AW WAITING port " + server.computeOnServer(s -> s.getPort()));
		for (int i = 0; server.computeOnServer(s -> s.getPlayerList().getPlayerCount()) < 2; i++) {
			check(i < 240, "Nobody else joined");
			context.waitTicks(20);
		}
		context.waitTicks(200);
		BlockPos ground = server.computeOnServer(s -> first(s).blockPosition().below());
		String own = server.computeOnServer(s -> first(s).getGameProfile().name());
		server.runOnServer(s -> {
			ServerPlayer first = first(s);
			ServerPlayer second = second(s, own);
			s.getPlayerList().op(second.nameAndId());
			first.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
			second.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
			second.teleportTo(first.getX() + 3, first.getY(), first.getZ() + 6);

			PlayerOwnedNpc npc = NpcTest.hire(first, NpcRole.BARD, ground.offset(-2, 0, 5));
			npc.setNoAi(true);
			check(npc.canBeCommandedBy(first) && !npc.canBeCommandedBy(second), "The second player can command the npc of the first one");
			second.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			second.interactOn(npc, InteractionHand.MAIN_HAND, npc.position());
			check(second.containerMenu == second.inventoryMenu, "The second player opened the npc of the first one");

			WarVehicle vehicle = WarVehicle.create(s.overworld(), VehicleType.byIndex(0), 1);
			vehicle.snapTo(ground.getX() + 3.5, ground.getY() + 1, ground.getZ() + 9.5, 0, 0);
			s.overworld().addFreshEntity(vehicle);
			second.startRiding(vehicle, true, true);
		});
		context.runOnClient(client -> client.player.snapTo(client.player.getX(), client.player.getY(), client.player.getZ(), 0, 10));
		context.waitTicks(100);
		context.takeScreenshot("two_players");
		context.runOnClient(client -> {
			boolean riding = false;
			for (var player : client.level.players()) {
				riding |= player != client.player && player.getVehicle() instanceof WarVehicle;
			}
			check(riding, "The first player does not see the second one on the vehicle");
		});

		// Both of them use the same block at the same time.
		server.runOnServer(s -> {
			BlockPos pos = ground.offset(0, 1, 2);
			s.overworld().setBlockAndUpdate(pos, AWBlocks.ENGINEERING_STATION.defaultBlockState());
			var station = (io.github.steaf23.ancientwarfare.core.crafting.EngineeringStationBlockEntity) s.overworld().getBlockEntity(pos);
			second(s, own).stopRiding();
			second(s, own).teleportTo(ground.getX() + 2.5, ground.getY() + 1, ground.getZ() + 3.5);
			station.setItem(10, new ItemStack(Items.OAK_LOG, 64));
			first(s).openMenu(station);
			second(s, own).openMenu(station);
		});
		context.waitForScreen(io.github.steaf23.ancientwarfare.client.core.crafting.EngineeringStationScreen.class);
		context.waitTicks(20);
		server.runOnServer(s -> {
			ServerPlayer second = second(s, own);
			var slot = second.containerMenu.slots.stream().filter(one -> one.getItem().is(Items.OAK_LOG)).findFirst().orElseThrow();
			second.containerMenu.quickMoveStack(second, slot.index);
			second.containerMenu.broadcastChanges();
		});
		context.waitTicks(20);
		context.runOnClient(client -> check(client.player.containerMenu.slots.stream().noneMatch(slot -> slot.getItem().is(Items.OAK_LOG)), "The first player still sees what the second one took"));
		context.takeScreenshot("two_players_station");
		server.runOnServer(s -> {
			check(second(s, own).getInventory().countItem(Items.OAK_LOG) == 64, "The second player did not get the logs");
			first(s).closeContainer();
			second(s, own).closeContainer();
		});
		context.waitTicks(100);
		check(server.computeOnServer(s -> s.getPlayerList().getPlayerCount()) == 2, "The second player lost the connection");
		server.runOnServer(s -> JoinTest.prepare(s, first(s), second(s, own), ground.offset(0, 1, 40)));
		for (int i = 0; server.computeOnServer(s -> s.getPlayerList().getPlayerCount()) == 2; i++) {
			check(i < 180, "The second player did not finish");
			context.waitTicks(20);
		}
		check(server.computeOnServer(s -> first(s).isAlive()), "The first player died");
		System.out.println("AW TWO PLAYERS OK");
	}

	private static ServerPlayer first(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static ServerPlayer second(net.minecraft.server.MinecraftServer server, String own) {
		return server.getPlayerList().getPlayers().stream().filter(player -> !player.getGameProfile().name().equals(own)).findFirst().orElseThrow();
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
