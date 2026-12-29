package io.github.steaf23.ancientwarfare.client.core.research;

import io.github.steaf23.ancientwarfare.client.core.gui.SpritePart;
import io.github.steaf23.ancientwarfare.client.core.gui.components.ActionList;
import io.github.steaf23.ancientwarfare.client.core.research.manual.Manual;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.research.PlayerResearch;
import io.github.steaf23.ancientwarfare.core.research.ResearchBookPayload;
import io.github.steaf23.ancientwarfare.core.research.ResearchGoal;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The research book: every goal on the left page, and the details of the selected one on the right page.
 */
public class ResearchScreen extends Screen {

	private static final int PAGE_WIDTH = 168;
	private static final int PAGE_HEIGHT = 200;
	private static final int TEXT_COLOR = 0xff000000;
	private static final int KNOWN_COLOR = 0xff1e6b1e;
	private static final int BUSY_COLOR = 0xff8a5a00;
	private static final int UNKNOWN_COLOR = 0xff6a6a6a;

	private final ResearchBookPayload contents;
	private final @Nullable Screen parent;
	private @Nullable Identifier selected;

	public ResearchScreen(ResearchBookPayload contents, @Nullable Screen parent) {
		super(Component.translatable(AWItems.RESEARCH_BOOK.getDescriptionId()));
		this.contents = contents;
		this.parent = parent;
	}

	@Override
	protected void init() {
		super.init();
		ActionList list = new ActionList(minecraft, leftPage(), top() + 26, PAGE_WIDTH, PAGE_HEIGHT - 26, false);
		List<ActionList.Line> lines = new ArrayList<>();
		for (Identifier id : ResearchGui.sortedGoals()) {
			lines.add(new ActionList.Line(ResearchGoal.name(id), color(id), false, () -> selected = id));
		}
		list.setLines(lines);
		addRenderableWidget(list);
	}

	private int leftPage() {
		return width / 2 - 15 - PAGE_WIDTH;
	}

	private int rightPage() {
		return width / 2 + 15;
	}

	private int top() {
		return height / 2 - PAGE_HEIGHT / 2;
	}

	private int color(Identifier goal) {
		PlayerResearch research = contents.research();
		if (research.hasCompleted(goal)) {
			return KNOWN_COLOR;
		}
		return isBusyWith(goal) ? BUSY_COLOR : UNKNOWN_COLOR;
	}

	private boolean isBusyWith(Identifier goal) {
		PlayerResearch research = contents.research();
		return research.queue().contains(goal) || research.current().filter(goal::equals).isPresent();
	}

	private String status(Identifier goal) {
		if (contents.research().hasCompleted(goal)) {
			return "known";
		}
		return isBusyWith(goal) ? "in_queue" : "unknown";
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);

		SpritePart book = Manual.SPRITE.part("book");
		book.blit(graphics, width / 2 - book.width() / 2, height / 2 - book.height() / 2);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);

		int y = top();
		graphics.text(font, Component.translatable("gui.ancientwarfare.research.researcher", contents.researcher().name()), leftPage(), y, TEXT_COLOR, false);
		graphics.text(font, Component.translatable("gui.ancientwarfare.research.known_count", contents.research().completed().size(), ResearchGui.goals().size()), leftPage(), y + 12, TEXT_COLOR, false);

		ResearchGoal goal = selected == null ? null : ResearchGui.goals().getValue(selected);
		int x = rightPage();
		if (goal == null) {
			graphics.textWithWordWrap(font, Component.translatable("gui.ancientwarfare.research.select"), x, y, PAGE_WIDTH, TEXT_COLOR, false);
			return;
		}
		graphics.text(font, ResearchGoal.name(selected).copy().withStyle(style -> style.withBold(true)), x, y, TEXT_COLOR, false);
		graphics.text(font, Component.translatable("gui.ancientwarfare.research." + status(selected)), x, y + 14, color(selected), false);
		graphics.text(font, Component.translatable("gui.ancientwarfare.research.time", goal.time() / 20), x, y + 28, TEXT_COLOR, false);

		y += 46;
		if (!goal.dependencies().isEmpty()) {
			graphics.text(font, Component.translatable("gui.ancientwarfare.research.research_needed"), x, y, TEXT_COLOR, false);
			for (Identifier dependency : goal.dependencies()) {
				y += 12;
				graphics.text(font, ResearchGoal.name(dependency), x + 8, y, color(dependency), false);
			}
			y += 18;
		}
		graphics.text(font, Component.translatable("gui.ancientwarfare.research.resources_needed"), x, y, TEXT_COLOR, false);
		ResearchGui.extractResources(graphics, font, goal.resources(), x + 8, y + 14, mouseX, mouseY);
	}

	@Override
	public void onClose() {
		if (parent != null) {
			minecraft.setScreenAndShow(parent);
		} else {
			super.onClose();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (super.keyPressed(event)) {
			return true;
		}

		if (this.minecraft.options.keyInventory.matches(event)) {
			this.onClose();
			return true;
		}
		return false;
	}
}
