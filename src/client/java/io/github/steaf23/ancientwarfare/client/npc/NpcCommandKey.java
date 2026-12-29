package io.github.steaf23.ancientwarfare.client.npc;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.util.EntityHelper;
import io.github.steaf23.ancientwarfare.npc.command.NpcCommand;
import io.github.steaf23.ancientwarfare.npc.command.NpcCommandPayload;
import io.github.steaf23.ancientwarfare.npc.item.CommandBaton;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/**
 * The key that gives the command of the baton that the player holds.
 */
public class NpcCommandKey {

	public static final KeyMapping KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.ancientwarfare.command", InputConstants.KEY_Z, KeyMapping.Category.register(AncientWarfare.id("npc"))));

	public static void initialize() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (KEY.consumeClick()) {
				sendCommand(client);
			}
		});
	}

	private static void sendCommand(Minecraft client) {
		if (client.player == null) {
			return;
		}
		ItemStack baton = EntityHelper.getItemFromEitherHand(client.player, AWItems.COMMAND_BATONS);
		if (baton.isEmpty()) {
			return;
		}
		CommandBaton.Mode mode = CommandBaton.getMode(baton);
		NpcCommand command = NpcCommand.create(mode, CommandBaton.playerRaycast(client.player, CommandBaton.RANGE, 1.0f, 0.5f, false));
		if (command != null) {
			ClientPlayNetworking.send(new NpcCommandPayload(command));
			client.player.sendOverlayMessage(mode.getDescription());
		}
	}
}
