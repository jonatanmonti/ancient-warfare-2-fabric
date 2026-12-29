package io.github.steaf23.ancientwarfare.structure.builder;

import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.structure.level.StructureMap;
import io.github.steaf23.ancientwarfare.structure.template.StructureData;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import io.github.steaf23.ancientwarfare.structure.template.StructurePlacer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** Builds a structure at once. Which one is chosen in a list, in creative mode. */
public class StructureBuilderItem extends Item {

	public StructureBuilderItem(Properties properties) {
		super(properties);
	}

	/** Builds where it was clicked, or where it was marked before. Sneaking marks a place. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		ItemStack stack = context.getItemInHand();
		StructurePlan plan = stack.get(AWComponents.STRUCTURE_PLAN);
		if (plan == null || context.getPlayer() == null) {
			return InteractionResult.PASS;
		}
		if (!(context.getLevel() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}
		StructurePlan.Place clicked = new StructurePlan.Place(context.getClickedPos().relative(context.getClickedFace()), context.getPlayer().getDirection());
		if (context.getPlayer().isSecondaryUseActive()) {
			stack.set(AWComponents.MARKED_PLACE, clicked);
			return InteractionResult.SUCCESS;
		}
		StructurePlan.Place place = stack.getOrDefault(AWComponents.MARKED_PLACE, clicked);
		if (!build(level, plan, place)) {
			context.getPlayer().sendOverlayMessage(Component.translatable("message.ancientwarfare.structure.not_found", plan.name()));
			return InteractionResult.FAIL;
		}
		stack.remove(AWComponents.MARKED_PLACE);
		stack.consume(1, context.getPlayer());
		return InteractionResult.SUCCESS;
	}

	public static boolean build(ServerLevel level, StructurePlan plan, StructurePlan.Place place) {
		StructureData data = StructureLibrary.get(plan.id());
		if (data == null) {
			return false;
		}
		StructurePlacer placer = new StructurePlacer(data, place.pos(), place.rotation());
		placer.place(level, placer.bounds());
		StructureMap.get(level).add(StructureMap.Placed.of(data.header(), place.pos(), place.rotation(), true));
		return true;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isSecondaryUseActive()) {
			stack.remove(AWComponents.MARKED_PLACE);
			return InteractionResult.SUCCESS;
		}
		if (!player.isCreative()) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer serverPlayer) {
			StructurePayloads.sendList(serverPlayer, false);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		StructurePlan plan = stack.get(AWComponents.STRUCTURE_PLAN);
		lines.accept((plan == null ? Component.translatable("tooltip.ancientwarfare.structure.none") : Component.translatable("tooltip.ancientwarfare.structure.selected", plan.name())).withStyle(ChatFormatting.GRAY));
		lines.accept(Component.translatable("tooltip.ancientwarfare.structure_builder").withStyle(ChatFormatting.DARK_GRAY));
	}
}
