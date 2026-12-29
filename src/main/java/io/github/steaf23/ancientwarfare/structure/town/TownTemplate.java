package io.github.steaf23.ancientwarfare.structure.town;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.structure.template.StructureRules;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What a kind of town is made of.
 *
 * @param roads one of these is chosen for every block of a road
 * @param lamp  stands along the roads
 * @param biome what the land of the town turns into
 */
public record TownTemplate(String name, Selection selection, StructureRules.Location location, Layout layout, Walls walls, Buildings buildings,
		List<BlockState> roads, Optional<Identifier> lamp, Optional<Identifier> biome) {
	public static final Codec<TownTemplate> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("name").forGetter(TownTemplate::name),
			Selection.CODEC.fieldOf("selection").forGetter(TownTemplate::selection),
			StructureRules.Location.CODEC.codec().fieldOf("location").forGetter(TownTemplate::location),
			Layout.CODEC.fieldOf("layout").forGetter(TownTemplate::layout),
			Walls.CODEC.optionalFieldOf("walls", Walls.NONE).forGetter(TownTemplate::walls),
			Buildings.CODEC.fieldOf("buildings").forGetter(TownTemplate::buildings),
			BlockState.CODEC.listOf(1, 16).fieldOf("roads").forGetter(TownTemplate::roads),
			Identifier.CODEC.optionalFieldOf("lamp").forGetter(TownTemplate::lamp),
			Identifier.CODEC.optionalFieldOf("biome").forGetter(TownTemplate::biome)
	).apply(i, TownTemplate::new));

	/**
	 * @param minSize  smallest side in chunks
	 * @param maxSize  longest side in chunks, without the chunk that the borders take
	 * @param cluster  how much of its territory it uses up
	 * @param peaceful no monsters appear in it on their own
	 */
	public record Selection(int minSize, int maxSize, int weight, int cluster, String territory, boolean peaceful) {
		private static final Codec<Selection> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.intRange(3, 24).fieldOf("min_size").forGetter(Selection::minSize),
				Codec.intRange(3, 24).fieldOf("max_size").forGetter(Selection::maxSize),
				Codec.INT.optionalFieldOf("weight", 1).forGetter(Selection::weight),
				Codec.INT.optionalFieldOf("cluster", 0).forGetter(Selection::cluster),
				Codec.STRING.optionalFieldOf("territory", "").forGetter(Selection::territory),
				Codec.BOOL.optionalFieldOf("peaceful", false).forGetter(Selection::peaceful)
		).apply(i, Selection::new));
	}

	/**
	 * @param blockSize  side of the blocks between the roads
	 * @param plotSize   side of the plots that the blocks are split into
	 * @param exterior   chunks of land outside of the walls
	 * @param emptyPlots how many of a hundred plots have no house
	 */
	public record Layout(int blockSize, int plotSize, int exterior, int emptyPlots) {
		private static final Codec<Layout> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.intRange(4, 256).fieldOf("block_size").forGetter(Layout::blockSize),
				Codec.intRange(1, 64).fieldOf("plot_size").forGetter(Layout::plotSize),
				Codec.intRange(0, 8).optionalFieldOf("exterior", 0).forGetter(Layout::exterior),
				Codec.intRange(0, 100).optionalFieldOf("empty_plots", 0).forGetter(Layout::emptyPlots)
		).apply(i, Layout::new));
	}

	/**
	 * @param size     how thick they are
	 * @param sections the pieces of 16 blocks by the number that the patterns have for them
	 * @param patterns the pieces of a side by its length in chunks
	 */
	public record Walls(int size, List<Identifier> corners, Map<String, Identifier> sections, Map<String, List<Integer>> patterns) {
		public static final Walls NONE = new Walls(0, List.of(), Map.of(), Map.of());
		private static final Codec<Walls> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("size").forGetter(Walls::size),
				Identifier.CODEC.listOf().fieldOf("corners").forGetter(Walls::corners),
				Codec.unboundedMap(Codec.STRING, Identifier.CODEC).fieldOf("sections").forGetter(Walls::sections),
				Codec.unboundedMap(Codec.STRING, Codec.INT.listOf()).fieldOf("patterns").forGetter(Walls::patterns)
		).apply(i, Walls::new));

		public @Nullable Identifier section(int length, int index) {
			List<Integer> pattern = patterns.get(Integer.toString(length));
			return pattern == null || index >= pattern.size() ? null : sections.get(Integer.toString(pattern.get(index)));
		}
	}

	public record Weighted(Identifier structure, int weight) {
		private static final Codec<Weighted> CODEC = RecordCodecBuilder.create(i -> i.group(
				Identifier.CODEC.fieldOf("structure").forGetter(Weighted::structure),
				Codec.INT.fieldOf("weight").forGetter(Weighted::weight)
		).apply(i, Weighted::new));
	}

	/**
	 * @param unique   one of these is built in the middle
	 * @param main     each of these once, while there is room
	 * @param houses   along the roads that are left
	 * @param cosmetic in every place that is left inside of the walls
	 * @param exterior outside of the walls
	 */
	public record Buildings(List<Identifier> unique, List<Identifier> main, List<Weighted> houses, List<Weighted> cosmetic, List<Weighted> exterior) {
		private static final Codec<Buildings> CODEC = RecordCodecBuilder.create(i -> i.group(
				Identifier.CODEC.listOf().fieldOf("unique").forGetter(Buildings::unique),
				Identifier.CODEC.listOf().fieldOf("main").forGetter(Buildings::main),
				Weighted.CODEC.listOf().fieldOf("houses").forGetter(Buildings::houses),
				Weighted.CODEC.listOf().fieldOf("cosmetic").forGetter(Buildings::cosmetic),
				Weighted.CODEC.listOf().fieldOf("exterior").forGetter(Buildings::exterior)
		).apply(i, Buildings::new));
	}
}
