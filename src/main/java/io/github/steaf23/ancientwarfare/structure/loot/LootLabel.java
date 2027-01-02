package io.github.steaf23.ancientwarfare.structure.loot;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.structure.block.wardedblock.WardedBlockEntity;
import io.github.steaf23.ancientwarfare.structure.item.LootPlacerItem;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Tells players in creative or spectator mode what is in the container that they look at. Only the server knows. */
public class LootLabel {
	private static final int REACH = 16;

	public record Request(BlockPos pos) implements CustomPacketPayload {
		public static final Type<Request> ID = new Type<>(AncientWarfare.id("request_loot"));
		private static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = BlockPos.STREAM_CODEC.map(Request::new, Request::pos).cast();

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public record Show(BlockPos pos, List<Component> lines) implements CustomPacketPayload {
		public static final Type<Show> ID = new Type<>(AncientWarfare.id("show_loot"));
		private static final StreamCodec<RegistryFriendlyByteBuf, Show> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Show::pos,
				ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()), Show::lines,
				Show::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public static void initialize() {
		PayloadTypeRegistry.serverboundPlay().register(Request.ID, Request.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Show.ID, Show.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Request.ID, (payload, context) -> {
			ServerPlayer player = context.player();
			if (canSee(player) && player.distanceToSqr(Vec3.atCenterOf(payload.pos())) < REACH * REACH && player.level().isLoaded(payload.pos())) {
				ServerPlayNetworking.send(player, new Show(payload.pos(), lines(player, payload.pos())));
			}
		});
	}

	public static boolean canSee(Player player) {
		return player.isCreative() || player.isSpectator();
	}

	private static List<Component> lines(ServerPlayer player, BlockPos pos) {
		BlockEntity container = LootPlacerItem.container(player.level(), pos);
		if (container == null) {
			return List.of();
		}
		List<Component> lines = new ArrayList<>();
		if (container instanceof WardedBlockEntity ward) {
			lines.add(ward.getBlockState().getBlock().getName().withStyle(ChatFormatting.BOLD, ChatFormatting.AQUA));
			lines.add(ward.getBlockToRestore().state().getBlock().getName().withStyle(ChatFormatting.GOLD));
			if (ward.getWard().entityToSpawn() != null) {
				lines.add(Component.translatable("tooltip.ancientwarfare.spawner_placer.creature", ward.getWard().entityToSpawn().getDescription()));
			}
			if (ward.getWard().effect() != null) {
				lines.add(Component.translatable(ward.getWard().effect().getDescriptionId()));
			}
		}
		LootPlacerItem.describe(LootPlacerItem.read(container), lines::add, player.level().tickRateManager().tickrate());
		return lines;
	}
}
