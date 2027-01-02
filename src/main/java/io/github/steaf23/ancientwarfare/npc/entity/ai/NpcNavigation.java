package io.github.steaf23.ancientwarfare.npc.entity.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** Treats closed fence gates like wooden doors. */
public class NpcNavigation extends GroundPathNavigation {

	public NpcNavigation(Mob mob, Level level) {
		super(mob, level);
	}

	@Override
	protected PathFinder createPathFinder(int maxVisitedNodes) {
		nodeEvaluator = new WalkNodeEvaluator() {
			@Override
			public PathType getPathType(PathfindingContext context, int x, int y, int z) {
				PathType type = super.getPathType(context, x, y, z);
				return type == PathType.FENCE && context.getBlockState(new BlockPos(x, y, z)).getBlock() instanceof FenceGateBlock ? PathType.DOOR_WOOD_CLOSED : type;
			}
		};
		return new PathFinder(nodeEvaluator, maxVisitedNodes);
	}
}
