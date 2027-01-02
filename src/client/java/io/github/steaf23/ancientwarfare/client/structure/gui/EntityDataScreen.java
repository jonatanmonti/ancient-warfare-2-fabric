package io.github.steaf23.ancientwarfare.client.structure.gui;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.steaf23.ancientwarfare.client.structure.editor.EditorScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.CommonComponents;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/** What a creature of a spawner has that others of its kind don't, written like in commands. */
public class EntityDataScreen extends EditorScreen {
	private static final int WIDTH = 260;
	private static final int HEIGHT = 170;

	private final Screen parent;
	private final Consumer<CompoundTag> onDone;
	private String written;

	public EntityDataScreen(Screen parent, CompoundTag data, Consumer<CompoundTag> onDone) {
		super(text("spawner.data"), WIDTH, HEIGHT);
		this.parent = parent;
		this.onDone = onDone;
		this.written = data.isEmpty() ? "" : data.toString();
	}

	@Override
	protected void build() {
		Button done = Button.builder(CommonComponents.GUI_DONE, _ -> {
			CompoundTag data = parse(written);
			if (data != null) {
				onDone.accept(data);
				onClose();
			}
		}).bounds(left + 8, top + HEIGHT - 24, 118, 16).build();
		MultiLineEditBox box = MultiLineEditBox.builder().setX(left + 8).setY(top + 20).setPlaceholder(text("spawner.data.hint")).build(font, WIDTH - 16, HEIGHT - 50, title);
		box.setValue(written, true);
		box.setValueListener(value -> {
			written = value;
			boolean valid = parse(value) != null;
			done.active = valid;
			done.setTooltip(valid ? null : Tooltip.create(text("spawner.data.invalid")));
		});
		addRenderableWidget(box);
		addRenderableWidget(done);
		button(CommonComponents.GUI_CANCEL, left + WIDTH - 126, top + HEIGHT - 24, 118, this::onClose);
	}

	private static @Nullable CompoundTag parse(String text) {
		try {
			return text.isBlank() ? new CompoundTag() : TagParser.parseCompoundFully(text);
		} catch (CommandSyntaxException e) {
			return null;
		}
	}

	@Override
	public void onClose() {
		minecraft.setScreenAndShow(parent);
	}
}
