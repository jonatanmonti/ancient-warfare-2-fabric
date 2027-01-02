package io.github.steaf23.ancientwarfare.client.automation.warehouse;

import net.minecraft.client.input.MouseButtonEvent;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockLinkerBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockSignMenu;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockViewerBlockEntity;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class StockSignScreen extends FilterScreen<StockSignMenu> {

	private static final int LABEL_COLOR = 0xff404040;

	private final List<Button> comparisons = new ArrayList<>();

	public StockSignScreen(StockSignMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 199);
	}

	@Override
	protected void init() {
		super.init();
		comparisons.clear();
		if (menu.getSign() instanceof StockLinkerBlockEntity) {
			for (int i = 0; i < StockViewerBlockEntity.FILTER_COUNT; i++) {
				int filter = i;
				comparisons.add(addRenderableWidget(Button.builder(Component.empty(), _ -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, filter))
						.bounds(leftPos + 146, topPos + getRowY(i) + 1, 22, 14).build()));
			}
		}
		containerTick();
	}

	/** The right button goes through the comparisons the other way. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		for (int i = 0; i < comparisons.size() && event.button() == InputConstants.MOUSE_BUTTON_RIGHT; i++) {
			if (comparisons.get(i).isMouseOver(event.x(), event.y())) {
				comparisons.get(i).playDownSound(minecraft.getSoundManager());
				minecraft.gameMode.handleInventoryButtonClick(menu.containerId, StockViewerBlockEntity.FILTER_COUNT + i);
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	private static int getRowY(int filter) {
		return StockSignMenu.FIRST_FILTER_Y + filter * StockSignMenu.FILTER_HEIGHT;
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (menu.getSign() instanceof StockLinkerBlockEntity linker) {
			for (int i = 0; i < comparisons.size(); i++) {
				comparisons.get(i).setMessage(Component.literal(linker.getComparison(i).symbol()));
			}
		}
	}

	@Override
	public void updateFromHandler() {
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		graphics.text(font, title, 8, 6, LABEL_COLOR, false);
		int right = comparisons.isEmpty() ? 168 : 142;
		for (int i = 0; i < StockViewerBlockEntity.FILTER_COUNT; i++) {
			ItemStack stack = menu.getSign().getFilters().getStack(i);
			int y = getRowY(i) + 4;
			if (!stack.isEmpty()) {
				String count = String.valueOf(menu.getSign().getCount(i));
				graphics.text(font, font.plainSubstrByWidth(stack.getHoverName().getString(), right - 34 - font.width(count)), 30, y, LABEL_COLOR, false);
				graphics.text(font, count, right - font.width(count), y, LABEL_COLOR, false);
			}
		}
		graphics.text(font, playerInventoryTitle, 8, 105, LABEL_COLOR, false);
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		ScreenHelper.extractMenuBackground(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
	}
}
