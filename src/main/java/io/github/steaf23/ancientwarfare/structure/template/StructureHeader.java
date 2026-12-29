package io.github.steaf23.ancientwarfare.structure.template;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * What is known of a structure without reading its blocks.
 *
 * @param offset the block of the structure that goes where the builder clicks
 */
public record StructureHeader(Identifier id, String name, Vec3i size, Vec3i offset, StructureRules rules) {
	public static final Codec<StructureHeader> CODEC = RecordCodecBuilder.create(i -> i.group(
			Identifier.CODEC.fieldOf("id").forGetter(StructureHeader::id),
			Codec.STRING.fieldOf("name").forGetter(StructureHeader::name),
			Vec3i.CODEC.fieldOf("size").forGetter(StructureHeader::size),
			Vec3i.CODEC.fieldOf("offset").forGetter(StructureHeader::offset),
			StructureRules.CODEC.fieldOf("rules").forGetter(StructureHeader::rules)
	).apply(i, StructureHeader::new));

	/** The place in the world of a block of the structure, when it is built at the given position. */
	public BlockPos toWorld(BlockPos origin, Rotation rotation, int x, int y, int z) {
		int dx = x - offset.getX();
		int dy = y - offset.getY();
		int dz = z - offset.getZ();
		return switch (rotation) {
			case NONE -> origin.offset(dx, dy, dz);
			case CLOCKWISE_90 -> origin.offset(-dz, dy, dx);
			case CLOCKWISE_180 -> origin.offset(-dx, dy, -dz);
			case COUNTERCLOCKWISE_90 -> origin.offset(dz, dy, -dx);
		};
	}

	public BoundingBox bounds(BlockPos origin, Rotation rotation) {
		return BoundingBox.fromCorners(toWorld(origin, rotation, 0, 0, 0), toWorld(origin, rotation, size.getX() - 1, size.getY() - 1, size.getZ() - 1));
	}
}
