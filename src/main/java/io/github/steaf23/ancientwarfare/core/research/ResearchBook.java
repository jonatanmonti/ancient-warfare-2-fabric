package io.github.steaf23.ancientwarfare.core.research;

import eu.pb4.trinkets.api.callback.TrinketCallback;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Belongs to the first player that uses it. The stations work on the research of the owner of the book they hold.
 */
public class ResearchBook extends Item implements TrinketCallback {

	public ResearchBook(Properties properties) {
		super(properties);
	}

	public static @Nullable NameAndId getResearcher(ItemStack stack) {
		return stack.getItem() instanceof ResearchBook ? stack.get(AWComponents.RESEARCHER) : null;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer serverPlayer) {
			ItemStack stack = player.getItemInHand(hand);
			NameAndId researcher = getResearcher(stack);
			if (researcher == null) {
				stack.set(AWComponents.RESEARCHER, player.nameAndId());
				serverPlayer.sendSystemMessage(Component.translatable("gui.ancientwarfare.research.book_bound"));
			} else {
				PlayerResearch research = ResearchData.get(serverPlayer.level().getServer()).of(researcher.id());
				ServerPlayNetworking.send(serverPlayer, new ResearchBookPayload(researcher, research));
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		NameAndId researcher = getResearcher(stack);
		if (researcher == null) {
			lines.accept(Component.translatable("gui.ancientwarfare.research.no_researcher").withStyle(ChatFormatting.GRAY));
			lines.accept(Component.translatable("gui.ancientwarfare.research.use_to_bind").withStyle(ChatFormatting.GRAY));
		} else {
			lines.accept(Component.translatable("gui.ancientwarfare.research.researcher", researcher.name()).withStyle(ChatFormatting.GRAY));
			lines.accept(Component.translatable("gui.ancientwarfare.research.use_to_view").withStyle(ChatFormatting.GRAY));
		}
	}
}
