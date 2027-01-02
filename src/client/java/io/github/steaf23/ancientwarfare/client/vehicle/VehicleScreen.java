package io.github.steaf23.ancientwarfare.client.vehicle;

import io.github.steaf23.ancientwarfare.client.core.gui.ExtendedScreen;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.vehicle.VehicleMenu;
import io.github.steaf23.ancientwarfare.vehicle.VehicleStats;
import io.github.steaf23.ancientwarfare.vehicle.VehicleType;
import io.github.steaf23.ancientwarfare.vehicle.WarVehicle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** What is in a vehicle. The tooltip of the button with the statistics shows them. */
public class VehicleScreen extends ExtendedScreen<VehicleMenu> {
	private static final int WIDTH = 188;
	private static final int TEXT = 0xff404040;
	private static final int SCROLL_X = 173;

	public VehicleScreen(VehicleMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, menu.playerInventoryY() + 84);
	}

	private Button stats;

	@Override
	protected void init() {
		super.init();
		titleLabelX = 8;
		titleLabelY = 7;
		stats = addRenderableWidget(Button.builder(text("stats"), _ -> {
		}).bounds(leftPos + WIDTH - 78, topPos + 4, 36, 14).build());
		int packWidth = Math.max(34, font.width(text("pack")) + 8);
		addRenderableWidget(Button.builder(text("pack"), _ -> press(VehicleMenu.PACK_BUTTON)).tooltip(Tooltip.create(text("pack.tooltip")))
				.bounds(leftPos + WIDTH - 6 - packWidth, topPos + 4, packWidth, 14).build());
		if (menu.maxScroll() > 0) {
			addRenderableWidget(Button.builder(Component.literal("\u25b2"), _ -> scroll(-1)).bounds(leftPos + SCROLL_X, topPos + VehicleMenu.STORAGE_Y - 1, 12, 18).build());
			addRenderableWidget(Button.builder(Component.literal("\u25bc"), _ -> scroll(1)).bounds(leftPos + SCROLL_X, topPos + VehicleMenu.STORAGE_Y + 35, 12, 18).build());
		}
	}

	private static MutableComponent text(String name, Object... arguments) {
		return Component.translatable("gui.ancientwarfare.vehicle." + name, arguments);
	}

	private void press(int button) {
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
	}

	private void scroll(int rows) {
		int row = Mth.clamp(menu.scrolledRow() + rows, 0, menu.maxScroll());
		if (row != menu.scrolledRow() && menu.clickMenuButton(minecraft.player, VehicleMenu.scrollButton(row))) {
			press(VehicleMenu.scrollButton(row));
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (menu.hasStorage() && scrollY != 0) {
			scroll(scrollY > 0 ? -1 : 1);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private Component statistics() {
		WarVehicle vehicle = menu.getVehicle();
		VehicleStats stats = vehicle.stats();
		VehicleType type = vehicle.vehicleType();
		MutableComponent lines = text("health", Math.round(vehicle.getHealth()), Math.round(stats.maxHealth()));
		add(lines, "weight", number(stats.weight()));
		if (type.canDrive()) {
			add(lines, "max_speed", number(stats.speed() * stats.weightFactor() * 20));
		}
		if (type.weapon.usesAmmo()) {
			add(lines, "max_range", number(vehicle.range(0)));
			add(lines, "max_power", number(stats.velocity()));
			add(lines, "accuracy", Math.round(stats.accuracy() * 100));
			add(lines, "reload", number(stats.reloadTicks() / 20.0));
			add(lines, "pitch_limits", number(stats.minPitch()), number(stats.maxPitch()));
			add(lines, "turret_limit", number(stats.turretRotation()));
		}
		add(lines, "armor", Math.round(stats.armor()), Math.round(stats.explosionArmor()), Math.round(stats.fireArmor()));
		return lines;
	}

	private static String number(double number) {
		return VehicleHud.number(number);
	}

	private static void add(MutableComponent lines, String name, Object... arguments) {
		lines.append(CommonComponents.NEW_LINE).append(text(name, arguments));
	}

	@Override
	public void updateFromHandler() {
	}

	@Override
	public void drawBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		stats.setTooltip(Tooltip.create(statistics()));
		ScreenHelper.extractMenuBackground(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		graphics.text(font, font.plainSubstrByWidth(title.getString(), WIDTH - 88), titleLabelX, titleLabelY, TEXT, false);
		VehicleType type = menu.getVehicle().vehicleType();
		int y = VehicleMenu.SECTION_Y - 10;
		if (type.weapon.usesAmmo()) {
			graphics.text(font, text("ammo"), VehicleMenu.SECTION_X[0], y, TEXT, false);
		}
		if (type.upgradeSlots > 0) {
			graphics.text(font, text("upgrades"), VehicleMenu.SECTION_X[1], y, TEXT, false);
		}
		if (type.armorSlots > 0) {
			graphics.text(font, text("armor_slots"), VehicleMenu.SECTION_X[2], y, TEXT, false);
		}
		if (menu.hasStorage()) {
			int last = menu.scrolledRow() + VehicleMenu.STORAGE_ROWS;
			graphics.text(font, text("storage", menu.scrolledRow() + 1, last, menu.maxScroll() + VehicleMenu.STORAGE_ROWS), 8, VehicleMenu.STORAGE_Y - 11, TEXT, false);
		}
		graphics.text(font, playerInventoryTitle, 8, menu.playerInventoryY() - 11, TEXT, false);
	}
}
