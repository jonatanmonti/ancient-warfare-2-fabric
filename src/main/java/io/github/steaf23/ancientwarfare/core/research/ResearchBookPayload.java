package io.github.steaf23.ancientwarfare.core.research;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.players.NameAndId;

/**
 * Opens the research book on the client.
 */
public record ResearchBookPayload(NameAndId researcher, PlayerResearch research) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<ResearchBookPayload> ID = new CustomPacketPayload.Type<>(AncientWarfare.id("open_research_book"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ResearchBookPayload> CODEC = ByteBufCodecs.fromCodecWithRegistries(RecordCodecBuilder.create(i -> i.group(
			NameAndId.CODEC.fieldOf("researcher").forGetter(ResearchBookPayload::researcher),
			PlayerResearch.CODEC.fieldOf("research").forGetter(ResearchBookPayload::research)
	).apply(i, ResearchBookPayload::new)));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return ID;
	}
}
