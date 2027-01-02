package io.github.steaf23.ancientwarfare.npc.block;

import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.network.chat.Component;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.core.util.SimpleEntityBlock;
import io.github.steaf23.ancientwarfare.npc.block.entity.TownHallBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

public class TownHallBlock extends SimpleEntityBlock {

	public TownHallBlock(Properties settings) {
		super(settings, TownHallBlockEntity::new);
	}

	@Override
	public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, @NonNull BlockState blockState, BlockEntityType<T> type) {
		return createTickerHelper(type, AWBlockEntities.TOWN_HALL, level.isClientSide() ? TownHallBlockEntity::clientTick : TownHallBlockEntity::serverTick);
	}

	@Override
	protected @NotNull InteractionResult useWithoutItem(@NonNull BlockState blockState, Level level, @NonNull BlockPos blockPos, @NonNull Player player, @NonNull BlockHitResult blockHitResult) {
		if (level.getBlockEntity(blockPos) instanceof TownHallBlockEntity townHall && !level.isClientSide()) {
			if (!townHall.canUse(player)) {
				player.sendOverlayMessage(Component.translatable("gui.ancientwarfare.town_hall.not_yours"));
				return InteractionResult.SUCCESS;
			}
			MenuProvider provider = blockState.getMenuProvider(level, blockPos);
			if (provider != null) {
				player.openMenu(provider);
			}
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (level.getBlockEntity(pos) instanceof TownHallBlockEntity townHall) {
			if (placer instanceof Player player) {
				townHall.setOwner(player);
			}
			townHall.setAlarmActive(level.hasNeighborSignal(pos));
		}
	}

	/** With a redstone signal, all npcs of the town hall come to where they get their food. */
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
		super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof TownHallBlockEntity townHall) {
			townHall.setAlarmActive(level.hasNeighborSignal(pos));
		}
	}
}
