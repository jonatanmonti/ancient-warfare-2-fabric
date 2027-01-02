package io.github.steaf23.ancientwarfare.structure.gate;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** What the owner of a gate can do with it, and in creative mode who the owner is. */
public final class GateControl {
	private static final int MAX_NAME = 32;
	private static final double RANGE = 10;

	private GateControl() {
	}

	/** @param canChangeOwner in creative mode */
	public record Open(int gate, String owner, boolean canChangeOwner) implements CustomPacketPayload {
		public static final Type<Open> ID = new Type<>(AncientWarfare.id("open_gate"));
		public static final StreamCodec<ByteBuf, Open> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Open::gate, ByteBufCodecs.stringUtf8(MAX_NAME), Open::owner, ByteBufCodecs.BOOL, Open::canChangeOwner, Open::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public record Repack(int gate) implements CustomPacketPayload {
		public static final Type<Repack> ID = new Type<>(AncientWarfare.id("repack_gate"));
		public static final StreamCodec<ByteBuf, Repack> CODEC = ByteBufCodecs.VAR_INT.map(Repack::new, Repack::gate);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	/** Nobody owns the gate when the name is empty. */
	public record SetOwner(int gate, String owner) implements CustomPacketPayload {
		public static final Type<SetOwner> ID = new Type<>(AncientWarfare.id("set_gate_owner"));
		public static final StreamCodec<ByteBuf, SetOwner> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, SetOwner::gate, ByteBufCodecs.stringUtf8(MAX_NAME), SetOwner::owner, SetOwner::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(Open.ID, Open.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Repack.ID, Repack.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetOwner.ID, SetOwner.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Repack.ID, (payload, context) -> {
			if (find(context.player(), payload.gate()) instanceof GateEntity gate && gate.canBeControlledBy(context.player())) {
				gate.repack(context.player().level());
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(SetOwner.ID, (payload, context) -> {
			if (context.player().isCreative() && find(context.player(), payload.gate()) instanceof GateEntity gate) {
				gate.setOwner(context.player().level(), payload.owner().trim());
			}
		});
	}

	private static GateEntity find(ServerPlayer player, int id) {
		return player.level().getEntity(id) instanceof GateEntity gate && gate.isAlive() && gate.getBoundingBox().distanceToSqr(player.position()) < RANGE * RANGE ? gate : null;
	}

	static void open(ServerPlayer player, GateEntity gate) {
		ServerPlayNetworking.send(player, new Open(gate.getId(), gate.owner() == null ? "" : gate.owner().name(), player.isCreative()));
	}
}
