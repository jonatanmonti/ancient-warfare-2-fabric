package io.github.steaf23.ancientwarfare.client.worksite.core;

import io.github.steaf23.ancientwarfare.worksite.core.SidedSections;
import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedWorksiteBlockEntity.MachineSide;
import io.github.steaf23.ancientwarfare.worksite.menu.WorksiteMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Picks which inventory pipes and hoppers reach from every side.
 */
public class WorksiteSidesScreen extends WorksiteSubScreen<ExtendedContainerMenu> {

	private static final int ROW_HEIGHT = 16;

	private final SidedSections block;
	private final Map<MachineSide, Button> buttons = new EnumMap<>(MachineSide.class);

	public WorksiteSidesScreen(Screen parent, ExtendedContainerMenu menu, SidedSections block) {
		super(parent, menu, Component.translatable("gui.ancientwarfare.worksite.sides"), 200, 22 + MachineSide.values().length * ROW_HEIGHT + 24);
		this.block = block;
	}

	@Override
	protected void init() {
		super.init();
		for (MachineSide side : MachineSide.values()) {
			buttons.put(side, addRenderableWidget(Button.builder(Component.empty(), _ -> clickMenuButton(WorksiteMenu.BUTTON_SIDE + side.ordinal()))
					.bounds(left + 120, rowY(side), 72, 14).build()));
		}
		updateButtons();
	}

	private int rowY(MachineSide side) {
		return top + 20 + side.ordinal() * ROW_HEIGHT;
	}

	@Override
	public void tick() {
		super.tick();
		updateButtons();
	}

	private void updateButtons() {
		buttons.forEach((side, button) -> {
			int section = block.getSection(side);
			String name = section == SidedSections.NO_SECTION ? "none" : block.getSectionNames().get(section);
			button.setMessage(Component.translatable("gui.ancientwarfare.worksite.section." + name));
		});
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		super.drawBackground(graphics, mouseX, mouseY, deltaTicks);
		for (MachineSide side : MachineSide.values()) {
			graphics.text(font, Component.translatable("gui.ancientwarfare.side." + side.name().toLowerCase(Locale.ROOT)), left + 8, rowY(side) + 3, WorksiteScreen.LABEL_COLOR, false);
			graphics.text(font, Component.translatable("gui.ancientwarfare.direction." + side.toDirection(block.getFront()).getName()), left + 64, rowY(side) + 3, WorksiteScreen.LABEL_COLOR, false);
		}
	}
}
