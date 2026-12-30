package io.github.steaf23.ancientwarfare.core.work;

import io.github.steaf23.ancientwarfare.automation.torque.TorqueBlock;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.util.function.Consumer;

/**
 * Rotates blocks, or works at worksites. Sneaking and using it in the air switches between the two.
 */
public class HammerItem extends Item implements WorkTool {

	public HammerItem(Properties properties) {
		super(properties);
	}

	public static boolean isInWorkMode(ItemStack stack) {
		return stack.getOrDefault(AWComponents.HAMMER_WORK_MODE, false);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			ItemStack stack = player.getItemInHand(hand);
			boolean workMode = !isInWorkMode(stack);
			stack.set(AWComponents.HAMMER_WORK_MODE, workMode);
			player.sendOverlayMessage(modeName(workMode));
			level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.3f, 0.6f);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}

		BlockState state = level.getBlockState(pos);
		if (isInWorkMode(context.getItemInHand())) {
			if (level.getBlockEntity(pos) instanceof Workable site && site.hasWork()) {
				site.addEnergy(Workable.ENERGY_PER_USE);
				playSound(level, pos, true);
				return InteractionResult.SUCCESS;
			}
		} else if (canRotate(state)) {
			BlockState rotated = state.getBlock() instanceof TorqueBlock torque ? torque.turn(state, context.getClickedFace()) : state.rotate(Rotation.CLOCKWISE_90);
			if (rotated != state && rotated.canSurvive(level, pos)) {
				level.setBlock(pos, Block.updateFromNeighbourShapes(rotated, level, pos), Block.UPDATE_ALL);
				playSound(level, pos, false);
				return InteractionResult.SUCCESS;
			}
		}

		BlockSoundSet sounds = state.getSounds(level);
		sounds.placeSound().ifPresent(sound -> level.playSound(null, pos, sound, SoundSource.BLOCKS, sounds.volume() * 0.5f, sounds.pitch() * 0.8f));
		return InteractionResult.SUCCESS;
	}

	/** Blocks that are made of several parts break when only one of them is rotated. */
	private static boolean canRotate(BlockState state) {
		return !state.hasProperty(BlockStateProperties.BED_PART)
				&& !state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
				&& !state.hasProperty(BlockStateProperties.PISTON_TYPE)
				&& state.getOptionalValue(BlockStateProperties.CHEST_TYPE).orElse(ChestType.SINGLE) == ChestType.SINGLE
				&& !state.getOptionalValue(BlockStateProperties.EXTENDED).orElse(false);
	}

	private static void playSound(Level level, BlockPos pos, boolean work) {
		level.playSound(null, pos, work ? SoundEvents.PISTON_CONTRACT : SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.2f, level.getRandom().nextFloat() * 0.15f + 0.6f);
	}

	private static Component modeName(boolean workMode) {
		return Component.translatable(workMode ? "gui.ancientwarfare.hammer.work_mode" : "gui.ancientwarfare.hammer.rotate_mode");
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(modeName(isInWorkMode(stack)).copy().withStyle(ChatFormatting.GRAY));
		lines.accept(Component.translatable("gui.ancientwarfare.hammer.switch_mode").withStyle(ChatFormatting.GRAY));
	}
}
