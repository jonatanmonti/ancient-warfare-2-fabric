package io.github.steaf23.ancientwarfare.client.structure.editor;

import io.github.steaf23.ancientwarfare.client.core.gui.components.ActionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** A long list of names with a box to search them. */
public class ChooseScreen extends EditorScreen {
	private static final int WIDTH = 260;
	private static final int HEIGHT = 220;

	private final Screen parent;
	private final List<Identifier> choices;
	private final Consumer<Identifier> action;
	private String search = "";
	private ActionList list;

	public ChooseScreen(Component title, Screen parent, Collection<Identifier> choices, Consumer<Identifier> action) {
		super(title, WIDTH, HEIGHT);
		this.parent = parent;
		this.choices = choices.stream().sorted().toList();
		this.action = action;
	}

	@Override
	protected void build() {
		EditBox box = new EditBox(font, left + 8, top + 20, WIDTH - 16, 14, text("warehouse.search"));
		box.setHint(text("warehouse.search"));
		box.setValue(search);
		box.setResponder(value -> {
			search = value;
			update();
		});
		addRenderableWidget(box);
		list = addRenderableWidget(new ActionList(minecraft, left + 8, top + 38, WIDTH - 16, HEIGHT - 46, true));
		update();
		setInitialFocus(box);
	}

	private void update() {
		String searched = search.toLowerCase(Locale.ROOT).trim();
		list.setLines(choices.stream().filter(id -> id.toString().contains(searched))
				.map(id -> new ActionList.Line(Component.literal(id.toString()), 0xffffffff, true, () -> {
					action.accept(id);
					onClose();
				})).toList());
		list.setScrollAmount(0);
	}

	@Override
	public void onClose() {
		minecraft.setScreenAndShow(parent);
	}
}
