package io.github.steaf23.ancientwarfare.client.structure.editor;

import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.client.core.gui.components.SubScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

/** A panel with settings: numbers, choices and labels in rows. */
public abstract class EditorScreen extends SubScreen {
	protected static final int ROW = 18;
	private static final int TEXT_COLOR = 0xff404040;

	private final int panelWidth;
	private final int panelHeight;
	private final List<Label> labels = new ArrayList<>();
	protected int left;
	protected int top;

	private record Label(Component text, int x, int y) {
	}

	protected EditorScreen(Component title, int panelWidth, int panelHeight) {
		super(title);
		this.panelWidth = panelWidth;
		this.panelHeight = panelHeight;
	}

	@Override
	protected void init() {
		super.init();
		left = panelLeft();
		top = (height - panelHeight) / 2;
		labels.clear();
		build();
	}

	protected int panelLeft() {
		return (width - panelWidth) / 2;
	}

	/** Adds what is in the panel. */
	protected abstract void build();

	protected void label(Component text, int x, int y) {
		labels.add(new Label(text, x, y));
	}

	protected static Component text(String key) {
		return Component.translatable("gui.ancientwarfare." + key);
	}

	protected void button(Component text, int x, int y, int buttonWidth, Runnable action) {
		addRenderableWidget(Button.builder(text, _ -> action.run()).bounds(x, y, buttonWidth, 16).build());
	}

	protected void toggle(Component text, int x, int y, int buttonWidth, boolean value, Consumer<Boolean> action) {
		addRenderableWidget(CycleButton.onOffBuilder(value).create(x, y, buttonWidth, 16, text, (_, chosen) -> action.accept(chosen)));
	}

	protected void number(Component text, int x, int y, int rowWidth, double value, double min, double max, double step, DoubleConsumer action) {
		number(text, x, y, rowWidth, 40, value, min, max, step, action);
	}

	/** A name with a box behind it. The number changes with the buttons next to it, with the wheel or by writing. */
	protected void number(Component text, int x, int y, int rowWidth, int boxWidth, double value, double min, double max, double step, DoubleConsumer action) {
		label(text, x, y + 4);
		int right = x + rowWidth;
		EditBox box = new EditBox(font, right - 14 - boxWidth, y, boxWidth, 16, text) {
			@Override
			public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
				add(this, Math.signum(scrollY) * step, min, max);
				return true;
			}
		};
		box.setMaxLength(9);
		box.setValue(format(value));
		box.setResponder(written -> {
			Double number = parse(written);
			box.setTextColor(number == null || number < min || number > max ? 0xffff5555 : 0xffe0e0e0);
			if (number != null && number >= min && number <= max) {
				action.accept(number);
			}
		});
		addRenderableWidget(box);
		button(Component.literal("-"), right - 28 - boxWidth, y, 14, () -> add(box, -step, min, max));
		button(Component.literal("+"), right - 14, y, 14, () -> add(box, step, min, max));
	}

	private static void add(EditBox box, double step, double min, double max) {
		Double number = parse(box.getValue());
		box.setValue(format(Math.clamp((number == null ? 0 : number) + step, min, max)));
	}

	private static Double parse(String text) {
		try {
			double number = Double.parseDouble(text.trim().replace(',', '.'));
			return Double.isFinite(number) ? number : null;
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private static String format(double value) {
		if (Math.abs(value - Math.rint(value)) < 0.005) {
			return Long.toString(Math.round(value));
		}
		return String.format(Locale.ROOT, "%.2f", value);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void drawBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		ScreenHelper.extractPanel(graphics, left, top, panelWidth, panelHeight);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		super.extractRenderState(graphics, mouseX, mouseY, deltaTicks);
		graphics.text(font, title, left + 8, top + 7, TEXT_COLOR, false);
		for (Label label : labels) {
			graphics.text(font, label.text(), label.x(), label.y(), TEXT_COLOR, false);
		}
	}
}
