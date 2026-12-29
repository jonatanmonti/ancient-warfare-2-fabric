package io.github.steaf23.ancientwarfare.automation.warehouse;

import io.github.steaf23.ancientwarfare.worksite.core.BoundedArea;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * A block that belongs to the warehouse that it is placed in.
 */
public abstract class WarehousePartBlockEntity extends BlockEntity {

	/** Not saved, because the warehouse looks for its parts again when it is loaded. */
	private @Nullable BlockPos warehousePos;

	protected WarehousePartBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** Whether this can be a part of a warehouse with this area. */
	public boolean fitsIn(BoundedArea area) {
		BlockPos pos = getBlockPos();
		return area.contains(pos) && pos.getY() >= area.min().getY() && pos.getY() <= area.max().getY();
	}

	public @Nullable WarehouseBlockEntity getWarehouse() {
		return level != null && warehousePos != null && level.isLoaded(warehousePos)
				&& level.getBlockEntity(warehousePos) instanceof WarehouseBlockEntity warehouse && fitsIn(warehouse.getBounds()) ? warehouse : null;
	}

	public void setWarehouse(WarehouseBlockEntity warehouse) {
		warehousePos = warehouse.getBlockPos();
	}

	protected void notifyWarehouse() {
		WarehouseBlockEntity warehouse = getWarehouse();
		if (warehouse != null) {
			warehouse.onContentsChanged();
		}
	}

	@Override
	public void setRemoved() {
		notifyWarehouse();
		super.setRemoved();
	}
}
