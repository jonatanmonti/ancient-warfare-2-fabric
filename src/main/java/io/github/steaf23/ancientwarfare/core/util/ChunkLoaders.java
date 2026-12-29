package io.github.steaf23.ancientwarfare.core.util;

import com.mojang.serialization.Codec;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The chunks of a dimension that blocks keep loaded, also after a restart.
 */
public class ChunkLoaders extends SavedData {

	// Ticks block entities and entities, just like a chunk close to a player.
	private static final int RADIUS = 2;
	private static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE, AncientWarfare.id("chunk_loader"),
			new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE));

	private static final Codec<ChunkLoaders> CODEC = Codec.unboundedMap(Codec.STRING.xmap(s -> BlockPos.of(Long.parseLong(s)), pos -> Long.toString(pos.asLong())),
			ChunkPos.CODEC.listOf().<Set<ChunkPos>>xmap(HashSet::new, List::copyOf)).xmap(ChunkLoaders::new, data -> data.loaders);

	private static final SavedDataType<ChunkLoaders> TYPE = new SavedDataType<>(AncientWarfare.id("chunk_loaders"), ChunkLoaders::new, CODEC, null);

	private final Map<BlockPos, Set<ChunkPos>> loaders;

	private ChunkLoaders() {
		this(Map.of());
	}

	private ChunkLoaders(Map<BlockPos, Set<ChunkPos>> loaders) {
		this.loaders = new HashMap<>(loaders);
	}

	public static ChunkLoaders get(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	/** Changes which chunks the block at this position keeps loaded, nothing when it stops doing that. */
	public static void set(ServerLevel level, BlockPos pos, Collection<ChunkPos> chunks) {
		ChunkLoaders data = get(level);
		Set<ChunkPos> wanted = Set.copyOf(chunks);
		if (data.loaders.getOrDefault(pos, Set.of()).equals(wanted)) {
			return;
		}
		Set<ChunkPos> before = data.all();
		if (wanted.isEmpty()) {
			data.loaders.remove(pos);
		} else {
			data.loaders.put(pos.immutable(), wanted);
		}
		data.setDirty();
		Set<ChunkPos> after = data.all();
		for (ChunkPos chunk : after) {
			if (!before.contains(chunk)) {
				level.getChunkSource().addTicketWithRadius(TICKET, chunk, RADIUS);
			}
		}
		for (ChunkPos chunk : before) {
			if (!after.contains(chunk)) {
				level.getChunkSource().removeTicketWithRadius(TICKET, chunk, RADIUS);
			}
		}
	}

	public Set<ChunkPos> of(BlockPos pos) {
		return loaders.getOrDefault(pos, Set.of());
	}

	private Set<ChunkPos> all() {
		Set<ChunkPos> all = new HashSet<>();
		loaders.values().forEach(all::addAll);
		return all;
	}

	public static void initialize() {
		ServerLevelEvents.LOAD.register((server, level) -> {
			for (ChunkPos chunk : get(level).all()) {
				level.getChunkSource().addTicketWithRadius(TICKET, chunk, RADIUS);
			}
		});
	}
}
