package io.github.steaf23.ancientwarfare.structure.loot;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.Set;

/** Things of the mod that are also found in the chests of the game. */
public final class InjectedLoot {
	private static final Set<String> TABLES = Set.of("abandoned_mineshaft", "desert_pyramid", "igloo_chest", "jungle_temple", "simple_dungeon", "stronghold_corridor", "village_blacksmith");

	private InjectedLoot() {
	}

	public static void initialize() {
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> table.unwrapKey()
				.map(ResourceKey::identifier)
				.filter(id -> id.getNamespace().equals("minecraft") && id.getPath().startsWith("chests/"))
				.map(id -> id.getPath().equals("chests/village/village_weaponsmith") ? "village_blacksmith" : id.getPath().substring("chests/".length()))
				.filter(TABLES::contains)
				.ifPresent(name -> {
					LootTable extra = context.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, AncientWarfare.id("chests/inject/" + name)));
					extra.getRandomItemsRaw(context, drops::add);
				}));
	}
}
