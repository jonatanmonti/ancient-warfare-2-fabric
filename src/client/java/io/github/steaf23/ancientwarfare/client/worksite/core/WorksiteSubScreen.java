package io.github.steaf23.ancientwarfare.client.worksite.core;

import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.client.core.gui.components.SubScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.NotNull;

/**
 * A screen on top of the screen of a menu that stays open.
 */
public abstract class WorksiteSubScreen<Menu extends AbstractContainerMenu> extends SubScreen {

	private final Screen parent;
	protected final Menu menu;
	private final int width;
	private final int height;
	protected int left;
	protected int top;

	protected WorksiteSubScreen(Screen parent, Menu menu, Component title, int width, int height) {
		super(title);
		this.parent = parent;
		this.menu = menu;
		this.width = width;
		this.height = height;
	}

	@Override
	protected void init() {
		super.init();
		left = (super.width - width) / 2;
		top = (super.height - height) / 2;
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, _ -> onClose()).bounds(left + width - 61, top + height - 19, 54, 14).build());
	}

	protected void clickMenuButton(int id) {
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
	}

	@Override
	public void tick() {
		super.tick();
		// The server closed the menu.
		if (minecraft.player == null || minecraft.player.containerMenu != menu) {
			minecraft.setScreenAndShow(null);
		}
	}

	@Override
	public void onClose() {
		minecraft.setScreenAndShow(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ScreenHelper.GUI_BACKGROUND, left, top, width, height);
		graphics.text(font, title, left + 8, top + 7, WorksiteScreen.LABEL_COLOR, false);
	}
}
