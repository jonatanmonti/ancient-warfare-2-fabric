package io.github.steaf23.ancientwarfare.client.automation.warehouse;

import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseInterfaceMenu;
import io.github.steaf23.ancientwarfare.client.core.gui.ExtendedScreen;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class WarehouseInterfaceScreen extends ExtendedScreen<WarehouseInterfaceMenu> {

	private static final int LABEL_COLOR = 0xff404040;

	public WarehouseInterfaceScreen(WarehouseInterfaceMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 179);
	}

	@Override
	public void updateFromHandler() {
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		graphics.text(font, title, 8, 6, LABEL_COLOR, false);
		graphics.text(font, Component.translatable("gui.ancientwarfare.warehouse.requested"), 8, 18, LABEL_COLOR, false);
		graphics.text(font, Component.translatable("gui.ancientwarfare.warehouse.contents"), 8, 50, LABEL_COLOR, false);
		graphics.text(font, playerInventoryTitle, 8, 85, LABEL_COLOR, false);
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		ScreenHelper.extractMenuBackground(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
	}
}
