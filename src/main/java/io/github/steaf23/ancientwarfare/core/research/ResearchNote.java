package io.github.steaf23.ancientwarfare.core.research;

import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Teaches a goal to the player that uses it. When the goal is already known it helps with the current research instead.
 */
public class ResearchNote extends Item {

	public ResearchNote(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		Identifier id = stack.get(AWComponents.RESEARCH);
		if (id == null) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer serverPlayer) {
			Registry<ResearchGoal> goals = ResearchGoal.registry(level.registryAccess());
			ResearchGoal goal = goals.getValue(id);
			if (goal == null) {
				return InteractionResult.FAIL;
			}
			ResearchData data = ResearchData.get(serverPlayer.level().getServer());
			if (data.update(player.getUUID(), research -> research.learn(id))) {
				serverPlayer.sendSystemMessage(Component.translatable("gui.ancientwarfare.research.learned", ResearchGoal.name(id)));
			} else if (data.update(player.getUUID(), research -> research.work(Math.max(1, goal.time() / 4), goals))) {
				serverPlayer.sendSystemMessage(Component.translatable("gui.ancientwarfare.research.added_progress"));
			} else {
				return InteractionResult.FAIL;
			}
			stack.consume(1, player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		Identifier id = stack.get(AWComponents.RESEARCH);
		if (id != null) {
			lines.accept(ResearchGoal.name(id).copy().withStyle(ChatFormatting.GRAY));
			lines.accept(Component.translatable("gui.ancientwarfare.research.use_to_learn").withStyle(ChatFormatting.GRAY));
		}
	}
}
