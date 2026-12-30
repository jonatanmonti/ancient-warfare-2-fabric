package io.github.steaf23.ancientwarfare.structure.block.decor;

import io.github.steaf23.ancientwarfare.core.registry.AWSounds;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static net.minecraft.world.level.block.Block.box;

/** The decoration of the structures. */
public class AWDecorBlocks {
	public static final List<String> WOODS = List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak");

	public static final Map<String, Block> CHAIRS = registerWoods("chair", DecorBlock.of(DecorSpec.of(Shapes.or(box(1, 0, 1, 15, 11, 15), box(1, 11, 13, 15, 16, 15)))
			.above(box(1, 0, 13, 15, 9, 15)).seat(0.47)));
	public static final Map<String, Block> STOOLS = registerWoods("stool", StoolBlock::new);
	public static final Map<String, Block> TABLES = registerWoods("table", TableBlock::new);
	public static final Map<String, Block> BENCHES = registerWoods("bench", BenchBlock::new);

	public static final Block TRIBAL_CHAIR = decor("tribal_chair", wood(), DecorSpec.of(Shapes.or(box(0, 0, 1, 16, 9, 15), box(0, 9, 13, 16, 16, 15), box(0, 9, 1, 2, 14, 13), box(14, 9, 1, 16, 14, 13)))
			.above(box(0, 0, 13, 16, 9, 15)).seat(0.5));
	public static final Block TRIBAL_STOOL = decor("tribal_stool", wood(), DecorSpec.of(0, 0, 1, 16, 10, 15).seat(0.5));
	public static final Block SCISSOR_SEAT = decor("scissor_seat", wood(), DecorSpec.of(Shapes.or(box(3, 0, 3, 13, 8, 12), box(1.5, 11, 12.5, 14.5, 15.5, 13.5), box(2, 8, 2, 3, 11, 13), box(13, 8, 2, 14, 11, 13))).seat(0.5));
	public static final Block WOODEN_THRONE = decor("wooden_throne", wood(), DecorSpec.of(Shapes.or(box(0, 0, 1, 16, 9, 16), box(0, 9, 13, 16, 16, 16)))
			.above(box(0, 0, 13, 16, 16, 16)).seat(0.5));
	public static final Block GOLDEN_THRONE = decor("golden_throne", gold(), DecorSpec.of(Shapes.or(box(0, 0, 1, 16, 9, 15), box(0, 9, 13, 16, 16, 15)))
			.above(box(0, 0, 13, 16, 16, 15)).seat(0.5));
	public static final Block GOLDEN_IDOL = decor("golden_idol", gold(), DecorSpec.full().above(box(0, 0, 0, 16, 12, 16)));

	public static final Block ALTAR_LECTERN = decor("altar_lectern", wood(), DecorSpec.of(0, 0, 2, 16, 5, 15));
	public static final Block ALTAR_SUN = decor("altar_sun", gold(), DecorSpec.of(3, 0, 5, 13, 14, 11));
	public static final Map<DyeColor, Block> ALTAR_CANDLES = registerDyes("altar_candle", properties -> new ShapedBlock(properties, box(6, 0, 6, 10, 10, 10)),
			() -> BlockBehaviour.Properties.of().strength(0.4f).sound(BlockSoundSets.CANDLE).noOcclusion().lightLevel(_ -> 12));
	public static final Map<DyeColor, Block> ALTAR_LONG_CLOTHS = registerDyes("altar_long_cloth", properties -> new ShapedBlock(properties, Shapes.block()), AWDecorBlocks::wood);
	public static final Map<DyeColor, Block> ALTAR_SHORT_CLOTHS = registerDyes("altar_short_cloth", properties -> new ShapedBlock(properties, Shapes.block()), AWDecorBlocks::wood);

	public static final Block LOOT_BASKET = decor("loot_basket", wood().sound(BlockSoundSets.GRASS), DecorSpec.of(0, 0, 1, 16, 12, 15).loot(DecorSpec.Loot.USE));
	public static final Block URN = AWBlocks.register("urn", UrnBlock::new, BlockBehaviour.Properties.of().strength(0.4f).noOcclusion().sound(AWSounds.URN), true);
	public static final List<Block> GRAVESTONES = IntStream.rangeClosed(1, 8).mapToObj(i -> decor("gravestone_" + i, stone().strength(4),
			DecorSpec.of(0, 0, 6, 16, 16, 10).loot(i < 6 ? DecorSpec.Loot.BREAK : DecorSpec.Loot.USE))).toList();

	public static final Block GIBBET = decor("gibbet", wood(), DecorSpec.of(2, 0, 0, 14, 2, 16).above(box(5.5, 0, 5.5, 10.5, 16, 10.5))
			.above(box(5.5, 0, 5.5, 10.5, 16, 10.5)).above(Shapes.or(box(7, 0, 7, 9, 10, 9), box(6, 10, 0, 10, 14, 16))));
	public static final Block IRON_CAGE = decor("iron_cage", wood(), DecorSpec.of(2, 0, 0, 14, 2, 16).above(Shapes.block()).above(Shapes.block())
			.above(Shapes.or(box(0, 0, 0, 16, 8, 16), box(6, 10, 0, 10, 14, 16))));
	public static final Block WOODEN_POST = decor("wooden_post", wood(), DecorSpec.of(Shapes.or(box(0, 0, 0, 16, 2, 16), box(6, 2, 6, 10, 16, 10)))
			.above(box(6, 0, 6, 10, 16, 10)).above(Shapes.or(box(6, 0, 6, 10, 16, 10), box(6, 4, 0, 10, 14, 6))).above(box(6, 0, 6, 10, 16, 10)));
	public static final Block STRETCHING_RACK = decor("stretching_rack", wood(), DecorSpec.of(1, 0, 0, 15, 16, 16)
			.part(0, 0, 1, box(1, 13, 0, 15, 16, 16)).part(0, 0, 2, box(1, 13, 0, 15, 16, 16)).part(0, 0, 3, box(0, 0, 8, 16, 16, 16)));
	public static final Block STAKE = AWBlocks.register("stake", StakeBlock::new, wood().lightLevel(state -> state.getValue(FireDecorBlock.LIT) ? 15 : 0), true);

	public static final Block FIRE_PIT = fire("fire_pit", stone(), 4, 0.25, true);
	public static final Block FIRE_PIT_LOG = fire("fire_pit_log", wood(), 4, 0.25, true);
	public static final Block FIRE_PIT_SQUARE = fire("fire_pit_square", stone(), 4, 0.25, true);
	public static final Block BRAZIER_EMBER = fire("brazier_ember", metal(), 14, 0.88, false);
	public static final Block BRAZIER_FLAME = fire("brazier_flame", metal(), 9, 0.58, true);

	public static final Map<String, Block> TOTEMS = registerTotems();
	public static final Map<CoffinBlock.Kind, Block> COFFINS = registerCoffins(false);
	/** Only the wooden ones can stand. */
	public static final Map<CoffinBlock.Kind, Block> UPRIGHT_COFFINS = registerCoffins(true);

	private static Map<String, Block> registerTotems() {
		Map<String, Block> totems = new LinkedHashMap<>();
		VoxelShape column = box(3, 0, 3, 13, 16, 15);
		for (String people : List.of("orc", "goblin")) {
			for (String variant : List.of("1", "2", "2_lit")) {
				String name = people + "_totem_" + variant;
				totems.put(name, decor(name, stone().lightLevel(_ -> variant.endsWith("lit") ? 13 : 0), DecorSpec.full()));
			}
		}
		VoxelShape side = box(1, 6, 4, 16, 13.5, 12);
		VoxelShape sideRight = box(0, 6, 4, 15, 13.5, 12);
		VoxelShape wing = box(0.5, 4, 6.5, 16, 14.5, 9.5);
		VoxelShape wingRight = box(0, 4, 6.5, 15.5, 14.5, 9.5);
		totem(totems, "base", DecorSpec.of(0, 0, 2, 16, 16, 16).above(box(0, 0, 2, 16, 16, 16)));
		totem(totems, "mid", DecorSpec.of(column));
		totem(totems, "mid_alt", DecorSpec.of(column));
		totem(totems, "top", DecorSpec.of(0, 0, 3, 16, 16, 16).part(0, 1, 0, box(0, 0, 3, 16, 16, 16)).part(1, 0, 0, wingRight).part(-1, 0, 0, wing));
		totem(totems, "wings", DecorSpec.of(wing));
		totem(totems, "irminsul_base", DecorSpec.of(4.5, 0, 5, 16, 16, 11));
		totem(totems, "irminsul_mid", DecorSpec.of(3, 0, 4.5, 13, 16, 11.5));
		totem(totems, "irminsul_top", DecorSpec.of(0, 0, 4, 16, 13.5, 12).part(1, 0, 0, sideRight).part(-1, 0, 0, side));
		totem(totems, "irminsul_side", DecorSpec.of(side));
		VoxelShape low = box(0, 0, 0, 16, 12, 16);
		totem(totems, "elephant", DecorSpec.full().part(0, 1, 0, low)
				.part(1, 0, 0, box(0, 0, 0, 12, 16, 16)).part(1, 1, 0, box(0, 0, 0, 12, 12, 16))
				.part(-1, 0, 0, box(4, 0, 0, 16, 16, 16)).part(-1, 1, 0, box(4, 0, 0, 16, 12, 16)));
		totem(totems, "xoltec_idol", DecorSpec.of(0, 0, 0, 16, 16, 8).part(1, 0, 0, box(0, 0, 0, 15, 16, 8))
				.part(1, 1, 0, box(0, 0, 0, 12, 16, 9)).part(1, 2, 0, box(0, 0, 0, 12, 10, 9))
				.part(0, 1, 0, box(4, 0, 0, 16, 16, 9)).part(0, 2, 0, box(4, 0, 0, 16, 10, 9)));
		return Collections.unmodifiableMap(totems);
	}

	private static void totem(Map<String, Block> totems, String name, DecorSpec spec) {
		totems.put(name, decor("totem_" + name, wood(), spec.facesAway()));
	}

	private static Map<CoffinBlock.Kind, Block> registerCoffins(boolean upright) {
		Map<CoffinBlock.Kind, Block> coffins = new EnumMap<>(CoffinBlock.Kind.class);
		for (CoffinBlock.Kind kind : CoffinBlock.Kind.values()) {
			BlockBehaviour.Properties properties = kind.isStone() ? stone().strength(4) : wood();
			if (!upright) {
				coffins.put(kind, AWBlocks.register(kind.blockName(), p -> new CoffinBlock(p, kind, false), properties, CoffinItem::new));
			} else if (!kind.isStone()) {
				coffins.put(kind, AWBlocks.register("upright_" + kind.blockName(), p -> new CoffinBlock(p, kind, true), properties, false));
			}
		}
		return Collections.unmodifiableMap(coffins);
	}

	private static Block fire(String name, BlockBehaviour.Properties properties, double height, double fireHeight, boolean flames) {
		return AWBlocks.register(name, p -> new FireDecorBlock(p, height, fireHeight, flames), properties.lightLevel(state -> state.getValue(FireDecorBlock.LIT) ? 15 : 0), true);
	}

	private static Block decor(String name, BlockBehaviour.Properties properties, DecorSpec spec) {
		return AWBlocks.register(name, DecorBlock.of(spec), properties, true);
	}

	private static Map<String, Block> registerWoods(String name, Function<BlockBehaviour.Properties, Block> factory) {
		Map<String, Block> blocks = new LinkedHashMap<>();
		WOODS.forEach(wood -> blocks.put(wood, AWBlocks.register(wood + "_" + name, factory, wood(), true)));
		return Collections.unmodifiableMap(blocks);
	}

	private static Map<DyeColor, Block> registerDyes(String name, Function<BlockBehaviour.Properties, Block> factory, Supplier<BlockBehaviour.Properties> properties) {
		Map<DyeColor, Block> blocks = new EnumMap<>(DyeColor.class);
		for (DyeColor color : DyeColor.values()) {
			blocks.put(color, AWBlocks.register(color.getSerializedName() + "_" + name, factory, properties.get(), true));
		}
		return Collections.unmodifiableMap(blocks);
	}

	private static BlockBehaviour.Properties wood() {
		return BlockBehaviour.Properties.of().strength(2).noOcclusion().sound(BlockSoundSets.WOOD);
	}

	private static BlockBehaviour.Properties stone() {
		return BlockBehaviour.Properties.of().strength(2).noOcclusion().sound(BlockSoundSets.STONE);
	}

	private static BlockBehaviour.Properties metal() {
		return BlockBehaviour.Properties.of().strength(2).noOcclusion().sound(BlockSoundSets.METAL);
	}

	private static BlockBehaviour.Properties gold() {
		return metal().strength(3);
	}

	/** The blocks that hold loot, other than the coffins. */
	public static Block[] lootBlocks() {
		List<Block> blocks = new ArrayList<>(GRAVESTONES);
		blocks.add(URN);
		blocks.add(LOOT_BASKET);
		return blocks.toArray(Block[]::new);
	}

	public static Block[] coffins() {
		return Stream.of(COFFINS, UPRIGHT_COFFINS).map(Map::values).flatMap(Collection::stream).toArray(Block[]::new);
	}

	public static void initialize() {
	}
}
