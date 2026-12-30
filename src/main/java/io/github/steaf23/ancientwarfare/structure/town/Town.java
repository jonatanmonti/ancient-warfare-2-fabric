package io.github.steaf23.ancientwarfare.structure.town;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * A town in the world.
 *
 * @param minX    first chunk
 * @param maxX    last chunk
 * @param surface height of the ground
 * @param built   it was made by a player, not by the world
 */
public record Town(Identifier id, int minX, int minZ, int maxX, int maxZ, int surface, boolean built) {
	public static final Codec<Town> CODEC = RecordCodecBuilder.create(i -> i.group(
			Identifier.CODEC.fieldOf("id").forGetter(Town::id),
			Codec.INT.fieldOf("min_x").forGetter(Town::minX),
			Codec.INT.fieldOf("min_z").forGetter(Town::minZ),
			Codec.INT.fieldOf("max_x").forGetter(Town::maxX),
			Codec.INT.fieldOf("max_z").forGetter(Town::maxZ),
			Codec.INT.fieldOf("surface").forGetter(Town::surface),
			Codec.BOOL.optionalFieldOf("built", false).forGetter(Town::built)
	).apply(i, Town::new));

	/** Half a chunk on every side is left for the slope around the town. */
	private static final int MARGIN = 8;
	private static final int MAX_SLOPE = 20;
	/** Nothing that belongs to a town is further away from its ground. */
	private static final int DEPTH = 64;
	private static final int HEIGHT = 160;

	/** All the land that is level, only the horizontal part means something. */
	public BoundingBox bounds() {
		return new BoundingBox(minX * 16 + MARGIN - 1, surface - DEPTH, minZ * 16 + MARGIN - 1, maxX * 16 + 14 - MARGIN, surface + HEIGHT, maxZ * 16 + 14 - MARGIN);
	}

	/** What the walls go around, with them. */
	public BoundingBox walls(TownTemplate template) {
		int exterior = template.layout().exterior() * 16;
		return bounds().inflatedBy(-exterior, 0, -exterior);
	}

	/** What is inside of the walls. */
	public BoundingBox inside(TownTemplate template) {
		return walls(template).inflatedBy(-template.walls().size(), 0, -template.walls().size());
	}

	/** How far around the town the land is changed. */
	public int slope() {
		BoundingBox bounds = bounds();
		return Math.clamp(Math.max(bounds.getXSpan(), bounds.getZSpan()) / 8, 1, MAX_SLOPE);
	}

	/** Everything that changes in the world. */
	public BoundingBox outer() {
		return bounds().inflatedBy(slope(), 0, slope());
	}

	public boolean contains(int x, int z) {
		return bounds().isInside(x, surface, z);
	}

	public int centerX() {
		return (minX * 16 + maxX * 16 + 15) / 2;
	}

	public int centerZ() {
		return (minZ * 16 + maxZ * 16 + 15) / 2;
	}

	public BlockPos center() {
		return new BlockPos(centerX(), surface, centerZ());
	}
}
