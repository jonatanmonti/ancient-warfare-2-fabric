package io.github.steaf23.ancientwarfare.client.npc.gui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Shows an amount of an item, that can be clicked with both mouse buttons.
 */
public class ItemWidget extends AbstractWidget {

	public static final int SIZE = 18;

	@FunctionalInterface
	public interface OnClick {
		/** @param change 1 for the left button and -1 for the right one, or ten times as much with shift */
		void click(int change);
	}

	private final ItemStack stack;
	private final int count;
	private final @Nullable OnClick onClick;

	public ItemWidget(int x, int y, ItemStack stack, int count, @Nullable OnClick onClick) {
		super(x, y, SIZE, SIZE, stack.getHoverName());
		this.stack = stack;
		this.count = count;
		this.onClick = onClick;
		this.active = onClick != null;
	}

	@Override
	protected boolean isValidClickButton(MouseButtonInfo info) {
		return info.button() == InputConstants.MOUSE_BUTTON_LEFT || info.button() == InputConstants.MOUSE_BUTTON_RIGHT;
	}

	@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		if (onClick != null) {
			onClick.click((event.button() == InputConstants.MOUSE_BUTTON_LEFT ? 1 : -1) * (event.hasShiftDown() ? 10 : 1));
		}
	}

	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		graphics.blitSprite(GuiPipeline.TEXTURED, ScreenHelper.SLOT, getX(), getY(), SIZE, SIZE);
		if (stack.isEmpty()) {
			return;
		}
		Font font = Minecraft.getInstance().font;
		graphics.fakeItem(stack, getX() + 1, getY() + 1);
		graphics.itemDecorations(font, stack, getX() + 1, getY() + 1, count == 1 ? "" : String.valueOf(count));
		if (isMouseOver(mouseX, mouseY) || (mouseX >= getX() && mouseY >= getY() && mouseX < getRight() && mouseY < getBottom())) {
			graphics.fill(getX() + 1, getY() + 1, getX() + 17, getY() + 17, 0x40ffffff);
			graphics.setTooltipForNextFrame(font, stack, mouseX, mouseY);
		}
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
