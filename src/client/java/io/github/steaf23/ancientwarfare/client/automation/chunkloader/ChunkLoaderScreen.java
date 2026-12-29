package io.github.steaf23.ancientwarfare.client.automation.chunkloader;

import io.github.steaf23.ancientwarfare.automation.chunkloader.ChunkLoaderMenu;
import io.github.steaf23.ancientwarfare.client.core.gui.ExtendedScreen;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.NotNull;

public class ChunkLoaderScreen extends ExtendedScreen<ChunkLoaderMenu> {

	private static final int CELL = 16;
	private static final int MAP_X = 16;
	private static final int MAP_Y = 42;
	private static final int LOADED_COLOR = 0xff4c8c3c;
	private static final int CENTER_COLOR = 0xffc08030;
	private static final int OTHER_COLOR = 0xff8b8b8b;
	private static final int TEXT_COLOR = 0xff404040;

	public ChunkLoaderScreen(ChunkLoaderMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, MAP_Y + ChunkLoaderMenu.MAP_SIZE * CELL + 10);
	}

	@Override
	public void updateFromHandler() {
	}

	private int getCellAt(double x, double y) {
		int size = ChunkLoaderMenu.MAP_SIZE * CELL;
		double mapX = x - leftPos - MAP_X;
		double mapY = y - topPos - MAP_Y;
		return mapX < 0 || mapY < 0 || mapX >= size || mapY >= size ? -1 : (int) mapY / CELL * ChunkLoaderMenu.MAP_SIZE + (int) mapX / CELL;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int cell = getCellAt(event.x(), event.y());
		if (cell >= 0) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, cell);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		graphics.text(font, title, 8, 6, TEXT_COLOR, false);
		int y = 19;
		for (var line : font.split(Component.translatable("gui.ancientwarfare.chunk_loader.help"), imageWidth - 16)) {
			graphics.text(font, line, 8, y, TEXT_COLOR, false);
			y += font.lineHeight + 1;
		}
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		ScreenHelper.extractMenuBackground(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
		int x = leftPos + MAP_X;
		int y = topPos + MAP_Y;
		int size = ChunkLoaderMenu.MAP_SIZE * CELL;
		graphics.fill(x - 1, y - 1, x + size, y + size, 0xff373737);
		for (int row = 0; row < ChunkLoaderMenu.MAP_SIZE; row++) {
			for (int column = 0; column < ChunkLoaderMenu.MAP_SIZE; column++) {
				int color = menu.isCenter(column, row) ? CENTER_COLOR : menu.isLoaded(column, row) ? LOADED_COLOR : OTHER_COLOR;
				graphics.fill(x + column * CELL, y + row * CELL, x + column * CELL + CELL - 1, y + row * CELL + CELL - 1, color);
			}
		}
	}

	@Override
	public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		super.extractRenderState(graphics, mouseX, mouseY, deltaTicks);
		int cell = getCellAt(mouseX, mouseY);
		if (cell >= 0) {
			ChunkPos chunk = menu.getChunk(cell % ChunkLoaderMenu.MAP_SIZE, cell / ChunkLoaderMenu.MAP_SIZE);
			graphics.setTooltipForNextFrame(font, Component.literal(chunk.x() + ", " + chunk.z()), mouseX, mouseY);
		}
	}
}
