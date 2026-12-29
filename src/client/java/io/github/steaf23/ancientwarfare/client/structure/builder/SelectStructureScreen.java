package io.github.steaf23.ancientwarfare.client.structure.builder;

import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Minecraft;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.client.core.gui.components.ActionList;
import io.github.steaf23.ancientwarfare.client.core.gui.components.SubScreen;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** All structures that can be built, with a box to search them. */
public class SelectStructureScreen extends SubScreen {
	private static final int WIDTH = 240;
	private static final int HEIGHT = 220;

	private final @Nullable Screen parent;
	private final List<StructurePayloads.Entry> structures;
	private EditBox search;
	private ActionList list;
	private int left;
	private int top;

	public SelectStructureScreen(@Nullable Screen parent, List<StructurePayloads.Entry> structures) {
		super(title());
		this.parent = parent;
		this.structures = structures.stream().sorted(Comparator.comparing(StructurePayloads.Entry::name, String.CASE_INSENSITIVE_ORDER)).toList();
	}

	/** The same list is for everything that a tool can place. */
	private static Component title() {
		Player player = Minecraft.getInstance().player;
		String kind = player == null ? "structure" : player.isHolding(AWItems.LOOT_PLACER) ? "loot" : player.isHolding(AWItems.TOWN_BUILDER) ? "town" : "structure";
		return Component.translatable("gui.ancientwarfare." + kind + ".select");
	}

	@Override
	protected void init() {
		super.init();
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2;
		String text = search == null ? "" : search.getValue();
		search = new EditBox(font, left + 8, top + 20, WIDTH - 16, 14, Component.translatable("gui.ancientwarfare.warehouse.search"));
		search.setHint(Component.translatable("gui.ancientwarfare.warehouse.search"));
		search.setValue(text);
		search.setResponder(_ -> updateList());
		addRenderableWidget(search);
		list = addRenderableWidget(new ActionList(minecraft, left + 8, top + 38, WIDTH - 16, HEIGHT - 46, true));
		updateList();
		setInitialFocus(search);
	}

	private void updateList() {
		String text = search.getValue().toLowerCase(Locale.ROOT).trim();
		list.setLines(structures.stream()
				.filter(entry -> entry.name().toLowerCase(Locale.ROOT).contains(text))
				.map(entry -> new ActionList.Line(Component.literal(entry.name()), 0xffffffff, true, () -> choose(entry)))
				.toList());
		list.setScrollAmount(0);
	}

	private void choose(StructurePayloads.Entry entry) {
		ClientPlayNetworking.send(new StructurePayloads.Choose(entry.id()));
		onClose();
	}

	@Override
	public void onClose() {
		minecraft.setScreenAndShow(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void drawBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		ScreenHelper.extractPanel(graphics, left, top, WIDTH, HEIGHT);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		super.extractRenderState(graphics, mouseX, mouseY, deltaTicks);
		graphics.text(font, title, left + 8, top + 7, 0xff404040, false);
	}
}
