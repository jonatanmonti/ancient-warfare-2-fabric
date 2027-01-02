package io.github.steaf23.ancientwarfare.client.npc.gui;

import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.npc.bard.SongSettings;
import io.github.steaf23.ancientwarfare.npc.bard.Tune;
import io.github.steaf23.ancientwarfare.npc.menu.NpcContainerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Where the player chooses what a bard plays.
 */
public class SongScreen extends Screen {

	private static final int WIDTH = 190;
	private static final int HEIGHT = 180;
	private static final int PAUSE_STEP = 10;

	private final NpcContainerMenu menu;
	private final Screen parent;
	private int left;
	private int top;

	public SongScreen(NpcContainerMenu menu, Screen parent) {
		super(Component.translatable("gui.ancientwarfare.songs"));
		this.menu = menu;
		this.parent = parent;
	}

	private SongSettings songs() {
		return menu.getNpc().getSongs();
	}

	@Override
	protected void init() {
		super.init();
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2;
		int y = top + 20;
		for (Tune tune : Tune.values()) {
			addToggle(Component.translatable("tune.ancientwarfare." + tune.getSerializedName()), songs().tunes().contains(tune), y, songs().toggle(tune));
			y += 17;
		}
		y += 2;
		addToggle(Component.translatable("gui.ancientwarfare.songs.random"), songs().random(), y, songs().toggleRandom());
		addToggle(Component.translatable("gui.ancientwarfare.songs.only_for_players"), songs().onlyForPlayers(), y + 17, songs().toggleOnlyForPlayers());
		addPauseButton("-", left + 8, -PAUSE_STEP);
		addPauseButton("+", left + 114, PAUSE_STEP);
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, _ -> onClose()).bounds(left + WIDTH - 62, top + HEIGHT - 20, 54, 16).build());
	}

	private void addToggle(Component name, boolean on, int y, SongSettings toggled) {
		addRenderableWidget(Button.builder(Component.literal(on ? "\u2714 " : "- ").append(name), _ -> set(toggled)).bounds(left + 8, y, WIDTH - 16, 16).build());
	}

	private void addPauseButton(String text, int x, int change) {
		addRenderableWidget(Button.builder(Component.literal(text), _ -> set(songs().withPause(songs().pause() + change))).bounds(x, top + HEIGHT - 20, 16, 16).build());
	}

	private void set(SongSettings songs) {
		menu.setSongs(songs);
		rebuildWidgets();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ScreenHelper.GUI_BACKGROUND, left, top, WIDTH, HEIGHT);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		graphics.text(font, title, left + 8, top + 7, 0xff404040, false);
		Component pause = Component.translatable("gui.ancientwarfare.songs.pause", songs().pause());
		graphics.text(font, pause, left + 69 - font.width(pause) / 2, top + HEIGHT - 16, 0xff404040, false);
	}

	@Override
	public void onClose() {
		minecraft.setScreenAndShow(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
