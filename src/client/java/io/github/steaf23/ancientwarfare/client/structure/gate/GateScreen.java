package io.github.steaf23.ancientwarfare.client.structure.gate;

import io.github.steaf23.ancientwarfare.client.structure.editor.EditorScreen;
import io.github.steaf23.ancientwarfare.structure.gate.GateControl;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.CommonComponents;

/** Takes a gate back, and in creative mode gives it to someone else. */
public class GateScreen extends EditorScreen {
	private static final int WIDTH = 140;
	private static final int COLUMN = WIDTH - 16;

	private final GateControl.Open gate;
	private String owner;

	public GateScreen(GateControl.Open gate) {
		super(text("gate"), WIDTH, gate.canChangeOwner() ? 82 : 44);
		this.gate = gate;
		this.owner = gate.owner();
	}

	@Override
	protected void build() {
		int x = left + 8;
		int y = top + 20;
		button(text("gate.repack"), x, y, COLUMN, () -> {
			ClientPlayNetworking.send(new GateControl.Repack(gate.gate()));
			onClose();
		});
		if (!gate.canChangeOwner()) {
			return;
		}
		label(text("gate.owner"), x, y + ROW + 4);
		EditBox box = new EditBox(font, x + 40, y + ROW, COLUMN - 40, 16, text("gate.owner"));
		box.setMaxLength(32);
		box.setValue(owner);
		box.setResponder(written -> owner = written);
		addRenderableWidget(box);
		button(CommonComponents.GUI_DONE, x, y + 2 * ROW, COLUMN, () -> {
			if (!owner.equals(gate.owner())) {
				ClientPlayNetworking.send(new GateControl.SetOwner(gate.gate(), owner));
			}
			onClose();
		});
	}
}
