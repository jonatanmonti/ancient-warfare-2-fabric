package io.github.steaf23.ancientwarfare.structure.town;

import io.github.steaf23.ancientwarfare.structure.builder.StructurePlan;
import io.github.steaf23.ancientwarfare.structure.level.StructureMap;
import io.github.steaf23.ancientwarfare.structure.template.StructureData;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import io.github.steaf23.ancientwarfare.structure.template.StructurePlacer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Decides what is where in a town. Two roads cross in the middle, the four quarters around them are split into blocks
 * with roads between them, and the blocks into plots. Buildings take as many plots as they need.
 */
public class TownPlanner {
	private static final int WALL_LENGTH = 16;
	/** Free blocks between two lamps. */
	private static final int LAMP_DISTANCE = 5;

	private final Town town;
	private final TownTemplate template;
	/** The first layer over the ground. */
	private final int floor;
	private final Random random;
	private final List<Block> blocks = new ArrayList<>();
	private final List<Block> exteriorBlocks = new ArrayList<>();
	private final List<Area> roads = new ArrayList<>();
	private final List<StructureMap.Placed> placed = new ArrayList<>();
	private final List<StructurePlacer> placers = new ArrayList<>();
	private final List<BlockPos> doors = new ArrayList<>();
	private @Nullable Identifier last;

	/** A piece of land, both corners belong to it. */
	public record Area(int minX, int minZ, int maxX, int maxZ) {
		static Area of(int x1, int z1, int x2, int z2) {
			return new Area(Math.min(x1, x2), Math.min(z1, z2), Math.max(x1, x2), Math.max(z1, z2));
		}

		static Area of(BoundingBox box) {
			return new Area(box.minX(), box.minZ(), box.maxX(), box.maxZ());
		}

		public int width() {
			return maxX - minX + 1;
		}

		public int length() {
			return maxZ - minZ + 1;
		}

		int centerX() {
			return (minX + maxX) / 2;
		}

		int centerZ() {
			return (minZ + maxZ) / 2;
		}
	}

	private TownPlanner(Town town, TownTemplate template) {
		this.town = town;
		this.template = template;
		this.floor = town.surface() + 1;
		this.random = new Random((long) town.centerX() << 32 ^ town.centerZ());
		layOut();
	}

	/** The buildings, the walls and the lamps, in the order in which they have to be built. */
	public static List<StructureMap.Placed> buildings(Town town, TownTemplate template) {
		TownPlanner planner = new TownPlanner(town, template);
		planner.placeWalls();
		planner.placeBuildings();
		planner.placeLamps();
		return planner.placed;
	}

	/** Only depends on the size of the town. */
	public static List<Area> roads(Town town, TownTemplate template) {
		return new TownPlanner(town, template).roads;
	}

	// Land

	private void layOut() {
		int x = town.centerX();
		int z = town.centerZ();
		int blockSize = template.layout().blockSize();
		Area inside = Area.of(town.inside(template));
		divide(new Area(inside.minX, inside.minZ, x - 2, z - 2), Direction.WEST, Direction.NORTH, blockSize, true);
		divide(new Area(x + 1, inside.minZ, inside.maxX, z - 2), Direction.EAST, Direction.NORTH, blockSize, true);
		divide(new Area(x + 1, z + 1, inside.maxX, inside.maxZ), Direction.EAST, Direction.SOUTH, blockSize, true);
		divide(new Area(inside.minX, z + 1, x - 2, inside.maxZ), Direction.WEST, Direction.SOUTH, blockSize, true);

		// From the middle through the gates to where the town ends.
		Area all = Area.of(town.bounds());
		roads.add(new Area(x - 2, all.minZ, x + 1, inside.minZ - 1));
		roads.add(new Area(x - 2, inside.maxZ + 1, x + 1, all.maxZ));
		roads.add(new Area(all.minX, z - 2, inside.minX - 1, z + 1));
		roads.add(new Area(inside.maxX + 1, z - 2, all.maxX, z + 1));

		int size = template.layout().exterior() * 16;
		if (size > 0) {
			Area walls = Area.of(town.walls(template));
			divide(new Area(all.minX, all.minZ, x - 3, walls.minZ - 1), Direction.WEST, Direction.NORTH, size, false);
			divide(new Area(x + 2, all.minZ, all.maxX, walls.minZ - 1), Direction.EAST, Direction.NORTH, size, false);
			divide(new Area(all.minX, walls.minZ, walls.minX - 1, z - 3), Direction.WEST, Direction.NORTH, size, false);
			divide(new Area(walls.maxX + 1, walls.minZ, all.maxX, z - 3), Direction.EAST, Direction.NORTH, size, false);
			divide(new Area(all.minX, z + 2, walls.minX - 1, walls.maxZ), Direction.WEST, Direction.NORTH, size, false);
			divide(new Area(walls.maxX + 1, z + 2, all.maxX, walls.maxZ), Direction.EAST, Direction.NORTH, size, false);
			divide(new Area(all.minX, walls.maxZ + 1, x - 3, all.maxZ), Direction.WEST, Direction.SOUTH, size, false);
			divide(new Area(x + 2, walls.maxZ + 1, all.maxX, all.maxZ), Direction.EAST, Direction.SOUTH, size, false);
		}
	}

	/** Splits a quarter into blocks, from the middle of the town outwards. */
	private void divide(Area quarter, Direction xDirection, Direction zDirection, int blockSize, boolean inside) {
		int[][] columns = split(quarter.minX, quarter.maxX, xDirection.getStepX(), blockSize);
		int[][] rows = split(quarter.minZ, quarter.maxZ, zDirection.getStepZ(), blockSize);
		if (inside) {
			// The two sides of the quarter that look to the middle.
			int roadX = xDirection == Direction.WEST ? quarter.maxX + 1 : quarter.minX - 1;
			int roadZ = zDirection == Direction.NORTH ? quarter.maxZ + 1 : quarter.minZ - 1;
			roads.add(new Area(Math.min(quarter.minX, roadX), roadZ, Math.max(quarter.maxX, roadX), roadZ));
			roads.add(new Area(roadX, Math.min(quarter.minZ, roadZ), roadX, Math.max(quarter.maxZ, roadZ)));
		}
		for (int column = 0; column < columns.length; column++) {
			for (int row = 0; row < rows.length; row++) {
				Area area = Area.of(columns[column][0], rows[row][0], columns[column][1], rows[row][1]);
				boolean[] borders = new boolean[4];
				if (inside) {
					borders[xDirection.getOpposite().get2DDataValue()] = true;
					borders[zDirection.getOpposite().get2DDataValue()] = true;
					borders[xDirection.get2DDataValue()] = column < columns.length - 1;
					borders[zDirection.get2DDataValue()] = row < rows.length - 1;
					addRoadsAround(area, borders);
				}
				(inside ? blocks : exteriorBlocks).add(new Block(area, xDirection, zDirection, borders));
			}
		}
	}

	/** Pieces of a line with two free blocks between them, and one at the start. */
	private static int[][] split(int min, int max, int step, int size) {
		List<int[]> pieces = new ArrayList<>();
		int left = max - min;
		int start = step < 0 ? max - 1 : min + 1;
		while (left > 0) {
			int end = start + step * (Math.min(left, size) - 1);
			// The last one can be too thin to be more than the road next to it.
			if (left > 1 || pieces.isEmpty()) {
				pieces.add(new int[]{start, end});
			}
			start = end + step * 3;
			left -= size + 2;
		}
		return pieces.toArray(int[][]::new);
	}

	private void addRoadsAround(Area area, boolean[] borders) {
		int minX = area.minX - (borders[Direction.WEST.get2DDataValue()] ? 1 : 0);
		int maxX = area.maxX + (borders[Direction.EAST.get2DDataValue()] ? 1 : 0);
		int minZ = area.minZ - (borders[Direction.NORTH.get2DDataValue()] ? 1 : 0);
		int maxZ = area.maxZ + (borders[Direction.SOUTH.get2DDataValue()] ? 1 : 0);
		if (borders[Direction.NORTH.get2DDataValue()]) {
			roads.add(new Area(minX, minZ, maxX, minZ));
		}
		if (borders[Direction.SOUTH.get2DDataValue()]) {
			roads.add(new Area(minX, maxZ, maxX, maxZ));
		}
		if (borders[Direction.WEST.get2DDataValue()]) {
			roads.add(new Area(minX, minZ, minX, maxZ));
		}
		if (borders[Direction.EAST.get2DDataValue()]) {
			roads.add(new Area(maxX, minZ, maxX, maxZ));
		}
	}

	/** The land between some roads. */
	private class Block {
		private final Area area;
		private final Direction xDirection;
		private final Direction zDirection;
		private final boolean[] borders;
		private final int columns;
		private final int rows;
		private final Plot[] plots;
		/** From the middle of the town outwards. */
		private final List<Plot> ordered = new ArrayList<>();

		private Block(Area area, Direction xDirection, Direction zDirection, boolean[] borders) {
			this.area = area;
			this.xDirection = xDirection;
			this.zDirection = zDirection;
			this.borders = borders;
			int size = template.layout().plotSize();
			this.columns = Math.ceilDiv(area.width(), size);
			this.rows = Math.ceilDiv(area.length(), size);
			this.plots = new Plot[columns * rows];
			for (int x = 0; x < columns; x++) {
				for (int z = 0; z < rows; z++) {
					// The plots that are cut off are the ones furthest from the middle.
					int column = xDirection == Direction.WEST ? columns - 1 - x : x;
					int row = zDirection == Direction.NORTH ? rows - 1 - z : z;
					int width = Math.min(size, area.width() - x * size) - 1;
					int length = Math.min(size, area.length() - z * size) - 1;
					int startX = xDirection == Direction.WEST ? area.maxX - x * size : area.minX + x * size;
					int startZ = zDirection == Direction.NORTH ? area.maxZ - z * size : area.minZ + z * size;
					Plot plot = new Plot(this, column, row, Area.of(startX, startZ, startX + xDirection.getStepX() * width, startZ + zDirection.getStepZ() * length));
					plots[row * columns + column] = plot;
					ordered.add(plot);
				}
			}
		}

		private Plot plot(int column, int row) {
			return plots[row * columns + column];
		}

		private double distanceToMiddle() {
			return Math.hypot(area.centerX() - town.centerX(), area.centerZ() - town.centerZ());
		}
	}

	private static class Plot {
		private final Block block;
		private final int column;
		private final int row;
		private final Area area;
		private boolean used;
		private boolean leftEmpty;

		private Plot(Block block, int column, int row, Area area) {
			this.block = block;
			this.column = column;
			this.row = row;
			this.area = area;
		}

		private boolean isAtRoad(Direction side) {
			return block.borders[side.get2DDataValue()] && switch (side) {
				case NORTH -> row == 0;
				case SOUTH -> row == block.rows - 1;
				case WEST -> column == 0;
				default -> column == block.columns - 1;
			};
		}

		private boolean isAtRoad() {
			return Direction.Plane.HORIZONTAL.stream().anyMatch(this::isAtRoad);
		}

		/** Takes this plot and enough free ones next to it, or nothing when there is not enough room. */
		private @Nullable Area take(int width, int length) {
			int left = column;
			int right = column;
			int top = row;
			int bottom = row;
			while (width(left, right) < width) {
				if (left > 0 && isFree(left - 1, left - 1, top, bottom)) {
					left--;
				} else if (right + 1 < block.columns && isFree(right + 1, right + 1, top, bottom)) {
					right++;
				} else {
					return null;
				}
			}
			while (length(top, bottom) < length) {
				if (top > 0 && isFree(left, right, top - 1, top - 1)) {
					top--;
				} else if (bottom + 1 < block.rows && isFree(left, right, bottom + 1, bottom + 1)) {
					bottom++;
				} else {
					return null;
				}
			}
			for (int x = left; x <= right; x++) {
				for (int z = top; z <= bottom; z++) {
					block.plot(x, z).used = true;
				}
			}
			Area first = block.plot(left, top).area;
			Area last = block.plot(right, bottom).area;
			return new Area(first.minX, first.minZ, last.maxX, last.maxZ);
		}

		private int width(int left, int right) {
			return block.plot(right, row).area.maxX - block.plot(left, row).area.minX + 1;
		}

		private int length(int top, int bottom) {
			return block.plot(column, bottom).area.maxZ - block.plot(column, top).area.minZ + 1;
		}

		private boolean isFree(int left, int right, int top, int bottom) {
			for (int x = left; x <= right; x++) {
				for (int z = top; z <= bottom; z++) {
					if (block.plot(x, z).used) {
						return false;
					}
				}
			}
			return true;
		}
	}

	// Walls

	private void placeWalls() {
		TownTemplate.Walls walls = template.walls();
		if (walls.corners().isEmpty()) {
			return;
		}
		Area area = Area.of(town.walls(template));
		placeWall(walls.corners().get(random.nextInt(walls.corners().size())), Direction.SOUTH, area.minX, area.minZ);
		placeWall(walls.corners().get(random.nextInt(walls.corners().size())), Direction.WEST, area.maxX, area.minZ);
		placeWall(walls.corners().get(random.nextInt(walls.corners().size())), Direction.NORTH, area.maxX, area.maxZ);
		placeWall(walls.corners().get(random.nextInt(walls.corners().size())), Direction.EAST, area.minX, area.maxZ);
		int width = area.width() / WALL_LENGTH;
		for (int i = 1; i < width - 1; i++) {
			placeWall(walls.section(width, i), Direction.SOUTH, area.minX + WALL_LENGTH * i, area.minZ);
			placeWall(walls.section(width, i), Direction.NORTH, area.maxX - WALL_LENGTH * i, area.maxZ);
		}
		int length = area.length() / WALL_LENGTH;
		for (int i = 1; i < length - 1; i++) {
			placeWall(walls.section(length, i), Direction.WEST, area.maxX, area.minZ + WALL_LENGTH * i);
			placeWall(walls.section(length, i), Direction.EAST, area.minX, area.maxZ - WALL_LENGTH * i);
		}
	}

	private void placeWall(@Nullable Identifier id, Direction facing, int x, int z) {
		StructureHeader header = id == null ? null : StructureLibrary.header(id);
		if (header != null) {
			place(header, new BlockPos(x, floor, z).relative(facing.getCounterClockWise(), WALL_LENGTH - 1 - header.offset().getX()), StructurePlan.rotation(facing));
		}
	}

	// Buildings

	private void placeBuildings() {
		TownTemplate.Buildings buildings = template.buildings();
		blocks.sort(Comparator.comparingDouble(Block::distanceToMiddle));

		List<StructureHeader> unique = headers(buildings.unique());
		Collections.shuffle(unique, random);
		for (StructureHeader header : unique) {
			if (blocks.stream().flatMap(block -> block.ordered.stream()).anyMatch(plot -> !plot.used && plot.isAtRoad() && build(plot, header, false))) {
				break;
			}
		}

		List<StructureHeader> main = headers(buildings.main());
		for (Block block : blocks) {
			for (Plot plot : block.ordered) {
				if (!plot.used && plot.isAtRoad()) {
					main.stream().filter(header -> build(plot, header, false)).findFirst().ifPresent(main::remove);
				}
			}
		}

		List<StructureHeader> houses = weighted(buildings.houses());
		for (Block block : blocks) {
			for (Plot plot : block.ordered) {
				if (houses.isEmpty() || plot.used || !plot.isAtRoad()) {
					continue;
				}
				if (random.nextInt(100) < template.layout().emptyPlots()) {
					plot.leftEmpty = true;
					continue;
				}
				build(plot, choose(houses), false);
			}
		}

		List<StructureHeader> cosmetic = weighted(buildings.cosmetic());
		for (Block block : blocks) {
			for (Plot plot : block.ordered) {
				if (!cosmetic.isEmpty() && !plot.used && !plot.leftEmpty) {
					build(plot, choose(cosmetic), true);
				}
			}
		}

		List<StructureHeader> exterior = weighted(buildings.exterior());
		if (exterior.isEmpty()) {
			return;
		}
		// The further away from the walls, the less there is.
		Area all = Area.of(town.bounds());
		Area walls = Area.of(town.walls(template));
		double nearest = Math.min(walls.width(), walls.length()) / 2.0;
		double furthest = Math.hypot(all.width() / 2.0, all.length() / 2.0);
		for (Block block : exteriorBlocks) {
			for (Plot plot : block.ordered) {
				if (plot.used) {
					continue;
				}
				double distance = Math.hypot(plot.area.centerX() - town.centerX(), plot.area.centerZ() - town.centerZ());
				double chance = 1 - (distance - nearest) / (furthest - nearest);
				if (random.nextDouble() < chance * chance) {
					build(plot, choose(exterior), true);
				}
			}
		}
	}

	private static List<StructureHeader> headers(List<Identifier> ids) {
		List<StructureHeader> headers = new ArrayList<>();
		for (Identifier id : ids) {
			StructureHeader header = StructureLibrary.header(id);
			if (header != null) {
				headers.add(header);
			}
		}
		return headers;
	}

	private static List<StructureHeader> weighted(List<TownTemplate.Weighted> entries) {
		List<StructureHeader> headers = new ArrayList<>();
		for (TownTemplate.Weighted entry : entries) {
			StructureHeader header = StructureLibrary.header(entry.structure());
			if (header != null) {
				headers.addAll(Collections.nCopies(entry.weight(), header));
			}
		}
		return headers;
	}

	/** Avoids having the same twice in a row. */
	private StructureHeader choose(List<StructureHeader> headers) {
		StructureHeader chosen = headers.get(random.nextInt(headers.size()));
		for (int i = 0; i < 10 && chosen.id().equals(last); i++) {
			chosen = headers.get(random.nextInt(headers.size()));
		}
		last = chosen.id();
		return chosen;
	}

	/** @param centered in the middle of its land instead of next to the road */
	private boolean build(Plot plot, StructureHeader header, boolean centered) {
		Direction road = Direction.from2DDataValue(random.nextInt(4));
		for (int i = 0; i < 4; i++) {
			road = road.getClockWise();
			if (plot.isAtRoad(road)) {
				break;
			}
		}
		Direction facing = road.getOpposite();
		boolean straight = facing.getAxis() == Direction.Axis.Z;
		int width = straight ? header.size().getX() : header.size().getZ();
		int length = straight ? header.size().getZ() : header.size().getX();
		Area area = plot.take(width, length);
		if (area == null) {
			return false;
		}
		int extraWidth = area.width() - width;
		int extraLength = area.length() - length;
		int x = centered || straight ? extraWidth / 2 : facing == Direction.WEST ? extraWidth : 0;
		int z = centered || !straight ? extraLength / 2 : facing == Direction.NORTH ? extraLength : 0;
		Rotation rotation = StructurePlan.rotation(facing);
		BoundingBox atZero = header.bounds(BlockPos.ZERO, rotation);
		BlockPos origin = new BlockPos(area.minX + x - atZero.minX(), floor, area.minZ + z - atZero.minZ());
		doors.add(origin);
		place(header, origin, rotation);
		return true;
	}

	private void place(StructureHeader header, BlockPos origin, Rotation rotation) {
		placed.add(StructureMap.Placed.of(header, origin, rotation, town.built()));
	}

	// Lamps

	private void placeLamps() {
		StructureHeader lamp = template.lamp().map(StructureLibrary::header).orElse(null);
		if (lamp == null) {
			return;
		}
		for (StructureMap.Placed structure : placed) {
			StructureData data = StructureLibrary.get(structure.id());
			if (data != null) {
				placers.add(new StructurePlacer(data, structure.origin(), structure.rotation()));
			}
		}
		int lampSize = Math.max(lamp.size().getX(), lamp.size().getZ());
		int offset = lampSize / 2;
		int step = LAMP_DISTANCE + lampSize;
		for (Block block : blocks) {
			Area area = block.area;
			int startX = block.xDirection == Direction.WEST ? area.maxX - offset : area.minX + offset;
			int startZ = block.zDirection == Direction.NORTH ? area.maxZ - offset : area.minZ + offset;
			for (Direction side : Direction.Plane.HORIZONTAL) {
				if (!block.borders[side.get2DDataValue()]) {
					continue;
				}
				boolean alongX = side.getAxis() == Direction.Axis.Z;
				int size = alongX ? area.width() : area.length();
				// Without the second part there could be two next to each other in a corner.
				int count = (size - lampSize) / step - (size % step == step - 1 ? 1 : 0);
				for (int i = 0; i <= count; i++) {
					int x = alongX ? startX + block.xDirection.getStepX() * step * i : side == Direction.WEST ? area.minX + offset : area.maxX - offset;
					int z = !alongX ? startZ + block.zDirection.getStepZ() * step * i : side == Direction.NORTH ? area.minZ + offset : area.maxZ - offset;
					placeLamp(lamp, x, z);
				}
			}
		}
	}

	private void placeLamp(StructureHeader lamp, int x, int z) {
		if (doors.stream().anyMatch(door -> door.getZ() == z && (door.getX() == x || door.getX() == x - 1))) {
			return;
		}
		Rotation rotation = StructurePlan.rotation(Direction.SOUTH);
		BlockPos origin = new BlockPos(x + lamp.size().getX() / 2 - lamp.offset().getX(), floor, z + lamp.size().getZ() / 2 - lamp.offset().getZ());
		BoundingBox bounds = lamp.bounds(origin, rotation);
		for (StructurePlacer placer : placers) {
			BoundingBox other = placer.bounds();
			if (!other.intersects(bounds)) {
				continue;
			}
			for (BlockPos pos : BlockPos.betweenClosed(bounds.minX(), floor, bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ())) {
				if (other.isInside(pos) && !placer.stateAt(pos).isAir()) {
					return;
				}
			}
		}
		place(lamp, origin, rotation);
		StructureData data = StructureLibrary.get(lamp.id());
		if (data != null) {
			placers.add(new StructurePlacer(data, origin, rotation));
		}
	}
}
