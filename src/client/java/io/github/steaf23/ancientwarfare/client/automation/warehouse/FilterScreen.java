package io.github.steaf23.ancientwarfare.client.automation.warehouse;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.steaf23.ancientwarfare.automation.warehouse.FilterMenu;
import io.github.steaf23.ancientwarfare.client.core.gui.ExtendedScreen;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** A number can be typed for the filter under the mouse, because clicking takes long for big numbers. */
public abstract class FilterScreen<Menu extends FilterMenu> extends ExtendedScreen<Menu> {

	/** The slot that a number is being typed for, or -1. */
	private int typingSlot = -1;

	protected FilterScreen(Menu menu, Inventory inventory, Component title, int width, int height) {
		super(menu, inventory, title, width, height);
	}

	public static void initialize() {
		ItemTooltipCallback.EVENT.register((stack, _, _, lines) -> {
			if (Minecraft.getInstance().gui.screen() instanceof FilterScreen<?> screen && screen.getAmountSlot() != null && ItemStack.isSameItem(screen.getAmountSlot().getItem(), stack)) {
				lines.add(Component.translatable("gui.ancientwarfare.warehouse.type_amount").withStyle(ChatFormatting.GRAY));
			}
		});
	}

	private @Nullable Slot getAmountSlot() {
		Slot slot = getHoveredSlot() == null ? null : getHoveredSlot().slot();
		return menu.canSetAmount(slot) ? slot : null;
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		Slot slot = getAmountSlot();
		if (slot == null || slot.index != typingSlot) {
			typingSlot = -1;
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		Slot slot = getAmountSlot();
		if (slot != null) {
			int digit = getDigit(event.key());
			int current = slot.getItem().getCount();
			if (digit >= 0 || event.key() == InputConstants.KEY_BACKSPACE) {
				int amount = digit < 0 ? current / 10 : slot.index == typingSlot ? current * 10 + digit : digit;
				amount = Math.clamp(amount, 1, FilterMenu.MAX_AMOUNT);
				typingSlot = slot.index;
				slot.set(slot.getItem().copyWithCount(amount));
				menu.sendDataToServer(FilterMenu.AMOUNT, new FilterMenu.SetAmount(slot.index, amount));
				return true;
			}
		}
		return super.keyPressed(event);
	}

	/** The zero comes after the nine in both rows. */
	private static int getDigit(int key) {
		if (key >= InputConstants.KEY_1 && key <= InputConstants.KEY_0) {
			return (key - InputConstants.KEY_1 + 1) % 10;
		}
		return key >= InputConstants.KEY_NUMPAD1 && key <= InputConstants.KEY_NUMPAD0 ? (key - InputConstants.KEY_NUMPAD1 + 1) % 10 : -1;
	}
}
