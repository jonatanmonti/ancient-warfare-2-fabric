package io.github.steaf23.ancientwarfare.core.backpack;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Holds items. Couriers and traders carry their goods in one.
 */
public class BackpackItem extends Item {

	private final int rows;

	public BackpackItem(Properties properties, int rows) {
		super(properties);
		this.rows = rows;
	}

	public int getRows() {
		return rows;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!level.isClientSide()) {
			ItemStack stack = player.getItemInHand(hand);
			player.openMenu(new SimpleMenuProvider((id, inventory, _) -> new BackpackMenu(id, inventory, stack, rows), stack.getHoverName()));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean canFitInsideContainerItems() {
		return false;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable("gui.ancientwarfare.backpack.size", rows * 9).withStyle(ChatFormatting.GRAY));
	}
}
