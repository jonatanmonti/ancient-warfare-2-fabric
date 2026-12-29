package io.github.steaf23.ancientwarfare.automation.warehouse;

import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.sync.DataApplier;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The filters of a stock viewer or a stock linker. The client reads the rest from the block entity. */
public class StockSignMenu extends FilterMenu {

	public static final int FIRST_FILTER_Y = 20;
	public static final int FILTER_HEIGHT = 20;

	private final StockViewerBlockEntity sign;

	// Client ctor
	public StockSignMenu(int containerId, Inventory playerInv, BlockEntityScreenData screenData) {
		this(containerId, playerInv, (StockViewerBlockEntity) playerInv.player.level().getBlockEntity(screenData.getPos()), null);
	}

	public StockSignMenu(int containerId, Inventory playerInv, StockViewerBlockEntity sign) {
		this(containerId, playerInv, sign, sign);
	}

	private StockSignMenu(int containerId, Inventory playerInv, StockViewerBlockEntity sign, @Nullable FilterHolder holder) {
		super(AWContainerMenus.STOCK_SIGN, containerId, playerInv, holder, sign instanceof StockLinkerBlockEntity);
		this.sign = sign;
		addStandardInventorySlots(playerInv, 8, 116);
		addFilterSlots(StockViewerBlockEntity.FILTER_COUNT, 8, FIRST_FILTER_Y, 0, FILTER_HEIGHT);
	}

	public StockViewerBlockEntity getSign() {
		return sign;
	}

	/** The button with the number of a filter changes how it is compared. */
	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (sign instanceof StockLinkerBlockEntity linker && id >= 0 && id < StockViewerBlockEntity.FILTER_COUNT) {
			linker.cycleComparison(id);
			return true;
		}
		return false;
	}

	@Override
	public @Nullable DataApplier<?, ?> getDataApplier(String key) {
		return null;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return sign.stillValid(player);
	}
}
