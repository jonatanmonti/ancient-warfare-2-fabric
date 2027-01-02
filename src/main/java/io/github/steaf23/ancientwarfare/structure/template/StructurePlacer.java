package io.github.steaf23.ancientwarfare.structure.template;

import net.minecraft.core.QuartPos;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.chunk.ChunkAccess;
import io.github.steaf23.ancientwarfare.structure.level.BiomePainter;
import io.github.steaf23.ancientwarfare.structure.component.CapturedBlockInfo;
import io.github.steaf23.ancientwarfare.structure.block.factionbanner.FactionBannerBlockEntity;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.server.level.ServerLevel;
import java.util.LinkedHashMap;
import java.util.Map;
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
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.TagValueInput;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/** Puts the blocks and the entities of a structure in the world. */
public class StructurePlacer {
	private static final Logger LOGGER = LogUtils.getLogger();
	/** Structures were saved finished, so nothing in them has to react to what is placed next to it. */
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
	/** Without what a block does when it is placed. */
	private static final int AS_SAVED = FLAGS | Block.UPDATE_SKIP_ON_PLACE;

	private final StructureData data;
	private final StructureHeader header;
	private final BlockPos origin;
	private final Rotation rotation;
	private final BlockState[] states;
	private boolean adapted;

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

	/** Changes what it is made of to suit the place, for the structures that do that. */
	public void adapt(ServerLevelAccessor level) {
		if (!adapted && header.rules().land().adapts()) {
			// While the world is generated, the land can have been turned into another biome by now, or be in a chunk that isn't here yet.
			BiomeBlocks.swap(states, level instanceof ServerLevel ? level.getBiome(origin) : level.getUncachedNoiseBiome(QuartPos.fromBlock(origin.getX()), QuartPos.fromBlock(origin.getY()), QuartPos.fromBlock(origin.getZ())));
		}
		adapted = true;
	}

	/** Everything that is inside of the given box. */
	public void place(ServerLevelAccessor level, BoundingBox clip) {
		BoundingBox bounds = bounds();
		if (!bounds.intersects(clip)) {
			return;
		}
		adapt(level);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		Map<BlockPos, BlockState> rails = new LinkedHashMap<>();
		Map<BlockPos, BlockState> signals = new LinkedHashMap<>();
		int minY = Math.max(Math.max(bounds.minY(), clip.minY()), level.getMinY());
		int maxY = Math.min(Math.min(bounds.maxY(), clip.maxY()), level.getMaxY());
		for (int y = minY; y <= maxY; y++) {
			for (int z = Math.max(bounds.minZ(), clip.minZ()); z <= Math.min(bounds.maxZ(), clip.maxZ()); z++) {
				for (int x = Math.max(bounds.minX(), clip.minX()); x <= Math.min(bounds.maxX(), clip.maxX()); x++) {
					BlockState state = placeBlock(level, pos.set(x, y, z));
					if (state.getBlock() instanceof BaseRailBlock) {
						rails.put(pos.immutable(), state);
					}
					if (state.isSignalSource()) {
						signals.put(pos.immutable(), state);
					}
				}
			}
		}
		// Some break when something next to them changes while what they lie on is still missing.
		rails.forEach((rail, state) -> level.setBlock(rail, state, AS_SAVED));
		signals.forEach((source, state) -> wakeUp(level, source, state));
		header.rules().land().biome().ifPresent(biome -> paintLand(level, bounds, clip, biome));
		placeEntities(level, clip);
	}

	/** So that redstone starts to work, not all of it at once. */
	private static void wakeUp(ServerLevelAccessor level, BlockPos pos, BlockState state) {
		if (level instanceof ServerLevel server) {
			server.updateNeighborsAt(pos, state.getBlock());
			if (state.hasAnalogOutputSignal()) {
				server.updateNeighbourForOutputSignal(pos, state.getBlock());
			}
		}
		level.scheduleTick(pos, state.getBlock(), level.getRandom().nextInt(40));
	}

	private static void paintLand(ServerLevelAccessor level, BoundingBox bounds, BoundingBox clip, Identifier biome) {
		for (int chunkX = Math.max(bounds.minX(), clip.minX()) >> 4; chunkX <= Math.min(bounds.maxX(), clip.maxX()) >> 4; chunkX++) {
			for (int chunkZ = Math.max(bounds.minZ(), clip.minZ()) >> 4; chunkZ <= Math.min(bounds.maxZ(), clip.maxZ()) >> 4; chunkZ++) {
				ChunkAccess chunk = level.getChunk(chunkX, chunkZ);
				// What is water stays as it is.
				BiomePainter.paint(level, chunk, biome, (x, z) -> x >= bounds.minX() && x <= bounds.maxX() && z >= bounds.minZ() && z <= bounds.maxZ()
						&& chunk.getFluidState(new BlockPos(x, chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z)).isEmpty());
			}
		}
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

	/** Returns what the structure has there. */
	public BlockState placeBlock(ServerLevelAccessor level, BlockPos pos) {
		Vec3i local = toLocal(pos);
		int index = data.paletteIndex(local.getX(), local.getY(), local.getZ());
		BlockState state = plannedAt(local, pos.getY());
		if (state == null) {
			return level.getBlockState(pos);
		}
		BlockState current = level.getBlockState(pos);
		CompoundTag blockEntityData = data.palette().get(index).data();
		if (current == state && blockEntityData == null) {
			return state;
		}
		level.setBlock(pos, state, isAsSaved(state) || isStill(state, pos) ? AS_SAVED : FLAGS);
		if (blockEntityData != null) {
			loadBlockEntity(level, pos, blockEntityData);
		}
		return state;
	}

	/** Rails would bend towards each other. Pumpkins would look for a golem, also in chunks that aren't loaded, which crashes the game. */
	private static boolean isAsSaved(BlockState state) {
		return state.getBlock() instanceof BaseRailBlock || state.getBlock() instanceof CarvedPumpkinBlock;
	}

	/** What will be there, or null where the land stays as it is. */
	private @Nullable BlockState plannedAt(Vec3i local, int y) {
		int index = data.paletteIndex(local.getX(), local.getY(), local.getZ());
		if (index == 0) {
			StructureRules.Terrain terrain = header.rules().terrain();
			if ((terrain.type() == StructureRules.Type.WATER || terrain.type() == StructureRules.Type.ISLAND) && y < origin.getY()) {
				return Blocks.WATER.defaultBlockState();
			} else if (terrain.keepsTerrain()) {
				return null;
			}
		}
		return states[index];
	}

	/**
	 * If a liquid has nowhere to flow. The sea around an island has millions of these, and each of them would wait for
	 * its turn to find that out, which is more than the memory of the game can hold.
	 */
	private boolean isStill(BlockState state, BlockPos pos) {
		if (!(state.getBlock() instanceof LiquidBlock) || !state.getFluidState().isSource()) {
			return false;
		}
		BoundingBox bounds = bounds();
		for (Direction side : Direction.values()) {
			BlockPos next = pos.relative(side);
			if (side != Direction.UP && (!bounds.isInside(next) || plannedAt(toLocal(next), next.getY()) != state)) {
				return false;
			}
		}
		return true;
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
		level.setBlock(pos, states[index], liquid ? Block.UPDATE_ALL : isAsSaved(states[index]) ? AS_SAVED : FLAGS);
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
