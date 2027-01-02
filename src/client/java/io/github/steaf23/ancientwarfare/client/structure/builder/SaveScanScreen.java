package io.github.steaf23.ancientwarfare.client.structure.builder;

import net.minecraft.client.gui.components.Tooltip;
import java.util.Optional;
import io.github.steaf23.ancientwarfare.client.core.gui.components.ActionList;
import io.github.steaf23.ancientwarfare.client.structure.editor.EditorScreen;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePayloads;
import io.github.steaf23.ancientwarfare.structure.scanner.ScanSettings;
import io.github.steaf23.ancientwarfare.structure.template.StructureRules;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/** The name of a structure that was scanned and, for builders in creative mode, where it appears in the world. */
public class SaveScanScreen extends EditorScreen {
	private static final int WIDTH = 300;
	private static final int HEIGHT = 222;
	private static final int COLUMN = 139;

	private enum Page {
		GENERAL, TERRAIN, BIOMES, DIMENSIONS
	}

	private final StructurePayloads.OpenScanner opened;
	private String name;
	private StructureRules.Selection selection;
	private StructureRules.Terrain terrain;
	private StructureRules.Land land;
	private boolean biomeWhitelist;
	private boolean dimensionWhitelist;
	private final List<Identifier> biomes;
	private final List<Identifier> dimensions;
	private boolean showsBox;
	private Page page = Page.GENERAL;
	private String search = "";
	private ActionList list;

	public SaveScanScreen(StructurePayloads.OpenScanner opened) {
		super(text("scanner"), WIDTH, HEIGHT);
		this.opened = opened;
		StructureRules rules = opened.settings().rules();
		name = opened.settings().name();
		selection = rules.selection();
		terrain = rules.terrain();
		land = rules.land();
		biomeWhitelist = rules.location().biomeWhitelist();
		dimensionWhitelist = rules.location().dimensionWhitelist();
		biomes = new ArrayList<>(rules.location().biomes());
		dimensions = new ArrayList<>(rules.location().dimensions());
		showsBox = opened.showsBox();
	}

	@Override
	protected void build() {
		boolean creative = minecraft.player != null && minecraft.player.isCreative();
		int x = left + 8;
		int y = top + 20;
		EditBox nameBox = new EditBox(font, x, y, WIDTH - 16, 16, text("scanner.name"));
		nameBox.setMaxLength(ScanSettings.MAX_NAME);
		nameBox.setHint(text("scanner.name"));
		nameBox.setValue(name);
		nameBox.setResponder(value -> name = value);
		addRenderableWidget(nameBox);
		if (creative) {
			for (Page tab : Page.values()) {
				button(text("scanner.page." + tab.name().toLowerCase(Locale.ROOT)), x + tab.ordinal() * 71, y + ROW, 70, () -> {
					page = tab;
					search = "";
					rebuildWidgets();
				});
			}
		}
		int first = y + 2 * ROW + 4;
		switch (page) {
			case GENERAL -> buildGeneral(x, first, creative);
			case TERRAIN -> buildTerrain(x, first);
			case BIOMES -> buildList(x, first, biomeIds(), biomes, biomeWhitelist, value -> biomeWhitelist = value);
			case DIMENSIONS -> buildList(x, first, dimensionIds(), dimensions, dimensionWhitelist, value -> dimensionWhitelist = value);
		}
		int bottom = top + HEIGHT - 24;
		boolean restore = creative && opened.block().isPresent();
		int count = restore ? 4 : 3;
		int buttonWidth = (WIDTH - 16) / count - 2;
		button(text("scanner.save"), x, bottom, buttonWidth, () -> send(StructurePayloads.ScanAction.SAVE));
		if (restore) {
			button(text("scanner.restore"), x + buttonWidth + 2, bottom, buttonWidth, () -> send(StructurePayloads.ScanAction.RESTORE));
		}
		button(text("scanner.keep"), x + (count - 2) * (buttonWidth + 2), bottom, buttonWidth, () -> send(StructurePayloads.ScanAction.KEEP));
		button(CommonComponents.GUI_CANCEL, x + (count - 1) * (buttonWidth + 2), bottom, buttonWidth, this::onClose);
		if (!opened.ready()) {
			label(text("scanner.not_ready"), x, bottom - 12);
		}
		if (page == Page.GENERAL) {
			setInitialFocus(nameBox);
		}
	}

	private void buildGeneral(int x, int y, boolean creative) {
		int second = x + COLUMN + 6;
		toggle(text("scanner.survival"), x, y, COLUMN, selection.survival(), value -> selection = select(selection.worldGen(), value, selection.unique()));
		if (opened.block().isPresent()) {
			toggle(text("scanner.shows_box"), second, y, COLUMN, showsBox, value -> showsBox = value);
		}
		if (!creative) {
			return;
		}
		toggle(text("scanner.world_gen"), x, y + ROW, COLUMN, selection.worldGen(), value -> selection = select(value, selection.survival(), selection.unique()));
		toggle(text("scanner.unique"), second, y + ROW, COLUMN, selection.unique(), value -> selection = select(selection.worldGen(), selection.survival(), value));
		number(text("scanner.weight"), x, y + 2 * ROW, COLUMN, selection.weight(), 0, 1000, 1, value -> selection = select((int) value, selection.cluster(), selection.spacing(), selection.territory()));
		number(text("scanner.cluster"), second, y + 2 * ROW, COLUMN, selection.cluster(), 0, 10000, 1, value -> selection = select(selection.weight(), (int) value, selection.spacing(), selection.territory()));
		number(text("scanner.spacing"), x, y + 3 * ROW, COLUMN, selection.spacing(), 0, 10000, 16, value -> selection = select(selection.weight(), selection.cluster(), (int) value, selection.territory()));
		label(text("scanner.territory"), x, y + 4 * ROW + 4);
		EditBox territory = new EditBox(font, second, y + 4 * ROW, COLUMN, 16, text("scanner.territory"));
		territory.setMaxLength(64);
		territory.setValue(selection.territory());
		territory.setResponder(value -> selection = select(selection.weight(), selection.cluster(), selection.spacing(), value));
		addRenderableWidget(territory);
		toggle(text("scanner.peaceful"), x, y + 5 * ROW, COLUMN, land.peaceful(), value -> land = new StructureRules.Land(value, land.adapts(), land.biome()));
		toggle(text("scanner.adapts"), second, y + 5 * ROW, COLUMN, land.adapts(), value -> land = new StructureRules.Land(land.peaceful(), value, land.biome()));
	}

	private void buildTerrain(int x, int y) {
		int second = x + COLUMN + 6;
		addRenderableWidget(CycleButton.<StructureRules.Type>builder(type -> text("scanner.type." + type.id()), terrain.type()).withValues(StructureRules.Type.values())
				.create(x, y, COLUMN, 16, text("scanner.type"), (_, value) -> terrain = new StructureRules.Terrain(value, terrain.leveling(), terrain.fill(), terrain.border(), terrain.keepsTerrain(),
						terrain.minHeight(), terrain.maxHeight(), terrain.minWaterDepth(), terrain.maxWaterDepth())));
		toggle(text("scanner.keeps_terrain"), second, y, COLUMN, terrain.keepsTerrain(), value -> terrain = new StructureRules.Terrain(terrain.type(), terrain.leveling(), terrain.fill(), terrain.border(), value,
				terrain.minHeight(), terrain.maxHeight(), terrain.minWaterDepth(), terrain.maxWaterDepth()));
		number(text("scanner.leveling"), x, y + ROW, COLUMN, terrain.leveling(), 0, 64, 1, value -> terrain = ground((int) value, terrain.fill(), terrain.border()));
		number(text("scanner.fill"), second, y + ROW, COLUMN, terrain.fill(), 0, 64, 1, value -> terrain = ground(terrain.leveling(), (int) value, terrain.border()));
		number(text("scanner.border"), x, y + 2 * ROW, COLUMN, terrain.border(), 0, 32, 1, value -> terrain = ground(terrain.leveling(), terrain.fill(), (int) value));
		EditBox biome = new EditBox(font, second, y + 2 * ROW, COLUMN, 16, text("scanner.biome"));
		biome.setMaxLength(128);
		biome.setHint(text("scanner.biome"));
		biome.setTooltip(Tooltip.create(text("scanner.biome.tooltip")));
		biome.setValue(land.biome().map(Identifier::toString).orElse(""));
		biome.setResponder(value -> land = new StructureRules.Land(land.peaceful(), land.adapts(), value.isBlank() ? Optional.empty() : Optional.ofNullable(Identifier.tryParse(value.trim()))));
		addRenderableWidget(biome);
		number(text("scanner.min_height"), x, y + 3 * ROW, COLUMN, terrain.minHeight(), -512, 1024, 1, value -> terrain = heights((int) value, terrain.maxHeight(), terrain.minWaterDepth(), terrain.maxWaterDepth()));
		number(text("scanner.max_height"), second, y + 3 * ROW, COLUMN, terrain.maxHeight(), -512, 1024, 1, value -> terrain = heights(terrain.minHeight(), (int) value, terrain.minWaterDepth(), terrain.maxWaterDepth()));
		number(text("scanner.min_water_depth"), x, y + 4 * ROW, COLUMN, terrain.minWaterDepth(), 0, 256, 1, value -> terrain = heights(terrain.minHeight(), terrain.maxHeight(), (int) value, terrain.maxWaterDepth()));
		number(text("scanner.max_water_depth"), second, y + 4 * ROW, COLUMN, terrain.maxWaterDepth(), 0, 256, 1, value -> terrain = heights(terrain.minHeight(), terrain.maxHeight(), terrain.minWaterDepth(), (int) value));
	}

	/** Everything that there is, with what was chosen in another color. */
	private void buildList(int x, int y, List<Identifier> known, List<Identifier> chosen, boolean whitelist, java.util.function.Consumer<Boolean> action) {
		addRenderableWidget(CycleButton.<Boolean>builder(value -> text(value ? "scanner.whitelist" : "scanner.blacklist"), whitelist).withValues(true, false).displayOnlyValue()
				.create(x, y, COLUMN, 16, text("scanner.whitelist"), (_, value) -> action.accept(value)));
		EditBox box = new EditBox(font, x + COLUMN + 6, y, COLUMN, 16, text("warehouse.search"));
		box.setHint(text("warehouse.search"));
		box.setValue(search);
		TreeSet<Identifier> all = new TreeSet<>(known);
		all.addAll(chosen);
		list = addRenderableWidget(new ActionList(minecraft, x, y + ROW, WIDTH - 16, 100, true));
		box.setResponder(value -> {
			search = value;
			updateList(all, chosen);
			list.setScrollAmount(0);
		});
		addRenderableWidget(box);
		updateList(all, chosen);
	}

	private void updateList(TreeSet<Identifier> all, List<Identifier> chosen) {
		String searched = search.toLowerCase(Locale.ROOT).trim();
		list.setLines(all.stream().filter(id -> id.toString().contains(searched))
				.map(id -> new ActionList.Line(Component.literal((chosen.contains(id) ? "[x] " : "[ ] ") + id), chosen.contains(id) ? 0xffffff55 : 0xffffffff, true, () -> {
					if (!chosen.remove(id)) {
						chosen.add(id);
					}
					updateList(all, chosen);
				})).toList());
	}

	private List<Identifier> biomeIds() {
		return minecraft.getConnection() == null ? List.of() : minecraft.getConnection().registryAccess().lookupOrThrow(Registries.BIOME).listElementIds().map(ResourceKey::identifier).toList();
	}

	private List<Identifier> dimensionIds() {
		return minecraft.getConnection() == null ? List.of() : minecraft.getConnection().levels().stream().map(ResourceKey::identifier).toList();
	}

	private StructureRules.Selection select(boolean worldGen, boolean survival, boolean unique) {
		return new StructureRules.Selection(worldGen, survival, unique, selection.weight(), selection.cluster(), selection.spacing(), selection.territory());
	}

	private StructureRules.Selection select(int weight, int cluster, int spacing, String territory) {
		return new StructureRules.Selection(selection.worldGen(), selection.survival(), selection.unique(), weight, cluster, spacing, territory);
	}

	private StructureRules.Terrain ground(int leveling, int fill, int border) {
		return new StructureRules.Terrain(terrain.type(), leveling, fill, border, terrain.keepsTerrain(), terrain.minHeight(), terrain.maxHeight(), terrain.minWaterDepth(), terrain.maxWaterDepth());
	}

	private StructureRules.Terrain heights(int min, int max, int minWater, int maxWater) {
		return new StructureRules.Terrain(terrain.type(), terrain.leveling(), terrain.fill(), terrain.border(), terrain.keepsTerrain(), min, max, minWater, maxWater);
	}

	private void send(StructurePayloads.ScanAction action) {
		if (action != StructurePayloads.ScanAction.KEEP && name.isBlank()) {
			return;
		}
		StructureRules rules = new StructureRules(selection, new StructureRules.Location(biomeWhitelist, List.copyOf(biomes), dimensionWhitelist, List.copyOf(dimensions)), terrain, land);
		ClientPlayNetworking.send(new StructurePayloads.SaveScan(opened.block(), new ScanSettings(name, rules), showsBox, action));
		onClose();
	}
}
