package io.github.steaf23.ancientwarfare.core.research;

import com.mojang.serialization.Codec;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * The research of every player of the world.
 */
public class ResearchData extends SavedData {

	private static final Codec<ResearchData> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, PlayerResearch.CODEC)
			.xmap(ResearchData::new, data -> data.players);

	private static final SavedDataType<ResearchData> TYPE = new SavedDataType<>(AncientWarfare.id("research"), ResearchData::new, CODEC, null);

	private final Map<UUID, PlayerResearch> players;

	private ResearchData() {
		this(Map.of());
	}

	private ResearchData(Map<UUID, PlayerResearch> players) {
		this.players = new HashMap<>(players);
	}

	public static ResearchData get(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	public PlayerResearch of(UUID player) {
		return players.getOrDefault(player, PlayerResearch.EMPTY);
	}

	/** @return whether the change did anything. */
	public boolean update(UUID player, UnaryOperator<PlayerResearch> change) {
		PlayerResearch before = of(player);
		PlayerResearch after = change.apply(before);
		if (after.equals(before)) {
			return false;
		}
		players.put(player, after);
		setDirty();
		return true;
	}
}
