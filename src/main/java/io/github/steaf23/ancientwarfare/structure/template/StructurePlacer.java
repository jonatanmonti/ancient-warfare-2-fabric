package io.github.steaf23.ancientwarfare.structure.template;

import io.github.steaf23.ancientwarfare.structure.component.CapturedBlockInfo;
import io.github.steaf23.ancientwarfare.structure.block.factionbanner.FactionBannerBlockEntity;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.server.level.ServerLevel;
import java.util.function.Predicate;
import com.mojang.logging.LogUtils;
import io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.TagValueInput;
import org.slf4j.Logger;

/** Puts the blocks and the entities of a structure in the world. */
public class StructurePlacer {
	private static final Logger LOGGER = LogUtils.getLogger();
	/** Structures were saved finished, so nothing in them has to react to what is placed next to it. */
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

	private final StructureData data;
	private final StructureHeader header;
	private final BlockPos origin;
	private final Rotation rotation;
	private final BlockState[] states;

	public StructurePlacer(StructureData data, BlockPos origin, Rotation rotation) {
		this.data = data;
		this.header = data.header();
		this.origin = origin;
		this.rotation = rotation;
		this.states = new BlockState[data.palette().size()];
		for (int i = 0; i < states.length; i++) {
			states[i] = data.palette().get(i).state().rotate(rotation);
		}
	}

	public BoundingBox bounds() {
		return header.bounds(origin, rotation);
	}

	/** Everything that is inside of the given box. */
	public void place(ServerLevelAccessor level, BoundingBox clip) {
		BoundingBox bounds = bounds();
		if (!bounds.intersects(clip)) {
			return;
		}
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int minY = Math.max(Math.max(bounds.minY(), clip.minY()), level.getMinY());
		int maxY = Math.min(Math.min(bounds.maxY(), clip.maxY()), level.getMaxY());
		for (int y = minY; y <= maxY; y++) {
			for (int z = Math.max(bounds.minZ(), clip.minZ()); z <= Math.min(bounds.maxZ(), clip.maxZ()); z++) {
				for (int x = Math.max(bounds.minX(), clip.minX()); x <= Math.min(bounds.maxX(), clip.maxX()); x++) {
					placeBlock(level, pos.set(x, y, z));
				}
			}
		}
		placeEntities(level, clip);
	}

	/** The place inside of the structure of a block in the world. */
	private Vec3i toLocal(BlockPos pos) {
		int dx = pos.getX() - origin.getX();
		int dz = pos.getZ() - origin.getZ();
		int x = switch (rotation) {
			case NONE -> dx;
			case CLOCKWISE_90 -> dz;
			case CLOCKWISE_180 -> -dx;
			case COUNTERCLOCKWISE_90 -> -dz;
		};
		int z = switch (rotation) {
			case NONE -> dz;
			case CLOCKWISE_90 -> -dx;
			case CLOCKWISE_180 -> -dz;
			case COUNTERCLOCKWISE_90 -> dx;
		};
		return new Vec3i(x + header.offset().getX(), pos.getY() - origin.getY() + header.offset().getY(), z + header.offset().getZ());
	}

	/** What the structure has at a position of the world, which has to be inside of it. */
	public BlockState stateAt(BlockPos pos) {
		Vec3i local = toLocal(pos);
		return states[data.paletteIndex(local.getX(), local.getY(), local.getZ())];
	}

	public void placeBlock(ServerLevelAccessor level, BlockPos pos) {
		Vec3i local = toLocal(pos);
		int index = data.paletteIndex(local.getX(), local.getY(), local.getZ());
		StructureRules.Terrain terrain = header.rules().terrain();
		BlockState state = states[index];
		if (index == 0) {
			boolean inWater = (terrain.type() == StructureRules.Type.WATER || terrain.type() == StructureRules.Type.ISLAND) && pos.getY() < origin.getY();
			if (inWater) {
				state = Blocks.WATER.defaultBlockState();
			} else if (terrain.keepsTerrain()) {
				return;
			}
		}
		BlockState current = level.getBlockState(pos);
		CompoundTag blockEntityData = data.palette().get(index).data();
		if (current == state && blockEntityData == null) {
			return;
		}
		level.setBlock(pos, state, FLAGS);
		if (blockEntityData != null) {
			loadBlockEntity(level, pos, blockEntityData);
		}
	}

	private void loadBlockEntity(ServerLevelAccessor level, BlockPos pos, CompoundTag blockEntityData) {
		BlockEntity blockEntity = level.getBlockEntity(pos);
		if (blockEntity == null) {
			return;
		}
		CompoundTag tag = blockEntityData;
		CapturedBlockInfo hidden = rotation == Rotation.NONE ? null : tag.read("block_capture", CapturedBlockInfo.CODEC).orElse(null);
		if (hidden != null) {
			tag = tag.copy();
			tag.store("block_capture", CapturedBlockInfo.CODEC, new CapturedBlockInfo(hidden.state().rotate(rotation), hidden.capturedBlockEntityData()));
		}
		blockEntity.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
	}

	/** Without anything that a player shouldn't get for the price of the block, like what is in a chest. */
	public void placeBlockForPlayer(ServerLevel level, BlockPos pos) {
		Vec3i local = toLocal(pos);
		int index = data.paletteIndex(local.getX(), local.getY(), local.getZ());
		boolean liquid = states[index].getBlock() instanceof LiquidBlock;
		level.setBlock(pos, states[index], liquid ? Block.UPDATE_ALL : FLAGS);
		CompoundTag blockEntityData = data.palette().get(index).data();
		if (blockEntityData != null && (level.getBlockEntity(pos) instanceof SignBlockEntity || level.getBlockEntity(pos) instanceof BannerBlockEntity
				|| level.getBlockEntity(pos) instanceof SkullBlockEntity || level.getBlockEntity(pos) instanceof FactionBannerBlockEntity)) {
			loadBlockEntity(level, pos, blockEntityData);
		}
	}

	/** The only entities that players get when they build something themselves. */
	public void placeGates(ServerLevel level) {
		placeEntities(level, bounds(), type -> type == AWEntities.GATE);
	}

	public void placeEntities(ServerLevelAccessor level, BoundingBox clip) {
		placeEntities(level, clip, _ -> true);
	}

	private void placeEntities(ServerLevelAccessor level, BoundingBox clip, Predicate<EntityType<?>> filter) {
		for (StructureData.PlacedEntity entity : data.entities()) {
			double dx = entity.x() - header.offset().getX() - 0.5;
			double dz = entity.z() - header.offset().getZ() - 0.5;
			double x = origin.getX() + 0.5 + switch (rotation) {
				case NONE -> dx;
				case CLOCKWISE_90 -> -dz;
				case CLOCKWISE_180 -> -dx;
				case COUNTERCLOCKWISE_90 -> dz;
			};
			double z = origin.getZ() + 0.5 + switch (rotation) {
				case NONE -> dz;
				case CLOCKWISE_90 -> dx;
				case CLOCKWISE_180 -> -dz;
				case COUNTERCLOCKWISE_90 -> -dx;
			};
			double y = origin.getY() + entity.y() - header.offset().getY();
			if (clip.isInside(BlockPos.containing(x, y, z)) && filter.test(entity.data().read("id", EntityType.CODEC).orElse(null))) {
				placeEntity(level, entity.data().copy(), x, y, z);
			}
		}
	}

	private void placeEntity(ServerLevelAccessor level, CompoundTag tag, double x, double y, double z) {
		EntityType<?> type = tag.read("id", EntityType.CODEC).orElse(null);
		if (type == null || type == AWEntities.FACTION_NPC && AWResources.npc(Identifier.tryParse(tag.getStringOr("npc_data", ""))) == null) {
			return;
		}
		for (String key : new String[]{"block_pos", "pos1", "pos2"}) {
			tag.read(key, BlockPos.CODEC).ifPresent(pos -> tag.store(key, BlockPos.CODEC, header.toWorld(origin, rotation, pos.getX(), pos.getY(), pos.getZ())));
		}
		tag.read("facing", Direction.LEGACY_ID_CODEC_2D).ifPresent(facing -> tag.store("facing", Direction.LEGACY_ID_CODEC_2D, rotation.rotate(facing)));
		tag.read("Facing", Direction.LEGACY_ID_CODEC).ifPresent(facing -> tag.store("Facing", Direction.LEGACY_ID_CODEC, rotation.rotate(facing)));
		tag.read("gate_facing", Direction.CODEC).ifPresent(facing -> tag.store("gate_facing", Direction.CODEC, rotation.rotate(facing)));
		float yaw = tag.getListOrEmpty("Rotation").getFloatOr(0, 0) + rotation.ordinal() * 90;
		ListTag turned = new ListTag();
		turned.add(FloatTag.valueOf(yaw));
		turned.add(FloatTag.valueOf(0));
		tag.put("Rotation", turned);
		// What hangs on a wall doesn't accept a wall that is far away from where it is.
		ListTag position = new ListTag();
		position.add(DoubleTag.valueOf(x));
		position.add(DoubleTag.valueOf(y));
		position.add(DoubleTag.valueOf(z));
		tag.put("Pos", position);
		try {
			Entity entity = EntityType.loadEntityRecursive(type, tag, level.getLevel(), EntitySpawnReason.STRUCTURE, loaded -> {
				loaded.snapTo(x, y, z, yaw, 0);
				loaded.setYHeadRot(yaw);
				loaded.setYBodyRot(yaw);
				return loaded;
			});
			if (entity != null) {
				level.addFreshEntityWithPassengers(entity);
			}
		} catch (RuntimeException e) {
			LOGGER.error("Could not place {} of structure {}", tag.getStringOr("id", ""), header.id(), e);
		}
	}
}
