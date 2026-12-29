package io.github.steaf23.ancientwarfare.automation.torque;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.Queue;
import java.util.Set;

/**
 * All the blocks of the same kind that are connected to each other.
 */
public record Multiblock(Set<BlockPos> blocks, BlockPos min, BlockPos max) {

	private static final int MAX_BLOCKS = 512;

	public static Multiblock find(Level level, BlockPos start) {
		Block block = level.getBlockState(start).getBlock();
		Set<BlockPos> blocks = new LinkedHashSet<>(Set.of(start));
		Queue<BlockPos> open = new ArrayDeque<>(blocks);
		BlockPos min = start;
		BlockPos max = start;
		while (!open.isEmpty() && blocks.size() < MAX_BLOCKS) {
			BlockPos pos = open.remove();
			min = BlockPos.min(min, pos);
			max = BlockPos.max(max, pos);
			for (Direction direction : Direction.values()) {
				BlockPos next = pos.relative(direction);
				if (level.isLoaded(next) && level.getBlockState(next).is(block) && blocks.add(next)) {
					open.add(next);
				}
			}
		}
		// Too big, so what is left doesn't count, and neither does the rest.
		return new Multiblock(blocks, min, max);
	}

	public int sizeX() {
		return max.getX() - min.getX() + 1;
	}

	public int sizeY() {
		return max.getY() - min.getY() + 1;
	}

	public int sizeZ() {
		return max.getZ() - min.getZ() + 1;
	}

	/** Whether it is a box without holes. */
	public boolean isBox() {
		return blocks.size() == sizeX() * sizeY() * sizeZ();
	}
}
