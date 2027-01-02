package io.github.steaf23.ancientwarfare.core.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** An item without anything special, except for a line that tells what it is. */
public class DescribedItem extends Item {
	private final String description;

	public DescribedItem(Properties properties, String description) {
		super(properties);
		this.description = description;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable(description).withStyle(ChatFormatting.GRAY));
	}
}
