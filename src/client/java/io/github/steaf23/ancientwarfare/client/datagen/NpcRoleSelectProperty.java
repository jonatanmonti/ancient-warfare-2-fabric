package io.github.steaf23.ancientwarfare.client.datagen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.npc.item.NpcSpawnerItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public class NpcRoleSelectProperty implements SelectItemModelProperty<NpcRole> {

	public static final SelectItemModelProperty.Type<NpcRoleSelectProperty, NpcRole> TYPE = SelectItemModelProperty.Type.create(MapCodec.unit(new NpcRoleSelectProperty()), NpcRole.CODEC);

	@Override
	public @Nullable NpcRole get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext displayContext) {
		return NpcSpawnerItem.getRole(stack);
	}

	@Override
	public Codec<NpcRole> valueCodec() {
		return NpcRole.CODEC;
	}

	@Override
	public Type<? extends SelectItemModelProperty<NpcRole>, NpcRole> type() {
		return TYPE;
	}
}
