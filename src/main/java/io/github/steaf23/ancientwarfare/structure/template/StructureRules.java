package io.github.steaf23.ancientwarfare.structure.template;

import java.util.Optional;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Locale;

/** Where a structure appears in the world, and how it settles into the ground. */
public record StructureRules(Selection selection, Location location, Terrain terrain, Land land) {
	public static final String GENERIC_TERRITORY = "generic";

	public static final Codec<StructureRules> CODEC = RecordCodecBuilder.create(i -> i.group(
			Selection.CODEC.forGetter(StructureRules::selection),
			Location.CODEC.forGetter(StructureRules::location),
			Terrain.CODEC.forGetter(StructureRules::terrain),
			Land.CODEC.forGetter(StructureRules::land)
	).apply(i, StructureRules::new));

	/** For a structure that was scanned by a player, which only appears when it is built. */
	public static final StructureRules NONE = new StructureRules(
			new Selection(false, true, false, 1, 1, 0, GENERIC_TERRITORY),
			new Location(false, List.of(), true, List.of(Identifier.withDefaultNamespace("overworld"))),
			new Terrain(Type.GROUND, 0, 0, 0, false, 0, 255, 0, 255),
			Land.NONE);

	public StructureRules withSurvival(boolean survival) {
		return new StructureRules(new Selection(selection.worldGen, survival, selection.unique, selection.weight, selection.cluster, selection.spacing, selection.territory), location, terrain, land);
	}

	/** Without numbers that world generation could not deal with. */
	public StructureRules limited() {
		return new StructureRules(
				new Selection(selection.worldGen, selection.survival, selection.unique, Math.clamp(selection.weight, 0, 1000), Math.clamp(selection.cluster, 0, 10000),
						Math.clamp(selection.spacing, 0, 10000), selection.territory.isBlank() ? GENERIC_TERRITORY : selection.territory.trim()),
				location,
				new Terrain(terrain.type, Math.clamp(terrain.leveling, 0, 64), Math.clamp(terrain.fill, 0, 64), Math.clamp(terrain.border, 0, 32), terrain.keepsTerrain,
						Math.clamp(terrain.minHeight, -512, 1024), Math.clamp(terrain.maxHeight, -512, 1024), Math.clamp(terrain.minWaterDepth, 0, 256), Math.clamp(terrain.maxWaterDepth, 0, 256)),
				land);
	}

	public enum Type {
		GROUND, WATER, ISLAND, HARBOR, UNDERGROUND, SKY, UNDERWATER;

		public static final Codec<Type> CODEC = Codec.STRING.xmap(Type::byName, Type::id);

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		public static Type byName(String name) {
			for (Type type : values()) {
				if (type.id().equalsIgnoreCase(name)) {
					return type;
				}
			}
			return GROUND;
		}
	}

	/**
	 * @param survival  players can build it with materials
	 * @param cluster   how much of its territory it uses up
	 * @param spacing   blocks between two of the same
	 */
	public record Selection(boolean worldGen, boolean survival, boolean unique, int weight, int cluster, int spacing, String territory) {
		private static final MapCodec<Selection> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
				Codec.BOOL.optionalFieldOf("world_gen", false).forGetter(Selection::worldGen),
				Codec.BOOL.optionalFieldOf("survival", false).forGetter(Selection::survival),
				Codec.BOOL.optionalFieldOf("unique", false).forGetter(Selection::unique),
				Codec.INT.optionalFieldOf("weight", 1).forGetter(Selection::weight),
				Codec.INT.optionalFieldOf("cluster", 1).forGetter(Selection::cluster),
				Codec.INT.optionalFieldOf("spacing", 0).forGetter(Selection::spacing),
				Codec.STRING.optionalFieldOf("territory", GENERIC_TERRITORY).forGetter(Selection::territory)
		).apply(i, Selection::new));
	}

	/** The lists hold what is allowed, or what is not when the whitelist is off. */
	public record Location(boolean biomeWhitelist, List<Identifier> biomes, boolean dimensionWhitelist, List<Identifier> dimensions) {
		public static final MapCodec<Location> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
				Codec.BOOL.optionalFieldOf("biome_whitelist", false).forGetter(Location::biomeWhitelist),
				Identifier.CODEC.listOf().optionalFieldOf("biomes", List.of()).forGetter(Location::biomes),
				Codec.BOOL.optionalFieldOf("dimension_whitelist", true).forGetter(Location::dimensionWhitelist),
				Identifier.CODEC.listOf().optionalFieldOf("dimensions", List.of()).forGetter(Location::dimensions)
		).apply(i, Location::new));

		public boolean allowsBiome(Identifier biome) {
			return biomes.contains(biome) == biomeWhitelist;
		}

		public boolean allowsDimension(Identifier dimension) {
			return dimensions.contains(dimension) == dimensionWhitelist;
		}
	}

	/**
	 * @param leveling how much higher than the structure the ground around it can be
	 * @param fill     how much lower than the structure the ground around it can be
	 * @param keepsTerrain the air of the structure does not remove what is there
	 */
	public record Terrain(Type type, int leveling, int fill, int border, boolean keepsTerrain, int minHeight, int maxHeight, int minWaterDepth, int maxWaterDepth) {
		private static final MapCodec<Terrain> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
				Type.CODEC.optionalFieldOf("type", Type.GROUND).forGetter(Terrain::type),
				Codec.INT.optionalFieldOf("leveling", 0).forGetter(Terrain::leveling),
				Codec.INT.optionalFieldOf("fill", 0).forGetter(Terrain::fill),
				Codec.INT.optionalFieldOf("border", 0).forGetter(Terrain::border),
				Codec.BOOL.optionalFieldOf("keeps_terrain", false).forGetter(Terrain::keepsTerrain),
				Codec.INT.optionalFieldOf("min_height", 0).forGetter(Terrain::minHeight),
				Codec.INT.optionalFieldOf("max_height", 255).forGetter(Terrain::maxHeight),
				Codec.INT.optionalFieldOf("min_water_depth", 0).forGetter(Terrain::minWaterDepth),
				Codec.INT.optionalFieldOf("max_water_depth", 255).forGetter(Terrain::maxWaterDepth)
		).apply(i, Terrain::new));
	}

	/**
	 * @param peaceful no monsters appear in it on their own until it is conquered
	 * @param adapts   it is built with what there is in the biome, like sandstone in the desert
	 * @param biome    what the land that it stands on turns into
	 */
	public record Land(boolean peaceful, boolean adapts, Optional<Identifier> biome) {
		public static final Land NONE = new Land(false, false, Optional.empty());
		private static final MapCodec<Land> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
				Codec.BOOL.optionalFieldOf("peaceful", false).forGetter(Land::peaceful),
				Codec.BOOL.optionalFieldOf("adapts", false).forGetter(Land::adapts),
				Identifier.CODEC.optionalFieldOf("biome").forGetter(Land::biome)
		).apply(i, Land::new));
	}
}
