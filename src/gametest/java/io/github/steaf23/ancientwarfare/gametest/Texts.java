package io.github.steaf23.ancientwarfare.gametest;

import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;

/** Finds texts that are hidden behind a button, that run into each other, or that don't fit in their screen. */
public class Texts {

	private record Drawn(String text, int x, int y, int width) {
		int right() {
			return x + width;
		}
	}

	private static final Set<Drawn> DRAWN = new LinkedHashSet<>();
	private static final StackWalker STACK = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);
	private static final java.util.Map<String, String> ENGLISH = new java.util.HashMap<>();
	private static boolean recording = false;

	public static void drawn(Matrix3x2f pose, Font font, FormattedCharSequence sequence, int x, int y) {
		if (!recording || pose.m00 != 1 || pose.m11 != 1 || STACK.walk(frames -> {
			// Tooltips stand on top of everything.
			List<Class<?>> classes = frames.<Class<?>>map(StackWalker.StackFrame::getDeclaringClass).toList();
			return classes.stream().noneMatch(Screen.class::isAssignableFrom) || classes.stream().anyMatch(type -> type.getSimpleName().contains("Tooltip"));
		})) {
			return;
		}
		StringBuilder text = new StringBuilder();
		sequence.accept((_, _, code) -> {
			text.appendCodePoint(code);
			return true;
		});
		// Numbers of items stand on top of them.
		if (!text.toString().matches("[\\d.,kKmM\\s]*")) {
			DRAWN.add(new Drawn(text.toString(), Math.round(x + pose.m20), Math.round(y + pose.m21), font.width(sequence)));
		}
	}

	/** The tests go on, the log has them. */
	public static void look(ClientGameTestContext context, Object options) {
		problems(context).forEach(text -> Clicks.log("TEXT " + screen(context) + ": " + text));
	}

	private static String screen(ClientGameTestContext context) {
		return context.computeOnClient(client -> client.gui.screen() == null ? "" : client.gui.screen().getClass().getSimpleName());
	}

	static List<String> problems(ClientGameTestContext context) {
		context.runOnClient(_ -> {
			DRAWN.clear();
			recording = true;
		});
		context.waitTicks(2);
		return context.computeOnClient(client -> {
			recording = false;
			List<String> result = new ArrayList<>();
			Screen screen = client.gui.screen();
			if (screen == null || !screen.getClass().getName().startsWith("io.github.steaf23")) {
				return result;
			}
			List<AbstractWidget> widgets = new ArrayList<>();
			collect(screen, widgets);
			for (AbstractWidget widget : widgets) {
				if ((widget.getClass().getSimpleName().equals("Plain") || widget instanceof net.minecraft.client.gui.components.CycleButton) && client.font.width(widget.getMessage()) > widget.getWidth() - 4) {
					result.add("the button \"" + widget.getMessage().getString() + "\" needs " + (client.font.width(widget.getMessage()) + 4) + " and has " + widget.getWidth());
				}
			}
			int[] panel = panel(screen);
			List<Drawn> texts = List.copyOf(DRAWN);
			for (int i = 0; i < texts.size(); i++) {
				Drawn text = texts.get(i);
				for (AbstractWidget widget : widgets) {
					if (text.y + 7 > widget.getY() && text.y < widget.getBottom() && text.x < widget.getX() && text.right() - 1 > widget.getX()) {
						result.add("\"" + text.text + "\" goes " + (text.right() - widget.getX()) + " under \"" + widget.getMessage().getString() + "\"");
					}
				}
				// What an npc is like stands next to its window.
				if (!(screen instanceof io.github.steaf23.ancientwarfare.client.npc.gui.PlayerOwnedNpcScreen) && text.x >= panel[0] && text.x < panel[1] && text.right() > panel[1] - 3 || text.right() > screen.width) {
					result.add("\"" + text.text + "\" goes " + (text.right() - panel[1]) + " out of the screen");
				}
				for (int j = 0; j < texts.size(); j++) {
					Drawn other = texts.get(j);
					if (text.x < other.x && Math.abs(text.y - other.y) < 7 && text.right() > other.x) {
						result.add("\"" + text.text + "\" runs into \"" + other.text + "\"");
					}
				}
			}
			return result;
		});
	}

	private static boolean visible(AbstractWidget widget) {
		return (boolean) field(widget, AbstractWidget.class, "visible");
	}

	/** The same text in English, so that the tests find their buttons in every language. */
	static String english(Component text) {
		if (Minecraft.getInstance().getLanguageManager().getSelected().equals("en_us")) {
			return text.getString();
		}
		if (ENGLISH.isEmpty()) {
			for (String space : List.of("minecraft", "ancientwarfare")) {
				try (var reader = Minecraft.getInstance().getResourceManager().getResourceOrThrow(Identifier.fromNamespaceAndPath(space, "lang/en_us.json")).openAsReader()) {
					com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().entrySet().forEach(entry -> ENGLISH.put(entry.getKey(), entry.getValue().getAsString()));
				} catch (java.io.IOException e) {
					throw new AssertionError(e);
				}
			}
		}
		StringBuilder result = new StringBuilder();
		if (text.getContents() instanceof TranslatableContents contents && ENGLISH.containsKey(contents.getKey())) {
			Object[] args = java.util.Arrays.stream(contents.getArgs()).map(arg -> arg instanceof Component component ? english(component) : arg).toArray();
			result.append(args.length == 0 ? ENGLISH.get(contents.getKey()).replace("%%", "%") : ENGLISH.get(contents.getKey()).replace("%d", "%s").formatted(args));
		} else {
			result.append(text.plainCopy().getString());
		}
		text.getSiblings().forEach(sibling -> result.append(english(sibling)));
		return result.toString();
	}

	private static void collect(ContainerEventHandler parent, List<AbstractWidget> widgets) {
		parent.children().forEach(child -> {
			// What scrolls is cut off at its sides.
			if (child instanceof AbstractWidget widget && visible(widget) && (!(child instanceof ContainerEventHandler) || child instanceof EditBox)) {
				widgets.add(widget);
			}
		});
	}

	/** The left and the right of the window. */
	private static int[] panel(Screen screen) {
		if (screen instanceof AbstractContainerScreen<?> container) {
			int left = (int) field(container, AbstractContainerScreen.class, "leftPos");
			return new int[]{left, left + (int) field(container, AbstractContainerScreen.class, "imageWidth")};
		}
		for (Class<?> type = screen.getClass(); type != Screen.class; type = type.getSuperclass()) {
			for (String name : List.of("panelWidth", "WIDTH", "width")) {
				try {
					int width = (int) field(screen, type, name);
					for (Class<?> owner = screen.getClass(); owner != Screen.class; owner = owner.getSuperclass()) {
						try {
							int left = (int) field(screen, owner, "left");
							return new int[]{left, left + width};
						} catch (IllegalArgumentException _) {
						}
					}
				} catch (IllegalArgumentException _) {
				}
			}
		}
		return new int[]{0, screen.width};
	}

	private static Object field(Object owner, Class<?> type, String name) {
		try {
			var field = type.getDeclaredField(name);
			field.setAccessible(true);
			return field.get(owner);
		} catch (NoSuchFieldException e) {
			throw new IllegalArgumentException(e);
		} catch (IllegalAccessException e) {
			throw new AssertionError(e);
		}
	}
}
