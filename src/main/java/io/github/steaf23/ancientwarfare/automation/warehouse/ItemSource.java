package io.github.steaf23.ancientwarfare.automation.warehouse;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/**
 * Something with a lot of items, that players can look at and take from.
 */
public interface ItemSource {

	Map<ItemKey, Integer> getContents();

	int getCapacity();

	/** A number that changes whenever the contents do. */
	int getChanges();

	/** @return what didn't fit. */
	ItemStack insert(ItemStack stack);

	/** @return how many were taken. */
	int extract(ItemKey item, int amount);

	boolean stillValid(Player player);
}
