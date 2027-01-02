package io.github.steaf23.ancientwarfare.client.npc.gui;

import io.github.steaf23.ancientwarfare.npc.block.entity.TownHallBlockEntity;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.components.EditBox;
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

	private static final int CONTROL_WIDTH = 106;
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
		int x = leftPos + imageWidth + 8;
		EditBox name = new EditBox(font, x, topPos + 16, CONTROL_WIDTH, 16, Component.translatable("gui.ancientwarfare.town_hall.name"));
		name.setMaxLength(TownHallBlockEntity.MAX_NAME_LENGTH);
		name.setValue(menu.getTownName());
		name.setResponder(menu::setTownName);
		addRenderableWidget(name);
		EditBox range = new EditBox(font, x, topPos + 48, CONTROL_WIDTH, 16, Component.translatable("gui.ancientwarfare.town_hall.range"));
		range.setMaxLength(4);
		range.setValue(Integer.toString(menu.getRange()));
		range.setResponder(value -> {
			if (value.matches("\\d+")) {
				menu.setRange(Integer.parseInt(value));
			}
		});
		addRenderableWidget(range);
		addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.town_hall.deaths", menu.getDeaths().size()), _ -> minecraft.setScreenAndShow(new DeathListScreen(menu, this)))
				.bounds(x, topPos + 72, CONTROL_WIDTH, 16).build());
	}

	/** Otherwise writing the name closes the screen. */
	@Override
	public boolean keyPressed(KeyEvent event) {
		if (getFocused() instanceof EditBox box && box.isFocused() && minecraft.options.keyInventory.matches(event)) {
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		int x = leftPos + imageWidth + 8;
		graphics.text(font, Component.translatable("gui.ancientwarfare.town_hall.name"), x, topPos + 5, 0xffffffff, true);
		graphics.text(font, Component.translatable("gui.ancientwarfare.town_hall.range"), x, topPos + 37, 0xffffffff, true);
	}

	@Override
	public void updateFromHandler() {

	}
}
