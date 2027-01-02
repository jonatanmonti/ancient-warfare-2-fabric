package io.github.steaf23.ancientwarfare.npc.faction;

import com.mojang.serialization.Codec;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.scores.PlayerTeam;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What the factions think of every player. A faction is hostile to the players with a reputation below 0.
 */
public class FactionReputation extends SavedData {

	public static final Identifier KILL = AncientWarfare.id("kill");
	public static final Identifier TRADE = AncientWarfare.id("trade");

	private static final Codec<FactionReputation> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.unboundedMap(Identifier.CODEC, Codec.INT))
			.xmap(FactionReputation::new, data -> data.players);

	private static final SavedDataType<FactionReputation> TYPE = new SavedDataType<>(AncientWarfare.id("faction_reputation"), FactionReputation::new, CODEC, null);

	private final Map<UUID, Map<Identifier, Integer>> players = new HashMap<>();

	private FactionReputation() {
	}

	private FactionReputation(Map<UUID, Map<Identifier, Integer>> players) {
		players.forEach((player, reputation) -> this.players.put(player, new HashMap<>(reputation)));
	}

	public static FactionReputation get(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	/** Without looking at the team of the player. */
	public int get(UUID player, Faction faction) {
		if (!faction.reputationCanChange()) {
			return faction.defaultReputation();
		}
		return players.getOrDefault(player, Map.of()).getOrDefault(faction.id(), faction.defaultReputation());
	}

	/** Returns false when the faction never changes its mind. */
	public boolean set(UUID player, Faction faction, int reputation) {
		if (!faction.reputationCanChange()) {
			return false;
		}
		players.computeIfAbsent(player, _ -> new HashMap<>()).put(faction.id(), reputation);
		setDirty();
		return true;
	}

	/** Changes the reputation of a player after they did something, by as much as the faction cares about it. */
	public void onAction(UUID player, Identifier factionId, Identifier action) {
		Faction faction = AWResources.faction(factionId);
		int change = faction == null ? 0 : faction.reputationModifiers().getOrDefault(action, 0);
		if (change != 0) {
			set(player, faction, get(player, faction) + change);
		}
	}

	/** The worst reputation of the player and the members of their team that are online. */
	public static int getWithTeam(MinecraftServer server, UUID player, Faction faction) {
		FactionReputation data = get(server);
		int reputation = data.get(player, faction);
		ServerPlayer online = server.getPlayerList().getPlayer(player);
		PlayerTeam team = online == null ? null : online.getTeam();
		if (team != null) {
			for (ServerPlayer other : server.getPlayerList().getPlayers()) {
				if (other.getTeam() == team) {
					reputation = Math.min(reputation, data.get(other.getUUID(), faction));
				}
			}
		}
		return reputation;
	}
}
