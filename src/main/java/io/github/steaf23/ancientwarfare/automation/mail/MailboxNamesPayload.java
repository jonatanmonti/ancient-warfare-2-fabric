package io.github.steaf23.ancientwarfare.automation.mail;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** The names that a player can choose from, in the screen of a mailbox. */
public record MailboxNamesPayload(int containerId, List<String> names) implements CustomPacketPayload {

	public static final Type<MailboxNamesPayload> ID = new Type<>(AncientWarfare.id("mailbox_names"));

	public static final StreamCodec<RegistryFriendlyByteBuf, MailboxNamesPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, MailboxNamesPayload::containerId,
			ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), MailboxNamesPayload::names,
			MailboxNamesPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return ID;
	}
}
