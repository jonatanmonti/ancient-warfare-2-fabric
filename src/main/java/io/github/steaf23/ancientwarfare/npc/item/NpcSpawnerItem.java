package io.github.steaf23.ancientwarfare.npc.item;

import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.ChatFormatting;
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

	public static ItemStack holding(NpcRole role, Item held) {
		ItemStack stack = forRole(role);
		CompoundTag hand = new CompoundTag();
		hand.putString("id", BuiltInRegistries.ITEM.getKey(held).toString());
		CompoundTag equipment = new CompoundTag();
		equipment.put("mainhand", hand);
		CompoundTag tag = stack.get(DataComponents.ENTITY_DATA).copyTagWithoutId();
		tag.put("equipment", equipment);
		stack.set(DataComponents.ENTITY_DATA, TypedEntityData.of(AWEntities.PLAYER_NPC, tag));
		return stack;
	}

	/** What the npc has in its hand. Only the kind of item is known. */
	private static ItemStack getHeld(ItemStack stack) {
		TypedEntityData<?> data = stack.get(DataComponents.ENTITY_DATA);
		return data == null ? ItemStack.EMPTY : data.copyTagWithoutId().getCompoundOrEmpty("equipment").getCompoundOrEmpty("mainhand")
				.read("id", BuiltInRegistries.ITEM.byNameCodec()).map(ItemStack::new).orElse(ItemStack.EMPTY);
	}

	/** The icon in the item: the subtype of the npc, or what is typical for its role. */
	public static String getIcon(ItemStack stack) {
		NpcRole role = getRole(stack);
		String subtype = PlayerOwnedNpc.getSubtype(role, getHeld(stack));
		if (!subtype.isEmpty()) {
			return subtype;
		}
		return switch (role) {
			case WORKER -> "miner";
			case COMBAT -> "soldier";
			default -> role.getSerializedName();
		};
	}

	public static NpcRole getRole(ItemStack stack) {
		TypedEntityData<?> data = stack.get(DataComponents.ENTITY_DATA);
		return data == null ? NpcRole.WORKER : data.copyTagWithoutId().read("role", NpcRole.CODEC).orElse(NpcRole.WORKER);
	}

	private static Component roleName(ItemStack stack) {
		return PlayerOwnedNpc.describe(getRole(stack), getHeld(stack));
	}

	/** The name of an npc that was picked up again. */
	private static Optional<Component> npcName(ItemStack stack) {
		TypedEntityData<?> data = stack.get(DataComponents.ENTITY_DATA);
		return data == null ? Optional.empty() : data.copyTagWithoutId().getString("name").filter(name -> !name.isEmpty()).map(Component::literal);
	}

	@Override
	public Component getName(ItemStack stack) {
		return npcName(stack).orElseGet(() -> roleName(stack));
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		if (npcName(stack).isPresent()) {
			lines.accept(roleName(stack).copy().withStyle(ChatFormatting.GRAY));
		}
		lines.accept(Component.translatable("tooltip.ancientwarfare.npc_spawner").withStyle(ChatFormatting.GRAY));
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
