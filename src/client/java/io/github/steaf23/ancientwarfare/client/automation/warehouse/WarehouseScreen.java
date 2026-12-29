package io.github.steaf23.ancientwarfare.client.automation.warehouse;

import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseMenu;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.client.worksite.core.WorksiteBoundsScreen;
import io.github.steaf23.ancientwarfare.worksite.core.AbstractWorksiteBlockEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class WarehouseScreen extends StoredItemsScreen<WarehouseMenu> {

	private Button typeButton;
	private Button orderButton;
	private WarehouseBlockEntity.SortType shownType;
	private boolean shownOrder;

	public WarehouseScreen(WarehouseMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 225);
	}

	@Override
	protected void init() {
		super.init();
		typeButton = addRenderableWidget(Button.builder(Component.empty(), _ -> click(WarehouseMenu.BUTTON_SORT_TYPE)).bounds(leftPos + 82, topPos + 17, 54, 15)
				.tooltip(Tooltip.create(Component.translatable("gui.ancientwarfare.warehouse.sort_type"))).build());
		orderButton = addRenderableWidget(Button.builder(Component.empty(), _ -> click(WarehouseMenu.BUTTON_SORT_ORDER)).bounds(leftPos + 137, topPos + 17, 15, 15)
				.tooltip(Tooltip.create(Component.translatable("gui.ancientwarfare.warehouse.sort_order"))).build());
		addRenderableWidget(Button.builder(Component.literal("#"), _ -> minecraft.setScreenAndShow(new WorksiteBoundsScreen(this, menu, menu.getWarehouse()))).bounds(leftPos + 153, topPos + 17, 17, 15)
				.tooltip(Tooltip.create(Component.translatable("gui.ancientwarfare.worksite.bounds"))).build());
		updateButtons();
	}

	private void click(int button) {
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
	}

	private void updateButtons() {
		shownType = menu.getSortType();
		shownOrder = menu.isDescending();
		typeButton.setMessage(Component.translatable("gui.ancientwarfare.warehouse.sort." + shownType.getSerializedName()));
		orderButton.setMessage(Component.literal(shownOrder ? "\u25bc" : "\u25b2"));
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (shownType != menu.getSortType() || shownOrder != menu.isDescending()) {
			updateButtons();
			updateList();
		}
	}

	@Override
	protected int getSearchWidth() {
		return 72;
	}

	@Override
	protected WarehouseBlockEntity.SortType getSortType() {
		return menu.getSortType();
	}

	@Override
	protected boolean isDescending() {
		return menu.isDescending();
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		super.extractLabels(graphics, mouseX, mouseY);
		graphics.text(font, playerInventoryTitle, 8, 131, LABEL_COLOR, false);
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		super.drawBackground(graphics, mouseX, mouseY, deltaTicks);
		ScreenHelper.extractEnergyBar(graphics, leftPos + 110, topPos + 121, 60, 8, menu.getEnergy() / AbstractWorksiteBlockEntity.MAX_ENERGY);
	}

	@Override
	public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		super.extractRenderState(graphics, mouseX, mouseY, deltaTicks);
		if (isHovering(110, 121, 60, 8, mouseX, mouseY)) {
			graphics.setTooltipForNextFrame(font, Component.translatable("gui.ancientwarfare.energy", menu.getEnergy(), (int) AbstractWorksiteBlockEntity.MAX_ENERGY), mouseX, mouseY);
		}
	}
}
