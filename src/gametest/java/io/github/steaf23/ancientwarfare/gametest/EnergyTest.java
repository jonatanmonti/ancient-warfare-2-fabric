package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.core.manual.ManualItem;
import io.github.steaf23.ancientwarfare.client.core.manual.ManualContent;
import io.github.steaf23.ancientwarfare.client.core.manual.ManualScreen;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.SimpleEnergyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueTile;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueTier;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueBlock;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;

/** Only for when a mod with energy is there. */
record EnergyTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
	/** Machines take the energy of other mods, and give them theirs. */
	void run() {
		game.getServer().runCommand("gamemode creative @a");
		game.getServer().runCommand("tp @a %d %d %d 0 25".formatted(ground.getX(), ground.getY() + 2, ground.getZ() - 3));
		context.waitTicks(40);
		BlockPos machine = ground.offset(1, 1, 0);
		BlockPos shaft = ground.offset(-1, 1, 0);
		SimpleEnergyStorage foreign = new SimpleEnergyStorage(1000, 1000, 0);
		EnergyStorage.SIDED.registerForBlocks((_, _, _, _, _) -> foreign, Blocks.LAPIS_BLOCK);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			level.setBlockAndUpdate(machine, AWBlocks.QUARRY.defaultBlockState());
			level.setBlockAndUpdate(shaft, AWBlocks.TORQUE_SHAFTS.get(TorqueTier.LIGHT).defaultBlockState().setValue(TorqueBlock.FACING, Direction.WEST));
			level.setBlockAndUpdate(shaft.west(), Blocks.LAPIS_BLOCK.defaultBlockState());
			TorqueTile tile = (TorqueTile) level.getBlockEntity(machine);
			EnergyStorage storage = EnergyStorage.SIDED.find(level, machine, Direction.UP);
			check(storage != null, "The machine takes no energy");
			try (Transaction transaction = Transaction.openOuter()) {
				check(storage.insert(100, transaction) == 100, "The machine did not take the energy");
			}
			check(tile.getTorqueStored(Direction.UP) == 0, "Energy that was taken back is still there");
			try (Transaction transaction = Transaction.openOuter()) {
				storage.insert(100, transaction);
				transaction.commit();
			}
			check(Math.abs(tile.getTorqueStored(Direction.UP) - 10) < 0.01, "100 energy became " + tile.getTorqueStored(Direction.UP) + " torque");
			((TorqueTile) level.getBlockEntity(shaft)).addTorque(Direction.EAST, 10);
		});
		context.waitTicks(20);
		check(foreign.getAmount() > 50, "The other mod got " + foreign.getAmount() + " energy");
		BlockPos stone = ground.offset(3, 1, 0);
		game.getServer().runOnServer(server -> server.overworld().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState()));
		context.waitTicks(5);
		context.runOnClient(client -> {
			client.level.destroyBlockProgress(1003, stone, 7);
			client.level.destroyBlockProgress(1001, shaft, 7);
			client.level.destroyBlockProgress(1002, machine, 7);
		});
		context.waitTicks(2);
		context.takeScreenshot("machine_cracks");
		testManual();
	}

	private void testManual() {
		context.runOnClient(client -> {
			for (String lang : List.of("en_us", "de_de", "zh_cn")) {
				for (String chapter : ManualContent.chapters(client.getResourceManager(), lang)) {
					ManualContent content = ManualContent.load(client.getResourceManager(), lang, chapter);
					check(!content.elements().isEmpty(), "Empty chapter " + chapter);
					for (ManualContent.Element element : content.elements()) {
						for (ItemStack stack : element.items()) {
							check(!stack.isEmpty(), "Unknown item in " + lang + " " + chapter);
						}
						if (element.image() != null) {
							check(client.getResourceManager().getResource(element.image().texture()).isPresent(), "No image " + element.image());
						}
					}
				}
			}
			client.player.getInventory().setItem(0, new ItemStack(AWItems.MANUAL));
		});
		game.getServer().runCommand("item replace entity @a weapon.mainhand with ancientwarfare:manual");
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(ManualScreen.class);
		context.takeScreenshot("manual_contents");
		for (String chapter : List.of("torque", "npcs", "structures")) {
			context.runOnClient(client -> ((ManualScreen) client.gui.screen()).open(chapter, 0));
			context.waitTicks(2);
			context.takeScreenshot("manual_" + chapter);
		}
		context.runOnClient(client -> ((ManualScreen) client.gui.screen()).turn(1));
		context.waitTicks(2);
		context.takeScreenshot("manual_turned");
		context.setScreen(() -> null);
		game.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.getInventory().clearContent();
			// The other tests craft things too.
			player.removeAttached(ManualItem.GIVEN);
			new ItemStack(AWItems.WOODEN_HAMMER).onCraftedBy(player, 1);
			new ItemStack(AWItems.WOODEN_HAMMER).onCraftedBy(player, 1);
			check(player.getInventory().countItem(AWItems.MANUAL) == 1, "The first thing that a player crafts gives one manual, not " + player.getInventory().countItem(AWItems.MANUAL));
		});
	}
}
