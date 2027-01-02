package io.github.steaf23.ancientwarfare.client.structure.editor;

import io.github.steaf23.ancientwarfare.client.core.gui.components.OptionList;
import io.github.steaf23.ancientwarfare.structure.block.decor.FireDecorBlock;
import io.github.steaf23.ancientwarfare.structure.block.decor.StakeBlockEntity;
import io.github.steaf23.ancientwarfare.structure.editor.EditorPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.MobCategory;

import java.util.List;
import java.util.Optional;

/** Who is tied to a stake, and what burns. */
public class StakeScreen extends EditorScreen {
	private static final int WIDTH = 160;
	private static final int COLUMN = WIDTH - 16;
	private static final Identifier FIRST = Identifier.withDefaultNamespace("zombie");

	private final BlockPos pos;
	private Optional<Identifier> entity;
	private boolean entityBurns;
	private boolean lit;

	public StakeScreen(StakeBlockEntity stake) {
		super(text("stake"), WIDTH, 120);
		pos = stake.getBlockPos();
		entity = stake.victim().entity();
		entityBurns = stake.victim().burns();
		lit = stake.getBlockState().getValue(FireDecorBlock.LIT);
	}

	@Override
	protected void build() {
		int x = left + 8;
		int y = top + 20;
		toggle(text("stake.show_entity"), x, y, COLUMN, entity.isPresent(), shown -> {
			entity = shown ? Optional.of(FIRST) : Optional.empty();
			rebuildWidgets();
		});
		entity.ifPresent(id -> {
			button(BuiltInRegistries.ENTITY_TYPE.getValue(id).getDescription(), x + 8, y + ROW, COLUMN - 8, () -> minecraft.setScreenAndShow(new OptionList(this, creatures(), chosen -> {
				entity = Optional.of(chosen);
				minecraft.setScreenAndShow(this);
			})));
			toggle(text("stake.entity_on_fire"), x + 8, y + 2 * ROW, COLUMN - 8, entityBurns, value -> entityBurns = value);
		});
		toggle(text("stake.burns"), x, y + 3 * ROW, COLUMN, lit, value -> lit = value);
		button(CommonComponents.GUI_DONE, x, y + 4 * ROW, COLUMN / 2 - 1, () -> {
			ClientPlayNetworking.send(new EditorPayloads.SetStake(pos, new StakeBlockEntity.Victim(entity, entity.isPresent() && entityBurns), lit));
			onClose();
		});
		button(CommonComponents.GUI_CANCEL, x + COLUMN / 2 + 1, y + 4 * ROW, COLUMN / 2 - 1, this::onClose);
	}

	private static List<OptionList.Option> creatures() {
		return BuiltInRegistries.ENTITY_TYPE.stream().filter(type -> type.getCategory() != MobCategory.MISC || BuiltInRegistries.ENTITY_TYPE.getKey(type).equals(Identifier.withDefaultNamespace("villager")))
				.map(type -> {
					Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
					return new OptionList.Option(id, type.getDescription(), Tooltip.create(Component.literal(id.toString())));
				}).toList();
	}
}
