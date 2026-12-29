package io.github.steaf23.ancientwarfare.structure.block.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * What a decorative block looks like: the blocks it takes up, their shapes and what it can be used for.
 * Shapes are given for a block that faces north, offsets as (to the right, up, to the front).
 */
public class DecorSpec {
	private final List<Vec3i> parts = new ArrayList<>();
	private final List<Map<Direction, VoxelShape>> shapes = new ArrayList<>();
	private double seat = -1;
	private boolean facesAway = false;
	private Loot loot = Loot.NONE;

	public enum Loot {
		NONE,
		/** Holds loot that comes out when the block is broken. */
		BREAK,
		/** Holds loot that comes out when the block is broken or used. */
		USE
	}

	private DecorSpec() {
	}

	public static DecorSpec of(VoxelShape shape) {
		return new DecorSpec().part(0, 0, 0, shape);
	}

	public static DecorSpec of(double x1, double y1, double z1, double x2, double y2, double z2) {
		return of(Block.box(x1, y1, z1, x2, y2, z2));
	}

	public static DecorSpec full() {
		return of(Shapes.block());
	}

	public DecorSpec part(int right, int up, int front, VoxelShape shape) {
		parts.add(new Vec3i(right, up, front));
		shapes.add(Shapes.rotateHorizontal(shape));
		return this;
	}

	/** A block on top of the previous ones. */
	public DecorSpec above(VoxelShape shape) {
		return part(0, parts.size(), 0, shape);
	}

	public DecorSpec seat(double height) {
		this.seat = height;
		return this;
	}

	/** The block is placed looking the same way as the player, instead of looking at them. */
	public DecorSpec facesAway() {
		this.facesAway = true;
		return this;
	}

	public DecorSpec loot(Loot loot) {
		this.loot = loot;
		return this;
	}

	public int size() {
		return parts.size();
	}

	public BlockPos partPos(BlockPos main, Direction facing, int part) {
		Vec3i offset = parts.get(part);
		return main.relative(facing.getClockWise(), offset.getX()).above(offset.getY()).relative(facing, offset.getZ());
	}

	public BlockPos mainPos(BlockPos pos, Direction facing, int part) {
		Vec3i offset = parts.get(part);
		return pos.relative(facing.getClockWise(), -offset.getX()).below(offset.getY()).relative(facing, -offset.getZ());
	}

	public VoxelShape shape(Direction facing, int part) {
		return shapes.get(part).get(facing);
	}

	public double seat() {
		return seat;
	}

	public boolean isFacingAway() {
		return facesAway;
	}

	public Loot loot() {
		return loot;
	}
}
