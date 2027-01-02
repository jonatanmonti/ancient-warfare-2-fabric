package io.github.steaf23.ancientwarfare.client.npc.gui;

import io.github.steaf23.ancientwarfare.client.structure.editor.EditorScreen;
import io.github.steaf23.ancientwarfare.npc.entity.NpcOverrides;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.menu.NpcContainerMenu;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;

/** What only players in creative mode can change about an npc. */
public class CreativeNpcScreen extends EditorScreen {
	private static final int WIDTH = 230;
	private static final int HEIGHT = 154;
	private static final int MAX = 10_000;

	private final NpcContainerMenu menu;
	private final Screen parent;
	private NpcOverrides overrides;
	private String owner;

	public CreativeNpcScreen(NpcContainerMenu menu, Screen parent) {
		super(text("npc.creative"), WIDTH, HEIGHT);
		this.menu = menu;
		this.parent = parent;
		overrides = menu.getOverrides();
		owner = getOwnerName();
	}

	private String getOwnerName() {
		return menu.getNpc() instanceof PlayerOwnedNpc npc ? npc.getOwnerName() : "";
	}

	@Override
	protected void build() {
		int x = left + 8;
		int y = top + 22;
		int width = WIDTH - 16;
		if (menu.getNpc() instanceof PlayerOwnedNpc) {
			label(text("npc.owner"), x, y + 4);
			EditBox box = new EditBox(font, x + width - 110, y, 110, 16, text("npc.owner"));
			box.setMaxLength(16);
			box.setValue(owner);
			box.setResponder(value -> owner = value.trim());
			addRenderableWidget(box);
		}
		y += ROW;
		label(text("skin"), x, y + 4);
		button(SkinScreen.describe(menu.getNpc().getSkin()), x + width - 110, y, 110, () -> minecraft.setScreenAndShow(new SkinScreen(menu, this)));
		y += ROW;
		number(text("npc.health_override"), x, y, width, overrides.health(), -1, MAX, 1, value -> overrides = new NpcOverrides((int) value, overrides.damage(), overrides.armor(), overrides.canMove()));
		y += ROW;
		number(text("npc.damage_override"), x, y, width, overrides.damage(), -1, MAX, 1, value -> overrides = new NpcOverrides(overrides.health(), (int) value, overrides.armor(), overrides.canMove()));
		y += ROW;
		number(text("npc.armor_override"), x, y, width, overrides.armor(), -1, MAX, 1, value -> overrides = new NpcOverrides(overrides.health(), overrides.damage(), (int) value, overrides.canMove()));
		y += ROW;
		toggle(text("npc.can_move"), x, y, width, overrides.canMove(), value -> overrides = new NpcOverrides(overrides.health(), overrides.damage(), overrides.armor(), value));
		button(CommonComponents.GUI_DONE, left + WIDTH - 68, top + HEIGHT - 22, 60, this::onClose);
	}

	@Override
	public void onClose() {
		if (!overrides.equals(menu.getOverrides())) {
			menu.setOverrides(overrides);
		}
		if (!owner.isEmpty() && !owner.equals(getOwnerName())) {
			menu.setOwner(owner);
		}
		minecraft.setScreenAndShow(parent);
	}
}
