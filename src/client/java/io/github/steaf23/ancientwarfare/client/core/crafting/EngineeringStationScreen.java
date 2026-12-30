package io.github.steaf23.ancientwarfare.client.core.crafting;

import io.github.steaf23.ancientwarfare.client.core.gui.ExtendedScreen;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.core.crafting.EngineeringStationMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class EngineeringStationScreen extends ExtendedScreen<EngineeringStationMenu> {

	private RecipeButtons recipeButtons;

	public EngineeringStationScreen(EngineeringStationMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 192);
	}

	@Override
	protected void init() {
		super.init();
		recipeButtons = new RecipeButtons(menu, leftPos + 129, topPos + 47, menu::getRecipeCount, menu::getRecipeIndex, this::addRenderableWidget);
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		recipeButtons.update();
	}

	@Override
	public void updateFromHandler() {
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		// The slots fill the whole screen, there is no room for labels.
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		ScreenHelper.extractMenuBackground(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
		ScreenHelper.extractArrow(graphics, leftPos + 106, topPos + 34);
	}
}
