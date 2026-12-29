package io.github.steaf23.ancientwarfare.structure.block.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;

import java.util.List;

/** Breaks into pieces: only what it holds comes out. */
public class UrnBlock extends ShapedBlock implements EntityBlock {

	public UrnBlock(Properties properties) {
		super(properties, box(2, 0, 2, 14, 15, 14));
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new LootDecorBlockEntity(pos, state);
	}

	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return List.of();
	}
}
