package io.github.steaf23.ancientwarfare.npc.item;

import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.context.UseOnContext;

/**
 * An npc that a player hired, or picked up again. It belongs to whoever places it.
 */
public class NpcSpawnerItem extends SpawnEggItem {

	public NpcSpawnerItem(Properties properties) {
		super(properties);
	}

	public static ItemStack forRole(NpcRole role) {
		CompoundTag tag = new CompoundTag();
		tag.putString("role", role.getSerializedName());
		ItemStack stack = new ItemStack(AWItems.NPC_SPAWNER);
		stack.set(DataComponents.ENTITY_DATA, TypedEntityData.of(AWEntities.PLAYER_NPC, tag));
		return stack;
	}

	public static NpcRole getRole(ItemStack stack) {
		TypedEntityData<?> data = stack.get(DataComponents.ENTITY_DATA);
		return data == null ? NpcRole.WORKER : data.copyTagWithoutId().read("role", NpcRole.CODEC).orElse(NpcRole.WORKER);
	}

	@Override
	public Component getName(ItemStack stack) {
		return Component.translatable("item.ancientwarfare.npc_spawner." + getRole(stack).getSerializedName());
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null || !(context.getLevel() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}
		BlockPos clicked = context.getClickedPos();
		BlockPos pos = level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty() ? clicked : clicked.relative(context.getClickedFace());
		ItemStack stack = context.getItemInHand();
		TypedEntityData<?> data = stack.get(DataComponents.ENTITY_DATA);
		boolean isNew = data == null || !data.copyTagWithoutId().contains("Health");
		PlayerOwnedNpc npc = AWEntities.PLAYER_NPC.spawn(level, stack, player, pos, EntitySpawnReason.SPAWN_ITEM_USE, true, false);
		if (npc == null) {
			return InteractionResult.FAIL;
		}
		npc.setOwner(player);
		if (isNew) {
			npc.setHealth(npc.getMaxHealth());
		}
		stack.consume(1, player);
		return InteractionResult.SUCCESS;
	}
}
