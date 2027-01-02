package io.github.steaf23.ancientwarfare.client.npc.gui;

import io.github.steaf23.ancientwarfare.client.structure.editor.ChooseScreen;
import io.github.steaf23.ancientwarfare.client.structure.editor.EditorScreen;
import io.github.steaf23.ancientwarfare.core.util.CountedItem;
import io.github.steaf23.ancientwarfare.npc.faction.FactionTrade;
import io.github.steaf23.ancientwarfare.npc.trade.Trade;
import io.github.steaf23.ancientwarfare.npc.trade.TradeSetup;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Where a player in creative mode changes what the trader of a faction sells. */
public class TradeSetupScreen extends EditorScreen {
	private static final int WIDTH = 270;
	private static final int HEIGHT = 226;
	private static final int ROWS = 8;
	/** The list of trades, or where it gets a name. Otherwise it shows the trade with that number. */
	private static final int LIST = -1;
	private static final int SAVE = -2;
	/** Like the ones of the original: one more every five minutes. */
	private static final FactionTrade NEW_TRADE = new FactionTrade(Trade.EMPTY, 20 * 60 * 5, 1);

	private final int trader;
	private List<Identifier> lists;
	private List<FactionTrade> trades;
	private boolean changed;
	private int shown = LIST;
	private int page;
	private boolean addsToOutput;
	private boolean onlyForFaction;
	private String name = "";

	private TradeSetupScreen(TradeSetup.Show payload) {
		super(text("trade.setup"), WIDTH, HEIGHT);
		trader = payload.trader();
		show(payload);
	}

	public static void onShow(Minecraft minecraft, TradeSetup.Show payload) {
		if (minecraft.gui.screen() instanceof TradeSetupScreen screen && screen.trader == payload.trader()) {
			screen.show(payload);
			screen.rebuildWidgets();
		} else {
			minecraft.setScreenAndShow(new TradeSetupScreen(payload));
		}
	}

	private void show(TradeSetup.Show payload) {
		lists = payload.lists();
		trades = new ArrayList<>(payload.trades());
		changed = false;
		shown = LIST;
	}

	private void go(int shown) {
		this.shown = shown;
		rebuildWidgets();
	}

	private void send(TradeSetup.Action action, String name) {
		// The ones without items are of no use to anybody.
		ClientPlayNetworking.send(new TradeSetup.Edit(trader, action, name, trades.stream().filter(trade -> !trade.trade().equals(Trade.EMPTY)).toList()));
		changed = false;
	}

	@Override
	protected void build() {
		if (shown == SAVE) {
			buildSave();
		} else if (shown == LIST) {
			buildList();
		} else {
			buildTrade();
		}
	}

	private void buildList() {
		int pages = Math.max(1, (trades.size() + ROWS - 1) / ROWS);
		page = Math.clamp(page, 0, pages - 1);
		for (int row = 0; row < ROWS && page * ROWS + row < trades.size(); row++) {
			int index = page * ROWS + row;
			int y = top + 22 + row * ROW;
			preview(trades.get(index).trade().input(), left + 8, y - 1);
			label(Component.literal("\u2192"), left + 85, y + 4);
			preview(trades.get(index).trade().output(), left + 98, y - 1);
			button(Component.literal("..."), left + WIDTH - 72, y, 16, () -> go(index));
			button(Component.literal("\u2191"), left + WIDTH - 54, y, 16, () -> move(index, index - 1));
			button(Component.literal("\u2193"), left + WIDTH - 38, y, 16, () -> move(index, index + 1));
			button(Component.literal("x"), left + WIDTH - 22, y, 16, () -> {
				trades.remove(index);
				changed = true;
				rebuildWidgets();
			});
		}
		int y = top + HEIGHT - 42;
		button(text("trade.new"), left + 8, y, 80, () -> {
			trades.add(NEW_TRADE);
			changed = true;
			page = Integer.MAX_VALUE;
			go(trades.size() - 1);
		});
		button(text("trade.use_list"), left + 92, y, 84, () -> minecraft.setScreenAndShow(new ChooseScreen(text("trade.use_list"), this, lists, id -> send(TradeSetup.Action.USE_LIST, id.toString()))));
		button(text("trade.save_list"), left + 180, y, 82, () -> go(SAVE));
		if (pages > 1) {
			button(Component.literal("<"), left + 8, y + ROW, 20, () -> turnPage(-1));
			button(Component.literal(">"), left + 32, y + ROW, 20, () -> turnPage(1));
			label(Component.literal(page + 1 + " / " + pages), left + 60, y + ROW + 4);
		}
		button(CommonComponents.GUI_DONE, left + WIDTH - 68, y + ROW, 60, this::onClose);
	}

	private void turnPage(int direction) {
		page = Math.max(0, page + direction);
		rebuildWidgets();
	}

	private void move(int from, int to) {
		if (to >= 0 && to < trades.size()) {
			trades.add(to, trades.remove(from));
			changed = true;
			rebuildWidgets();
		}
	}

	private void preview(List<CountedItem> items, int x, int y) {
		for (int i = 0; i < Math.min(4, items.size()); i++) {
			addRenderableWidget(new ItemWidget(x + i * ItemWidget.SIZE, y, items.get(i).stack(), items.get(i).count(), null));
		}
	}

	private void change(FactionTrade trade) {
		trades.set(shown, trade);
		changed = true;
	}

	private void change(boolean output, List<CountedItem> items) {
		FactionTrade old = trades.get(shown);
		change(new FactionTrade(output ? new Trade(old.trade().input(), items) : new Trade(items, old.trade().output()), old.refillTime(), old.maxTrades()));
		rebuildWidgets();
	}

	private static List<CountedItem> items(FactionTrade trade, boolean output) {
		return output ? trade.trade().output() : trade.trade().input();
	}

	private void buildTrade() {
		FactionTrade trade = trades.get(shown);
		for (boolean output : new boolean[]{false, true}) {
			int y = top + (output ? 44 : 22);
			Button side = addRenderableWidget(Button.builder(text("order." + (output ? "output" : "input")), _ -> {
				addsToOutput = output;
				rebuildWidgets();
			}).bounds(left + 8, y + 1, 84, 16).build());
			side.active = addsToOutput != output;
			List<CountedItem> items = items(trade, output);
			for (int i = 0; i < Trade.MAX_ITEMS; i++) {
				int slot = i;
				CountedItem item = i < items.size() ? items.get(i) : null;
				addRenderableWidget(item == null
						? new ItemWidget(left + 98 + i * ItemWidget.SIZE, y, ItemStack.EMPTY, 0, null)
						: new ItemWidget(left + 98 + i * ItemWidget.SIZE, y, item.stack(), item.count(), change -> change(output, CountedItem.setCount(items, slot, item.count() + change))));
			}
		}
		number(text("trade.max"), left + 8, top + 68, WIDTH - 16, 50, trade.maxTrades(), 1, 9999, 1, value -> {
			FactionTrade old = trades.get(shown);
			change(new FactionTrade(old.trade(), old.refillTime(), (int) value));
		});
		number(text("trade.refill"), left + 8, top + 68 + ROW, WIDTH - 16, 50, trade.refillTime(), -1, 99_999_999, 20, value -> {
			FactionTrade old = trades.get(shown);
			change(new FactionTrade(old.trade(), (int) value, old.maxTrades()));
		});
		Inventory inventory = minecraft.player.getInventory();
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			int row = slot < 9 ? 3 : slot / 9 - 1;
			ItemStack stack = inventory.getItem(slot);
			addRenderableWidget(new ItemWidget(left + 54 + slot % 9 * ItemWidget.SIZE, top + 114 + row * ItemWidget.SIZE + (row == 3 ? 3 : 0), stack, stack.getCount(),
					stack.isEmpty() ? null : _ -> change(addsToOutput, CountedItem.add(items(trades.get(shown), addsToOutput), stack, Trade.MAX_ITEMS))));
		}
		label(text("order.items.help"), left + 8, top + HEIGHT - 18);
		button(CommonComponents.GUI_BACK, left + WIDTH - 68, top + HEIGHT - 22, 60, () -> go(LIST));
	}

	private void buildSave() {
		label(text("trade.list_name"), left + 8, top + 26);
		EditBox box = new EditBox(font, left + 110, top + 22, WIDTH - 118, 16, text("trade.list_name"));
		box.setMaxLength(TradeSetup.MAX_NAME);
		box.setValue(name);
		addRenderableWidget(box);
		toggle(text("trade.only_faction"), left + 8, top + 22 + ROW, WIDTH - 16, onlyForFaction, value -> onlyForFaction = value);
		Button save = addRenderableWidget(Button.builder(text("trade.save_list"), _ -> send(onlyForFaction ? TradeSetup.Action.SAVE_FACTION_LIST : TradeSetup.Action.SAVE_LIST, name))
				.bounds(left + 8, top + HEIGHT - 22, 100, 16).build());
		save.active = !name.isBlank();
		box.setResponder(value -> {
			name = value;
			save.active = !value.isBlank();
		});
		setInitialFocus(box);
		button(CommonComponents.GUI_BACK, left + WIDTH - 68, top + HEIGHT - 22, 60, () -> go(LIST));
	}

	@Override
	public void onClose() {
		if (changed) {
			send(TradeSetup.Action.CHANGE, "");
		}
		super.onClose();
	}
}
