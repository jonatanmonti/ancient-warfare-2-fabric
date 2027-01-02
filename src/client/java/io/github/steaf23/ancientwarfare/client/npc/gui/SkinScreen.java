package io.github.steaf23.ancientwarfare.client.npc.gui;

import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.client.npc.render.entity.NpcModels;
import io.github.steaf23.ancientwarfare.client.structure.editor.ChooseScreen;
import io.github.steaf23.ancientwarfare.client.structure.editor.EditorScreen;
import io.github.steaf23.ancientwarfare.npc.entity.NpcSkin;
import io.github.steaf23.ancientwarfare.npc.menu.NpcContainerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Locale;

/** Where the player chooses what an npc looks like. */
public class SkinScreen extends EditorScreen {
	private static final int WIDTH = 300;
	private static final int HEIGHT = 170;
	private static final int CONTROL_WIDTH = 180;
	/** Until then the name of the player may not be complete. */
	private static final int TICKS_AFTER_TYPING = 20;

	private final NpcContainerMenu menu;
	private final Screen parent;
	private NpcSkin skin;
	private int ticksUntilSent = -1;

	public SkinScreen(NpcContainerMenu menu, Screen parent) {
		super(text("skin"), WIDTH, HEIGHT);
		this.menu = menu;
		this.parent = parent;
		skin = menu.getNpc().getSkin();
	}

	/** What the skin is called on a button. */
	public static Component describe(NpcSkin skin) {
		return switch (skin.type()) {
			case DEFAULT -> text("skin.default");
			case PLAYER -> Component.translatable("gui.ancientwarfare.skin.of_player", skin.player());
			case NPC -> skin.npcType() == null ? text("skin.npc") : Component.literal(skin.npcType().getPath());
		};
	}

	@Override
	protected void build() {
		int y = top + 22;
		for (NpcSkin.Type type : NpcSkin.Type.values()) {
			Component name = text("skin." + type.name().toLowerCase(Locale.ROOT));
			button(Component.literal(skin.type() == type ? "\u2714 " : "- ").append(name), left + 8, y, CONTROL_WIDTH, () -> change(skin.withType(type)));
			y += ROW;
			if (skin.type() != type) {
				continue;
			}
			if (type == NpcSkin.Type.PLAYER) {
				addPlayerName(y);
				y += ROW;
			} else if (type == NpcSkin.Type.NPC) {
				button(skin.npcType() == null ? text("skin.choose_type") : Component.literal(skin.npcType().toString()), left + 20, y, CONTROL_WIDTH - 12,
						() -> minecraft.setScreenAndShow(new ChooseScreen(text("skin.choose_type"), this, NpcModels.getTypes(), id -> change(skin.withNpcType(id)))));
				y += ROW;
				if (skin.npcType() != null) {
					button(skin.texture() == null ? text("skin.random") : shortName(skin.texture()), left + 20, y, CONTROL_WIDTH - 32,
							() -> minecraft.setScreenAndShow(new ChooseScreen(text("skin.choose_texture"), this, NpcModels.getTextures(skin.npcType()), id -> change(skin.withTexture(id)))));
					if (skin.texture() != null) {
						button(Component.literal("x"), left + CONTROL_WIDTH - 8, y, 16, () -> change(skin.withTexture(null)));
					}
					y += ROW;
				}
			}
		}
		if (skin.type() != NpcSkin.Type.DEFAULT) {
			toggle(text("skin.slim"), left + 8, y, CONTROL_WIDTH, skin.slim(), slim -> change(skin.withSlim(slim)));
		}
		button(CommonComponents.GUI_DONE, left + WIDTH - 68, top + HEIGHT - 24, 60, this::onClose);
	}

	private void addPlayerName(int y) {
		EditBox name = new EditBox(font, left + 20, y, CONTROL_WIDTH - 12, 16, text("skin.player"));
		name.setMaxLength(16);
		name.setValue(skin.player());
		name.setHint(text("skin.player_name"));
		name.setResponder(value -> {
			skin = skin.withPlayer(value.trim());
			ticksUntilSent = TICKS_AFTER_TYPING;
		});
		addRenderableWidget(name);
	}

	private static Component shortName(Identifier texture) {
		String path = texture.getPath();
		return Component.literal(path.substring(path.lastIndexOf('/') + 1).replace(".png", ""));
	}

	private void change(NpcSkin newSkin) {
		skin = newSkin;
		send();
		rebuildWidgets();
	}

	private void send() {
		ticksUntilSent = -1;
		menu.setSkin(skin);
	}

	@Override
	public void tick() {
		super.tick();
		if (ticksUntilSent >= 0 && --ticksUntilSent < 0) {
			send();
		}
	}

	@Override
	public void drawBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.drawBackground(graphics, mouseX, mouseY, a);
		int x = left + CONTROL_WIDTH + 18;
		graphics.fill(x, top + 22, left + WIDTH - 8, top + HEIGHT - 28, 0xff000000);
		graphics.enableScissor(x, top + 22, left + WIDTH - 8, top + HEIGHT - 28);
		NpcPortrait.extract(graphics, x - 3, top + HEIGHT - 24, 100, 50.0f, 0.9f, menu.getNpc());
		graphics.disableScissor();
	}

	@Override
	public void onClose() {
		if (ticksUntilSent >= 0) {
			send();
		}
		minecraft.setScreenAndShow(parent);
	}
}
