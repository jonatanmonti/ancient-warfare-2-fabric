package io.github.steaf23.ancientwarfare.structure.builder;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Which structure an item builds, with what the client has to know to show where it goes. */
public record StructurePlan(Identifier id, String name, Vec3i size, Vec3i offset) {
	public static final Codec<StructurePlan> CODEC = RecordCodecBuilder.create(i -> i.group(
			Identifier.CODEC.fieldOf("id").forGetter(StructurePlan::id),
			Codec.STRING.fieldOf("name").forGetter(StructurePlan::name),
			Vec3i.CODEC.fieldOf("size").forGetter(StructurePlan::size),
			Vec3i.CODEC.fieldOf("offset").forGetter(StructurePlan::offset)
	).apply(i, StructurePlan::new));

	/** Where something was marked and the direction in which the player looked. */
	public record Place(BlockPos pos, Direction facing) {
		public static final Codec<Place> CODEC = RecordCodecBuilder.create(i -> i.group(
				BlockPos.CODEC.fieldOf("pos").forGetter(Place::pos),
				Direction.CODEC.fieldOf("facing").forGetter(Place::facing)
		).apply(i, Place::new));

		public Rotation rotation() {
			return StructurePlan.rotation(facing);
		}
	}

	/** How far the block that builds got, see {@link StructureBuilderBlockEntity}. */
	public record Progress(int phase, int index) {
		public static final Codec<Progress> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("phase").forGetter(Progress::phase),
				Codec.INT.fieldOf("index").forGetter(Progress::index)
		).apply(i, Progress::new));
	}

	public static StructurePlan of(StructureHeader header) {
		return new StructurePlan(header.id(), header.name(), header.size(), header.offset());
	}

	/** The front of a structure faces the player that builds it. */
	public static Rotation rotation(Direction facing) {
		return switch (facing) {
			case EAST -> Rotation.CLOCKWISE_90;
			case SOUTH -> Rotation.CLOCKWISE_180;
			case WEST -> Rotation.COUNTERCLOCKWISE_90;
			default -> Rotation.NONE;
		};
	}

	/** Where the structure goes when the block that builds it stands right in front of it. */
	public BlockPos originInFrontOf(BlockPos builder, Direction facing) {
		return builder.relative(facing, size.getZ() - offset.getZ());
	}

	public BoundingBox bounds(BlockPos origin, Direction facing) {
		return new StructureHeader(id, name, size, offset, StructureRules.NONE).bounds(origin, rotation(facing));
	}
}
