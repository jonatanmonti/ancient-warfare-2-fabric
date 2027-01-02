package io.github.steaf23.ancientwarfare.npc.faction;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import io.github.steaf23.ancientwarfare.core.registry.Factions;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Collectors;

/** Tells the clients which factions and npcs there are, and which factions are hostile to them. */
public final class FactionSync {
	private static final int INTERVAL = 20;

	/** What every player was told last. */
	private static final Map<ServerPlayer, Set<Identifier>> TOLD = new WeakHashMap<>();
	/** Only on the client. */
	private static Set<Identifier> hostile = Set.of();
	/** There is a server in this game, which read the data packs itself. */
	private static volatile boolean serverHere;

	private FactionSync() {
	}

	/** The things that a client has to know about an npc that is not there. */
	public record Npc(Identifier id, Identifier faction, Identifier type) {
		private static final StreamCodec<ByteBuf, Npc> CODEC = StreamCodec.composite(
				Identifier.STREAM_CODEC, Npc::id, Identifier.STREAM_CODEC, Npc::faction, Identifier.STREAM_CODEC, Npc::type, Npc::new);

		private FactionNpcData toData() {
			FactionNpcData base = FactionNpcData.INVALID_DEFAULT;
			return new FactionNpcData(id, ResourceKey.create(Factions.FACTION_REGISTRY_KEY, faction), type, base.defaultAttributes(), base.experienceDropped(), base.canSwim(), base.canOpenDoors(),
					base.equipment(), base.lootTable(), base.enabled(), base.spells(), base.mount(), base.size(), base.additional());
		}
	}

	public record Known(List<Faction> factions, List<Npc> npcs) implements CustomPacketPayload {
		public static final Type<Known> ID = new Type<>(AncientWarfare.id("known_factions"));
		public static final StreamCodec<ByteBuf, Known> CODEC = StreamCodec.composite(
				ByteBufCodecs.fromCodec(Faction.CODEC, NbtAccounter::defaultQuota).apply(ByteBufCodecs.list()), Known::factions,
				Npc.CODEC.apply(ByteBufCodecs.list()), Known::npcs,
				Known::new);

		/** Called on the client. */
		public void receive() {
			if (serverHere) {
				return;
			}
			Map<Identifier, Faction> factionsById = new LinkedHashMap<>();
			factions.forEach(faction -> factionsById.put(faction.id(), faction));
			Map<Identifier, FactionNpcData> npcsById = new LinkedHashMap<>();
			npcs.forEach(npc -> npcsById.put(npc.id(), npc.toData()));
			AWResources.setFromServer(factionsById, npcsById);
		}

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public record Hostile(List<Identifier> factions) implements CustomPacketPayload {
		public static final Type<Hostile> ID = new Type<>(AncientWarfare.id("hostile_factions"));
		public static final StreamCodec<ByteBuf, Hostile> CODEC = Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()).map(Hostile::new, Hostile::factions);

		/** Called on the client. */
		public void receive() {
			hostile = Set.copyOf(factions);
		}

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(Known.ID, Known.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Hostile.ID, Hostile.CODEC);
		ServerLifecycleEvents.SERVER_STARTING.register(_ -> serverHere = true);
		ServerLifecycleEvents.SERVER_STOPPED.register(_ -> serverHere = false);
		ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, _) -> {
			ServerPlayNetworking.send(player, new Known(List.copyOf(AWResources.factions()),
					AWResources.npcs().stream().map(npc -> new Npc(npc.id(), npc.faction().identifier(), npc.npcType())).toList()));
			TOLD.remove(player);
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % INTERVAL == 0) {
				server.getPlayerList().getPlayers().forEach(player -> update(server, player));
			}
		});
	}

	private static void update(MinecraftServer server, ServerPlayer player) {
		Set<Identifier> now = AWResources.factions().stream().filter(faction -> FactionReputation.getWithTeam(server, player.getUUID(), faction) < 0).map(Faction::id).collect(Collectors.toSet());
		if (!now.equals(TOLD.put(player, now))) {
			ServerPlayNetworking.send(player, new Hostile(List.copyOf(now)));
		}
	}

	/** Whether the faction attacks the player of this client. */
	public static boolean isHostileToMe(Identifier faction) {
		return hostile.contains(faction);
	}
}
