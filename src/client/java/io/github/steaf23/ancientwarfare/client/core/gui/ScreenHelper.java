package io.github.steaf23.ancientwarfare.client.core.gui;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
//? if <=1.21.11
//import net.minecraft.client.gui.render.state.GuiTextRenderState;

public class ScreenHelper {

	public static final Style INVENTORY_STYLE = Style.EMPTY.withColor(0xff404040).withShadowColor(0);

	public static final Identifier GUI_BACKGROUND = AncientWarfare.id("inventory_background");
	public static final Identifier INNER_GUI_BACKGROUND = AncientWarfare.id("inner_inventory_background");
	public static final Identifier SLOT = Identifier.withDefaultNamespace("container/slot");
	public static final Identifier SCROLLABLE_BACKGROUND = AncientWarfare.id("scrollable_background");


	/** Draws a background with all the slots of the menu, for menus that don't have a texture of their own. */
	public static void extractMenuBackground(GuiGraphicsExtractor graphics, AbstractContainerMenu menu, int x, int y, int width, int height) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, GUI_BACKGROUND, x, y, width, height);
		for (Slot slot : menu.slots) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, x + slot.x - 1, y + slot.y - 1, 18, 18);
		}
	}

	public static void extractPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, GUI_BACKGROUND, x, y, width, height);
	}

	public static void extractEnergyBar(GuiGraphicsExtractor graphics, int x, int y, int width, int height, double filled) {
		graphics.fill(x, y, x + width, y + height, 0xff373737);
		graphics.fill(x + 1, y + 1, x + 1 + (int) Math.round((width - 2) * Math.clamp(filled, 0, 1)), y + height - 1, 0xffc83c28);
	}

	/** An arrow to the right, from ingredients to a result. The position is the start of its middle. */
	public static void extractArrow(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.fill(x, y - 1, x + 14, y + 1, 0xff8b8b8b);
		for (int i = 0; i < 6; i++) {
			graphics.fill(x + 14 + i, y - 6 + i, x + 15 + i, y + 6 - i, 0xff8b8b8b);
		}
	}

	public static void extractInventoryBackground(GuiGraphicsExtractor graphics, Layout layout) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, GUI_BACKGROUND, layout.getX() - 4, layout.getY() - 4, layout.getWidth() + 8, layout.getHeight() + 8);
	}

	public static void extractScrollAreaBackground(GuiGraphicsExtractor graphics, Layout layout) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SCROLLABLE_BACKGROUND, layout.getX(), layout.getY() - 1, layout.getWidth() + 1, layout.getHeight() + 2);
	}

	public static void extractInnerInventoryBackground(GuiGraphicsExtractor graphics, Layout layout) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, INNER_GUI_BACKGROUND, layout.getX() - 3, layout.getY() - 3, layout.getWidth() + 6, layout.getHeight() + 6);
	}

	public static void blitPartLayoutCenter(GuiGraphicsExtractor graphics, SpritePart sprite, Layout layout) {
		int layoutCenterX = layout.getX() + layout.getWidth() / 2;
		int layoutCenterY = layout.getY() + layout.getHeight() / 2;
		sprite.blit(graphics, layoutCenterX - sprite.width() / 2, layoutCenterY - sprite.height() / 2);
	}

	public static void centerLayout(Layout layout, int screenWidth, int screenHeight) {
		layout.setX(screenWidth / 2 - layout.getWidth() / 2);
		layout.setY(screenHeight / 2 - layout.getHeight() / 2);
	}

	public static void drawText(Font font, GuiGraphicsExtractor graphics, Component text, int xStart, int yStart, int color, boolean dropShadow) {
		//? if <=1.21.11 {
		/*graphics.guiRenderState.submitText(new GuiTextRenderState(
				font,
				text.getVisualOrderText(),
				new Matrix3x2f(graphics.pose()),
				xStart, yStart,
				color,
				0, dropShadow,
				false,
				graphics.scissorStack.peek()));
		*///?} else
		graphics.text(font, text, xStart, yStart, color, dropShadow);
	}

	public static Component inventoryText(Component text) {
		return text.copy().withStyle(INVENTORY_STYLE);
	}

	public static Component inventoryText(String text) {
		return Component.literal(text).withStyle(INVENTORY_STYLE);
	}
}
