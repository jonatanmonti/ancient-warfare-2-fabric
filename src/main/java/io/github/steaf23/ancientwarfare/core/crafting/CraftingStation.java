package io.github.steaf23.ancientwarfare.core.crafting;

import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import io.github.steaf23.ancientwarfare.core.research.PlayerResearch;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;


/** A crafting table that takes its ingredients from somewhere else first. */
public interface CraftingStation {

	/** Changes with every change to the items, so menus know when to look for a recipe again. */
	int getChanges();

	PlayerResearch getResearch(ServerLevel level);

	/** What can be crafted right now. */
	RecipeOptions findOptions(ServerLevel level);

	/** The recipe that a player wants when there is more than one. */
	@Nullable Identifier getChosenRecipe();

	void setChosenRecipe(@Nullable Identifier recipe);

	/** Pays for a craft that was found since the last change to the items. */
	void consume(EngineeringStationBlockEntity.Craft craft, Player player);
}
