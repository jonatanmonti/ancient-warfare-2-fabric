package io.github.steaf23.ancientwarfare.npc.order;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * A change that the player made on the screen of the order in the given hand.
 */
public record EditOrderPayload(InteractionHand hand, NpcOrder.Edit edit) implements CustomPacketPayload {
	public static final Type<EditOrderPayload> ID = new Type<>(AncientWarfare.id("edit_order"));
	public static final StreamCodec<ByteBuf, EditOrderPayload> CODEC = StreamCodec.composite(
			OpenOrderPayload.HAND_CODEC, EditOrderPayload::hand,
			NpcOrder.Edit.CODEC, EditOrderPayload::edit,
			EditOrderPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return ID;
	}

	public void handle(ServerPlayer player) {
		ItemStack stack = player.getItemInHand(hand);
		if (stack.getItem() instanceof OrderItem<?> item) {
			boolean adds = edit.action() == NpcOrder.Action.ADD_ITEM && edit.value() >= 0 && edit.value() < player.getInventory().getContainerSize();
			item.edit(stack, edit, adds ? player.getInventory().getItem(edit.value()) : ItemStack.EMPTY);
		}
	}
}
