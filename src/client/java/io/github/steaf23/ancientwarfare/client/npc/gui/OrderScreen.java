package io.github.steaf23.ancientwarfare.client.npc.gui;

import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.npc.order.EditOrderPayload;
import io.github.steaf23.ancientwarfare.npc.order.NpcOrder;
import io.github.steaf23.ancientwarfare.npc.order.OrderItem;
import io.github.steaf23.ancientwarfare.npc.order.UpkeepOrder;
import io.github.steaf23.ancientwarfare.npc.order.WorkOrder;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import io.github.steaf23.ancientwarfare.core.util.CountedItem;
import io.github.steaf23.ancientwarfare.npc.order.RoutingOrder;
import io.github.steaf23.ancientwarfare.npc.order.TradeOrder;
import io.github.steaf23.ancientwarfare.npc.trade.Trade;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Shows the order in the hand of the player. The order itself is only changed by the server.
 */
public class OrderScreen extends Screen {

	private static final int WIDTH = 270;
	private static final int ROWS = 8;
	private static final int ROW_HEIGHT = 18;
	private static final int HEIGHT = 58 + ROWS * ROW_HEIGHT;
	private static final int TICKS_PER_MINUTE = 20 * 60;

	private final InteractionHand hand;
	private @Nullable NpcOrder<?> shown;
	private int page;
	/** The list that is shown, for orders that have more than one. */
	private int section;
	/** The entry whose items are shown, or -1 for the list. */
	private int detail = -1;
	private boolean addsToOutput;
	private int left;
	private int top;
	/** How much room the buttons next to the title leave for it. */
	private int titleWidth;

	public OrderScreen(InteractionHand hand, ItemStack stack) {
		super(stack.getHoverName());
		this.hand = hand;
	}

	private @Nullable NpcOrder<?> getOrder() {
		ItemStack stack = minecraft.player.getItemInHand(hand);
		return stack.getItem() instanceof OrderItem<?> item ? item.getOrder(stack) : null;
	}

	/** The points on the list that is shown, or null when it isn't a list of places. */
	private @Nullable List<GlobalPos> shownPositions() {
		return switch (shown) {
			case TradeOrder order when section == TradeOrder.SECTION_TRADES -> null;
			case TradeOrder order when section == TradeOrder.SECTION_STOPS -> order.stops().stream().map(TradeOrder.Stop::pos).toList();
			case TradeOrder order -> order.restock().stream().map(RoutingOrder.Point::pos).toList();
			case null -> List.of();
			default -> shown.positions();
		};
	}

	/** The points of a route, or null when the list that is shown is something else. */
	private @Nullable List<RoutingOrder.Point> shownRoute() {
		return switch (shown) {
			case RoutingOrder order -> order.points();
			case TradeOrder order when section == TradeOrder.SECTION_RESTOCK -> order.restock();
			case null, default -> null;
		};
	}

	private int shownSize() {
		return shown instanceof TradeOrder order && section == TradeOrder.SECTION_TRADES ? order.trades().size() : shownPositions().size();
	}

	@Override
	protected void init() {
		super.init();
		left = (width - WIDTH) / 2;
		top = Math.max(4, (height - HEIGHT) / 2);
		titleWidth = WIDTH - 16;
		shown = getOrder();
		if (shown == null) {
			return;
		}
		if (detail >= shownSize()) {
			detail = -1;
		}
		int bottom = top + HEIGHT - 22;
		if (detail >= 0) {
			initDetail();
			addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, _ -> show(section, -1)).bounds(left + WIDTH - 66, bottom, 60, 16).build());
			return;
		}

		int size = shownSize();
		int pages = Math.max(1, (size + ROWS - 1) / ROWS);
		page = Math.clamp(page, 0, pages - 1);
		for (int row = 0; row < ROWS && page * ROWS + row < size; row++) {
			int index = page * ROWS + row;
			int y = top + 34 + row * ROW_HEIGHT;
			addButton(Component.literal("x"), "gui.ancientwarfare.order.remove", left + WIDTH - 22, y, 16, NpcOrder.Action.REMOVE, index, 0);
			if (size > 1) {
				addButton(Component.literal("\u2193"), "gui.ancientwarfare.order.move_down", left + WIDTH - 38, y, 16, NpcOrder.Action.MOVE_DOWN, index, 0);
				addButton(Component.literal("\u2191"), "gui.ancientwarfare.order.move_up", left + WIDTH - 54, y, 16, NpcOrder.Action.MOVE_UP, index, 0);
			}
			initRow(index, y);
		}

		switch (shown) {
			case WorkOrder order -> {
				Component priority = Component.translatable("gui.ancientwarfare.order.priority." + order.priority().getSerializedName());
				Component shift = Component.translatable("gui.ancientwarfare.order.shift." + (order.nightShift() ? "night" : "day"));
				addButton(priority, "gui.ancientwarfare.order.priority", besideTitle(priority, besideTitle(shift, left + WIDTH - 6) - 2), top + 6, font.width(priority) + 10,
						NpcOrder.Action.NEXT_PRIORITY, 0, 0);
				addButton(shift, "gui.ancientwarfare.order.shift", left + WIDTH - 6 - font.width(shift) - 10, top + 6, font.width(shift) + 10, NpcOrder.Action.TOGGLE_SHIFT, 0, 0);
			}
			case UpkeepOrder order when order.pos().isPresent() -> {
				int y = top + 34 + 2 * ROW_HEIGHT;
				addButton(direction(order.side()), "gui.ancientwarfare.order.side", left + 150, y, 60, NpcOrder.Action.NEXT_SIDE, 0, 0);
				addTimeButtons(left + 150, y + ROW_HEIGHT, 0, order.amount());
			}
			case TradeOrder _ -> {
				String[] sections = {"trades", "stops", "restock"};
				int right = left + WIDTH - 6;
				for (int i = sections.length - 1; i >= 0; i--) {
					int target = i;
					Component text = Component.translatable("gui.ancientwarfare.order." + sections[i]);
					int x = besideTitle(text, right);
					right = x - 2;
					addRenderableWidget(Button.builder(text, _ -> show(target, -1))
							.bounds(x, top + 6, font.width(text) + 10, 16)
							.tooltip(Tooltip.create(Component.translatable("gui.ancientwarfare.order." + sections[i] + ".tooltip")))
							.build()).active = section != i;
				}
				if (section == TradeOrder.SECTION_TRADES) {
					addButton(Component.translatable("gui.ancientwarfare.order.add_trade"), "gui.ancientwarfare.order.add_trade", left + 54, bottom, 80, NpcOrder.Action.ADD, 0, 0);
				}
			}
			default -> {
			}
		}

		if (pages > 1) {
			addRenderableWidget(Button.builder(Component.literal("<"), _ -> turnPage(-1)).bounds(left + 6, bottom, 20, 16).build()).active = page > 0;
			addRenderableWidget(Button.builder(Component.literal(">"), _ -> turnPage(1)).bounds(left + 28, bottom, 20, 16).build()).active = page < pages - 1;
		}
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, _ -> onClose()).bounds(left + WIDTH - 66, bottom, 60, 16).build());
	}

	/** Where a button starts that is as wide as its text and ends at the given place. */
	private int besideTitle(Component text, int right) {
		int x = right - font.width(text) - 10;
		titleWidth = x - left - 12;
		return x;
	}

	/** Adds what is different for every kind of order. */
	private void initRow(int index, int y) {
		if (shown instanceof WorkOrder order && order.priority() == WorkOrder.Priority.TIMED) {
			addTimeButtons(left + WIDTH - 118, y, index, order.entries().get(index).time());
		} else if (shownRoute() != null) {
			addDetailButton(index, y);
			addTypeButton(shownRoute().get(index), index, left + WIDTH - 174, y);
		} else if (shown instanceof TradeOrder order && section == TradeOrder.SECTION_STOPS) {
			TradeOrder.Stop stop = order.stops().get(index);
			addTimeButtons(left + WIDTH - 118, y, index, stop.delay());
			addButton(Component.literal(stop.restock() ? "\u2714" : "-"), "gui.ancientwarfare.order.toggle_restock", left + WIDTH - 138, y, 16, NpcOrder.Action.TOGGLE_RESTOCK, index, 0);
		} else if (shown instanceof TradeOrder order) {
			addDetailButton(index, y);
			addPreview(order.trades().get(index).input(), left + 8, y - 1);
			addPreview(order.trades().get(index).output(), left + 108, y - 1);
		}
	}

	private void addDetailButton(int index, int y) {
		addRenderableWidget(Button.builder(Component.literal("..."), _ -> show(section, index)).bounds(left + WIDTH - 72, y, 16, 16)
				.tooltip(Tooltip.create(Component.translatable("gui.ancientwarfare.order.items"))).build());
	}

	private void addPreview(List<CountedItem> items, int x, int y) {
		for (int i = 0; i < Math.min(4, items.size()); i++) {
			addRenderableWidget(new ItemWidget(x + i * ItemWidget.SIZE, y, items.get(i).stack(), items.get(i).count(), null));
		}
	}

	private void addTypeButton(RoutingOrder.Point point, int index, int x, int y) {
		String key = "gui.ancientwarfare.route." + point.type().getSerializedName();
		addButton(Component.translatable(key), key + ".tooltip", x, y, 100, NpcOrder.Action.NEXT_TYPE, index, 0);
	}

	/** Shows the items of one entry, above the inventory of the player where they are picked from. */
	private void initDetail() {
		if (shownRoute() != null) {
			RoutingOrder.Point point = shownRoute().get(detail);
			addTypeButton(point, detail, left + 8, top + 34);
			addButton(direction(point.side()), "gui.ancientwarfare.order.side", left + 112, top + 34, 60, NpcOrder.Action.NEXT_SIDE, detail, 0);
			addButton(Component.translatable("gui.ancientwarfare.order.damage." + (point.ignoreDamage() ? "ignored" : "checked")), "gui.ancientwarfare.order.damage",
					left + 8, top + 52, 126, NpcOrder.Action.TOGGLE_IGNORE_DAMAGE, detail, 0);
			addButton(Component.translatable("gui.ancientwarfare.order.components." + (point.ignoreComponents() ? "ignored" : "checked")), "gui.ancientwarfare.order.components",
					left + 136, top + 52, 126, NpcOrder.Action.TOGGLE_IGNORE_COMPONENTS, detail, 0);
			addItems(point.items(), RoutingOrder.Point.MAX_ITEMS, left + 27, top + 74, 0);
		} else if (shown instanceof TradeOrder order) {
			for (boolean output : new boolean[]{false, true}) {
				int y = top + (output ? 62 : 38);
				addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.order." + (output ? "output" : "input")), _ -> {
					addsToOutput = output;
					rebuildWidgets();
				}).bounds(left + 8, y + 1, 84, 16).tooltip(Tooltip.create(Component.translatable("gui.ancientwarfare.order.choose_side"))).build()).active = addsToOutput != output;
				Trade trade = order.trades().get(detail);
				addItems(output ? trade.output() : trade.input(), Trade.MAX_ITEMS, left + 98, y, output ? TradeOrder.OUTPUT_SLOT : 0);
			}
		}
		int target = shown instanceof TradeOrder && section == TradeOrder.SECTION_TRADES && addsToOutput ? TradeOrder.OUTPUT_SLOT : 0;
		Inventory inventory = minecraft.player.getInventory();
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			int row = slot < 9 ? 3 : slot / 9 - 1;
			int inventorySlot = slot;
			ItemStack stack = inventory.getItem(slot);
			addRenderableWidget(new ItemWidget(left + 54 + slot % 9 * ItemWidget.SIZE, top + 102 + row * ItemWidget.SIZE + (row == 3 ? 3 : 0), stack, stack.getCount(),
					stack.isEmpty() ? null : _ -> send(NpcOrder.Action.ADD_ITEM, detail, target, inventorySlot)));
		}
	}

	private void addItems(List<CountedItem> items, int max, int x, int y, int firstSlot) {
		for (int i = 0; i < max; i++) {
			int slot = firstSlot + i;
			CountedItem item = i < items.size() ? items.get(i) : null;
			addRenderableWidget(item == null
					? new ItemWidget(x + i * ItemWidget.SIZE, y, ItemStack.EMPTY, 0, null)
					: new ItemWidget(x + i * ItemWidget.SIZE, y, item.stack(), item.count(), change -> send(NpcOrder.Action.SET_COUNT, detail, slot, Math.max(0, item.count() + change))));
		}
	}

	private void show(int section, int detail) {
		if (section != this.section) {
			page = 0;
		}
		this.section = section;
		this.detail = detail;
		rebuildWidgets();
	}

	private static Component direction(Direction side) {
		return Component.translatable("gui.ancientwarfare.direction." + side.getSerializedName());
	}

	private void send(NpcOrder.Action action, int index, int slot, int value) {
		ClientPlayNetworking.send(new EditOrderPayload(hand, new NpcOrder.Edit(action, section, index, slot, value)));
	}

	private void turnPage(int direction) {
		page += direction;
		rebuildWidgets();
	}

	private void addTimeButtons(int x, int y, int index, int time) {
		addButton(Component.literal("-"), "gui.ancientwarfare.order.less_time", x, y, 14, NpcOrder.Action.SET_TIME, index, Math.max(0, time - TICKS_PER_MINUTE));
		addButton(Component.literal("+"), "gui.ancientwarfare.order.more_time", x + 46, y, 14, NpcOrder.Action.SET_TIME, index, time + TICKS_PER_MINUTE);
	}

	private void addButton(Component text, String tooltip, int x, int y, int width, NpcOrder.Action action, int index, int value) {
		addRenderableWidget(Button.builder(text, _ -> send(action, index, 0, value))
				.bounds(x, y, width, 16)
				.tooltip(Tooltip.create(Component.translatable(tooltip)))
				.build());
	}

	@Override
	public void tick() {
		super.tick();
		NpcOrder<?> order = getOrder();
		if (order == null) {
			onClose();
		} else if (!order.equals(shown)) {
			rebuildWidgets();
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ScreenHelper.GUI_BACKGROUND, left, top, WIDTH, HEIGHT);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		text(graphics, font.width(title) <= titleWidth ? title : Component.literal(font.plainSubstrByWidth(title.getString(), titleWidth - 6) + "\u2026"), left + 8, top + 10);
		if (shown == null) {
			return;
		}
		if (detail >= 0) {
			if (shownRoute() != null) {
				text(graphics, Component.literal(font.plainSubstrByWidth(describe(shownRoute().get(detail).pos()), 170)), left + 92, top + 10);
			}
			text(graphics, Component.translatable("gui.ancientwarfare.order.items.help"), left + 8, top + HEIGHT - 18);
			return;
		}
		List<GlobalPos> positions = shownPositions();
		if (positions == null) {
			for (int row = 0; row < ROWS && page * ROWS + row < shownSize(); row++) {
				text(graphics, Component.literal("\u2192"), left + 90, top + 38 + row * ROW_HEIGHT);
			}
			return;
		}
		if (positions.isEmpty()) {
			String key = shown instanceof RoutingOrder || section == TradeOrder.SECTION_RESTOCK ? "gui.ancientwarfare.order.add_inventory" : "gui.ancientwarfare.order.add_position";
			text(graphics, Component.translatable(key), left + 8, top + 38);
		}
		for (int row = 0; row < ROWS && page * ROWS + row < positions.size(); row++) {
			int index = page * ROWS + row;
			int y = top + 38 + row * ROW_HEIGHT;
			text(graphics, Component.literal(font.plainSubstrByWidth((index + 1) + ". " + describe(positions.get(index)), shownRoute() != null ? 86 : shown instanceof TradeOrder ? 120 : 140)), left + 8, y);
			if (shown instanceof WorkOrder order && order.priority() == WorkOrder.Priority.TIMED) {
				minutes(graphics, left + WIDTH - 118, y, order.entries().get(index).time());
			} else if (shown instanceof TradeOrder order && section == TradeOrder.SECTION_STOPS) {
				minutes(graphics, left + WIDTH - 118, y, order.stops().get(index).delay());
			}
		}
		if (shown instanceof UpkeepOrder order && order.pos().isPresent()) {
			int y = top + 38 + 2 * ROW_HEIGHT;
			text(graphics, Component.translatable("gui.ancientwarfare.order.side"), left + 8, y);
			text(graphics, Component.translatable("gui.ancientwarfare.order.upkeep_amount"), left + 8, y + ROW_HEIGHT);
			minutes(graphics, left + 150, y + ROW_HEIGHT, order.amount());
		}
	}

	private String describe(GlobalPos pos) {
		BlockPos block = pos.pos();
		String text = block.getX() + " " + block.getY() + " " + block.getZ();
		if (minecraft.level.dimension().equals(pos.dimension()) && minecraft.level.isLoaded(block)) {
			return text + " " + minecraft.level.getBlockState(block).getBlock().getName().getString();
		}
		return text;
	}

	private void minutes(GuiGraphicsExtractor graphics, int x, int y, int ticks) {
		Component text = Component.translatable("gui.ancientwarfare.order.minutes", ticks / TICKS_PER_MINUTE);
		text(graphics, text, x + 30 - font.width(text) / 2, y);
	}

	private void text(GuiGraphicsExtractor graphics, Component text, int x, int y) {
		graphics.text(font, text, x, y, 0xff404040, false);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
