package io.github.steaf23.ancientwarfare.client.vehicle;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.vehicle.VehiclePayloads;
import io.github.steaf23.ancientwarfare.vehicle.WarVehicle;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Aims and chooses the ammunition. Driving and shooting use the keys to walk and to jump. */
public final class VehicleKeys {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(AncientWarfare.id("vehicle"));
	private static final KeyMapping UP = key("aim_up", InputConstants.KEY_UP);
	private static final KeyMapping DOWN = key("aim_down", InputConstants.KEY_DOWN);
	private static final KeyMapping LEFT = key("turret_left", InputConstants.KEY_LEFT);
	private static final KeyMapping RIGHT = key("turret_right", InputConstants.KEY_RIGHT);
	private static final KeyMapping MOUSE_AIM = key("mouse_aim", InputConstants.KEY_C);
	private static final KeyMapping LIST_AMMO = key("list_ammo", InputConstants.KEY_V);
	private static final KeyMapping PREVIOUS_AMMO = key("previous_ammo", InputConstants.KEY_G);
	private static final KeyMapping NEXT_AMMO = key("next_ammo", InputConstants.KEY_H);

	private VehicleKeys() {
	}

	private static KeyMapping key(String name, int key) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.ancientwarfare.vehicle." + name, key, CATEGORY));
	}

	public static void initialize() {
		ClientTickEvents.END_CLIENT_TICK.register(VehicleKeys::tick);
	}

	private static void tick(Minecraft client) {
		boolean drives = client.player != null && client.player.getVehicle() instanceof WarVehicle;
		act(MOUSE_AIM, VehiclePayloads.Action.TOGGLE_MOUSE_AIM, drives);
		act(LIST_AMMO, VehiclePayloads.Action.LIST_AMMO, drives);
		act(PREVIOUS_AMMO, VehiclePayloads.Action.PREVIOUS_AMMO, drives);
		act(NEXT_AMMO, VehiclePayloads.Action.NEXT_AMMO, drives);
		if (drives) {
			float up = (UP.isDown() ? 1 : 0) - (DOWN.isDown() ? 1 : 0);
			float right = (RIGHT.isDown() ? 1 : 0) - (LEFT.isDown() ? 1 : 0);
			if (up != 0 || right != 0) {
				ClientPlayNetworking.send(new VehiclePayloads.Aim(up, right));
			}
		}
	}

	private static void act(KeyMapping key, VehiclePayloads.Action action, boolean drives) {
		while (key.consumeClick()) {
			if (drives) {
				ClientPlayNetworking.send(new VehiclePayloads.Act(action));
			}
		}
	}
}
