package io.github.steaf23.ancientwarfare.core.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.players.NameAndId;

import java.util.Optional;

/**
 * Tells a client that has a research station open what the station is doing.
 */
public record ResearchStationPayload(int containerId, Status status) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<ResearchStationPayload> ID = new CustomPacketPayload.Type<>(AncientWarfare.id("research_station_status"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ResearchStationPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, ResearchStationPayload::containerId,
			ByteBufCodecs.fromCodecWithRegistries(Status.CODEC), ResearchStationPayload::status,
			ResearchStationPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return ID;
	}

	public record Status(Optional<NameAndId> researcher, PlayerResearch research, int energy, boolean useAdjacentInventory, Direction inventoryDirection, Direction inventorySide) {
		public static final Status EMPTY = new Status(Optional.empty(), PlayerResearch.EMPTY, 0, false, Direction.NORTH, Direction.NORTH);

		public static final Codec<Status> CODEC = RecordCodecBuilder.create(i -> i.group(
				NameAndId.CODEC.optionalFieldOf("researcher").forGetter(Status::researcher),
				PlayerResearch.CODEC.fieldOf("research").forGetter(Status::research),
				Codec.INT.fieldOf("energy").forGetter(Status::energy),
				Codec.BOOL.fieldOf("use_adjacent_inventory").forGetter(Status::useAdjacentInventory),
				Direction.CODEC.fieldOf("inventory_direction").forGetter(Status::inventoryDirection),
				Direction.CODEC.fieldOf("inventory_side").forGetter(Status::inventorySide)
		).apply(i, Status::new));
	}
}
