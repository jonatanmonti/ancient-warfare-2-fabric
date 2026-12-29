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
		if (!SmokeTest.shouldRun("server")) {
			return;
		}
		Identifier invention = AncientWarfare.id("invention");
		try (TestDedicatedServerContext server = context.worldBuilder().createServer(); TestDedicatedServerConnection connection = server.connect()) {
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
		}
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
