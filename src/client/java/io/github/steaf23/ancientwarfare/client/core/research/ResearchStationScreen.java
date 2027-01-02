package io.github.steaf23.ancientwarfare.client.core.research;

import io.github.steaf23.ancientwarfare.client.core.gui.ExtendedScreen;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.core.research.PlayerResearch;
import io.github.steaf23.ancientwarfare.core.research.ResearchBookPayload;
import io.github.steaf23.ancientwarfare.core.research.ResearchGoal;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationBlockEntity;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationMenu;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationPayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class ResearchStationScreen extends ExtendedScreen<ResearchStationMenu> {

	private static final int LABEL_COLOR = 0xff404040;
	private static final int BAR_X = 70;
	private static final int BAR_Y = 56;
	private static final int BAR_WIDTH = 100;
	private static final int BAR_HEIGHT = 10;

	private Button bookButton;
	private Button adjacentButton;
	private Button directionButton;
	private Button sideButton;

	public ResearchStationScreen(ResearchStationMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 178, 240);
	}

	@Override
	protected void init() {
		super.init();
		bookButton = addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.research.info"), _ -> openBook())
				.bounds(leftPos + 28, topPos + 23, 34, 14).build());
		addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.research.research_queue"), _ -> minecraft.setScreenAndShow(new ResearchQueueScreen(this, menu)))
				.bounds(leftPos + 64, topPos + 23, 106, 14).build());
		adjacentButton = addSettingButton(ResearchStationMenu.BUTTON_USE_ADJACENT, 8, 70, "use_adjacent_inventory");
		directionButton = addSettingButton(ResearchStationMenu.BUTTON_DIRECTION, 80, 44, "inventory_direction");
		sideButton = addSettingButton(ResearchStationMenu.BUTTON_SIDE, 126, 44, "inventory_side");
		updateButtons();
	}

	private Button addSettingButton(int id, int x, int width, String tooltip) {
		return addRenderableWidget(Button.builder(Component.empty(), _ -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
				.bounds(leftPos + x, topPos + 70, width, 14)
				.tooltip(Tooltip.create(Component.translatable("gui.ancientwarfare.research." + tooltip)))
				.build());
	}

	private void openBook() {
		menu.getStatus().researcher().ifPresent(researcher ->
				minecraft.setScreenAndShow(new ResearchScreen(new ResearchBookPayload(researcher, menu.getStatus().research()), this)));
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		updateButtons();
	}

	private void updateButtons() {
		ResearchStationPayload.Status status = menu.getStatus();
		bookButton.active = status.researcher().isPresent();
		adjacentButton.setMessage(Component.translatable("gui.ancientwarfare.research.adjacent", status.useAdjacentInventory() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF));
		directionButton.setMessage(directionName(status.inventoryDirection()));
		directionButton.active = status.useAdjacentInventory();
		sideButton.setMessage(directionName(status.inventorySide()));
		sideButton.active = status.useAdjacentInventory();
	}

	private static Component directionName(Direction direction) {
		return Component.translatable("gui.ancientwarfare.direction." + direction.getName());
	}

	@Override
	public void updateFromHandler() {
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		ResearchStationPayload.Status status = menu.getStatus();
		Component researcher = status.researcher().<Component>map(r -> Component.literal(r.name())).orElse(Component.translatable("gui.ancientwarfare.research.no_researcher"));
		label(graphics, researcher, 8, 8);

		PlayerResearch research = status.research();
		Component goal = research.current().or(() -> research.queue().stream().findFirst())
				.map(ResearchGoal::name).orElse(Component.translatable("gui.ancientwarfare.research.no_research"));
		label(graphics, Component.translatable("gui.ancientwarfare.research.current_goal", goal), 8, 44);
		label(graphics, Component.translatable("gui.ancientwarfare.research.progress"), 8, 57);
		label(graphics, Component.translatable("gui.ancientwarfare.research.input"), 26, 88);
		label(graphics, Component.translatable("gui.ancientwarfare.research.needed"), 98, 88);
	}

	private void label(GuiGraphicsExtractor graphics, Component text, int x, int y) {
		graphics.text(font, text, x, y, LABEL_COLOR, false);
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		ScreenHelper.extractMenuBackground(graphics, menu, leftPos, topPos, imageWidth, imageHeight);

		int x = leftPos + BAR_X;
		int y = topPos + BAR_Y;
		graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xff373737);
		graphics.fill(x + 1, y + 1, x + 1 + Math.round((BAR_WIDTH - 2) * progress()), y + BAR_HEIGHT - 1, 0xff4caf50);
	}

	private float progress() {
		PlayerResearch research = menu.getStatus().research();
		ResearchGoal goal = research.current().map(id -> ResearchGui.goals().getValue(id)).orElse(null);
		return goal == null ? 0 : Math.min(1, research.progress() / (float) goal.time());
	}

	@Override
	public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		super.extractRenderState(graphics, mouseX, mouseY, deltaTicks);

		ResearchStationPayload.Status status = menu.getStatus();
		if (status.research().current().isEmpty() && !status.research().queue().isEmpty()) {
			Identifier next = status.research().queue().getFirst();
			ResearchGoal goal = ResearchGui.goals().getValue(next);
			if (goal != null) {
				ResearchGui.extractResources(graphics, font, goal.resources(), leftPos + 98, topPos + 98, mouseX, mouseY);
			}
		}
		if (isHovering(BAR_X, BAR_Y, BAR_WIDTH, BAR_HEIGHT, mouseX, mouseY)) {
			graphics.setTooltipForNextFrame(font, Component.translatable("gui.ancientwarfare.research.energy", status.energy(), ResearchStationBlockEntity.MAX_ENERGY), mouseX, mouseY);
		}
	}
}
