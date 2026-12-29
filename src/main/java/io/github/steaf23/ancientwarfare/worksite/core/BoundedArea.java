package io.github.steaf23.ancientwarfare.worksite.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;

import java.util.HashSet;
import java.util.Set;

/**
 * The blocks that a worksite works on, both corners are part of the area.
 */
public record BoundedArea(BlockPos min, BlockPos max) {

	public static final Codec<BoundedArea> CODEC = RecordCodecBuilder.create(i -> i.group(
			BlockPos.CODEC.fieldOf("min").forGetter(BoundedArea::min),
			BlockPos.CODEC.fieldOf("max").forGetter(BoundedArea::max)
	).apply(i, BoundedArea::of));

	public static final StreamCodec<ByteBuf, BoundedArea> STREAM_CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, BoundedArea::min,
			BlockPos.STREAM_CODEC, BoundedArea::max,
			BoundedArea::of);

	public static BoundedArea of(BlockPos pos1, BlockPos pos2) {
		return new BoundedArea(BlockPos.min(pos1, pos2), BlockPos.max(pos1, pos2));
	}

	public BoundedArea withHeight(int minY, int maxY) {
		return new BoundedArea(min.atY(minY), max.atY(maxY));
	}

	public int xSize() {
		return max.getX() - min.getX() + 1;
	}

	public int zSize() {
		return max.getZ() - min.getZ() + 1;
	}

	/** Only looks at the horizontal position. */
	public boolean contains(BlockPos pos) {
		return pos.getX() >= min.getX() && pos.getX() <= max.getX() && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
	}

	public boolean isNextTo(BlockPos pos) {
		return !contains(pos) && new BoundedArea(min.offset(-1, 0, -1), max.offset(1, 0, 1)).contains(pos);
	}

	public Set<ChunkPos> chunks() {
		Set<ChunkPos> chunks = new HashSet<>();
		for (int x = SectionPos.blockToSectionCoord(min.getX()); x <= SectionPos.blockToSectionCoord(max.getX()); x++) {
			for (int z = SectionPos.blockToSectionCoord(min.getZ()); z <= SectionPos.blockToSectionCoord(max.getZ()); z++) {
				chunks.add(new ChunkPos(x, z));
			}
		}
		return chunks;
	}

	public AABB asBox() {
		return new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1);
	}
}
