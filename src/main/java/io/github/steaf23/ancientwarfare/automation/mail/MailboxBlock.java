package io.github.steaf23.ancientwarfare.automation.mail;

import io.github.steaf23.ancientwarfare.worksite.core.WorksiteBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public class MailboxBlock extends WorksiteBlock {

	public MailboxBlock(Properties properties) {
		super(properties, MailboxBlockEntity::new);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (placer != null && level.getBlockEntity(pos) instanceof MailboxBlockEntity mailbox) {
			mailbox.setOwner(placer.getUUID());
		}
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : (l, _, _, blockEntity) -> ((MailboxBlockEntity) blockEntity).serverTick((ServerLevel) l);
	}
}
