package io.github.steaf23.ancientwarfare.client.datagen.structure;

import net.minecraft.util.Mth;
import io.github.steaf23.ancientwarfare.structure.block.decor.BenchBlock;
import io.github.steaf23.ancientwarfare.structure.block.decor.DecorBlock;
import io.github.steaf23.ancientwarfare.structure.block.decor.TableBlock;
import io.github.steaf23.ancientwarfare.structure.template.StructureData;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureRules;
import io.github.steaf23.ancientwarfare.structure.template.legacy.LegacyBiomes;
import io.github.steaf23.ancientwarfare.structure.template.legacy.LegacyBlocks;
import io.github.steaf23.ancientwarfare.structure.template.legacy.LegacyMobs;
import io.github.steaf23.ancientwarfare.structure.template.legacy.ParsedStructure;
import io.github.steaf23.ancientwarfare.structure.template.legacy.StructureValidator;
import io.github.steaf23.ancientwarfare.structure.template.legacy.TemplateRuleEntityBase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.ChorusPlantBlock;
import net.minecraft.world.level.block.SnowyBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Turns a structure of the original mod into the format that this one reads. */
public class LegacyConverter {
	private final HolderLookup.Provider registries;
	private final LegacyBlocks blocks;
	public final Map<String, Integer> missingEntities = new TreeMap<>();

	public LegacyConverter(HolderLookup.Provider registries) {
		this.registries = registries;
		this.blocks = new LegacyBlocks(registries);
	}

	public Map<String, Integer> missingBlocks() {
		return blocks.missing;
	}

	public StructureData convert(Identifier id, ParsedStructure structure) {
		Cells cells = new Cells(structure.size);
		Map<Integer, StructureData.Entry> rules = new HashMap<>();
		structure.getBlockRules().forEach((number, rule) -> rules.put(number, blocks.convert(rule)));
		short[] old = structure.getTemplateData();
		for (int i = 0; i < cells.entries.length; i++) {
			cells.entries[i] = i < old.length ? rules.getOrDefault((int) old[i], StructureData.Entry.AIR) : StructureData.Entry.AIR;
		}

		cells.forEach((pos, entry) -> {
			if (entry.state().getBlock() instanceof DecorBlock decor) {
				placeParts(cells, pos, entry.state(), decor);
			}
		});
		cells.forEach((pos, entry) -> cells.setState(pos, joinHalves(cells, pos, entry.state())));
		cells.forEach((pos, entry) -> cells.setState(pos, joinChests(cells, pos, entry.state())));
		LevelAccessor level = cells.asLevel();
		Map<BlockPos, BlockState> connected = new HashMap<>();
		// Walls look at the shape of what is around them, so they go last.
		cells.forEach((pos, entry) -> {
			if (connects(entry.state().getBlock())) {
				BlockState state = Block.updateFromNeighbourShapes(entry.state(), level, pos);
				if (!state.isAir()) {
					cells.setState(pos, state);
				}
			}
		});
		cells.forEach((pos, entry) -> {
			if (entry.state().getBlock() instanceof WallBlock) {
				BlockState state = Block.updateFromNeighbourShapes(entry.state(), level, pos);
				if (!state.isAir()) {
					connected.put(pos.immutable(), state);
				}
			}
		});
		connected.forEach(cells::setState);

		List<StructureData.PlacedEntity> entities = new ArrayList<>();
		for (TemplateRuleEntityBase rule : structure.getEntityRules().values()) {
			StructureData.PlacedEntity entity = convertEntity(cells, rule);
			if (entity != null) {
				entities.add(entity);
			}
		}

		StructureHeader header = new StructureHeader(id, structure.name, structure.size, structure.offset, rules(structure.getValidationSettings()));
		Map<StructureData.Entry, Integer> palette = new LinkedHashMap<>();
		palette.put(StructureData.Entry.AIR, 0);
		int[] indices = new int[cells.entries.length];
		for (int i = 0; i < indices.length; i++) {
			StructureData.Entry entry = cells.entries[i];
			indices[i] = entry.state().isAir() ? 0 : palette.computeIfAbsent(entry, ignored -> palette.size());
		}
		return new StructureData(header, List.copyOf(palette.keySet()), indices, entities);
	}

	private static boolean connects(Block block) {
		return block instanceof StairBlock || block instanceof CrossCollisionBlock || block instanceof TableBlock || block instanceof BenchBlock
				|| block instanceof RedstoneWireBlock || block instanceof FenceGateBlock || block instanceof SnowyBlock || block instanceof ChorusPlantBlock;
	}

	/** The rest of the parts of a block that takes up more than one. */
	private static void placeParts(Cells cells, BlockPos pos, BlockState state, DecorBlock block) {
		if (block.part(state) != 0) {
			return;
		}
		for (int part = 1; part < block.spec().size(); part++) {
			BlockPos partPos = block.spec().partPos(pos, state.getValue(DecorBlock.FACING), part);
			if (cells.contains(partPos)) {
				cells.set(partPos, new StructureData.Entry(block.withPart(state, part), null));
			}
		}
	}

	/** Each half of a door or a plant used to know only a part of how it looks. */
	private static BlockState joinHalves(Cells cells, BlockPos pos, BlockState state) {
		if (state.getBlock() instanceof LeavesBlock) {
			return state.setValue(LeavesBlock.PERSISTENT, true);
		}
		if (state.getBlock() instanceof DoorBlock) {
			boolean lower = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
			BlockState other = cells.get(lower ? pos.above() : pos.below()).state();
			if (!other.is(state.getBlock()) || other.getValue(DoorBlock.HALF) == state.getValue(DoorBlock.HALF)) {
				return state;
			}
			return lower ? state.setValue(DoorBlock.HINGE, other.getValue(DoorBlock.HINGE)).setValue(DoorBlock.POWERED, other.getValue(DoorBlock.POWERED))
					: state.setValue(DoorBlock.FACING, other.getValue(DoorBlock.FACING)).setValue(DoorBlock.OPEN, other.getValue(DoorBlock.OPEN));
		}
		if (state.getBlock() instanceof VineBlock) {
			// They used to hang from the block above without saying so.
			BlockState above = cells.get(pos.above()).state();
			return state.setValue(VineBlock.UP, above.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.DOWN));
		}
		if (state.getBlock() instanceof DoublePlantBlock && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
			BlockState below = cells.get(pos.below()).state();
			if (below.getBlock() instanceof DoublePlantBlock) {
				return below.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER);
			}
		}
		return state;
	}

	private static BlockState joinChests(Cells cells, BlockPos pos, BlockState state) {
		if (!(state.getBlock() instanceof ChestBlock) || state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
			return state;
		}
		Direction facing = state.getValue(ChestBlock.FACING);
		for (ChestType type : List.of(ChestType.LEFT, ChestType.RIGHT)) {
			BlockPos otherPos = pos.relative(type == ChestType.LEFT ? facing.getClockWise() : facing.getCounterClockWise());
			BlockState other = cells.get(otherPos).state();
			if (other.is(state.getBlock()) && other.getValue(ChestBlock.FACING) == facing && other.getValue(ChestBlock.TYPE) == ChestType.SINGLE) {
				cells.setState(otherPos, other.setValue(ChestBlock.TYPE, type.getOpposite()));
				return state.setValue(ChestBlock.TYPE, type);
			}
		}
		return state;
	}

	private StructureData.PlacedEntity convertEntity(Cells cells, TemplateRuleEntityBase rule) {
		CompoundTag tag = rule.tag;
		BlockPos pos = readPosition(tag.getLongOr("position", 0));
		if (tag.contains("gateType")) {
			CompoundTag gate = new CompoundTag();
			BlockPos first = pos.offset(readCorner(tag.getCompoundOrEmpty("pos1")));
			BlockPos second = pos.offset(readCorner(tag.getCompoundOrEmpty("pos2")));
			for (BlockPos inside : BlockPos.betweenClosed(first, second)) {
				if (cells.contains(inside)) {
					cells.set(inside, StructureData.Entry.AIR);
				}
			}
			gate.putString("id", "ancientwarfare:gate");
			gate.putString("gate_type", tag.getStringOr("gateType", "").replace("gate.", "").replaceAll("([A-Z])", "_$1").toLowerCase(java.util.Locale.ROOT));
			gate.store("gate_facing", Direction.CODEC, Direction.from3DDataValue(tag.getIntOr("orientation", 2)));
			gate.store("pos1", BlockPos.CODEC, first);
			gate.store("pos2", BlockPos.CODEC, second);
			return new StructureData.PlacedEntity(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, gate);
		}

		String mob = tag.getStringOr("mobID", "");
		CompoundTag old = tag.getCompoundOrEmpty("entityData");
		CompoundTag data;
		if (mob.equals("minecraft:painting") || mob.endsWith("item_frame")) {
			data = LegacyMobs.convertHanging(registries, mob, old);
			BlockPos hanging = pos.offset(readPosition(tag.getLongOr("hangingOffset", 0)));
			Direction facing = Direction.from2DDataValue(tag.getIntOr("direction", 0));
			data.store("block_pos", BlockPos.CODEC, hanging);
			if (mob.equals("minecraft:painting")) {
				data.store("facing", Direction.LEGACY_ID_CODEC_2D, facing);
			} else {
				// Other mods could also put them on floors and ceilings.
				int real = old.getIntOr("RealFacing", facing.get3DDataValue());
				data.store("Facing", Direction.LEGACY_ID_CODEC, real < 2 ? Direction.from3DDataValue(real) : facing);
			}
			return new StructureData.PlacedEntity(hanging.getX() + 0.5, hanging.getY() + 0.5, hanging.getZ() + 0.5, data);
		}
		data = LegacyMobs.convert(registries, mob, old);
		if (data == null) {
			missingEntities.merge(mob, 1, Integer::sum);
			return null;
		}
		float yaw = tag.getFloatOr("rotation", 0);
		if (mob.equals(LegacyMobs.VEHICLE)) {
			// These turned the other way around, and the turret did not turn along.
			data.putFloat("turret_rotation", Mth.wrapDegrees(yaw - tag.getFloatOr("turretRotation", yaw)));
			yaw = Mth.wrapDegrees(180 - yaw);
		}
		ListTag rotation = new ListTag();
		rotation.add(FloatTag.valueOf(yaw));
		rotation.add(FloatTag.valueOf(0));
		data.put("Rotation", rotation);
		return new StructureData.PlacedEntity(pos.getX() + tag.getFloatOr("xOffset", 0.5f), pos.getY() + tag.getFloatOr("yOffset", 0), pos.getZ() + tag.getFloatOr("zOffset", 0.5f), data);
	}

	private static Vec3i readCorner(CompoundTag tag) {
		return new Vec3i(tag.getIntOr("x", 0), tag.getIntOr("y", 0), tag.getIntOr("z", 0));
	}

	/** Positions had their coordinates in another order. */
	private static BlockPos readPosition(long packed) {
		return new BlockPos((int) (packed >> 38), (int) (packed << 26 >> 52), (int) (packed << 38 >> 38));
	}

	private static StructureRules rules(StructureValidator old) {
		Set<Identifier> biomes = new LinkedHashSet<>();
		old.getList("biomeList").forEach(name -> biomes.addAll(LegacyBiomes.convert(name)));
		List<Identifier> dimensions = new ArrayList<>();
		for (String dimension : old.getList("dimensionList")) {
			switch (dimension.trim()) {
				case "0" -> dimensions.add(Identifier.withDefaultNamespace("overworld"));
				case "-1" -> dimensions.add(Identifier.withDefaultNamespace("the_nether"));
				case "1" -> dimensions.add(Identifier.withDefaultNamespace("the_end"));
				default -> {
				}
			}
		}
		boolean dimensionWhitelist = old.getBoolean("dimensionWhiteList", false);
		if (dimensionWhitelist && dimensions.isEmpty()) {
			dimensions.add(Identifier.withDefaultNamespace("overworld"));
		}
		String territory = old.get("territoryName", StructureRules.GENERIC_TERRITORY);
		if (territory.contains(",")) {
			territory = territory.substring(0, territory.indexOf(','));
		}
		return new StructureRules(
				new StructureRules.Selection(old.getBoolean("worldGenEnabled", false), old.getBoolean("survival", false), old.getBoolean("unique", false),
						old.getInt("selectionWeight", 1), old.getInt("clusterValue", 1), old.getInt("minDuplicateDistance", 0), territory),
				new StructureRules.Location(old.getBoolean("biomeWhiteList", false), List.copyOf(biomes), dimensionWhitelist, dimensions),
				new StructureRules.Terrain(StructureRules.Type.byName(old.get("type", "ground")), old.getInt("leveling", 0), old.getInt("fill", 0), old.getInt("border", 0),
						old.getBoolean("preserveBlocks", false), old.getInt("minGenerationHeight", 0), old.getInt("maxGenerationHeight", 255),
						old.getInt("minWaterDepth", 0), old.getInt("maxWaterDepth", 255)),
				new StructureRules.Land(old.getBoolean("preventNaturalHostileSpawns", false), old.getBoolean("blockSwap", false),
						LegacyBiomes.convert(old.get("biomeReplacement", "").replace("minecraft:minecraft:", "minecraft:")).stream().findFirst()));
	}

	/** The blocks of a structure while it is being converted. */
	private static class Cells {
		private final Vec3i size;
		private final StructureData.Entry[] entries;

		private Cells(Vec3i size) {
			this.size = size;
			this.entries = new StructureData.Entry[size.getX() * size.getY() * size.getZ()];
		}

		private boolean contains(BlockPos pos) {
			return pos.getX() >= 0 && pos.getY() >= 0 && pos.getZ() >= 0 && pos.getX() < size.getX() && pos.getY() < size.getY() && pos.getZ() < size.getZ();
		}

		private StructureData.Entry get(BlockPos pos) {
			return contains(pos) ? entries[ParsedStructure.getIndex(pos, size)] : StructureData.Entry.AIR;
		}

		private void set(BlockPos pos, StructureData.Entry entry) {
			entries[ParsedStructure.getIndex(pos, size)] = entry;
		}

		private void setState(BlockPos pos, BlockState state) {
			StructureData.Entry entry = get(pos);
			if (entry.state() != state) {
				set(pos, new StructureData.Entry(state, entry.data()));
			}
		}

		private void forEach(java.util.function.BiConsumer<BlockPos, StructureData.Entry> action) {
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			for (int y = 0; y < size.getY(); y++) {
				for (int z = 0; z < size.getZ(); z++) {
					for (int x = 0; x < size.getX(); x++) {
						pos.set(x, y, z);
						action.accept(pos, get(pos));
					}
				}
			}
		}

		/** Enough of a world for blocks to connect to each other. */
		private LevelAccessor asLevel() {
			RandomSource random = RandomSource.create(0);
			return (LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[]{LevelAccessor.class}, (proxy, method, args) -> switch (method.getName()) {
				case "getBlockState" -> get((BlockPos) args[0]).state();
				case "getFluidState" -> get((BlockPos) args[0]).state().getFluidState();
				case "getRandom" -> random;
				case "getHeight" -> args == null ? 4096 : 0;
				case "scheduleTick" -> null;
				default -> {
					if (method.isDefault()) {
						yield InvocationHandler.invokeDefault(proxy, method, args);
					}
					Class<?> type = method.getReturnType();
					yield type == boolean.class ? (Object) false : type == int.class ? (Object) 0 : type == long.class ? (Object) 0L : type == float.class ? (Object) 0f : null;
				}
			});
		}
	}
}
