package io.github.steaf23.ancientwarfare.structure.block.decor;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Wooden coffins stand up when they are placed against a wall. */
public class CoffinItem extends BlockItem {

	public CoffinItem(Block block, Item.Properties properties) {
		super(block, properties);
	}

	@Override
	protected @Nullable BlockState getPlacementState(BlockPlaceContext context) {
		if (context.getClickedFace().getAxis().isHorizontal() && getBlock() instanceof CoffinBlock coffin
				&& AWDecorBlocks.UPRIGHT_COFFINS.get(coffin.kind()) instanceof CoffinBlock upright) {
			BlockState state = upright.getStateForPlacement(context);
			return state != null && canPlace(context, state) ? state : null;
		}
		return super.getPlacementState(context);
	}
}
