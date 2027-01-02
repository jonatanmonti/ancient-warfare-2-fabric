package io.github.steaf23.ancientwarfare.structure.gate;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.ChatFormatting;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.util.Ownership;
import io.github.steaf23.ancientwarfare.structure.item.CornerSelection;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Two corners are marked with it first, the next use builds the gate between them. */
public class GateItem extends Item implements CornerSelection {
	private final GateType type;

	public GateItem(GateType type, Properties properties) {
		super(properties);
		this.type = type;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null) {
			return InteractionResult.PASS;
		}
		ItemStack stack = context.getItemInHand();
		List<BlockPos> corners = CornerSelection.corners(stack);
		if (player.isSecondaryUseActive() || corners.size() >= 2) {
			return use(context.getLevel(), player, context.getHand());
		}
		if (context.getLevel().isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
		if (corners.isEmpty()) {
			stack.set(AWComponents.SELECTED_CORNERS, List.of(pos));
			tell(player, "first_corner");
		} else if (pos.getX() == corners.getFirst().getX() || pos.getZ() == corners.getFirst().getZ()) {
			stack.set(AWComponents.SELECTED_CORNERS, List.of(corners.getFirst(), pos));
			tell(player, "second_corner");
		} else {
			tell(player, "invalid_corner");
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		List<BlockPos> corners = CornerSelection.corners(stack);
		if (corners.isEmpty()) {
			return InteractionResult.PASS;
		}
		if (player.isSecondaryUseActive()) {
			CornerSelection.clear(stack);
			return InteractionResult.SUCCESS;
		}
		if (corners.size() < 2) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server) {
			String problem = build(server, player, corners.get(0), corners.get(1));
			if (problem != null) {
				tell(player, problem);
				return InteractionResult.FAIL;
			}
			CornerSelection.clear(stack);
			stack.consume(1, player);
		}
		return InteractionResult.SUCCESS;
	}

	private String build(ServerLevel level, Player player, BlockPos first, BlockPos second) {
		AABB box = AABB.encapsulatingFullBlocks(first, second);
		if (box.distanceToSqr(player.position()) > 100) {
			return "too_far";
		}
		for (GateEntity gate : level.getEntitiesOfClass(GateEntity.class, box.inflate(32))) {
			if (AABB.encapsulatingFullBlocks(gate.first(), gate.second()).intersects(box)) {
				return "exists";
			}
		}
		for (BlockPos pos : BlockPos.betweenClosed(first, second)) {
			if (!level.isEmptyBlock(pos)) {
				return "not_clear";
			}
		}
		level.addFreshEntity(GateEntity.create(level, type, first, second, player.getDirection(), Ownership.of(player)));
		return null;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable("tooltip.ancientwarfare.gate." + (CornerSelection.corners(stack).size() < 2 ? "mark" : "build")).withStyle(ChatFormatting.GRAY));
		lines.accept(Component.translatable("tooltip.ancientwarfare.gate.clear").withStyle(ChatFormatting.GRAY));
	}

	private static void tell(Player player, String message) {
		player.sendOverlayMessage(Component.translatable("message.ancientwarfare.gate." + message));
	}
}
