package io.github.steaf23.ancientwarfare.client.worksite.core;

import io.github.steaf23.ancientwarfare.client.core.gui.ExtendedScreen;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.worksite.core.AbstractWorksiteBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.menu.WorksiteMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

public class WorksiteScreen extends ExtendedScreen<WorksiteMenu> {

	public static final int LABEL_COLOR = 0xff404040;
	private static final int WIDTH = 178;
	private static final int BUTTON_HEIGHT = 14;

	private int nextButtonX;

	public WorksiteScreen(WorksiteMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, menu.getHeight() + BUTTON_HEIGHT + 5);
	}

	@Override
	protected void init() {
		super.init();
		nextButtonX = leftPos + 7;
		addButton("sides", () -> new WorksiteSidesScreen(this, menu, menu.getSite()));
		addButton("bounds", () -> new WorksiteBoundsScreen(this, menu, menu.getSite()));
		if (!menu.getSite().getSettings().isEmpty()) {
			addButton("settings", () -> new WorksiteSettingsScreen(this, menu));
		}
	}

	private void addButton(String name, Supplier<Screen> screen) {
		Component text = Component.translatable("gui.ancientwarfare.worksite." + name);
		// As wide as its text, so that the three fit next to each other in every language.
		int width = Math.max(30, font.width(text) + 8);
		addRenderableWidget(Button.builder(text, _ -> minecraft.setScreenAndShow(screen.get()))
				.bounds(nextButtonX, topPos + menu.getHeight(), width, BUTTON_HEIGHT).build());
		nextButtonX += width + 1;
	}

	@Override
	public void updateFromHandler() {
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		graphics.text(font, title, 8, 7, LABEL_COLOR, false);
		for (WorksiteMenu.Label label : menu.getLabels()) {
			graphics.text(font, Component.translatable("gui.ancientwarfare.worksite.section." + label.section()), label.x(), label.y(), LABEL_COLOR, false);
		}
		graphics.text(font, playerInventoryTitle, 8, menu.getInventoryY(), LABEL_COLOR, false);
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		ScreenHelper.extractMenuBackground(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
		ScreenHelper.extractEnergyBar(graphics, leftPos + 110, topPos + 7, 60, 8, menu.getEnergy() / AbstractWorksiteBlockEntity.MAX_ENERGY);
	}

	@Override
	public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		super.extractRenderState(graphics, mouseX, mouseY, deltaTicks);
		if (isHovering(110, 7, 60, 8, mouseX, mouseY)) {
			graphics.setTooltipForNextFrame(font, Component.translatable("gui.ancientwarfare.energy", menu.getEnergy(), (int) AbstractWorksiteBlockEntity.MAX_ENERGY), mouseX, mouseY);
		}
	}
}
