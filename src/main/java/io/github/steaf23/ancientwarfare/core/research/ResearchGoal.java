package io.github.steaf23.ancientwarfare.core.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;

import java.util.List;

/**
 * Something a player can research. Loaded from data/[namespace]/ancientwarfare/research.
 *
 * @param time how many ticks of work the research takes.
 */
public record ResearchGoal(List<Identifier> dependencies, List<CountedIngredient> resources, int time) {

	public static final ResourceKey<Registry<ResearchGoal>> REGISTRY_KEY = ResourceKey.createRegistryKey(AncientWarfare.id("research"));

	public static final Codec<ResearchGoal> CODEC = RecordCodecBuilder.create(i -> i.group(
			Identifier.CODEC.listOf().optionalFieldOf("dependencies", List.of()).forGetter(ResearchGoal::dependencies),
			CountedIngredient.CODEC.listOf(0, 9).optionalFieldOf("resources", List.of()).forGetter(ResearchGoal::resources),
			ExtraCodecs.POSITIVE_INT.fieldOf("time").forGetter(ResearchGoal::time)
	).apply(i, ResearchGoal::new));

	public static void initialize() {
		DynamicRegistries.registerSynced(REGISTRY_KEY, CODEC);
	}

	public static Registry<ResearchGoal> registry(RegistryAccess access) {
		return access.lookupOrThrow(REGISTRY_KEY);
	}

	public static Component name(Identifier id) {
		return Component.translatable(id.toLanguageKey("research"));
	}
}
