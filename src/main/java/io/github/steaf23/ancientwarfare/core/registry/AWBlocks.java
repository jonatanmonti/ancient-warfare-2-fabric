package io.github.steaf23.ancientwarfare.core.registry;

import io.github.steaf23.ancientwarfare.structure.item.AdvancedSpawnerItem;
import io.github.steaf23.ancientwarfare.structure.block.statue.StatueBlock;
import io.github.steaf23.ancientwarfare.structure.scanner.ScannerBlock;
import io.github.steaf23.ancientwarfare.structure.protection.ProtectionFlagBlock;
import io.github.steaf23.ancientwarfare.structure.builder.DraftingStationBlock;
import io.github.steaf23.ancientwarfare.structure.builder.StructureBuilderBlock;
import io.github.steaf23.ancientwarfare.structure.gate.GateProxyBlock;
import net.minecraft.world.level.material.PushReaction;
import io.github.steaf23.ancientwarfare.structure.block.sound.SoundBlock;
import io.github.steaf23.ancientwarfare.structure.block.decor.AWDecorBlocks;
import io.github.steaf23.ancientwarfare.automation.chunkloader.DeluxeChunkLoaderBlock;
import io.github.steaf23.ancientwarfare.automation.chunkloader.ChunkLoaderBlock;
import io.github.steaf23.ancientwarfare.automation.mail.MailboxBlock;
import org.jspecify.annotations.Nullable;
import java.util.function.BiFunction;
import io.github.steaf23.ancientwarfare.core.util.MenuBlock;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockLinkerItem;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockLinkerBlock;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockViewerBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockSignBlock;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseCraftingBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseInterfaceBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseStorageBlock;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseBlock;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import io.github.steaf23.ancientwarfare.automation.crafting.AutoCraftingBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueTier;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueBlock;
import io.github.steaf23.ancientwarfare.automation.torque.MultiblockBlock;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueShaftBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueJunctionBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueDistributorBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.FlywheelControllerBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.FlywheelStorageBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.HandCrankedGeneratorBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.StirlingGeneratorBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.WaterwheelGeneratorBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.WindmillGeneratorBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.WindmillBladeBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.farm.CropFarmBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.farm.TreeFarmBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.farm.FruitFarmBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.farm.FishFarmBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.quarry.QuarryBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.core.ActiveWorksiteBlock;
import io.github.steaf23.ancientwarfare.core.util.SimpleEntityBlock;
import io.github.steaf23.ancientwarfare.structure.block.CoinStackBlock;
import io.github.steaf23.ancientwarfare.worksite.core.WorksiteBlock;
import io.github.steaf23.ancientwarfare.worksite.animalfarm.AnimalFarmBlockEntity;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.crafting.EngineeringStationBlockEntity;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationBlock;
import io.github.steaf23.ancientwarfare.core.versioned.CreativeTabManager;
import io.github.steaf23.ancientwarfare.npc.block.TownHallBlock;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerBlock;
import io.github.steaf23.ancientwarfare.structure.block.factionbanner.FactionBannerBlock;
import io.github.steaf23.ancientwarfare.structure.block.factionbanner.FactionWallBannerBlock;
import io.github.steaf23.ancientwarfare.structure.block.invalidconversionblock.InvalidConversionBlock;
import io.github.steaf23.ancientwarfare.structure.block.wardedblock.WardedBlock;
import io.github.steaf23.ancientwarfare.worksite.marker.WorksiteMarkerBlock;
import io.github.steaf23.ancientwarfare.worksite.surveykit.SurveyStakeBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.function.Function;

public class AWBlocks {
	public static final Block INVALID_CONVERSION = AWBlocks.register("invalid_conversion", InvalidConversionBlock::new, BlockBehaviour.Properties.of()
			.noOcclusion()
			.noCollision(), true);

	public static final Block ADVANCED_SPAWNER = AWBlocks.register("advanced_spawner", AdvancedSpawnerBlock::new, BlockBehaviour.Properties.of()
			.strength(2.0f)
			.isSuffocating(Blocks::never)
			.noOcclusion(), AdvancedSpawnerItem::new);

	public static final Block TOWN_HALL = register("town_hall", TownHallBlock::new, BlockBehaviour.Properties.of().strength(2.0f), true);

	public static final Block COIN_STACK = register("coin_stack", CoinStackBlock::new, BlockBehaviour.Properties.of()
			.strength(0.3f, 0.4f)
			.noOcclusion()
			.sound(AWSounds.COIN_STACK_BLOCK), false);

	public static final Block ANIMAL_FARM = registerWorksite("animal_farm", AnimalFarmBlockEntity::new);
	public static final Block CROP_FARM = registerWorksite("crop_farm", CropFarmBlockEntity::new);
	public static final Block TREE_FARM = registerWorksite("tree_farm", TreeFarmBlockEntity::new);
	public static final Block FRUIT_FARM = registerWorksite("fruit_farm", FruitFarmBlockEntity::new);
	public static final Block FISH_FARM = registerWorksite("fish_farm", FishFarmBlockEntity::new);
	public static final Block QUARRY = registerWorksite("quarry", QuarryBlockEntity::new);

	public static final Block WARDED_BLOCK = register("warded_block", WardedBlock::new, BlockBehaviour.Properties.of()
			.noOcclusion()
			.strength(-1.0f, 3600000.0f)
			.noLootTable()
			.isValidSpawn(Blocks::never)
			.noTerrainParticles(), false);

	public static final Block GATE_PROXY = register("gate_proxy", GateProxyBlock::new, BlockBehaviour.Properties.of()
			.noOcclusion()
			.strength(-1.0f, 3600000.0f)
			.noLootTable()
			.randomTicks()
			.pushReaction(PushReaction.IMMOVEABLE)
			.isValidSpawn(Blocks::never)
			.noTerrainParticles(), false);

	/** Who claims it owns the structure where it stands. Until then it can't be broken. */
	public static final Block PROTECTION_FLAG = register("protection_flag", ProtectionFlagBlock::new, BlockBehaviour.Properties.of()
			.strength(5.0f, 6000000.0f)
			.noCollision()
			.pushReaction(PushReaction.IMMOVEABLE)
			.lightLevel(_ -> 13)
			.sound(BlockSoundSets.WOOD), false);
	public static final Block DRAFTING_STATION = register("drafting_station", DraftingStationBlock::new, BlockBehaviour.Properties.of()
			.strength(2.0f)
			.noOcclusion()
			.sound(BlockSoundSets.WOOD), true);
	public static final Block STRUCTURE_BUILDER = register("structure_builder_block", StructureBuilderBlock::new, BlockBehaviour.Properties.of()
			.strength(2.0f)
			.pushReaction(PushReaction.IMMOVEABLE)
			.sound(BlockSoundSets.WOOD), false);

	public static final Block FACTION_BANNER = register("faction_banner", FactionBannerBlock::new, BlockBehaviour.Properties.of().strength(2.0f, 5.0f).sound(BlockSoundSets.WOOD), false);
	public static final Block FACTION_WALL_BANNER = register("faction_wall_banner", FactionWallBannerBlock::new, BlockBehaviour.Properties.of().strength(2.0f, 5.0f).sound(BlockSoundSets.WOOD), false);

	public static final Block WORKSITE_MARKER = register("worksite_marker", WorksiteMarkerBlock::new, BlockBehaviour.Properties.of(), true);
	public static final Block SURVEY_STAKE = register("survey_stake", SurveyStakeBlock::new, BlockBehaviour.Properties.of()
			.noOcclusion()
			.noCollision()
			.sound(BlockSoundSets.WOOD), false);

	public static final Block RESEARCH_STATION = register("research_station", ResearchStationBlock::new, BlockBehaviour.Properties.of()
			.strength(2.0f)
			.noOcclusion()
			.sound(BlockSoundSets.WOOD), true);
	public static final Block ENGINEERING_STATION = register("engineering_station", properties -> new WorksiteBlock(properties, EngineeringStationBlockEntity::new), BlockBehaviour.Properties.of()
			.strength(2.0f)
			.noOcclusion()
			.sound(BlockSoundSets.WOOD), true);

	public static final Block AUTO_CRAFTING = register("auto_crafting", properties -> new ActiveWorksiteBlock(properties, AutoCraftingBlockEntity::new), wood().noOcclusion(), true);

	public static final Map<TorqueTier, Block> TORQUE_SHAFTS = registerTiers("torque_shaft", TorqueShaftBlockEntity::new, TorqueBlock.Placement.ALONG);
	public static final Map<TorqueTier, Block> TORQUE_JUNCTIONS = registerTiers("torque_junction", TorqueJunctionBlockEntity::new, TorqueBlock.Placement.ALONG);
	public static final Map<TorqueTier, Block> TORQUE_DISTRIBUTORS = registerTiers("torque_distributor", TorqueDistributorBlockEntity::new, TorqueBlock.Placement.ALONG);
	public static final Map<TorqueTier, Block> FLYWHEEL_CONTROLLERS = registerTiers("flywheel_controller", FlywheelControllerBlockEntity::new, TorqueBlock.Placement.FORWARD);
	public static final Map<TorqueTier, Block> FLYWHEEL_STORAGES = registerTiers("flywheel_storage", tier -> properties -> new MultiblockBlock(properties, FlywheelStorageBlockEntity::new, tier));
	public static final Block HAND_CRANKED_GENERATOR = registerGenerator("hand_cranked_generator", HandCrankedGeneratorBlockEntity::new, TorqueBlock.Placement.FORWARD);
	public static final Block STIRLING_GENERATOR = registerGenerator("stirling_generator", StirlingGeneratorBlockEntity::new, TorqueBlock.Placement.FORWARD);
	public static final Block WATERWHEEL_GENERATOR = registerGenerator("waterwheel_generator", WaterwheelGeneratorBlockEntity::new, TorqueBlock.Placement.BACKWARD);
	public static final Block WINDMILL_GENERATOR = registerGenerator("windmill_generator", WindmillGeneratorBlockEntity::new, TorqueBlock.Placement.BACKWARD);
	public static final Block WINDMILL_BLADE = register("windmill_blade", properties -> new MultiblockBlock(properties, WindmillBladeBlockEntity::new, TorqueTier.LIGHT), wood().noOcclusion(), true);

	public static final Block WAREHOUSE_CONTROL = register("warehouse_control", WarehouseBlock::new, wood(), true);
	public static final Map<WarehouseStorageBlock.Size, Block> WAREHOUSE_STORAGES = registerStorages();
	public static final Block WAREHOUSE_INTERFACE = register("warehouse_interface", properties -> new MenuBlock(properties, WarehouseInterfaceBlockEntity::new), wood(), true);
	public static final Block WAREHOUSE_CRAFTING = register("warehouse_crafting", properties -> new MenuBlock(properties, WarehouseCraftingBlockEntity::new), wood(), true);
	public static final Block WAREHOUSE_STOCK_VIEWER = register("warehouse_stock_viewer", properties -> new StockSignBlock(properties, StockViewerBlockEntity::new), wood().noOcclusion().noCollision(), true);
	public static final Block WAREHOUSE_STOCK_LINKER = register("warehouse_stock_linker", StockLinkerBlock::new, wood().noOcclusion().noCollision(), StockLinkerItem::new);

	public static final Block MAILBOX = register("mailbox", MailboxBlock::new, wood(), true);
	public static final Block CHUNK_LOADER_SIMPLE = register("chunk_loader_simple", ChunkLoaderBlock::new, wood(), true);
	public static final Block CHUNK_LOADER_DELUXE = register("chunk_loader_deluxe", DeluxeChunkLoaderBlock::new, wood(), true);

	public static final Block SOUND_BLOCK = register("sound_block", SoundBlock::new, BlockBehaviour.Properties.of().strength(2.0f).sound(BlockSoundSets.STONE).noOcclusion(), true);

	public static final Block STATUE = register("statue", StatueBlock::new, BlockBehaviour.Properties.of().strength(2.0f).sound(BlockSoundSets.STONE).noOcclusion().noCollision(), true);
	public static final Block SCANNER = register("structure_scanner_block", ScannerBlock::new, wood(), true);

	private static Map<WarehouseStorageBlock.Size, Block> registerStorages() {
		Map<WarehouseStorageBlock.Size, Block> blocks = new EnumMap<>(WarehouseStorageBlock.Size.class);
		for (WarehouseStorageBlock.Size size : WarehouseStorageBlock.Size.values()) {
			blocks.put(size, register(size.id() + "_warehouse_storage", properties -> new WarehouseStorageBlock(properties, size), wood(), true));
		}
		return Collections.unmodifiableMap(blocks);
	}

	private static Map<TorqueTier, Block> registerTiers(String name, SimpleEntityBlock.BlockEntityFactory factory, TorqueBlock.Placement placement) {
		return registerTiers(name, tier -> properties -> new TorqueBlock(properties, factory, tier, placement));
	}

	private static Map<TorqueTier, Block> registerTiers(String name, Function<TorqueTier, Function<BlockBehaviour.Properties, Block>> factory) {
		Map<TorqueTier, Block> blocks = new EnumMap<>(TorqueTier.class);
		for (TorqueTier tier : TorqueTier.values()) {
			blocks.put(tier, register(tier.id() + "_" + name, factory.apply(tier), machine(), true));
		}
		return Collections.unmodifiableMap(blocks);
	}

	private static Block registerGenerator(String name, SimpleEntityBlock.BlockEntityFactory factory, TorqueBlock.Placement placement) {
		return register(name, properties -> new TorqueBlock(properties, factory, TorqueTier.LIGHT, placement), machine(), true);
	}

	private static BlockBehaviour.Properties machine() {
		return BlockBehaviour.Properties.of().strength(2.0f).noOcclusion().dynamicShape().sound(BlockSoundSets.STONE);
	}

	private static Block registerWorksite(String name, SimpleEntityBlock.BlockEntityFactory factory) {
		return register(name, properties -> new ActiveWorksiteBlock(properties, factory), wood(), true);
	}

	private static BlockBehaviour.Properties wood() {
		return BlockBehaviour.Properties.of().strength(2.0f).sound(BlockSoundSets.WOOD);
	}

	public static Block register(String name, BlockBehaviour.Properties settings, boolean withItem) {
		return register(name, Block::new, settings, withItem);
	}

	public static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties settings, boolean withItem) {
		return register(name, factory, settings, withItem ? BlockItem::new : null);
	}

	public static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties settings, @Nullable BiFunction<Block, Item.Properties, ? extends BlockItem> itemFactory) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, AncientWarfare.id(name));
		settings = settings.setId(key);
		Block block = factory.apply(settings);

		if (itemFactory != null) {
			ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, AncientWarfare.id(name));
			BlockItem item = itemFactory.apply(block, new Item.Properties().overrideDescription(block.getDescriptionId()).setId(itemKey));
			Registry.register(BuiltInRegistries.ITEM, itemKey, item);
			CreativeTabManager.addItemsToModTab(group -> group.addItem(item));
		}
		return Registry.register(BuiltInRegistries.BLOCK, key, block);
	}

	public static void initialize() {
		AWDecorBlocks.initialize();
	}
}
