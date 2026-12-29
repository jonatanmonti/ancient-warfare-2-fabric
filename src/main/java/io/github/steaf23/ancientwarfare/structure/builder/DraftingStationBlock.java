package io.github.steaf23.ancientwarfare.structure.builder;

import io.github.steaf23.ancientwarfare.worksite.core.WorksiteBlock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public class DraftingStationBlock extends WorksiteBlock {

	public DraftingStationBlock(Properties properties) {
		super(properties, DraftingStationBlockEntity::new);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : (l, _, _, blockEntity) -> ((DraftingStationBlockEntity) blockEntity).serverTick((ServerLevel) l);
	}
}
