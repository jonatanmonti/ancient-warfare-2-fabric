package io.github.steaf23.ancientwarfare.client.structure.editor;

import io.github.steaf23.ancientwarfare.structure.block.statue.StatueBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.statue.StatueInfo;
import io.github.steaf23.ancientwarfare.structure.editor.EditorPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Moves the parts of a statue, which shows it right away behind the panel. */
public class StatueScreen extends EditorScreen {
	private static final int WIDTH = 160;
	private static final int HEIGHT = 224;
	private static final int COLUMN = WIDTH - 16;
	private static final String[] VALUES = {"offset_x", "offset_y", "offset_z", "rotation_x", "rotation_y", "rotation_z", "scale"};
	private static final int SCALE = 6;
	/** Means the statue as a whole. */
	private static final String EVERYTHING = "";

	private final StatueBlockEntity statue;
	private final StatueInfo before;
	private StatueInfo info;
	private String part = EVERYTHING;
	private boolean saved;

	public StatueScreen(StatueBlockEntity statue) {
		super(text("statue"), WIDTH, HEIGHT);
		this.statue = statue;
		this.before = statue.info();
		this.info = before;
	}

	@Override
	protected int panelLeft() {
		return 4;
	}

	@Override
	protected void build() {
		int x = left + 8;
		int y = top + 20;
		addRenderableWidget(CycleButton.<String>builder(Component::literal, info.model()).withValues(StatueInfo.MODELS).displayOnlyValue()
				.create(x, y, COLUMN, 16, text("statue.model"), (_, value) -> {
					part = EVERYTHING;
					change(info.withModel(value));
					rebuildWidgets();
				}));
		List<String> parts = new ArrayList<>(StatueModel.partNames(info.model()));
		parts.addFirst(EVERYTHING);
		addRenderableWidget(CycleButton.<String>builder(name -> name.isEmpty() ? text("statue.everything") : Component.literal(name), part).withValues(parts)
				.create(x, y + ROW, COLUMN, 16, text("statue.part"), (_, value) -> {
					part = value;
					rebuildWidgets();
				}));
		boolean everything = part.isEmpty();
		StatueInfo.Transform transform = everything ? info.overall() : info.part(part);
		for (int i = 0; i < (everything ? VALUES.length : SCALE); i++) {
			int index = i;
			boolean offset = i < 3;
			boolean radians = !everything && !offset;
			double value = offset ? transform.get(i) * 16 : radians ? Math.toDegrees(transform.get(i)) : transform.get(i);
			double limit = offset ? 256 : 360;
			number(text("statue." + VALUES[i]), x, y + (2 + i) * ROW, COLUMN, value, i == SCALE ? 0.1 : -limit, i == SCALE ? 10 : limit, i == SCALE ? 0.1 : offset ? 1 : 5,
					written -> set(index, (float) (offset ? written / 16 : radians ? Math.toRadians(written) : written)));
		}
		button(text("statue.reset"), x, y + 9 * ROW, COLUMN, () -> {
			change(everything ? info.withOverall(_ -> StatueInfo.Transform.NONE) : info.withPart(part, _ -> StatueInfo.Transform.NONE));
			rebuildWidgets();
		});
		button(CommonComponents.GUI_DONE, x, y + 10 * ROW, COLUMN / 2 - 1, this::save);
		button(CommonComponents.GUI_CANCEL, x + COLUMN / 2 + 1, y + 10 * ROW, COLUMN / 2 - 1, this::onClose);
	}

	private void set(int index, float value) {
		change(part.isEmpty() ? info.withOverall(old -> old.with(index, value)) : info.withPart(part, old -> old.with(index, value)));
	}

	public void change(StatueInfo changed) {
		info = changed;
		statue.setInfo(changed);
	}

	public StatueInfo info() {
		return info;
	}

	public void save() {
		saved = true;
		ClientPlayNetworking.send(new EditorPayloads.SetStatue(statue.getBlockPos(), info));
		onClose();
	}

	@Override
	public void removed() {
		super.removed();
		if (!saved) {
			statue.setInfo(before);
		}
	}

	/** The statue has to be seen. */
	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		drawBackground(graphics, mouseX, mouseY, deltaTicks);
	}
}
