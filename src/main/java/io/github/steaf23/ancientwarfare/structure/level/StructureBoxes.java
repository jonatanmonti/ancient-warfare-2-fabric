package io.github.steaf23.ancientwarfare.structure.level;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Shows the players that asked for it where the structures around them begin and end. */
public final class StructureBoxes {
	private static final int RANGE = 200;
	private static final int INTERVAL = 20;
	private static final Set<UUID> WATCHERS = new HashSet<>();

	/** Every box that has to be drawn now. */
	public record Shown(List<BoundingBox> boxes) implements CustomPacketPayload {
		public static final Type<Shown> ID = new Type<>(AncientWarfare.id("structure_boxes"));
		private static final StreamCodec<ByteBuf, BoundingBox> BOX_CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, box -> new BlockPos(box.minX(), box.minY(), box.minZ()),
				BlockPos.STREAM_CODEC, box -> new BlockPos(box.maxX(), box.maxY(), box.maxZ()),
				BoundingBox::fromCorners);
		public static final StreamCodec<ByteBuf, Shown> CODEC = BOX_CODEC.apply(ByteBufCodecs.list()).map(Shown::new, Shown::boxes);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	private StructureBoxes() {
	}

	public static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(Shown.ID, Shown.CODEC);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % INTERVAL == 0) {
				server.getPlayerList().getPlayers().stream().filter(player -> WATCHERS.contains(player.getUUID())).forEach(StructureBoxes::send);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(_ -> WATCHERS.clear());
	}

	public static void show(ServerPlayer player, boolean show) {
		if (show) {
			WATCHERS.add(player.getUUID());
			send(player);
		} else {
			WATCHERS.remove(player.getUUID());
			ServerPlayNetworking.send(player, new Shown(List.of()));
		}
	}

	private static void send(ServerPlayer player) {
		BlockPos from = player.blockPosition();
		ServerPlayNetworking.send(player, new Shown(StructureMap.get(player.level()).all().stream().map(StructureMap.Placed::bounds)
				.filter(box -> box.getCenter().closerThan(from, RANGE)).toList()));
	}
}
