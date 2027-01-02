package io.github.steaf23.ancientwarfare.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Clicks with the mouse on everything that a screen has, the same way that a player does. */
public class Clicks {
	private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
	/** Clicks are only noted while this is on, they do nothing. */
	private static final Set<String> ALREADY = Set.of("Loot", "Up", "Down", "Reset", "Remove", "line 1");

	private static boolean audit;
	private int sounds;
	private static final List<Object> HITS = new ArrayList<>();
	private static int packets;

	private final ClientGameTestContext context;
	private final net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext server;
	private final Set<String> seen = new HashSet<>();
	final List<String> problems = new ArrayList<>();

	Clicks(ClientGameTestContext context, net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext server) {
		this.context = context;
		this.server = server;
		context.runOnClient(client -> client.getSoundManager().addListener((sound, _, _, _) -> {
			// The click of the button itself doesn't count, nor what sounds in the world.
			if (sound.getIdentifier().getNamespace().equals("ancientwarfare")
					|| sound.getSource() == net.minecraft.sounds.SoundSource.UI && !sound.getIdentifier().getPath().equals("ui.button.click")) {
				sounds++;
			}
		}));
	}

	public static boolean hit(Object target) {
		HITS.add(target);
		return audit;
	}

	public static void sent(Packet<?> packet) {
		if (packet instanceof ServerboundCustomPayloadPacket || packet instanceof ServerboundContainerButtonClickPacket) {
			packets++;
		}
	}

	record Target(Object object, double x, double y, String name, boolean active, boolean inside) {
	}

	/** @param open opens the screen from the world */
	void explore(String name, Runnable open) {
		explore(name, open, 0);
	}

	private void explore(String name, Runnable open, int depth) {
		reopen(open);
		Class<?> type = screenClass();
		if (type == null) {
			problem(name + " did not open");
			context.takeScreenshot("closed_" + name);
			return;
		}
		if (!seen.add(depth == 0 ? name : type.getSimpleName())) {
			return;
		}
		log(name + ": " + type.getSimpleName());
		context.takeScreenshot("click_" + name.replaceAll("[^A-Za-z0-9]+", "_"));

		audit(name);

		List<Target> targets = targets();
		for (int i = 0; i < targets.size(); i++) {
			if (screenClass() != type) {
				reopen(open);
				if (screenClass() != type) {
					problem(name + " did not open again, now it is " + screenClass());
					return;
				}
			}
			List<Target> now = targets();
			if (i >= now.size()) {
				break;
			}
			Target target = now.get(i);
			if (!target.active || !target.inside) {
				continue;
			}
			String before = describe();
			int sent = packets;
			click(target.x, target.y, LEFT);
			context.waitTicks(4);
			if (target.object instanceof net.minecraft.client.gui.components.MultiLineEditBox box) {
				String old = context.computeOnClient(_ -> box.getValue());
				context.getInput().typeChars("1");
				context.waitTick();
				if (old.equals(context.computeOnClient(_ -> box.getValue()))) {
					problem(name + ": the text \"" + target.name + "\" does not take what is typed");
				}
				context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
				context.waitTick();
				continue;
			}
			if (target.object instanceof EditBox box) {
				String old = context.computeOnClient(_ -> box.getValue());
				context.getInput().typeChars("1");
				context.waitTick();
				String changed = context.computeOnClient(_ -> box.getValue());
				log("  field \"" + target.name + "\": \"" + old + "\" > \"" + changed + "\"");
				if (old.equals(changed)) {
					problem(name + ": the field \"" + target.name + "\" does not take what is typed");
				}
				context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
				context.waitTick();
				continue;
			}
			Class<?> after = screenClass();
			boolean changed = !before.equals(describe());
			log("  \"" + target.name + "\" " + (after != type ? "goes to " + (after == null ? "the game" : after.getSimpleName()) : (changed ? "changes the screen" : "") + (packets > sent ? " tells the server" : "")));
			if (after == type && !changed && packets == sent && !atItsEnd(now, target)) {
				problem(name + ": \"" + target.name + "\" (" + target.object.getClass().getSimpleName() + ") does nothing visible");
			}
			if (after != null && after != type && depth < 3 && !seen.contains(after.getSimpleName())) {
				int index = i;
				explore(name + " > " + target.name, () -> {
					reopen(open);
					List<Target> again = targets();
					if (index < again.size()) {
						click(again.get(index).x, again.get(index).y, LEFT);
						context.waitTicks(5);
					}
				}, depth + 1);
			}
		}

		// The key of the inventory and escape leave every screen.
		reopen(open);
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(3);
		if (screenClass() == type) {
			problem(name + " does not close with escape");
		}
		if (server != null) {
			String menu = server.computeOnServer(s -> SmokeTest.player(s).containerMenu == SmokeTest.player(s).inventoryMenu ? "" : SmokeTest.player(s).containerMenu.getClass().getSimpleName());
			if (screenClass() == null && !menu.isEmpty()) {
				problem(name + ": the server still has " + menu + " open");
			}
		}
		reopen(open);
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitTicks(3);
		log("  the key of the inventory " + (screenClass() == type ? "does not close it" : "closes it"));
	}

	/** Whether a button had nothing to do: a number that was as low as it can be, or something that was already like that. */
	private boolean atItsEnd(List<Target> all, Target target) {
		if (target.name.equals("-") || target.name.equals("-1")) {
			// It has to work after the button for more next to it.
			Target more = all.stream().filter(other -> other.name.equals(target.name.replace('-', '+')) && Math.abs(other.y - target.y) < 2 && other.x > target.x)
					.min(java.util.Comparator.comparingDouble(other -> other.x)).orElse(null);
			if (more == null) {
				return false;
			}
			String lowest = describe();
			click(more.x, more.y, LEFT);
			context.waitTicks(3);
			String higher = describe();
			click(target.x, target.y, LEFT);
			context.waitTicks(3);
			return !higher.equals(lowest) && describe().equals(lowest);
		}
		// The page that is open, a list with one line, a creature that stands as it always does, and nothing to remove.
		return ALREADY.contains(target.name);
	}

	private void reopen(Runnable open) {
		context.runOnClient(client -> {
			if (client.gui.screen() != null) {
				if (client.player.containerMenu != client.player.inventoryMenu) {
					client.player.closeContainer();
				}
				client.setScreenAndShow(null);
			}
		});
		context.waitTicks(3);
		open.run();
		context.waitTicks(5);
	}

	/** Clicks on the middle of everything, without letting it do anything, to see that nothing else is in the way. */
	void audit(String name) {
		int fine = 0;
		Texts.problems(context).forEach(text -> problem(name + ": " + text));
		for (Target target : targets()) {
			if (!target.active || target.object instanceof ObjectSelectionList.Entry<?>) {
				continue;
			}
			if (!target.inside) {
				problem(name + ": \"" + target.name + "\" is outside of the window at " + target.x + ", " + target.y);
				continue;
			}
			fine += expect(name, target.name, target.object, target.x, target.y, LEFT);
		}
		List<Target> slots = context.computeOnClient(client -> {
			List<Target> result = new ArrayList<>();
			if (client.gui.screen() instanceof AbstractContainerScreen<?> screen) {
				int left = (client.getWindow().getGuiScaledWidth() - width(screen)) / 2;
				int top = (client.getWindow().getGuiScaledHeight() - height(screen)) / 2;
				for (Slot slot : screen.getMenu().slots) {
					if (slot.isActive()) {
						result.add(new Target(slot, left + slot.x + 8, top + slot.y + 8, "slot " + slot.index, true, true));
					}
				}
			}
			return result;
		});
		for (Target slot : slots) {
			fine += expect(name, slot.name, slot.object, slot.x, slot.y, LEFT);
			fine += expect(name, slot.name + " right", slot.object, slot.x, slot.y, InputConstants.MOUSE_BUTTON_RIGHT);
		}
		log("  " + fine + " clicks reach what they point at, " + slots.size() + " slots");
	}

	private static int width(AbstractContainerScreen<?> screen) {
		return field(screen, "imageWidth");
	}

	private static int height(AbstractContainerScreen<?> screen) {
		return field(screen, "imageHeight");
	}

	private static int field(AbstractContainerScreen<?> screen, String name) {
		try {
			var field = AbstractContainerScreen.class.getDeclaredField(name);
			field.setAccessible(true);
			return field.getInt(screen);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private int expect(String name, String what, Object object, double x, double y, int button) {
		context.runOnClient(_ -> {
			audit = true;
			HITS.clear();
		});
		click(x, y, button);
		boolean reached = context.computeOnClient(_ -> {
			audit = false;
			return HITS.contains(object);
		});
		if (!reached) {
			problem(name + ": a click on \"" + what + "\" gets to " + HITS.stream().map(hit -> hit.getClass().getSimpleName() + (hit instanceof AbstractWidget widget ? " " + widget.getMessage().getString() : hit instanceof Slot slot ? " " + slot.index : "")).toList());
		}
		return reached ? 1 : 0;
	}

	void click(double x, double y, int button) {
		double scale = context.computeOnClient(client -> (double) client.getWindow().getGuiScale());
		context.getInput().setCursorPos(x * scale, y * scale);
		context.waitTick();
		context.getInput().pressMouse(button);
		context.waitTick();
	}

	/** The input of the tests does not tell the mouse that shift is down. */
	void shiftClick(double x, double y, int button) {
		double scale = context.computeOnClient(client -> (double) client.getWindow().getGuiScale());
		context.getInput().setCursorPos(x * scale, y * scale);
		context.waitTick();
		context.runOnClient(client -> {
			try {
				for (var method : net.minecraft.client.MouseHandler.class.getDeclaredMethods()) {
					if (method.getName().equals("onButton")) {
						method.setAccessible(true);
						for (int action : new int[]{1, 0}) {
							method.invoke(client.mouseHandler, client.getWindow().handle(), new net.minecraft.client.input.MouseButtonInfo(button, 1), action);
						}
						return;
					}
				}
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
			throw new AssertionError("No onButton");
		});
		context.waitTicks(4);
	}

	/** Clicks on the button with this text. */
	void press(String text) {
		press(text, LEFT);
	}

	void press(String text, int button) {
		for (Target target : targets()) {
			if (target.active && target.inside && target.name.equals(text)) {
				click(target.x, target.y, button);
				return;
			}
		}
		throw new AssertionError("There is no button " + text + " in " + targets().stream().map(Target::name).toList());
	}

	private Class<?> screenClass() {
		return context.computeOnClient(client -> client.gui.screen() == null ? null : client.gui.screen().getClass());
	}

	List<Target> targets() {
		return context.computeOnClient(Clicks::targetsNow);
	}

	private static List<Target> targetsNow(net.minecraft.client.Minecraft client) {
		List<Target> result = new ArrayList<>();
		Screen screen = client.gui.screen();
		if (screen != null) {
			collect(screen, 0, 0, screen.width, screen.height, result);
		}
		return result;
	}

	private static void collect(ContainerEventHandler parent, int left, int top, int right, int bottom, List<Target> result) {
		int entries = 0;
		for (GuiEventListener child : parent.children()) {
			if (child.getClass().getSimpleName().startsWith("Slot")) {
				continue;
			}
			if (child instanceof ObjectSelectionList.Entry<?> entry) {
				double y = entry.getY() + entry.getHeight() / 2.0;
				if (y > top && y < bottom && entries++ < 3) {
					result.add(new Target(entry, entry.getX() + Math.min(20, entry.getWidth() / 2.0), y, "line " + entries, true, true));
				}
			} else if (child instanceof ContainerEventHandler container) {
				if (container instanceof AbstractWidget widget) {
					collect(container, Math.max(left, widget.getX()), Math.max(top, widget.getY()), Math.min(right, widget.getRight()), Math.min(bottom, widget.getBottom()), result);
				} else {
					collect(container, left, top, right, bottom, result);
				}
			} else if (child instanceof AbstractWidget widget) {
				double x = widget.getX() + widget.getWidth() / 2.0;
				double y = widget.getY() + widget.getHeight() / 2.0;
				boolean inside = x > left && y > top && x < right && y < bottom;
				// Further down in something that scrolls.
				if (inside || parent instanceof Screen) {
					result.add(new Target(widget, x, y, Texts.english(widget.getMessage()), widget.isActive(), inside));
				}
			}
		}
	}

	private String describe() {
		return context.computeOnClient(client -> {
			StringBuilder result = new StringBuilder();
			if (client.gui.screen() != null) {
				describe(client.gui.screen(), result);
				state(client.gui.screen(), result);
				result.append(sounds);
			}
			return result.toString();
		});
	}

	/** What the screen remembers, like what was selected in it. */
	private static void state(Screen screen, StringBuilder result) {
		for (Class<?> type = screen.getClass(); type.getName().startsWith("io.github.steaf23"); type = type.getSuperclass()) {
			for (var field : type.getDeclaredFields()) {
				if (!java.lang.reflect.Modifier.isStatic(field.getModifiers()) && !GuiEventListener.class.isAssignableFrom(field.getType()) && !Runnable.class.isAssignableFrom(field.getType())) {
					try {
						field.setAccessible(true);
						String value = String.valueOf(field.get(screen));
						// Objects without a text of their own are others every time.
						if (!value.contains("@")) {
							result.append(field.getName()).append('=').append(value).append('\n');
						}
					} catch (ReflectiveOperationException e) {
						throw new AssertionError(e);
					}
				}
			}
		}
	}

	private static void describe(ContainerEventHandler parent, StringBuilder result) {
		for (GuiEventListener child : parent.children()) {
			result.append(child.getClass().getSimpleName());
			if (child instanceof LayoutElement element) {
				result.append(element.getX()).append(',').append(element.getY());
			}
			if (child instanceof AbstractWidget widget) {
				result.append(widget.getMessage().getString()).append(widget.isActive());
			}
			if (child instanceof net.minecraft.client.gui.components.Checkbox box) {
				result.append(box.selected());
			}
			if (child instanceof EditBox box) {
				result.append(box.getValue());
			}
			if (child instanceof ObjectSelectionList.Entry<?> entry) {
				result.append(entry.getNarration().getString());
			}
			if (child instanceof ContainerEventHandler container) {
				describe(container, result);
			}
			result.append('\n');
		}
	}

	void problem(String text) {
		problems.add(text);
		log("PROBLEM " + text);
	}

	static void log(String text) {
		System.out.println("CLICK " + text);
	}
}
