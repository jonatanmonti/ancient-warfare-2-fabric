package io.github.steaf23.ancientwarfare.client.datagen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.github.steaf23.ancientwarfare.npc.faction.FactionNpcData;
import io.github.steaf23.ancientwarfare.npc.item.NpcSpawnerItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** What kind of npc is in the item, for its icon. */
public class NpcIconSelectProperty implements SelectItemModelProperty<String> {

	public static final SelectItemModelProperty.Type<NpcIconSelectProperty, String> TYPE = SelectItemModelProperty.Type.create(MapCodec.unit(new NpcIconSelectProperty()), Codec.STRING);

	@Override
	public String get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext displayContext) {
		if (stack.getItem() instanceof NpcSpawnerItem) {
			return NpcSpawnerItem.getIcon(stack);
		}
		FactionNpcData data = FactionNpcData.fromItem(stack);
		return data == null ? "soldier" : switch (data.npcType().getPath()) {
			case "archer", "elite_archer", "mounted_archer" -> "archer";
			case "leader", "elite_leader" -> "commander";
			case "male_civilian" -> "civilian_male";
			case "female_civilian" -> "civilian_female";
			case "bard", "priest", "trader", "siege_engineer" -> data.npcType().getPath();
			case String type when type.startsWith("spell_caster") -> "spellcaster";
			default -> "soldier";
		};
	}

	@Override
	public Codec<String> valueCodec() {
		return Codec.STRING;
	}

	@Override
	public Type<? extends SelectItemModelProperty<String>, String> type() {
		return TYPE;
	}
}
