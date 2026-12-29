package io.github.steaf23.ancientwarfare.core.registry;

import com.mojang.serialization.MapCodec;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.crafting.ResearchRecipe;
import io.github.steaf23.ancientwarfare.core.crafting.ShapedResearchRecipe;
import io.github.steaf23.ancientwarfare.core.crafting.ShapelessResearchRecipe;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public class AWRecipes {

	public static final RecipeType<ResearchRecipe> RESEARCH = Registry.register(BuiltInRegistries.RECIPE_TYPE, AncientWarfare.id("research"), new RecipeType<>() {
		@Override
		public String toString() {
			return "ancientwarfare:research";
		}
	});

	public static final RecipeSerializer<ShapedResearchRecipe> SHAPED_RESEARCH = register("research_shaped", ShapedResearchRecipe.MAP_CODEC);
	public static final RecipeSerializer<ShapelessResearchRecipe> SHAPELESS_RESEARCH = register("research_shapeless", ShapelessResearchRecipe.MAP_CODEC);

	private static <T extends ResearchRecipe> RecipeSerializer<T> register(String name, MapCodec<T> codec) {
		return Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, AncientWarfare.id(name), new RecipeSerializer<>(codec, ByteBufCodecs.fromCodecWithRegistries(codec.codec())));
	}

	public static void initialize() {
	}
}
