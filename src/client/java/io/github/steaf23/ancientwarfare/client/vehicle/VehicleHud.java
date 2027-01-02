package io.github.steaf23.ancientwarfare.client.vehicle;

import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.vehicle.Ammo;
import io.github.steaf23.ancientwarfare.vehicle.VehicleItems;
import io.github.steaf23.ancientwarfare.vehicle.VehicleType;
import io.github.steaf23.ancientwarfare.vehicle.WarVehicle;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The aim, the ammunition and the health of the vehicle that the player drives. */
public class VehicleHud implements HudElement {
	private static final int X = 10;
	private static final int Y = 10;
	private static final int WIDTH = 120;
	private static final int BAR_HEIGHT = 4;
	private static final int LINE_HEIGHT = 10;

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker tracker) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!AWConfig.renderVehicleHud || minecraft.player == null || !(minecraft.player.getVehicle() instanceof WarVehicle vehicle)) {
			return;
		}
		VehicleType type = vehicle.vehicleType();
		List<Component> lines = new ArrayList<>();
		lines.add(line("health", Math.round(vehicle.getHealth()), Math.round(vehicle.stats().maxHealth())));
		if (type.weapon.usesAmmo()) {
			lines.add(line("range", number(vehicle.range(0))));
			lines.add(line("pitch", number(vehicle.turretPitch())));
			lines.add(line("power", number(vehicle.power())));
			lines.add(line(vehicle.isMouseAiming() ? "aim_mouse" : "aim_keys"));
		}
		if (type.canDrive()) {
			lines.add(line("speed", number(Math.abs(vehicle.visibleSpeed()) * 20)));
		}
		int height = lines.size() * LINE_HEIGHT + 8 + (type.weapon.usesAmmo() ? 20 : 0);
		graphics.fill(X - 4, Y - 4, X + WIDTH, Y + height, 0x60000000);
		int y = Y;
		for (Component line : lines) {
			graphics.text(minecraft.font, line, X, y, 0xffffffff, true);
			y += LINE_HEIGHT;
		}
		if (type.weapon.usesAmmo()) {
			Ammo ammo = vehicle.selectedAmmo();
			if (ammo == null || !ammo.hasItem() || vehicle.ammoCount() == 0) {
				graphics.text(minecraft.font, line("no_ammo"), X, y + 5, 0xffff6060, true);
			} else {
				ItemStack stack = new ItemStack(VehicleItems.AMMO.get(ammo));
				graphics.item(stack, X, y);
				graphics.text(minecraft.font, Component.literal(vehicle.ammoCount() + " ").append(stack.getHoverName()), X + 20, y + 5, 0xffffffff, true);
			}
			y += 20;
		}
		// How far it is loaded.
		if (type.weapon != VehicleType.Weapon.NONE) {
			float loaded = vehicle.weapon().reloadProgress();
			graphics.fill(X, y, X + WIDTH - 8, y + BAR_HEIGHT, 0xff303030);
			graphics.fill(X, y, X + (int) ((WIDTH - 8) * loaded), y + BAR_HEIGHT, loaded >= 1 ? 0xff40c040 : 0xffc0a040);
		}
	}

	private static Component line(String name, Object... arguments) {
		return Component.translatable("gui.ancientwarfare.vehicle." + name, arguments);
	}

	static String number(double number) {
		return String.format(Locale.ROOT, "%.1f", number);
	}
}
