package io.github.steaf23.ancientwarfare.core.registry;

import java.util.function.Supplier;
import io.github.steaf23.ancientwarfare.npc.trade.TradeSetup;
import io.github.steaf23.ancientwarfare.core.util.AWResourceLoader;
import io.github.steaf23.ancientwarfare.npc.faction.Faction;
import io.github.steaf23.ancientwarfare.npc.faction.FactionNpcData;
import io.github.steaf23.ancientwarfare.npc.faction.FactionTrade;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class AWResources {

	private static final AWResources INSTANCE = new AWResources();

	private Supplier<Map<Identifier, Faction>> factions = Map::of;
	private Supplier<Map<Identifier, FactionNpcData>> npcs = Map::of;
	private Supplier<Map<Identifier, List<FactionTrade>>> tradeLists = Map::of;
	private Map<Identifier, Set<FactionNpcData>> npcsPerFaction = new HashMap<>();

	/** What a new trader sells: a list that was made for its faction, or else any list. */
	public static List<FactionTrade> randomTradeList(Identifier faction, RandomSource random) {
		Map<Identifier, List<FactionTrade>> all = tradeLists();
		List<Identifier> own = all.keySet().stream().filter(id -> id.getPath().contains(faction.getPath())).sorted().toList();
		List<Identifier> candidates = own.isEmpty() ? all.keySet().stream().sorted().toList() : own;
		return candidates.isEmpty() ? List.of() : all.get(candidates.get(random.nextInt(candidates.size())));
	}

	/** The ones of the data packs and the ones that players made in this world. */
	public static Map<Identifier, List<FactionTrade>> tradeLists() {
		Map<Identifier, List<FactionTrade>> all = new HashMap<>(INSTANCE.tradeLists.get());
		all.putAll(TradeSetup.savedLists());
		return all;
	}

	public static void setTradeLists(AWResourceLoader<List<FactionTrade>> tradeLists) {
		INSTANCE.tradeLists = tradeLists::entries;
	}

	public static Collection<FactionNpcData> npcs() {
		return INSTANCE.npcs.get().values();
	}

	public static Map<Identifier, Faction> factionEntries() {
		return INSTANCE.factions.get();
	}

	public static Map<Identifier, FactionNpcData> npcEntries() {
		return INSTANCE.npcs.get();
	}

	public static @Nullable FactionNpcData npc(@Nullable Identifier id) {
		return id == null ? null : INSTANCE.npcs.get().get(id);
	}

	public static Set<FactionNpcData> npcsInFaction(Identifier factionId) {
		INSTANCE.setupNpcs();
		return INSTANCE.npcsPerFaction.getOrDefault(factionId, Set.of());
	}

	public static Collection<Faction> factions() {
		return INSTANCE.factions.get().values();
	}

	public static Collection<Identifier> factionIds() {
		return INSTANCE.factions.get().keySet();
	}

	public static @Nullable Faction faction(Identifier id) {
		return INSTANCE.factions.get().get(id);
	}

	public static void setNpcs(AWResourceLoader<FactionNpcData> npcs) {
		INSTANCE.npcs = npcs::entries;
	}

	public static void setFactions(AWResourceLoader<Faction> factions) {
		INSTANCE.factions = factions::entries;
	}

	/** What a server told this client, which can't read the data packs of the server. */
	public static void setFromServer(Map<Identifier, Faction> factions, Map<Identifier, FactionNpcData> npcs) {
		INSTANCE.factions = () -> factions;
		INSTANCE.npcs = () -> npcs;
	}

	private void setupNpcs() {
		npcsPerFaction.clear();

		for (FactionNpcData npc : npcs()) {
			Identifier factionId = npc.faction().identifier();
			if (!npcsPerFaction.containsKey(factionId))
			{
				npcsPerFaction.put(factionId, new HashSet<>());
			}
			npcsPerFaction.get(factionId).add(npc);
		}
	}

}
