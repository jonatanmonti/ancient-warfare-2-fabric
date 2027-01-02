package io.github.steaf23.ancientwarfare.client.npc.gui;

import io.github.steaf23.ancientwarfare.npc.trade.TradeSetup;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.MutableComponent;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.core.util.CountedItem;
import io.github.steaf23.ancientwarfare.npc.trade.TradeMenu;
import io.github.steaf23.ancientwarfare.npc.trade.TradeOffer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Shows what a trader sells: left what the player gives, right what they get.
 */
public class TradeScreen extends AbstractContainerScreen<TradeMenu> {

	private static final int ROWS = 3;
	private static final int ROW_HEIGHT = 40;
	private static final int ITEMS_PER_LINE = 5;

	private List<TradeOffer> shown = List.of();
	private int page;
	private boolean[] affordable = new boolean[0];

	public TradeScreen(TradeMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 230, 234);
		inventoryLabelX = TradeMenu.INVENTORY_X;
		inventoryLabelY = TradeMenu.INVENTORY_Y - 11;
	}

	@Override
	protected void init() {
		super.init();
		shown = menu.getOffers();
		affordable = getAffordable();
		int pages = Math.max(1, (shown.size() + ROWS - 1) / ROWS);
		page = Math.clamp(page, 0, pages - 1);
		for (int row = 0; row < ROWS && page * ROWS + row < shown.size(); row++) {
			int index = page * ROWS + row;
			TradeOffer offer = shown.get(index);
			int y = topPos + 18 + row * ROW_HEIGHT;
			addItems(offer.trade().input(), leftPos + 8, y);
			addItems(offer.trade().output(), leftPos + 132, y);
			Button button = addRenderableWidget(Button.builder(Component.literal("\u2192"), _ -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, index))
					.bounds(leftPos + 102, y, 26, 18)
					.tooltip(Tooltip.create(describe(offer, affordable[index])))
					.build());
			button.active = offer.available() && affordable[index];
		}
		if (menu.getSetup() >= 0) {
			addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.trade.setup"), _ -> ClientPlayNetworking.send(new TradeSetup.Edit(menu.getSetup(), TradeSetup.Action.OPEN, "", List.of())))
					.bounds(leftPos + TradeMenu.INVENTORY_X + 71, topPos + TradeMenu.INVENTORY_Y - 14, 90, 13).build());
		}
		if (pages > 1) {
			addRenderableWidget(Button.builder(Component.literal("<"), _ -> turnPage(-1)).bounds(leftPos + 188, topPos + 3, 16, 13).build()).active = page > 0;
			addRenderableWidget(Button.builder(Component.literal(">"), _ -> turnPage(1)).bounds(leftPos + 206, topPos + 3, 16, 13).build()).active = page < pages - 1;
		}
	}

	private static Component describe(TradeOffer offer, boolean affordable) {
		MutableComponent text = Component.translatable("gui.ancientwarfare.trade." + (!offer.available() ? "sold_out" : affordable ? "trade" : "too_expensive"));
		if (offer.available() && offer.left() >= 0) {
			text.append("\n").append(Component.translatable("gui.ancientwarfare.trade.left", offer.left()));
		} else if (offer.refillAt() > 0) {
			text.append("\n").append(Component.translatable("gui.ancientwarfare.trade.refills"));
		}
		return text;
	}

	/** How many are left, or how long it takes until there is one again. */
	private String stock(TradeOffer offer) {
		if (offer.available()) {
			return offer.left() < 0 ? "" : "x" + offer.left();
		}
		if (offer.refillAt() <= 0) {
			return "";
		}
		long seconds = Math.max(0, offer.refillAt() - minecraft.level.getGameTime()) / 20;
		return seconds >= 3600 ? "%d:%02d:%02d".formatted(seconds / 3600, seconds / 60 % 60, seconds % 60) : "%d:%02d".formatted(seconds / 60, seconds % 60);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		for (int row = 0; row < ROWS && page * ROWS + row < shown.size(); row++) {
			String text = stock(shown.get(page * ROWS + row));
			graphics.text(font, text, leftPos + 115 - font.width(text) / 2, topPos + 39 + row * ROW_HEIGHT, 0xff404040, false);
		}
		if (shown.isEmpty()) {
			graphics.text(font, Component.translatable("gui.ancientwarfare.trade.none"), leftPos + 8, topPos + 24, 0xff404040, false);
		}
	}

	private void turnPage(int direction) {
		page += direction;
		rebuildWidgets();
	}

	private void addItems(List<CountedItem> items, int x, int y) {
		for (int i = 0; i < items.size(); i++) {
			addRenderableWidget(new ItemWidget(x + i % ITEMS_PER_LINE * ItemWidget.SIZE, y + i / ITEMS_PER_LINE * ItemWidget.SIZE, items.get(i).stack(), items.get(i).count(), null));
		}
	}

	private boolean[] getAffordable() {
		boolean[] result = new boolean[menu.getOffers().size()];
		List<ItemStack> inventory = minecraft.player.getInventory().getNonEquipmentItems();
		for (int i = 0; i < result.length; i++) {
			result[i] = menu.getOffers().get(i).trade().input().stream()
					.allMatch(item -> inventory.stream().filter(item::matches).mapToInt(ItemStack::getCount).sum() >= item.count());
		}
		return result;
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (shown != menu.getOffers() || !java.util.Arrays.equals(affordable, getAffordable())) {
			rebuildWidgets();
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		ScreenHelper.extractMenuBackground(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
	}
}
