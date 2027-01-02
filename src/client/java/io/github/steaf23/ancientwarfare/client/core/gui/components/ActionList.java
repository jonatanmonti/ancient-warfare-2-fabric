package io.github.steaf23.ancientwarfare.client.core.gui.components;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * A list of lines that do something when they are clicked.
 */
public class ActionList extends ObjectSelectionList<ActionList.Line> {

	private final boolean drawBackground;

	public ActionList(Minecraft minecraft, int x, int y, int width, int height, boolean drawBackground) {
		super(minecraft, width, height, y, 14);
		this.drawBackground = drawBackground;
		setX(x);
	}

	public void setLines(List<Line> lines) {
		double scroll = scrollAmount();
		replaceEntries(lines);
		setScrollAmount(scroll);
	}

	@Override
	public int getRowWidth() {
		return getWidth() - 14;
	}

	@Override
	public int getRowLeft() {
		return getX() + 2;
	}

	@Override
	protected int scrollBarX() {
		return getRight() - 6;
	}

	@Override
	protected void extractListBackground(GuiGraphicsExtractor graphics) {
		if (drawBackground) {
			super.extractListBackground(graphics);
		}
	}

	@Override
	protected void extractListSeparators(GuiGraphicsExtractor graphics) {
		if (drawBackground) {
			super.extractListSeparators(graphics);
		}
	}

	public static class Line extends ObjectSelectionList.Entry<Line> {

		private final Component text;
		private final int color;
		private final boolean shadow;
		private final Runnable action;

		public Line(Component text, int color, boolean shadow, Runnable action) {
			this.text = text;
			this.color = color;
			this.shadow = shadow;
			this.action = action;
		}

		@Override
		public Component getNarration() {
			return text;
		}

		@Override
		public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
			action.run();
			return true;
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float deltaTicks) {
			Font font = Minecraft.getInstance().font;
			boolean cut = font.width(text) > getContentWidth();
			Component shown = cut ? Component.literal(font.plainSubstrByWidth(text.getString(), getContentWidth() - font.width("\u2026")) + "\u2026") : text;
			graphics.text(font, hovered ? shown.copy().withStyle(style -> style.withUnderlined(true)) : shown, getContentX(), getContentY(), color, shadow);
			if (cut && hovered) {
				graphics.setTooltipForNextFrame(text, getContentX(), getContentY());
			}
		}
	}
}
