package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.client.npc.gui.TradeScreen;
import io.github.steaf23.ancientwarfare.client.structure.gui.AdvancedSpawnerScreen;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import io.github.steaf23.ancientwarfare.core.registry.Factions;
import io.github.steaf23.ancientwarfare.npc.block.entity.TownHallBlockEntity;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.structure.block.factionbanner.FactionBannerBlockEntity;
import io.github.steaf23.ancientwarfare.structure.gate.GateEntity;
import io.github.steaf23.ancientwarfare.structure.gate.GateType;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import java.util.List;
import java.util.Locale;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;

/**
 * A second game that joins the server of the first one, like friends do: it knows nothing that the server did not send.
 * The first game runs with AW_SECOND, this one with AW_JOIN and the port.
 */
final class JoinTest {
	private static final String FACTION = "amazon";
	private static final int STEP = 8;

	private final ClientGameTestContext context;
	private BlockPos start;

	private JoinTest(ClientGameTestContext context) {
		this.context = context;
	}

	/** What the first player leaves there for the second one. */
	static void prepare(MinecraftServer server, ServerPlayer first, ServerPlayer second, BlockPos start) {
		ServerLevel level = server.overworld();
		level.setBlockAndUpdate(start.offset(STEP, 0, 3), AWBlocks.ADVANCED_SPAWNER.defaultBlockState());
		level.addFreshEntity(GateEntity.create(level, GateType.SINGLE_WOOD, start.offset(2 * STEP - 1, 0, 3), start.offset(2 * STEP + 1, 2, 3), Direction.SOUTH, first.nameAndId()));
		PlayerOwnedNpc npc = NpcTest.hire(first, NpcRole.BARD, start.offset(3 * STEP, -1, 3));
		npc.setNoAi(true);
		level.setBlockAndUpdate(start.offset(4 * STEP, 0, 3), AWBlocks.TOWN_HALL.defaultBlockState());
		((TownHallBlockEntity) level.getBlockEntity(start.offset(4 * STEP, 0, 3))).setOwner(first);
		int next = 0;
		for (String id : List.of("guild/trader", FACTION + "/soldier", "orc/archer", "undead/leader", "empire/male_civilian")) {
			var data = AWResources.npc(AncientWarfare.id(id));
			check(data != null, "There is no " + id);
			SmokeTest.useOn(first, FactionNpc.itemFromNpcData(level.registryAccess(), data), start.offset(5 * STEP + next * 2, -1, 3 + next));
			next++;
		}
		for (var entity : level.getAllEntities()) {
			if (entity instanceof FactionNpc faction) {
				faction.setNoAi(true);
			}
		}
		first.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		second.setGameMode(GameType.CREATIVE);
		second.teleportTo(start.getX() + 0.5, start.getY(), start.getZ() + 0.5);
		ItemStack banner = new ItemStack(AWItems.FACTION_BANNER);
		banner.set(AWComponents.FACTION_ITEM, ResourceKey.create(Factions.FACTION_REGISTRY_KEY, AncientWarfare.id(FACTION)));
		second.setItemInHand(InteractionHand.MAIN_HAND, banner);
	}

	static void run(ClientGameTestContext context, String port) {
		new JoinTest(context).run(port);
	}

	private void run(String port) {
		context.runOnClient(client -> ConnectScreen.startConnecting(new TitleScreen(), client, ServerAddress.parseString("localhost:" + port), new ServerData("test", "localhost:" + port, ServerData.Type.OTHER), false, null));
		context.waitFor(client -> client.level != null && client.player != null, 1200);
		System.out.println("JOIN joined");
		context.runOnClient(_ -> {
			check(AWResources.factionIds().size() == 44, "The server told about " + AWResources.factionIds().size() + " factions");
			check(AWResources.npcs().size() == 591, "The server told about " + AWResources.npcs().size() + " npcs");
		});
		// The first player still does other things with this one.
		context.waitFor(client -> client.player.getMainHandItem().is(AWItems.FACTION_BANNER), 6000);
		context.waitTicks(20);
		start = context.computeOnClient(client -> client.player.blockPosition());

		at(0, 40);
		use();
		context.takeScreenshot("join_banner");
		context.runOnClient(client -> {
			var key = BlockPos.betweenClosedStream(start.offset(-2, 0, 0), start.offset(2, 1, 4)).map(client.level::getBlockEntity).filter(FactionBannerBlockEntity.class::isInstance)
					.map(banner -> ((FactionBannerBlockEntity) banner).getFactionKey()).findFirst().orElseThrow(() -> new AssertionError("There is no banner"));
			check(key != null && key.identifier().getPath().equals(FACTION), "The banner belongs to " + key);
		});

		CreativeTest.browse(context);
		System.out.println("JOIN creative works");

		at(1, 20);
		use();
		context.waitForScreen(AdvancedSpawnerScreen.class);
		context.takeScreenshot("join_spawner");
		context.setScreen(() -> null);

		command("gamemode survival @s");
		at(2, 0);
		use();
		context.waitTicks(20);
		context.takeScreenshot("join_gate");
		// It can't be walked through either.
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(40);
		context.getInput().releaseKey(options -> options.keyUp);
		double walked = context.computeOnClient(client -> client.player.getZ()) - start.getZ();
		check(walked > 1.5 && walked < 4, "The gate of someone else let the player through, to " + walked);

		at(3, 0);
		use();
		check(noScreen(), "The npc of someone else opened");
		context.takeScreenshot("join_npc");

		at(4, 20);
		use();
		check(noScreen(), "The town hall of someone else opened");

		at(5, 0);
		context.takeScreenshot("join_factions");
		use();
		context.waitForScreen(TradeScreen.class);
		context.waitTicks(5);
		context.takeScreenshot("join_trader");
		context.runOnClient(client -> check(!((io.github.steaf23.ancientwarfare.npc.trade.TradeMenu) client.player.containerMenu).getOffers().isEmpty(), "The trader has nothing to sell"));
		context.setScreen(() -> null);
		check(context.computeOnClient(client -> client.player != null && client.player.isAlive()), "The player died");
		System.out.println("JOIN OK");
		context.runOnClient(client -> client.disconnectFromWorld(net.minecraft.network.chat.Component.empty()));
		context.setScreen(TitleScreen::new);
		context.waitTicks(20);
	}

	private boolean noScreen() {
		return context.computeOnClient(client -> client.gui.screen() == null);
	}

	private void command(String command) {
		context.runOnClient(client -> client.player.connection.sendCommand(command));
		context.waitTicks(10);
	}

	/** In front of what the first player left there. */
	private void at(int place, int pitch) {
		command(String.format(Locale.ROOT, "tp @s %.1f %d %.1f 0 %d", start.getX() + place * STEP + 0.5, start.getY(), start.getZ() + 0.5, pitch));
		context.waitTicks(20);
	}

	private void use() {
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
	}
}
