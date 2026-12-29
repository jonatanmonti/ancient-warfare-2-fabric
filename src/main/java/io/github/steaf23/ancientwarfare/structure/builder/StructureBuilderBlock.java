package io.github.steaf23.ancientwarfare.structure.builder;

import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.util.SimpleEntityBlock;
import io.github.steaf23.ancientwarfare.core.work.WorkTool;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/** Builds the structure behind it block by block, while someone works on it or gives it torque. */
public class StructureBuilderBlock extends SimpleEntityBlock {

	public StructureBuilderBlock(Properties properties) {
		super(properties, StructureBuilderBlockEntity::new);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		StructurePlan plan = stack.get(AWComponents.STRUCTURE_PLAN);
		if (!level.isClientSide() && plan != null && placer != null && level.getBlockEntity(pos) instanceof StructureBuilderBlockEntity builder) {
			builder.start(plan, placer.getDirection(), stack.get(AWComponents.BUILD_PROGRESS));
		}
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		return stack.getItem() instanceof WorkTool ? InteractionResult.PASS : super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof StructureBuilderBlockEntity builder) {
			player.sendOverlayMessage(builder.describe());
		}
		return InteractionResult.SUCCESS;
	}

	/** It can be taken somewhere else, and goes on where it was. */
	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof StructureBuilderBlockEntity builder ? List.of(builder.toItem()) : List.of();
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return level.getBlockEntity(pos) instanceof StructureBuilderBlockEntity builder ? builder.toItem() : super.getCloneItemStack(level, pos, state, includeData);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : (l, _, _, blockEntity) -> ((StructureBuilderBlockEntity) blockEntity).serverTick((ServerLevel) l);
	}

	public static class Placeable extends BlockItem {

		public Placeable(Block block, Properties properties) {
			super(block, properties);
		}

		@Override
		public InteractionResult place(BlockPlaceContext context) {
			return context.getItemInHand().has(AWComponents.STRUCTURE_PLAN) ? super.place(context) : InteractionResult.FAIL;
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
			StructurePlan plan = stack.get(AWComponents.STRUCTURE_PLAN);
			lines.accept((plan == null ? Component.translatable("tooltip.ancientwarfare.structure.none") : Component.translatable("tooltip.ancientwarfare.structure.selected", plan.name())).withStyle(ChatFormatting.GRAY));
		}
	}
}
