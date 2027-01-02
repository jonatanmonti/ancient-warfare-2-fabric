package io.github.steaf23.ancientwarfare.client.npc;

import io.github.steaf23.ancientwarfare.client.structure.gui.AdvancedSpawnerScreen;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerSettings;
import io.github.steaf23.ancientwarfare.structure.item.SpawnerPlacerItem;
import io.github.steaf23.ancientwarfare.structure.item.SpawnerItemPayload;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import net.minecraft.network.chat.Component;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.npc.command.BatonModePayload;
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

	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(AncientWarfare.id("npc"));

	public static final KeyMapping KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.ancientwarfare.command", InputConstants.KEY_Z, CATEGORY));
	public static final KeyMapping WORK_BOUNDS = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.ancientwarfare.work_bounds", InputConstants.KEY_F8, CATEGORY));

	public static void initialize() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (KEY.consumeClick()) {
				if (!openSpawner(client)) {
					sendCommand(client);
				}
			}
			while (WORK_BOUNDS.consumeClick()) {
				AWConfig.renderWorkBounds = !AWConfig.renderWorkBounds;
				AWConfig.save();
				if (client.player != null) {
					client.player.sendOverlayMessage(Component.translatable("message.ancientwarfare.work_bounds." + (AWConfig.renderWorkBounds ? "shown" : "hidden")));
				}
			}
		});
	}

	/** Returns whether the wheel of the mouse changed the order of a baton. */
	public static boolean onScroll(double amount) {
		Minecraft client = Minecraft.getInstance();
		if (amount == 0 || client.player == null || client.gui.screen() != null || !client.player.isShiftKeyDown()
				|| EntityHelper.getItemFromEitherHand(client.player, AWItems.COMMAND_BATONS).isEmpty()) {
			return false;
		}
		ClientPlayNetworking.send(new BatonModePayload(amount < 0));
		return true;
	}

	/** The settings of the spawner in the hand. */
	private static boolean openSpawner(Minecraft client) {
		ItemStack stack = client.player == null ? ItemStack.EMPTY : SpawnerItemPayload.held(client.player);
		if (stack.isEmpty() || !client.player.isCreative()) {
			return false;
		}
		if (stack.getItem() instanceof SpawnerPlacerItem && !stack.has(AWComponents.SPAWNER_SETTINGS)) {
			client.player.sendOverlayMessage(Component.translatable("message.ancientwarfare.spawner_placer.empty"));
			return true;
		}
		client.setScreenAndShow(new AdvancedSpawnerScreen(stack.getOrDefault(AWComponents.SPAWNER_SETTINGS, AdvancedSpawnerSettings.builder().build()), stack.getHoverName()));
		return true;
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
