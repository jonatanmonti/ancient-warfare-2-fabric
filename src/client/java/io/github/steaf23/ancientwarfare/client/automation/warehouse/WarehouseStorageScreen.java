package io.github.steaf23.ancientwarfare.client.automation.warehouse;

import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseStorageMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class WarehouseStorageScreen extends StoredItemsScreen<WarehouseStorageMenu> {

	public WarehouseStorageScreen(WarehouseStorageMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 241);
	}

	@Override
	protected int getSearchWidth() {
		return 162;
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		super.extractLabels(graphics, mouseX, mouseY);
		Component filters = Component.translatable("gui.ancientwarfare.warehouse.filters");
		graphics.text(font, filters, 170 - font.width(filters), 110, LABEL_COLOR, false);
		graphics.text(font, playerInventoryTitle, 8, 147, LABEL_COLOR, false);
	}
}
