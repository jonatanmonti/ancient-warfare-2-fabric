package io.github.steaf23.ancientwarfare.client.automation.mail;

import io.github.steaf23.ancientwarfare.automation.mail.MailboxMenu;
import io.github.steaf23.ancientwarfare.client.worksite.core.WorksiteSubScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Chooses the name of a mailbox, or where it sends its items. */
public class MailboxNamesScreen extends WorksiteSubScreen<MailboxMenu> {

	private static final int ROWS = 6;
	private static final int ROW_HEIGHT = 16;

	private final boolean target;
	private final List<Button> rows = new ArrayList<>();
	private EditBox newName;
	private List<String> shownNames = List.of();
	private String shownChoice = "";
	private int scroll = 0;

	public MailboxNamesScreen(Screen parent, MailboxMenu menu, boolean target) {
		super(parent, menu, MailboxScreen.getTitle(target), 176, 20 + ROWS * ROW_HEIGHT + 42);
		this.target = target;
	}

	@Override
	protected void init() {
		super.init();
		rows.clear();
		String text = newName == null ? "" : newName.getValue();
		newName = addRenderableWidget(new EditBox(font, left + 9, top + 22 + ROWS * ROW_HEIGHT, 108, 14, Component.translatable("gui.ancientwarfare.mailbox.new_name")));
		newName.setHint(Component.translatable("gui.ancientwarfare.mailbox.new_name"));
		newName.setMaxLength(MailboxMenu.MAX_NAME_LENGTH);
		newName.setValue(text);
		addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.mailbox.add"), _ -> {
			menu.sendDataToServer(MailboxMenu.ADD, newName.getValue());
			newName.setValue("");
		}).bounds(left + 119, top + 22 + ROWS * ROW_HEIGHT, 50, 14).build());
		addRows();
	}

	private void addRows() {
		rows.forEach(this::removeWidget);
		rows.clear();
		shownNames = menu.getNames();
		shownChoice = menu.getMailbox().getName(target);
		scroll = Math.clamp(scroll, 0, Math.max(0, shownNames.size() - ROWS));
		for (int i = 0; i < ROWS && scroll + i < shownNames.size(); i++) {
			String name = shownNames.get(scroll + i);
			boolean chosen = name.equals(shownChoice);
			int y = top + 20 + i * ROW_HEIGHT;
			rows.add(addRenderableWidget(Button.builder(Component.literal((chosen ? "\u2714 " : "") + name), _ -> menu.sendDataToServer(target ? MailboxMenu.TARGET : MailboxMenu.NAME, chosen ? "" : name))
					.bounds(left + 8, y, 109, 14).build()));
			rows.add(addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.mailbox.delete"), _ -> menu.sendDataToServer(MailboxMenu.DELETE, name))
					.bounds(left + 119, y, 50, 14).build()));
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (!shownNames.equals(menu.getNames()) || !shownChoice.equals(menu.getMailbox().getName(target))) {
			addRows();
		}
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		scroll -= (int) Math.signum(scrollY);
		addRows();
		return true;
	}
}
