package io.github.steaf23.ancientwarfare.automation.chunkloader;

import io.github.steaf23.ancientwarfare.core.menu.BlockEntityMenuProvider;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ScreenData;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Only opens the screen, the chunks are saved with the dimension. */
public class DeluxeChunkLoaderBlockEntity extends BlockEntity implements BlockEntityMenuProvider {

	public DeluxeChunkLoaderBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.CHUNK_LOADER_DELUXE, pos, state);
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable(getBlockState().getBlock().getDescriptionId());
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new ChunkLoaderMenu(containerId, inventory, this);
	}

	@Override
	public BlockEntityScreenData getScreenOpeningData(ServerPlayer player) {
		return new BlockEntityScreenData(this, new ScreenData());
	}
}
