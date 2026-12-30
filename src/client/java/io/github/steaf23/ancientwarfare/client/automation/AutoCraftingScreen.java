package io.github.steaf23.ancientwarfare.client.automation;

import io.github.steaf23.ancientwarfare.client.core.crafting.RecipeButtons;
import io.github.steaf23.ancientwarfare.automation.crafting.AutoCraftingMenu;
import io.github.steaf23.ancientwarfare.client.core.gui.ExtendedScreen;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.worksite.core.AbstractWorksiteBlockEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class AutoCraftingScreen extends ExtendedScreen<AutoCraftingMenu> {

	private RecipeButtons recipeButtons;

	public AutoCraftingScreen(AutoCraftingMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 240);
	}

	@Override
	protected void init() {
		super.init();
		recipeButtons = new RecipeButtons(menu, leftPos + 129, topPos + 19, menu::getRecipeCount, menu::getRecipeIndex, this::addRenderableWidget);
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
		graphics.text(font, title, titleLabelX, titleLabelY, 0xff404040, false);
		graphics.text(font, Component.translatable("gui.ancientwarfare.auto_crafting.ingredients"), 8, 71, 0xff404040, false);
		graphics.text(font, Component.translatable("gui.ancientwarfare.worksite.section.output"), 8, 119, 0xff404040, false);
		graphics.text(font, playerInventoryTitle, 8, 149, 0xff404040, false);
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		ScreenHelper.extractMenuBackground(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
		ScreenHelper.extractArrow(graphics, leftPos + 106, topPos + 41);
		ScreenHelper.extractEnergyBar(graphics, leftPos + 110, topPos + 60, 58, 8, menu.getEnergy() / AbstractWorksiteBlockEntity.MAX_ENERGY);
	}

	@Override
	public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		super.extractRenderState(graphics, mouseX, mouseY, deltaTicks);
		if (isHovering(110, 60, 58, 8, mouseX, mouseY)) {
			graphics.setTooltipForNextFrame(font, Component.translatable("gui.ancientwarfare.energy", menu.getEnergy(), (int) AbstractWorksiteBlockEntity.MAX_ENERGY), mouseX, mouseY);
		}
	}
}
