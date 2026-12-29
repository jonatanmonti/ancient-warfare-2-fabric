package io.github.steaf23.ancientwarfare.core.crafting;

import io.github.steaf23.ancientwarfare.core.research.PlayerResearch;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/** A crafting table that takes its ingredients from somewhere else first. */
public interface CraftingStation {

	/** Changes with every change to the items, so menus know when to look for a recipe again. */
	int getChanges();

	PlayerResearch getResearch(ServerLevel level);

	Optional<EngineeringStationBlockEntity.Craft> findCraft(ServerLevel level);

	/** Pays for a craft that was found since the last change to the items. */
	void consume(EngineeringStationBlockEntity.Craft craft, Player player);
}
