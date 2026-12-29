package io.github.steaf23.ancientwarfare.npc.order;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * An order for an npc. Using it on a block adds that place, using it in the air opens its screen.
 */
public class OrderItem<O extends NpcOrder<O>> extends Item {

	private final DataComponentType<O> component;
	private final O empty;

	public OrderItem(Properties properties, DataComponentType<O> component, O empty) {
		super(properties);
		this.component = component;
		this.empty = empty;
	}

	public O getOrder(ItemStack stack) {
		return stack.getOrDefault(component, empty);
	}

	void edit(ItemStack stack, NpcOrder.Edit edit, ItemStack added) {
		stack.set(component, getOrder(stack).apply(edit, added));
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (context.getPlayer() == null) {
			return InteractionResult.PASS;
		}
		Level level = context.getLevel();
		if (!level.isClientSide()) {
			O order = getOrder(context.getItemInHand()).with(level, GlobalPos.of(level.dimension(), context.getClickedPos().immutable()), context.getClickedFace());
			if (order != null) {
				context.getItemInHand().set(component, order);
			}
			context.getPlayer().sendOverlayMessage(Component.translatable("gui.ancientwarfare.order." + (order == null ? "position_refused" : "position_added")));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer serverPlayer) {
			ServerPlayNetworking.send(serverPlayer, new OpenOrderPayload(hand));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable("gui.ancientwarfare.order.point_count", getOrder(stack).positions().size()).withStyle(ChatFormatting.GRAY));
		lines.accept(Component.translatable("gui.ancientwarfare.order.add_position").withStyle(ChatFormatting.GRAY));
		lines.accept(Component.translatable("gui.ancientwarfare.order.open").withStyle(ChatFormatting.GRAY));
	}
}
