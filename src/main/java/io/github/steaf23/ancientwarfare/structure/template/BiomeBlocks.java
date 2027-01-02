package io.github.steaf23.ancientwarfare.structure.template;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.Set;

/** What some structures are built with instead, depending on where they are. */
final class BiomeBlocks {
	private static final Set<Block> LOGS = Set.of(Blocks.OAK_LOG, Blocks.SPRUCE_LOG, Blocks.BIRCH_LOG, Blocks.JUNGLE_LOG, Blocks.ACACIA_LOG, Blocks.DARK_OAK_LOG,
			Blocks.OAK_WOOD, Blocks.SPRUCE_WOOD, Blocks.BIRCH_WOOD, Blocks.JUNGLE_WOOD, Blocks.ACACIA_WOOD, Blocks.DARK_OAK_WOOD);
	private static final Set<Block> PLANKS = Set.of(Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.BIRCH_PLANKS, Blocks.JUNGLE_PLANKS, Blocks.ACACIA_PLANKS, Blocks.DARK_OAK_PLANKS);

	private record Swaps(Block log, Block planks, Map<Block, Block> others) {
		private BlockState swap(BlockState state) {
			Block block = LOGS.contains(state.getBlock()) ? log : PLANKS.contains(state.getBlock()) ? planks : others.get(state.getBlock());
			return block == null ? state : block.withPropertiesOf(state);
		}
	}

	private static final Swaps DESERT = new Swaps(Blocks.SANDSTONE, Blocks.CUT_SANDSTONE, Map.of(Blocks.COBBLESTONE, Blocks.SANDSTONE, Blocks.GRAVEL, Blocks.SANDSTONE,
			Blocks.OAK_STAIRS, Blocks.SANDSTONE_STAIRS, Blocks.COBBLESTONE_STAIRS, Blocks.SANDSTONE_STAIRS));
	private static final Swaps TAIGA = new Swaps(Blocks.SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Map.of(Blocks.OAK_STAIRS, Blocks.SPRUCE_STAIRS, Blocks.OAK_FENCE, Blocks.SPRUCE_FENCE));
	private static final Swaps SAVANNA = new Swaps(Blocks.ACACIA_LOG, Blocks.ACACIA_PLANKS, Map.of(Blocks.OAK_STAIRS, Blocks.ACACIA_STAIRS, Blocks.OAK_FENCE, Blocks.ACACIA_FENCE,
			Blocks.COBBLESTONE, Blocks.ACACIA_LOG));

	private BiomeBlocks() {
	}

	static void swap(BlockState[] states, Holder<Biome> biome) {
		Swaps swaps = biome.is(ConventionalBiomeTags.IS_DESERT) ? DESERT : biome.is(BiomeTags.IS_TAIGA) ? TAIGA : biome.is(BiomeTags.IS_SAVANNA) ? SAVANNA : null;
		for (int i = 0; swaps != null && i < states.length; i++) {
			states[i] = swaps.swap(states[i]);
		}
	}
}
