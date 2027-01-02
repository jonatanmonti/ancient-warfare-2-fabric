package io.github.steaf23.ancientwarfare.client.datagen.faction;

import com.mojang.serialization.JsonOps;
import io.github.steaf23.ancientwarfare.npc.faction.Faction;
import org.jspecify.annotations.NonNull;

import java.util.Iterator;
import java.util.List;

public class FactionDefinitions implements Iterable<Faction> {

	private final List<Faction> factions = NpcRegistryFile.get("factions").asMap().values().stream()
			.map(json -> Faction.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow())
			.toList();

	@Override
	public @NonNull Iterator<Faction> iterator() {
		return factions.iterator();
	}
}
