package io.github.steaf23.ancientwarfare.client.structure.gui;

import io.github.steaf23.ancientwarfare.client.npc.gui.ItemWidget;
import io.github.steaf23.ancientwarfare.client.structure.editor.ChooseScreen;
import io.github.steaf23.ancientwarfare.client.structure.editor.EditorScreen;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePayloads;
import io.github.steaf23.ancientwarfare.structure.item.LootPlacerItem;
import io.github.steaf23.ancientwarfare.structure.loot.LootSettings;
import io.github.steaf23.ancientwarfare.structure.loot.RolledLoot;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** What the loot placer places: the container, its loot and what happens to who opens it. */
public class LootPlacerScreen extends EditorScreen {
	private static final int WIDTH = 280;
	private static final int HEIGHT = 208;
	private static final int INSIDE = WIDTH - 16;
	private static final int COLUMNS = 14;
	private static final int MAX_EFFECTS = 5;

	private enum Page {
		LOOT, TRAP
	}

	private final List<Identifier> tables;
	private Item container;
	private Optional<Identifier> table;
	private int rolls;
	private Optional<EntityType<?>> entity;
	private CompoundTag entityData;
	private final List<MobEffectInstance> effects;
	private String message;
	private Page page = Page.LOOT;

	public LootPlacerScreen(List<Identifier> tables, ItemStack stack) {
		super(Component.translatable("item.ancientwarfare.loot_placer"), WIDTH, HEIGHT);
		this.tables = tables;
		LootSettings settings = LootPlacerItem.settings(stack);
		container = LootPlacerItem.container(stack);
		table = settings.lootTable();
		rolls = settings.rolls();
		entity = settings.entity();
		entityData = settings.entityData();
		effects = new ArrayList<>(settings.effects());
		message = settings.message();
	}

	@Override
	protected void build() {
		int x = left + 8;
		int y = top + 20;
		for (Page tab : Page.values()) {
			button(text("loot.page." + tab.name().toLowerCase(Locale.ROOT)), x + tab.ordinal() * (INSIDE / 2 + 1), y, INSIDE / 2 - 1, () -> {
				page = tab;
				rebuildWidgets();
			});
		}
		if (page == Page.LOOT) {
			buildLoot(x, y + ROW + 6);
		} else {
			buildTrap(x, y + ROW + 6);
		}
		button(CommonComponents.GUI_DONE, x, top + HEIGHT - 24, INSIDE / 2 - 1, this::save);
		button(CommonComponents.GUI_CANCEL, x + INSIDE / 2 + 1, top + HEIGHT - 24, INSIDE / 2 - 1, this::onClose);
	}

	private void buildLoot(int x, int y) {
		label(text("loot.container"), x, y);
		List<Item> containers = LootPlacerItem.containers();
		for (int i = 0; i < containers.size(); i++) {
			Item item = containers.get(i);
			addRenderableWidget(new ItemWidget(x + i % COLUMNS * ItemWidget.SIZE, y + 11 + i / COLUMNS * ItemWidget.SIZE, new ItemStack(item), 1, _ -> container = item));
		}
		y += 11 + 2 * ItemWidget.SIZE + 6;
		button(Component.translatable("gui.ancientwarfare.loot.table", table.<Component>map(id -> Component.literal(id.toString())).orElse(text("loot.none"))), x, y, INSIDE - 52, () ->
				minecraft.setScreenAndShow(new ChooseScreen(text("loot.select"), this, tables, id -> table = Optional.of(id))));
		button(text("loot.clear"), x + INSIDE - 50, y, 50, () -> {
			table = Optional.empty();
			rebuildWidgets();
		});
		number(text("loot.rolls"), x, y + ROW + 4, INSIDE, rolls, 1, RolledLoot.MAX_ROLLS, 1, value -> rolls = (int) value);
	}

	private void buildTrap(int x, int y) {
		button(Component.translatable("gui.ancientwarfare.loot.entity", entity.<Component>map(EntityType::getDescription).orElse(text("loot.none"))), x, y, INSIDE - 72, () ->
				minecraft.setScreenAndShow(new ChooseScreen(text("loot.entity.select"), this, BuiltInRegistries.ENTITY_TYPE.stream().filter(EntityType::canSummon).map(BuiltInRegistries.ENTITY_TYPE::getKey).toList(), id -> {
					entity = Optional.of(BuiltInRegistries.ENTITY_TYPE.getValue(id));
					entityData = new CompoundTag();
				})));
		if (entity.isPresent()) {
			button(Component.literal("..."), x + INSIDE - 70, y, 18, () -> minecraft.setScreenAndShow(new EntityDataScreen(this, entityData, data -> entityData = data)));
		}
		button(text("loot.clear"), x + INSIDE - 50, y, 50, () -> {
			entity = Optional.empty();
			entityData = new CompoundTag();
			rebuildWidgets();
		});
		y += ROW + 2;
		label(text("loot.message"), x, y + 4);
		EditBox box = new EditBox(font, x + 124, y, INSIDE - 124, 16, text("loot.message"));
		box.setMaxLength(256);
		box.setValue(message);
		box.setResponder(value -> message = value);
		addRenderableWidget(box);
		y += ROW + 2;
		label(text("loot.effects"), x, y + 2);
		label(text("loot.effect.seconds"), x + 118, y + 2);
		label(text("loot.effect.level"), x + 190, y + 2);
		y += 12;
		for (int i = 0; i < effects.size(); i++) {
			int index = i;
			MobEffectInstance effect = effects.get(i);
			button(Component.translatable(effect.getDescriptionId()), x, y, 110, () -> minecraft.setScreenAndShow(new ChooseScreen(text("loot.effect.select"), this, BuiltInRegistries.MOB_EFFECT.keySet(), id ->
					BuiltInRegistries.MOB_EFFECT.get(id).ifPresent(chosen -> effects.set(index, new MobEffectInstance(chosen, effects.get(index).getDuration(), effects.get(index).getAmplifier()))))));
			number(Component.empty(), x + 112, y, 68, 34, effect.getDuration() / 20.0, 1, 3600, 1, value -> effects.set(index, new MobEffectInstance(effects.get(index).getEffect(), (int) Math.round(value * 20), effects.get(index).getAmplifier())));
			number(Component.empty(), x + 184, y, 58, 24, effect.getAmplifier() + 1, 1, 100, 1, value -> effects.set(index, new MobEffectInstance(effects.get(index).getEffect(), effects.get(index).getDuration(), (int) value - 1)));
			button(Component.literal("x"), x + INSIDE - 16, y, 16, () -> {
				effects.remove(index);
				rebuildWidgets();
			});
			y += ROW - 1;
		}
		if (effects.size() < MAX_EFFECTS) {
			button(text("loot.effect.add"), x, y, 110, () -> {
				effects.add(new MobEffectInstance(MobEffects.POISON, 200, 1));
				rebuildWidgets();
			});
		}
	}

	private void save() {
		ClientPlayNetworking.send(new StructurePayloads.SaveLootPlacer(new LootSettings(table, rolls, entity, entityData, List.copyOf(effects), message), BuiltInRegistries.ITEM.getKey(container)));
		onClose();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		int index = LootPlacerItem.containers().indexOf(container);
		if (page == Page.LOOT && index >= 0) {
			int x = left + 8 + index % COLUMNS * ItemWidget.SIZE;
			int y = top + 20 + ROW + 6 + 11 + index / COLUMNS * ItemWidget.SIZE;
			graphics.outline(x, y, ItemWidget.SIZE, ItemWidget.SIZE, 0xffffff00);
		}
	}
}
