package io.github.steaf23.ancientwarfare.client.core.research;

import io.github.steaf23.ancientwarfare.client.core.gui.components.ActionList;
import io.github.steaf23.ancientwarfare.core.research.PlayerResearch;
import io.github.steaf23.ancientwarfare.core.research.ResearchGoal;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * Chooses what a research station works on. The menu of the station stays open behind it.
 */
public class ResearchQueueScreen extends Screen {

	private static final int LIST_WIDTH = 150;
	private static final int TEXT_COLOR = 0xffffffff;

	private final ResearchStationScreen parent;
	private final ResearchStationMenu menu;
	private ActionList queued;
	private ActionList available;
	private PlayerResearch shown;

	public ResearchQueueScreen(ResearchStationScreen parent, ResearchStationMenu menu) {
		super(Component.translatable("gui.ancientwarfare.research.research_queue"));
		this.parent = parent;
		this.menu = menu;
	}

	@Override
	protected void init() {
		super.init();
		int listHeight = height - 90;
		queued = addRenderableWidget(new ActionList(minecraft, width / 2 - LIST_WIDTH - 5, 46, LIST_WIDTH, listHeight, true));
		available = addRenderableWidget(new ActionList(minecraft, width / 2 + 5, 46, LIST_WIDTH, listHeight, true));
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, _ -> onClose()).bounds(width / 2 - 50, height - 30, 100, 20).build());
		shown = null;
		refresh();
	}

	@Override
	public void tick() {
		super.tick();
		refresh();
	}

	private void refresh() {
		PlayerResearch research = menu.getStatus().research();
		if (shown != null && research.queue().equals(shown.queue()) && research.current().equals(shown.current()) && research.completed().equals(shown.completed())) {
			return;
		}
		shown = research;
		queued.setLines(research.queue().stream().map(id -> line(id, ResearchStationMenu.DEQUEUE)).toList());

		boolean hasResearcher = menu.getStatus().researcher().isPresent();
		List<Identifier> learnable = ResearchGui.sortedGoals().stream().filter(id -> hasResearcher && research.canQueue(id, ResearchGui.goals())).toList();
		available.setLines(learnable.stream().map(id -> line(id, ResearchStationMenu.ENQUEUE)).toList());
	}

	private ActionList.Line line(Identifier goal, String action) {
		return new ActionList.Line(ResearchGoal.name(goal), TEXT_COLOR, true, () -> menu.sendDataToServer(action, goal));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		Component current = menu.getStatus().research().current().map(ResearchGoal::name).orElse(Component.translatable("gui.ancientwarfare.research.no_research"));
		graphics.centeredText(font, Component.translatable("gui.ancientwarfare.research.current_goal", current), width / 2, 12, TEXT_COLOR);
		graphics.text(font, Component.translatable("gui.ancientwarfare.research.queued_research"), queued.getX() + 2, 32, TEXT_COLOR);
		graphics.text(font, Component.translatable("gui.ancientwarfare.research.learnable_research"), available.getX() + 2, 32, TEXT_COLOR);
	}

	@Override
	public void onClose() {
		minecraft.setScreenAndShow(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
