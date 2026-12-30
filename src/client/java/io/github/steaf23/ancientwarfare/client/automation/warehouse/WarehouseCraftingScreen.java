package io.github.steaf23.ancientwarfare.client.automation.warehouse;

import io.github.steaf23.ancientwarfare.client.core.crafting.RecipeButtons;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseCraftingMenu;
import io.github.steaf23.ancientwarfare.client.core.gui.ExtendedScreen;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class WarehouseCraftingScreen extends ExtendedScreen<WarehouseCraftingMenu> {

	private RecipeButtons recipeButtons;

	public WarehouseCraftingScreen(WarehouseCraftingMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 165);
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
		graphics.text(font, playerInventoryTitle, 8, 71, 0xff404040, false);
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		ScreenHelper.extractMenuBackground(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
		ScreenHelper.extractArrow(graphics, leftPos + 106, topPos + 34);
	}
}
