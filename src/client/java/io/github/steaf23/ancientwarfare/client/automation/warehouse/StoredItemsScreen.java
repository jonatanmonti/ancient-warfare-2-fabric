package io.github.steaf23.ancientwarfare.client.automation.warehouse;

import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.steaf23.ancientwarfare.automation.warehouse.StoredItemsMenu;
import io.github.steaf23.ancientwarfare.automation.warehouse.StoredItemsPayload;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseBlockEntity;
import io.github.steaf23.ancientwarfare.client.core.gui.ExtendedScreen;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * A list of items that can be searched, with the items in a grid.
 */
public abstract class StoredItemsScreen<Menu extends StoredItemsMenu> extends ExtendedScreen<Menu> {

	protected static final int LABEL_COLOR = 0xff404040;
	private static final int FULL_COLOR = 0xffff0000;
	private static final int COLUMNS = 9;
	private static final int ROWS = 4;
	private static final int GRID_X = 8;
	private static final int GRID_Y = 34;
	private static final int SCROLL_BAR_X = GRID_X + COLUMNS * 18 + 1;

	private EditBox search;
	private List<StoredItemsPayload.Entry> shown = List.of();
	private int shownRevision = -1;
	private int scrollRow = 0;

	protected StoredItemsScreen(Menu menu, Inventory inventory, Component title, int height) {
		super(menu, inventory, title, 182, height);
	}

	@Override
	protected void init() {
		super.init();
		String text = search == null ? "" : search.getValue();
		search = new EditBox(font, leftPos + 8, topPos + 18, getSearchWidth(), 13, Component.translatable("gui.ancientwarfare.warehouse.search"));
		search.setHint(Component.translatable("gui.ancientwarfare.warehouse.search"));
		search.setValue(text);
		search.setResponder(_ -> {
			scrollRow = 0;
			updateList();
		});
		addRenderableWidget(search);
	}

	protected abstract int getSearchWidth();

	protected WarehouseBlockEntity.SortType getSortType() {
		return WarehouseBlockEntity.SortType.NAME;
	}

	protected boolean isDescending() {
		return false;
	}

	protected void updateList() {
		String text = search.getValue().toLowerCase(Locale.ROOT).trim();
		Comparator<StoredItemsPayload.Entry> byName = Comparator.comparing(entry -> entry.item().getHoverName().getString());
		Comparator<StoredItemsPayload.Entry> order = switch (getSortType()) {
			case NAME -> byName;
			case QUANTITY -> Comparator.comparingInt(StoredItemsPayload.Entry::count).thenComparing(byName);
			case DAMAGE -> Comparator.<StoredItemsPayload.Entry>comparingInt(entry -> entry.item().getDamageValue()).thenComparing(byName);
		};
		List<StoredItemsPayload.Entry> found = new ArrayList<>();
		for (StoredItemsPayload.Entry entry : menu.getEntries()) {
			if (matches(entry.item(), text)) {
				found.add(entry);
			}
		}
		// The number makes sure that items with the same name don't change places.
		found.sort((isDescending() ? order.reversed() : order).thenComparingInt(StoredItemsPayload.Entry::id));
		shown = found;
		shownRevision = menu.getRevision();
		scrollRow = Math.clamp(scrollRow, 0, getMaxScroll());
	}

	/** The text can be in the name or in the tooltip. What starts with an @ is a part of the name of the mod. */
	private boolean matches(ItemStack stack, String text) {
		if (text.startsWith("@")) {
			String[] parts = text.substring(1).split(" ", 2);
			return BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().contains(parts[0]) && (parts.length < 2 || matches(stack, parts[1].trim()));
		}
		return text.isEmpty() || Screen.getTooltipFromItem(minecraft, stack).stream().anyMatch(line -> line.getString().toLowerCase(Locale.ROOT).contains(text));
	}

	private int getMaxScroll() {
		return Math.max(0, (shown.size() + COLUMNS - 1) / COLUMNS - ROWS);
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (shownRevision != menu.getRevision()) {
			updateList();
		}
	}

	@Override
	public void updateFromHandler() {
	}

	private boolean isOverGrid(double x, double y) {
		return isHovering(GRID_X, GRID_Y, COLUMNS * 18, ROWS * 18, x, y);
	}

	private StoredItemsPayload.@Nullable Entry getEntryAt(double x, double y) {
		if (!isOverGrid(x, y)) {
			return null;
		}
		int column = Math.clamp((int) (x - leftPos - GRID_X) / 18, 0, COLUMNS - 1);
		int row = Math.clamp((int) (y - topPos - GRID_Y) / 18, 0, ROWS - 1);
		int index = (scrollRow + row) * COLUMNS + column;
		return index < shown.size() ? shown.get(index) : null;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (isOverGrid(event.x(), event.y()) && (event.button() == InputConstants.MOUSE_BUTTON_LEFT || event.button() == InputConstants.MOUSE_BUTTON_RIGHT)) {
			search.setFocused(false);
			setFocused(null);
			StoredItemsPayload.Entry entry = getEntryAt(event.x(), event.y());
			menu.sendDataToServer(StoredItemsMenu.CLICK, new StoredItemsMenu.Click(entry == null ? -1 : entry.id(), event.button() == InputConstants.MOUSE_BUTTON_RIGHT, event.hasShiftDown()));
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (isHovering(GRID_X, GRID_Y, COLUMNS * 18 + 6, ROWS * 18, x, y)) {
			scrollRow = Math.clamp(scrollRow - (int) Math.signum(scrollY), 0, getMaxScroll());
			return true;
		}
		return super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		// Typing a name should not close the screen.
		if (search.isFocused() && minecraft.options.keyInventory.matches(event)) {
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		graphics.text(font, title, 8, 6, LABEL_COLOR, false);
		Component stored = Component.translatable("gui.ancientwarfare.warehouse.storage", menu.getStoredCount(), menu.getCapacity());
		graphics.text(font, stored, 8, GRID_Y + ROWS * 18 + 4, menu.getCapacity() > 0 && menu.getStoredCount() >= menu.getCapacity() ? FULL_COLOR : LABEL_COLOR, false);
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		ScreenHelper.extractMenuBackground(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
		for (int i = 0; i < COLUMNS * ROWS; i++) {
			int x = leftPos + GRID_X + i % COLUMNS * 18;
			int y = topPos + GRID_Y + i / COLUMNS * 18;
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ScreenHelper.SLOT, x - 1, y - 1, 18, 18);
			int index = scrollRow * COLUMNS + i;
			if (index < shown.size()) {
				StoredItemsPayload.Entry entry = shown.get(index);
				graphics.fakeItem(entry.item(), x, y);
				graphics.itemDecorations(font, entry.item(), x, y, shorten(entry.count()));
			}
		}
		if (getMaxScroll() > 0) {
			int height = ROWS * 18;
			int barHeight = Math.max(6, height * ROWS / (ROWS + getMaxScroll()));
			int y = (height - barHeight) * scrollRow / getMaxScroll();
			graphics.fill(leftPos + SCROLL_BAR_X, topPos + GRID_Y - 1, leftPos + SCROLL_BAR_X + 5, topPos + GRID_Y - 1 + height, 0xff8b8b8b);
			graphics.fill(leftPos + SCROLL_BAR_X, topPos + GRID_Y - 1 + y, leftPos + SCROLL_BAR_X + 5, topPos + GRID_Y - 1 + y + barHeight, 0xff373737);
		}
	}

	private static String shorten(int count) {
		if (count < 1000) {
			return count == 1 ? "" : String.valueOf(count);
		}
		return count < 1_000_000 ? count / 1000 + "k" : count / 1_000_000 + "M";
	}

	@Override
	public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		super.extractRenderState(graphics, mouseX, mouseY, deltaTicks);
		StoredItemsPayload.Entry entry = getEntryAt(mouseX, mouseY);
		if (entry != null && menu.getCarried().isEmpty()) {
			List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, entry.item()));
			lines.add(Component.translatable("gui.ancientwarfare.warehouse.stored", entry.count()));
			graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
		}
	}
}
