package io.github.steaf23.ancientwarfare.client.automation;

import io.github.steaf23.ancientwarfare.automation.torque.StirlingGeneratorBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.StirlingGeneratorMenu;
import io.github.steaf23.ancientwarfare.client.core.gui.ExtendedScreen;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class StirlingGeneratorScreen extends ExtendedScreen<StirlingGeneratorMenu> {

	private static final int FUEL_HEIGHT = 14;

	public StirlingGeneratorScreen(StirlingGeneratorMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 154);
	}

	@Override
	public void updateFromHandler() {
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		ScreenHelper.extractMenuBackground(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
		ScreenHelper.extractEnergyBar(graphics, leftPos + 48, topPos + 22, 80, 10, (double) menu.getEnergy() / StirlingGeneratorBlockEntity.MAX_ENERGY);
		int x = leftPos + 102;
		int y = topPos + 41;
		graphics.fill(x, y, x + 6, y + FUEL_HEIGHT, 0xff373737);
		graphics.fill(x + 1, y + 1 + Math.round((FUEL_HEIGHT - 2) * (1 - menu.getFuelLeft())), x + 5, y + FUEL_HEIGHT - 1, 0xffff9a1f);
	}

	@Override
	public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		super.extractRenderState(graphics, mouseX, mouseY, deltaTicks);
		if (isHovering(48, 22, 80, 10, mouseX, mouseY)) {
			graphics.setTooltipForNextFrame(font, Component.translatable("gui.ancientwarfare.energy", menu.getEnergy(), StirlingGeneratorBlockEntity.MAX_ENERGY), mouseX, mouseY);
		}
	}
}
