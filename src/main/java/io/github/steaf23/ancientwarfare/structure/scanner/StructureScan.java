package io.github.steaf23.ancientwarfare.structure.scanner;

import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.structure.entity.SeatEntity;
import io.github.steaf23.ancientwarfare.structure.component.CapturedBlockInfo;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePlan;
import io.github.steaf23.ancientwarfare.structure.template.StructureData;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads the blocks of the world into a structure, turned as if whoever scans it looked north. */
public final class StructureScan {

	private StructureScan() {
	}

	public static StructureData scan(ServerLevel level, BoundingBox box, StructurePlan.Place front, Identifier id, String name, StructureRules rules) {
		Rotation rotation = front.rotation();
		Rotation back = switch (rotation) {
			case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
			case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
			default -> rotation;
		};
		BlockPos origin = front.pos();
		BoundingBox local = BoundingBox.fromCorners(
				new BlockPos(box.minX(), box.minY(), box.minZ()).subtract(origin).rotate(back),
				new BlockPos(box.maxX(), box.maxY(), box.maxZ()).subtract(origin).rotate(back));
		Vec3i size = new Vec3i(local.getXSpan(), local.getYSpan(), local.getZSpan());
		Vec3i offset = new Vec3i(-local.minX(), -local.minY(), -local.minZ());
		StructureHeader header = new StructureHeader(id, name, size, offset, rules);

		List<StructureData.Entry> palette = new ArrayList<>(List.of(StructureData.Entry.AIR));
		Map<StructureData.Entry, Integer> known = new HashMap<>(Map.of(StructureData.Entry.AIR, 0));
		int[] blocks = new int[size.getX() * size.getY() * size.getZ()];
		int cell = 0;
		for (int y = 0; y < size.getY(); y++) {
			for (int z = 0; z < size.getZ(); z++) {
				for (int x = 0; x < size.getX(); x++) {
					StructureData.Entry entry = readBlock(level, header.toWorld(origin, rotation, x, y, z), back);
					Integer index = known.get(entry);
					if (index == null) {
						index = palette.size();
						palette.add(entry);
						known.put(entry, index);
					}
					blocks[cell++] = index;
				}
			}
		}
		return new StructureData(header, palette, blocks, readEntities(level, box, origin, back, offset));
	}

	private static StructureData.Entry readBlock(ServerLevel level, BlockPos pos, Rotation back) {
		BlockState state = level.getBlockState(pos);
		// The gate brings its own.
		if (state.isAir() || state.is(AWBlocks.GATE_PROXY)) {
			return StructureData.Entry.AIR;
		}
		BlockEntity blockEntity = level.getBlockEntity(pos);
		CompoundTag data = blockEntity == null ? null : blockEntity.saveWithFullMetadata(level.registryAccess());
		if (data != null) {
			// Who claimed a flag has nothing to do with the next one.
			List.of("owner", "x", "y", "z").forEach(data::remove);
			CapturedBlockInfo hidden = data.read("block_capture", CapturedBlockInfo.CODEC).orElse(null);
			if (hidden != null) {
				data.store("block_capture", CapturedBlockInfo.CODEC, new CapturedBlockInfo(hidden.state().rotate(back), hidden.capturedBlockEntityData()));
			}
		}
		return new StructureData.Entry(state.rotate(back), data);
	}

	private static List<StructureData.PlacedEntity> readEntities(ServerLevel level, BoundingBox box, BlockPos origin, Rotation back, Vec3i offset) {
		List<StructureData.PlacedEntity> entities = new ArrayList<>();
		for (Entity entity : level.getEntitiesOfClass(Entity.class, AABB.of(box), StructureScan::isKept)) {
			TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
			if (!entity.saveAsPassenger(output)) {
				continue;
			}
			CompoundTag tag = output.buildResult();
			tag.remove("UUID");
			tag.remove("Pos");
			for (String key : new String[]{"block_pos", "pos1", "pos2"}) {
				tag.read(key, BlockPos.CODEC).ifPresent(pos -> tag.store(key, BlockPos.CODEC, pos.subtract(origin).rotate(back).offset(offset)));
			}
			tag.read("facing", Direction.LEGACY_ID_CODEC_2D).ifPresent(facing -> tag.store("facing", Direction.LEGACY_ID_CODEC_2D, back.rotate(facing)));
			tag.read("Facing", Direction.LEGACY_ID_CODEC).ifPresent(facing -> tag.store("Facing", Direction.LEGACY_ID_CODEC, back.rotate(facing)));
			tag.read("gate_facing", Direction.CODEC).ifPresent(facing -> tag.store("gate_facing", Direction.CODEC, back.rotate(facing)));
			ListTag turned = new ListTag();
			turned.add(FloatTag.valueOf(entity.getYRot() + back.ordinal() * 90));
			turned.add(FloatTag.valueOf(entity.getXRot()));
			tag.put("Rotation", turned);

			double dx = entity.getX() - origin.getX() - 0.5;
			double dz = entity.getZ() - origin.getZ() - 0.5;
			double x = switch (back) {
				case NONE -> dx;
				case CLOCKWISE_90 -> -dz;
				case CLOCKWISE_180 -> -dx;
				case COUNTERCLOCKWISE_90 -> dz;
			};
			double z = switch (back) {
				case NONE -> dz;
				case CLOCKWISE_90 -> dx;
				case CLOCKWISE_180 -> -dz;
				case COUNTERCLOCKWISE_90 -> -dx;
			};
			entities.add(new StructureData.PlacedEntity(x + offset.getX() + 0.5, entity.getY() - origin.getY() + offset.getY(), z + offset.getZ() + 0.5, tag));
		}
		return entities;
	}

	private static boolean isKept(Entity entity) {
		return entity.isAlive() && !entity.isPassenger() && !(entity instanceof Player || entity instanceof ItemEntity || entity instanceof Projectile || entity instanceof SeatEntity);
	}
}
