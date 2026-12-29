package io.github.steaf23.ancientwarfare.core.manual;

import com.mojang.serialization.Codec;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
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

/** The book that explains the mod. Players get one with the first thing of the mod that they craft. */
public class ManualItem extends Item {
	private static final AttachmentType<Boolean> GIVEN = AttachmentRegistry.create(AncientWarfare.id("manual_given"), builder -> builder.persistent(Codec.BOOL).copyOnDeath());
	private static Runnable opener = () -> {
	};

	public ManualItem(Properties properties) {
		super(properties);
	}

	/** Only the client has a screen for it. */
	public static void setOpener(Runnable opener) {
		ManualItem.opener = opener;
	}

	public static void onCrafted(ItemStack stack, Player player) {
		if (!(player instanceof ServerPlayer) || player.hasAttached(GIVEN) || !BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(AncientWarfare.MOD_ID)) {
			return;
		}
		player.setAttached(GIVEN, true);
		if (!stack.is(AWItems.MANUAL)) {
			player.handleExtraItemsCreatedOnUse(new ItemStack(AWItems.MANUAL));
		}
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide()) {
			opener.run();
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable("tooltip.ancientwarfare.manual").withStyle(ChatFormatting.GRAY));
	}
}
