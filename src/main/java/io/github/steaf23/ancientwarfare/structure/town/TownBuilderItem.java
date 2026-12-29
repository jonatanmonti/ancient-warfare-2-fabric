package io.github.steaf23.ancientwarfare.structure.town;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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

/** Builds a whole town in front of the player, in creative mode. */
public class TownBuilderItem extends Item {
	/** @param size side of the town in chunks */
	public record Plan(Identifier id, String name, int size) {
		public static final Codec<Plan> CODEC = RecordCodecBuilder.create(i -> i.group(
				Identifier.CODEC.fieldOf("id").forGetter(Plan::id),
				Codec.STRING.fieldOf("name").forGetter(Plan::name),
				Codec.intRange(3, 24).fieldOf("size").forGetter(Plan::size)
		).apply(i, Plan::new));
	}

	public TownBuilderItem(Properties properties) {
		super(properties);
	}

	/** @param size without the chunk that the slopes take */
	public static Town area(Identifier id, BlockPos ground, Direction facing, int size) {
		int x = ground.getX() >> 4;
		int z = ground.getZ() >> 4;
		int minX = facing.getAxis() == Direction.Axis.X ? facing == Direction.WEST ? x - size : x : x - size / 2;
		int minZ = facing.getAxis() == Direction.Axis.Z ? facing == Direction.NORTH ? z - size : z : z - size / 2;
		return new Town(id, minX, minZ, minX + size, minZ + size, ground.getY(), true);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Plan plan = context.getItemInHand().get(AWComponents.TOWN_PLAN);
		Player player = context.getPlayer();
		if (plan == null || player == null || !player.isCreative() || player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		if (context.getLevel() instanceof ServerLevel level) {
			boolean started = TownBuilder.start(level, area(plan.id, context.getClickedPos(), player.getDirection(), plan.size));
			player.sendOverlayMessage(Component.translatable(started ? "message.ancientwarfare.town.started" : "message.ancientwarfare.structure.not_found", plan.name));
		}
		return InteractionResult.SUCCESS;
	}

	/** Chooses the town, or its size while sneaking. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!player.isCreative()) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer serverPlayer) {
			ItemStack stack = player.getItemInHand(hand);
			Plan plan = stack.get(AWComponents.TOWN_PLAN);
			TownTemplate template = plan == null ? null : TownLibrary.get(plan.id);
			if (player.isSecondaryUseActive() && template != null) {
				int size = plan.size >= template.selection().maxSize() ? template.selection().minSize() : plan.size + 1;
				stack.set(AWComponents.TOWN_PLAN, new Plan(plan.id, plan.name, size));
				player.sendOverlayMessage(Component.translatable("tooltip.ancientwarfare.town.selected", plan.name, size));
			} else {
				StructurePayloads.sendTowns(serverPlayer);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		Plan plan = stack.get(AWComponents.TOWN_PLAN);
		lines.accept((plan == null ? Component.translatable("tooltip.ancientwarfare.town.none") : Component.translatable("tooltip.ancientwarfare.town.selected", plan.name, plan.size)).withStyle(ChatFormatting.GRAY));
		lines.accept(Component.translatable("tooltip.ancientwarfare.town_builder").withStyle(ChatFormatting.DARK_GRAY));
	}
}
