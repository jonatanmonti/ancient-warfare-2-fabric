package io.github.steaf23.ancientwarfare.client.npc.gui;

import io.github.steaf23.ancientwarfare.client.core.gui.components.ActionList;
import io.github.steaf23.ancientwarfare.client.structure.editor.EditorScreen;
import io.github.steaf23.ancientwarfare.npc.menu.TownHallContainerMenu;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** All npcs of a town that died. */
public class DeathListScreen extends EditorScreen {
	private static final int WIDTH = 300;
	private static final int HEIGHT = 200;

	private final TownHallContainerMenu menu;
	private final Screen parent;

	public DeathListScreen(TownHallContainerMenu menu, Screen parent) {
		super(text("town_hall.death_list"), WIDTH, HEIGHT);
		this.menu = menu;
		this.parent = parent;
	}

	@Override
	protected void build() {
		ActionList list = addRenderableWidget(new ActionList(minecraft, left + 8, top + 20, WIDTH - 16, HEIGHT - 46, true));
		List<ActionList.Line> lines = new ArrayList<>();
		for (TownHallContainerMenu.DeathNotice death : menu.getDeaths()) {
			addLine(lines, Component.translatable("gui.ancientwarfare.town_hall.death.name", death.name(), death.type()), 0xffffffff);
			addLine(lines, death.message(), 0xffc0c0c0);
			addLine(lines, Component.translatable("gui.ancientwarfare.town_hall.death.position", death.pos().getX(), death.pos().getY(), death.pos().getZ()), 0xffc0c0c0);
			addLine(lines, text("town_hall.death." + (death.isResurrected() ? "resurrected" : "can_be_resurrected")), death.isResurrected() ? 0xff80ff80 : 0xffffff80);
			addLine(lines, Component.empty(), 0);
		}
		list.setLines(lines);
		button(text("town_hall.clear_deaths"), left + 8, top + HEIGHT - 22, 80, () -> {
			menu.clearDeaths();
			rebuildWidgets();
		});
		button(CommonComponents.GUI_DONE, left + WIDTH - 68, top + HEIGHT - 22, 60, this::onClose);
	}

	/** What doesn't fit goes on in the next line. */
	private void addLine(List<ActionList.Line> lines, Component text, int color) {
		String rest = text.getString();
		do {
			String part = font.plainSubstrByWidth(rest, WIDTH - 36);
			lines.add(new ActionList.Line(Component.literal(part), color, true, () -> {}));
			rest = rest.substring(part.length());
		} while (!rest.isEmpty());
	}

	@Override
	public void onClose() {
		minecraft.setScreenAndShow(parent);
	}
}
