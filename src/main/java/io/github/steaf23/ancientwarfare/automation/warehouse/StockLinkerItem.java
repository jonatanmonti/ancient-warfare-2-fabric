package io.github.steaf23.ancientwarfare.automation.warehouse;

import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.work.WorkTool;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

/** Has to be used on a warehouse before it is placed. */
public class StockLinkerItem extends BlockItem implements WorkTool {

	public StockLinkerItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof WarehouseBlockEntity)) {
			return super.useOn(context);
		}
		if (!context.getLevel().isClientSide()) {
			context.getItemInHand().set(AWComponents.LINKED_WAREHOUSE, GlobalPos.of(context.getLevel().dimension(), context.getClickedPos()));
			if (context.getPlayer() != null) {
				context.getPlayer().sendOverlayMessage(getLinkText(context.getItemInHand()));
			}
		}
		return InteractionResult.SUCCESS;
	}

	private static Component getLinkText(ItemStack stack) {
		GlobalPos linked = stack.get(AWComponents.LINKED_WAREHOUSE);
		return linked == null ? Component.translatable("tooltip.ancientwarfare.not_linked") : Component.translatable("tooltip.ancientwarfare.linked", linked.pos().toShortString());
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, lines, flag);
		lines.accept(getLinkText(stack).copy().withStyle(ChatFormatting.GRAY));
	}
}
