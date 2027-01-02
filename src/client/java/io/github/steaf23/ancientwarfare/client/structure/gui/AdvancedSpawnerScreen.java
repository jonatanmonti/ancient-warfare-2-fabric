package io.github.steaf23.ancientwarfare.client.structure.gui;

import org.jspecify.annotations.Nullable;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import io.github.steaf23.ancientwarfare.structure.item.SpawnerItemPayload;
import net.minecraft.network.chat.MutableComponent;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.client.core.gui.components.OptionList;
import io.github.steaf23.ancientwarfare.client.core.gui.components.SpinBoxWidget;
import io.github.steaf23.ancientwarfare.client.core.gui.components.SubScreen;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerSettings;
import io.github.steaf23.ancientwarfare.structure.menu.AdvancedSpawnerContainerMenu;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.CommonColors;
import net.minecraft.world.entity.MobCategory;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class AdvancedSpawnerScreen extends SubScreen implements MenuAccess<AdvancedSpawnerContainerMenu> {

	private static final Identifier FACTION_NPC = BuiltInRegistries.ENTITY_TYPE.getKey(AWEntities.FACTION_NPC);

	private final Consumer<AdvancedSpawnerSettings> save;
	/** Nothing for a spawner in the hand. */
	private final @Nullable AdvancedSpawnerContainerMenu menu;
	AdvancedSpawnerSettings settings = null;
	AdvancedSpawnerSettings.Builder newSettingsBuilder;
	LinearLayout mainLayout;
	ScrollableLayout scrollableSettingsLayout;
	ScrollableLayout scrollableLayout;
	List<Layout> groupLayouts = new ArrayList<>();

	/** For the spawner in the hand. */
	public AdvancedSpawnerScreen(AdvancedSpawnerSettings settings, Component title) {
		super(title);
		this.newSettingsBuilder = AdvancedSpawnerSettings.builderOf(settings);
		this.save = changed -> ClientPlayNetworking.send(new SpawnerItemPayload(changed));
		this.menu = null;
	}

	public AdvancedSpawnerScreen(AdvancedSpawnerContainerMenu container, Component title) {
		super(title);
		this.save = container::sendSettingsToServer;
		this.menu = container;
		this.newSettingsBuilder = container.settingsBuilder;

		container.setClientSender(ClientPlayNetworking::send);
//		container.setUpdateNotifier(this::updateFromHandler);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}

	@Override
	protected void init() {
		super.init();
		clearWidgets();

		settings = newSettingsBuilder.build();

		mainLayout = LinearLayout.vertical();
		mainLayout.addChild(new StringWidget(ScreenHelper.inventoryText(text("advanced_spawner")), font), LayoutSettings.defaults().padding(4));

		mainLayout.addChild(new StringWidget(ScreenHelper.inventoryText(text("settings")), font), LayoutSettings.defaults().padding(4));

		LinearLayout settingsLayout = LinearLayout.vertical().spacing(2);
		LinearLayout booleanInputs = LinearLayout.vertical().spacing(2);
		addCheckbox(booleanInputs,
				Checkbox.builder(text("light_sensitive").withColor(CommonColors.WHITE), font)
						.tooltip(Tooltip.create(text("light_sensitive.tooltip"))),
				settings.lightSensitive(), newSettingsBuilder::lightSensitive);

		addCheckbox(booleanInputs,
				Checkbox.builder(text("react_to_redstone").withColor(CommonColors.WHITE), font)
						.tooltip(Tooltip.create(text("react_to_redstone.tooltip"))),
				settings.redstoneSensitive(), newSettingsBuilder::redstoneSensitive);

		addCheckbox(booleanInputs,
				Checkbox.builder(text("redstone_pulse").withColor(CommonColors.WHITE), font)
						.tooltip(Tooltip.create(text("redstone_pulse.tooltip"))),
				settings.redstonePulse(), newSettingsBuilder::redstonePulse);

		addCheckbox(booleanInputs,
				Checkbox.builder(text("transparent").withColor(CommonColors.WHITE), font)
						.tooltip(Tooltip.create(text("transparent.tooltip"))),
				settings.transparent(), newSettingsBuilder::transparent);

		addCheckbox(booleanInputs,
				Checkbox.builder(text("debug").withColor(CommonColors.WHITE), font)
						.tooltip(Tooltip.create(text("debug.tooltip"))),
				settings.debugMode(), newSettingsBuilder::debugMode);

		settingsLayout.addChild(booleanInputs, LayoutSettings.defaults().paddingTop(2));
		GridLayout numberInputs = new GridLayout().rowSpacing(2);
		addInput(0, numberInputs,
				text("req_player_range"),
				text("req_player_range.tooltip"),
				SpinBoxWidget.defaultIntegerBox(font, newSettingsBuilder::playerRange).minValue(1).maxValue(128).startValue(settings.playerRange()));

		addInput(1, numberInputs,
				text("max_nearby_creatures"),
				text("max_nearby_creatures.tooltip"),
				SpinBoxWidget.defaultIntegerBox(font, newSettingsBuilder::maximumAllowedNearbyEntities).maxValue(128).startValue(settings.maximumAllowedNearbyEntities()));

		addInput(2, numberInputs,
				text("range_of_nearby_creatures"),
				text("range_of_nearby_creatures.tooltip"),
				SpinBoxWidget.defaultIntegerBox(font, newSettingsBuilder::mobRange).minValue(1).maxValue(128).startValue(settings.mobRange()));

		addInput(3, numberInputs,
				text("spawn_range"),
				text("spawn_range.tooltip"),
				SpinBoxWidget.defaultIntegerBox(font, newSettingsBuilder::spawnRange).maxValue(128).startValue(settings.spawnRange()));

		addInput(4, numberInputs,
				text("minimum_delay"),
				text("minimum_delay.tooltip"),
				SpinBoxWidget.defaultIntegerBox(font, newSettingsBuilder::minDelayTicks).minValue(1).startValue(settings.minDelayTicks()));

		addInput(5, numberInputs,
				text("maximum_delay"),
				text("maximum_delay.tooltip"),
				SpinBoxWidget.defaultIntegerBox(font, newSettingsBuilder::maxDelayTicks).minValue(1).startValue(settings.maxDelayTicks()));

		addInput(6, numberInputs,
				text("xp_to_drop"),
				text("xp_to_drop.tooltip"),
				SpinBoxWidget.defaultIntegerBox(font, newSettingsBuilder::xpToDrop).minValue(0).startValue(settings.xpToDrop()));

		addInput(7, numberInputs,
				text("vertical_spawn_offset"),
				text("vertical_spawn_offset.tooltip"),
				SpinBoxWidget.defaultIntegerBox(font, newSettingsBuilder::spawnYOffset).minValue(-128).maxValue(128).startValue(settings.spawnYOffset()));

		settingsLayout.addChild(numberInputs, LayoutSettings.defaults().paddingVertical(2));
		scrollableSettingsLayout = new ScrollableLayout(minecraft, settingsLayout, 200);
		scrollableSettingsLayout.setMaxHeight(80);
		//? if > 1.21.11 {
		scrollableSettingsLayout.setMinHeight(80);
		//?}
		mainLayout.addChild(scrollableSettingsLayout, LayoutSettings.defaults().padding(2).alignHorizontallyCenter());
		mainLayout.addChild(new StringWidget(ScreenHelper.inventoryText(text("spawn_groups")), font), LayoutSettings.defaults().padding(4));

		LinearLayout scrollContents = LinearLayout.vertical();

		groupLayouts.clear();
		LinearLayout groupsLayout = LinearLayout.vertical().spacing(6);

		int groupIdx = 0;
		for (AdvancedSpawnerSettings.SpawnGroup group : newSettingsBuilder.groups()) {
			Layout groupLayout = groupLayout(groupIdx, group);
			groupsLayout.addChild(groupLayout);
			groupLayouts.add(groupLayout);
			groupIdx++;
		}

		scrollContents.addChild(groupsLayout, LayoutSettings.defaults().padding(5));
		scrollContents.addChild(Button.builder(text("add_group"), (btn) -> {
			AdvancedSpawnerSettings.SpawnGroup group = new AdvancedSpawnerSettings.SpawnGroup(1,
					List.of(AdvancedSpawnerSettings.SpawnEntry.standard()));

			newSettingsBuilder.addGroup(group);
			minecraft.setScreenAndShow(this);
		})
				.size(100, 12)
				.build(), LayoutSettings.defaults().paddingHorizontal(5).paddingBottom(5));

		scrollableLayout = new ScrollableLayout(minecraft, scrollContents, 200);
		mainLayout.addChild(scrollableLayout, LayoutSettings.defaults().padding(2));
		scrollableLayout.setMaxHeight(80);
		//? if > 1.21.11 {
		scrollableLayout.setMinHeight(80);
		//?}
		mainLayout.arrangeElements();
		ScreenHelper.centerLayout(mainLayout, width, height);

		mainLayout.visitWidgets(this::addRenderableWidget);
	}

	private Layout groupLayout(int groupIndex, AdvancedSpawnerSettings.SpawnGroup spawnGroup) {
		LinearLayout main = LinearLayout.vertical().spacing(1);
		LinearLayout groupInfo = LinearLayout.horizontal().spacing(3);
		groupInfo.addChild(new StringWidget(ScreenHelper.inventoryText(text("group_weight")), font), LayoutSettings.defaults().alignVerticallyMiddle());
		groupInfo.addChild(SpinBoxWidget.defaultIntegerBox(font, val -> newSettingsBuilder.groupWeight(groupIndex, val)).minValue(1).startValue(spawnGroup.weight()));
		main.addChild(groupInfo);

		GridLayout listLayout = new GridLayout();
		listLayout.addChild(new StringWidget(ScreenHelper.inventoryText(text("type")), font), 0, 0);
		listLayout.addChild(new StringWidget(ScreenHelper.inventoryText(text("min")), font), 0, 1, LayoutSettings.defaults().alignHorizontallyCenter());
		listLayout.addChild(new StringWidget(ScreenHelper.inventoryText(text("max")), font), 0, 2, LayoutSettings.defaults().alignHorizontallyCenter());
		StringWidget total = new StringWidget(ScreenHelper.inventoryText(text("total")), font);
		total.setTooltip(Tooltip.create(text("total.tooltip")));
		listLayout.addChild(total, 0, 3, LayoutSettings.defaults().alignHorizontallyCenter());


		int entryIndex = 0;
		for (AdvancedSpawnerSettings.SpawnEntry entry : spawnGroup.entries()) {
			int indexToEdit = entryIndex;
			listLayout.addChild(entityButton(entry, newEntity -> {
				CompoundTag data = new CompoundTag();
				if (AWResources.npc(newEntity) == null) {
					newSettingsBuilder.groupEntryEntity(groupIndex, indexToEdit, newEntity, data);
				} else {
					data.putString("npc_data", newEntity.toString());
					newSettingsBuilder.groupEntryEntity(groupIndex, indexToEdit, FACTION_NPC, data);
				}
			}), entryIndex + 1, 0);

			listLayout.addChild(SpinBoxWidget.defaultIntegerBox(font, val -> {
				newSettingsBuilder.groupEntryMin(groupIndex, indexToEdit, val);
			}).minValue(1).maxValue(64).startValue(entry.min()), entryIndex + 1, 1, LayoutSettings.defaults().paddingHorizontal(2));

			listLayout.addChild(SpinBoxWidget.defaultIntegerBox(font, val -> {
				newSettingsBuilder.groupEntryMax(groupIndex, indexToEdit, val);
			}).minValue(1).maxValue(64).startValue(entry.max()), entryIndex + 1, 2, LayoutSettings.defaults().paddingHorizontal(2));

			listLayout.addChild(SpinBoxWidget.defaultIntegerBox(font, val -> {
				newSettingsBuilder.groupEntryTotal(groupIndex, indexToEdit, val);
			}).minValue(0).maxValue(1000).startValue(entry.total()), entryIndex + 1, 3, LayoutSettings.defaults().paddingHorizontal(2));

			Button dataButton = Button.builder(Component.literal("..."), _ -> minecraft.setScreenAndShow(new EntityDataScreen(this, entry.entityData(),
							data -> newSettingsBuilder.groupEntryEntity(groupIndex, indexToEdit, entry.entity(), data))))
					.size(16, 12)
					.build();
			dataButton.setTooltip(Tooltip.create(text("data.tooltip")));
			listLayout.addChild(dataButton, entryIndex + 1, 5);

			listLayout.addChild(Button.builder(Component.literal("-"), (btn) -> {
								newSettingsBuilder.removeGroupEntry(groupIndex, indexToEdit);
								minecraft.setScreenAndShow(this);
							})
							.size(12, 12)
							.build()
					, entryIndex + 1, 4, LayoutSettings.defaults().paddingHorizontal(2));
			entryIndex++;
		}
		listLayout.addChild(Button.builder(Component.literal("+"), (btn) -> {
					newSettingsBuilder.addGroupEntry(groupIndex, AdvancedSpawnerSettings.SpawnEntry.standard());
					minecraft.setScreenAndShow(this);
				})
				.size(50, 12)
				.build(), entryIndex + 1, 0);

		main.addChild(listLayout);
		return main;
	}

	private void addInput(int row, GridLayout toLayout, Component text, Component tooltip, LayoutElement widget) {
		StringWidget label = new StringWidget(text, font);
		label.setTooltip(Tooltip.create(tooltip));
		toLayout.addChild(label, row, 0);
		toLayout.addChild(widget, row, 1, LayoutSettings.defaults().paddingHorizontal(4));
	}

	private void addCheckbox(LinearLayout toLayout, Checkbox.Builder boxBuilder, boolean startValue, Consumer<Boolean> valueCallback) {
		toLayout.addChild(boxBuilder.selected(startValue).onValueChange((box, v) -> valueCallback.accept(v)).build(),
				LayoutSettings.defaults().paddingHorizontal(4));
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		ScreenHelper.extractInventoryBackground(graphics, mainLayout);
		ScreenHelper.extractScrollAreaBackground(graphics, scrollableSettingsLayout);
		ScreenHelper.extractScrollAreaBackground(graphics, scrollableLayout);
		graphics.enableScissor(scrollableLayout.getX(), scrollableLayout.getY(), scrollableLayout.getX() + scrollableLayout.getWidth(), scrollableLayout.getY() + scrollableLayout.getHeight());
		for (Layout g : groupLayouts) {
			ScreenHelper.extractInnerInventoryBackground(graphics, g);
		}
		graphics.disableScissor();
	}

	@Override
	public void onClose() {
		sendSettingsToServer();
		// Without this the server thinks that it is still open, and stops sending the changes of the inventory.
		if (menu != null) {
			minecraft.player.closeContainer();
		}
		super.onClose();
	}

	@Override
	public boolean keyPressed(KeyEvent keyEvent) {
		if (super.keyPressed(keyEvent)) {
			return true;
		}
		if (this.minecraft.options.keyInventory.matches(keyEvent)) {
			this.onClose();
			return true;
		}

		return true;
	}

	@Override
	public AdvancedSpawnerContainerMenu getMenu() {
		return menu;
	}

	public void sendSettingsToServer() {
		save.accept(newSettingsBuilder.build());
//		ClientPlayNetworking.send(new ExtendedScreenUpdatePayload<>(handler.settings().posForClientSync, handler.settings(), AWStructureScreenHandlers.ADVANCED_SPAWNER_PAYLOAD));
	}

	/** Every creature, and then the npcs of every faction. */
	private static List<OptionList.Option> allEntityOptions() {
		List<OptionList.Option> options = new ArrayList<>();
		BuiltInRegistries.ENTITY_TYPE.stream()
				.filter(type -> type.getCategory() != MobCategory.MISC && type != AWEntities.FACTION_NPC)
				.map(type -> option(BuiltInRegistries.ENTITY_TYPE.getKey(type), type.getDescription()))
				.forEach(options::add);
		AWResources.npcEntries().keySet().stream().sorted().map(id -> {
			CompoundTag data = new CompoundTag();
			data.putString("npc_data", id.toString());
			return option(id, Component.translatable(FactionNpc.getNpcDescriptionIdFromData(data)));
		}).forEach(options::add);
		return options;
	}

	private static OptionList.Option option(Identifier id, Component name) {
		return new OptionList.Option(id, name, Tooltip.create(Component.literal(id.toString())));
	}

	private static MutableComponent text(String key) {
		return Component.translatable("gui.ancientwarfare.spawner." + key);
	}

	private Button entityButton(AdvancedSpawnerSettings.SpawnEntry selected, Consumer<Identifier> onSelected) {
		Button selectButton = Button.builder(selected.displayName(), _ -> minecraft.setScreenAndShow(new OptionList(this, allEntityOptions(), clickedId -> {
			onSelected.accept(clickedId);
			minecraft.setScreenAndShow(this);
		})))
				.size(90, 12)
				.build();

		selectButton.setTooltip(Tooltip.create(text("click_to_change")));
		return selectButton;
	}
}
