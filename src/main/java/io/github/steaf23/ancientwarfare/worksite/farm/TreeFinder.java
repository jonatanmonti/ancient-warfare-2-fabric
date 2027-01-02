package io.github.steaf23.ancientwarfare.worksite.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Finds all the blocks of a tree, starting from the lowest block of its trunk.
 */
class TreeFinder {

	/** How far a tree can reach from where the search started. */
	private static final int MAX_DISTANCE = 15;
	/** Logs this close to the trunk are part of it, instead of being a branch. */
	private static final int TRUNK_DISTANCE = 1;

	record Tree(Set<BlockPos> trunks, Set<BlockPos> leaves) {
	}

	static boolean isPartOfTree(BlockState state) {
		return isTrunk(state) || isLeaves(state);
	}

	private static boolean isTrunk(BlockState state) {
		return state.is(BlockTags.LOGS) || state.is(Blocks.MUSHROOM_STEM) || state.is(Blocks.MANGROVE_ROOTS) || state.is(Blocks.CHORUS_PLANT) || state.is(Blocks.CHORUS_FLOWER);
	}

	private static boolean isLeaves(BlockState state) {
		return state.is(BlockTags.LEAVES) || state.is(BlockTags.WART_BLOCKS) || state.is(Blocks.SHROOMLIGHT) || state.is(Blocks.RED_MUSHROOM_BLOCK) || state.is(Blocks.BROWN_MUSHROOM_BLOCK);
	}

	private static int getLeafDistance(BlockState trunk) {
		if (trunk.is(Blocks.OAK_LOG) || trunk.is(Blocks.BIRCH_LOG)) {
			return 3;
		}
		if (trunk.is(Blocks.ACACIA_LOG) || trunk.is(Blocks.DARK_OAK_LOG)) {
			return 4;
		}
		return trunk.is(Blocks.JUNGLE_LOG) ? 6 : 5;
	}

	/** The trees that the original knew are only searched upwards. Others have leaves, roots or caps that hang down, for those it looked in all directions. */
	private static boolean hangsDown(BlockState trunk) {
		return !(trunk.is(Blocks.OAK_LOG) || trunk.is(Blocks.BIRCH_LOG) || trunk.is(Blocks.SPRUCE_LOG) || trunk.is(Blocks.JUNGLE_LOG) || trunk.is(Blocks.ACACIA_LOG) || trunk.is(Blocks.DARK_OAK_LOG)
				|| trunk.is(Blocks.CHORUS_PLANT) || trunk.is(Blocks.CHORUS_FLOWER));
	}

	/** Trees of another kind can stand close by, so only leaves that belong to the wood count, as far as that can be known. */
	private static Predicate<BlockState> getLeafTest(BlockState trunk) {
		if (trunk.is(Blocks.OAK_LOG)) {
			return state -> state.is(Blocks.OAK_LEAVES) || state.is(Blocks.AZALEA_LEAVES) || state.is(Blocks.FLOWERING_AZALEA_LEAVES);
		}
		Identifier id = BuiltInRegistries.BLOCK.getKey(trunk.getBlock());
		if (id.getPath().endsWith("_log")) {
			Identifier leaves = id.withPath(path -> path.substring(0, path.length() - "log".length()) + "leaves");
			if (BuiltInRegistries.BLOCK.containsKey(leaves)) {
				Block block = BuiltInRegistries.BLOCK.getValue(leaves);
				return state -> state.is(block);
			}
		}
		return TreeFinder::isLeaves;
	}

	static Tree find(ServerLevel level, BlockPos start) {
		Tree tree = new Tree(new LinkedHashSet<>(), new LinkedHashSet<>());
		BlockState first = level.getBlockState(start);
		if (!isTrunk(first)) {
			return tree;
		}
		boolean chorus = first.is(Blocks.CHORUS_PLANT) || first.is(Blocks.CHORUS_FLOWER);
		Predicate<BlockState> isOwnLeaf = getLeafTest(first);
		int leafDistance = getLeafDistance(first);
		boolean hangsDown = hangsDown(first);
		int minX = start.getX();
		int maxX = start.getX();
		int minZ = start.getZ();
		int maxZ = start.getZ();
		Set<BlockPos> seen = new HashSet<>(Set.of(start));
		Queue<BlockPos> open = new ArrayDeque<>(List.of(start));
		tree.trunks.add(start);
		while (!open.isEmpty()) {
			BlockPos current = open.remove();
			// Azaleas have the wood of an oak.
			BlockState here = level.getBlockState(current);
			int down = hangsDown || here.is(Blocks.AZALEA_LEAVES) || here.is(Blocks.FLOWERING_AZALEA_LEAVES) ? -1 : 0;
			for (BlockPos next : BlockPos.betweenClosed(current.offset(-1, down, -1), current.offset(1, 1, 1))) {
				BlockPos pos = next.immutable();
				if (!seen.add(pos) || Math.abs(pos.getX() - start.getX()) > MAX_DISTANCE || Math.abs(pos.getZ() - start.getZ()) > MAX_DISTANCE || !level.isLoaded(pos)) {
					continue;
				}
				BlockState state = level.getBlockState(pos);
				int distance = Math.max(Math.max(minX - pos.getX(), pos.getX() - maxX), Math.max(minZ - pos.getZ(), pos.getZ() - maxZ));
				if (isTrunk(state)) {
					tree.trunks.add(pos);
					open.add(pos);
					if (distance <= TRUNK_DISTANCE) {
						minX = Math.min(minX, pos.getX());
						maxX = Math.max(maxX, pos.getX());
						minZ = Math.min(minZ, pos.getZ());
						maxZ = Math.max(maxZ, pos.getZ());
					}
				} else if (!chorus && isOwnLeaf.test(state) && distance <= leafDistance) {
					tree.leaves.add(pos);
					open.add(pos);
				}
			}
		}
		if (chorus) {
			// From the top down, because the parts above a gap break without being collected.
			List<BlockPos> reversed = List.copyOf(tree.trunks).reversed();
			tree.trunks.clear();
			tree.trunks.addAll(reversed);
		}
		return tree;
	}
}
