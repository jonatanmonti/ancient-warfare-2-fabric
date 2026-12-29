package io.github.steaf23.ancientwarfare.client.npc.gui;

import io.github.steaf23.ancientwarfare.client.core.gui.ExtendedScreen;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.npc.menu.TownHallContainerMenu;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class TownHallScreen extends ExtendedScreen<TownHallContainerMenu> {

	private static final int MAX_DEATHS = 8;
	public static final Identifier MENU = AncientWarfare.id("textures/gui/town_hall.png");

	public TownHallScreen(TownHallContainerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);

		this.inventoryLabelY = imageHeight - 93;
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, MENU, leftPos, topPos, 0, 0, 256, 256, 256, 256);
	}

	@Override
	protected void init() {
		super.init();
		if (!menu.getDeaths().isEmpty()) {
			addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.town_hall.clear_deaths"), button -> {
				menu.clearDeaths();
				button.visible = false;
			}).bounds(leftPos + imageWidth + 8, topPos + 22 + 12 * MAX_DEATHS, 80, 16).build());
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		List<Component> deaths = menu.getDeaths();
		if (deaths.isEmpty()) {
			return;
		}
		int x = leftPos + imageWidth + 8;
		int textWidth = width - x - 4;
		graphics.text(font, Component.translatable("gui.ancientwarfare.town_hall.deaths", deaths.size()), x, topPos + 6, 0xffffffff, true);
		for (int i = 0; i < Math.min(MAX_DEATHS, deaths.size()); i++) {
			int y = topPos + 20 + 12 * i;
			graphics.text(font, font.plainSubstrByWidth(deaths.get(i).getString(), textWidth), x, y, 0xffc0c0c0, true);
			if (mouseX >= x && mouseY >= y && mouseY < y + 12) {
				graphics.setTooltipForNextFrame(deaths.get(i), mouseX, mouseY);
			}
		}
	}

	@Override
	public void updateFromHandler() {

	}
}
