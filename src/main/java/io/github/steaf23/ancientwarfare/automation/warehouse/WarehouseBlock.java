package io.github.steaf23.ancientwarfare.automation.warehouse;

import io.github.steaf23.ancientwarfare.worksite.core.AbstractWorksiteBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.core.WorksiteBlock;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public class WarehouseBlock extends WorksiteBlock {

	public WarehouseBlock(Properties properties) {
		super(properties, WarehouseBlockEntity::new);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : (l, pos, s, blockEntity) -> AbstractWorksiteBlockEntity.tick(l, pos, s, (AbstractWorksiteBlockEntity) blockEntity);
	}
}
