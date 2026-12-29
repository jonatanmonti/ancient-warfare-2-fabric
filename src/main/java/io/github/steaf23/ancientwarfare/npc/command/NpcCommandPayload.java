package io.github.steaf23.ancientwarfare.npc.command;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Sent by the client when the player presses the command key while holding a command baton.
 */
public record NpcCommandPayload(NpcCommand command) implements CustomPacketPayload {
	public static final Type<NpcCommandPayload> ID = new Type<>(AncientWarfare.id("npc_command"));
	public static final StreamCodec<RegistryFriendlyByteBuf, NpcCommandPayload> CODEC = ByteBufCodecs.fromCodecWithRegistries(NpcCommand.CODEC)
			.map(NpcCommandPayload::new, NpcCommandPayload::command);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return ID;
	}
}
