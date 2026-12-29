package io.github.steaf23.ancientwarfare.structure.item;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** For items with which two corners are marked. Whoever holds one sees the box between them. */
public interface CornerSelection {

	static List<BlockPos> corners(ItemStack stack) {
		return stack.getOrDefault(AWComponents.SELECTED_CORNERS, List.of());
	}

	/** The block that would be marked by using the item. */
	default BlockPos target(Player player, BlockPos clicked, Direction face) {
		return clicked.relative(face);
	}

	static void clear(ItemStack stack) {
		stack.remove(AWComponents.SELECTED_CORNERS);
	}
}
