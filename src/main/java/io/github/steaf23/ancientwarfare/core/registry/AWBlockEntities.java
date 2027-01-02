package io.github.steaf23.ancientwarfare.core.registry;

import io.github.steaf23.ancientwarfare.structure.block.decor.AWDecorBlocks;
import io.github.steaf23.ancientwarfare.structure.block.decor.StakeBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.statue.StatueBlockEntity;
import io.github.steaf23.ancientwarfare.structure.scanner.ScannerBlockEntity;
import io.github.steaf23.ancientwarfare.structure.protection.ProtectionFlagBlockEntity;
import io.github.steaf23.ancientwarfare.structure.builder.DraftingStationBlockEntity;
import io.github.steaf23.ancientwarfare.structure.builder.StructureBuilderBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.sound.SoundBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.decor.*;
import io.github.steaf23.ancientwarfare.automation.chunkloader.DeluxeChunkLoaderBlockEntity;
import io.github.steaf23.ancientwarfare.automation.mail.MailboxBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockLinkerBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockViewerBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseCraftingBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseInterfaceBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseStorageBlockEntity;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseBlockEntity;
import io.github.steaf23.ancientwarfare.automation.crafting.AutoCraftingBlockEntity;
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
import io.github.steaf23.ancientwarfare.worksite.animalfarm.AnimalFarmBlockEntity;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.crafting.EngineeringStationBlockEntity;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationBlockEntity;
import io.github.steaf23.ancientwarfare.npc.block.entity.TownHallBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.factionbanner.FactionBannerBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.invalidconversionblock.InvalidConversionBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.wardedblock.WardedBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.marker.WorksiteMarkerBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class AWBlockEntities {

	public static final BlockEntityType<InvalidConversionBlockEntity> INVALID_CONVERSION = AWBlockEntities.register("invalid_conversion", InvalidConversionBlockEntity::new, AWBlocks.INVALID_CONVERSION);

	public static final BlockEntityType<AdvancedSpawnerBlockEntity> ADVANCED_SPAWNER = AWBlockEntities.register("advanced_spawner", AdvancedSpawnerBlockEntity::new, AWBlocks.ADVANCED_SPAWNER);

	public static final BlockEntityType<TownHallBlockEntity> TOWN_HALL = AWBlockEntities.register("town_hall", TownHallBlockEntity::new, AWBlocks.TOWN_HALL);

	public static final BlockEntityType<AnimalFarmBlockEntity> ANIMAL_FARM = AWBlockEntities.register("animal_farm", AnimalFarmBlockEntity::new, AWBlocks.ANIMAL_FARM);
	public static final BlockEntityType<CropFarmBlockEntity> CROP_FARM = AWBlockEntities.register("crop_farm", CropFarmBlockEntity::new, AWBlocks.CROP_FARM);
	public static final BlockEntityType<TreeFarmBlockEntity> TREE_FARM = AWBlockEntities.register("tree_farm", TreeFarmBlockEntity::new, AWBlocks.TREE_FARM);
	public static final BlockEntityType<FruitFarmBlockEntity> FRUIT_FARM = AWBlockEntities.register("fruit_farm", FruitFarmBlockEntity::new, AWBlocks.FRUIT_FARM);
	public static final BlockEntityType<FishFarmBlockEntity> FISH_FARM = AWBlockEntities.register("fish_farm", FishFarmBlockEntity::new, AWBlocks.FISH_FARM);
	public static final BlockEntityType<QuarryBlockEntity> QUARRY = AWBlockEntities.register("quarry", QuarryBlockEntity::new, AWBlocks.QUARRY);

	public static final BlockEntityType<AutoCraftingBlockEntity> AUTO_CRAFTING = AWBlockEntities.register("auto_crafting", AutoCraftingBlockEntity::new, AWBlocks.AUTO_CRAFTING);

	public static final BlockEntityType<TorqueShaftBlockEntity> TORQUE_SHAFT = AWBlockEntities.register("torque_shaft", TorqueShaftBlockEntity::new, AWBlocks.TORQUE_SHAFTS.values().toArray(Block[]::new));
	public static final BlockEntityType<TorqueJunctionBlockEntity> TORQUE_JUNCTION = AWBlockEntities.register("torque_junction", TorqueJunctionBlockEntity::new, AWBlocks.TORQUE_JUNCTIONS.values().toArray(Block[]::new));
	public static final BlockEntityType<TorqueDistributorBlockEntity> TORQUE_DISTRIBUTOR = AWBlockEntities.register("torque_distributor", TorqueDistributorBlockEntity::new, AWBlocks.TORQUE_DISTRIBUTORS.values().toArray(Block[]::new));
	public static final BlockEntityType<FlywheelControllerBlockEntity> FLYWHEEL_CONTROLLER = AWBlockEntities.register("flywheel_controller", FlywheelControllerBlockEntity::new, AWBlocks.FLYWHEEL_CONTROLLERS.values().toArray(Block[]::new));
	public static final BlockEntityType<FlywheelStorageBlockEntity> FLYWHEEL_STORAGE = AWBlockEntities.register("flywheel_storage", FlywheelStorageBlockEntity::new, AWBlocks.FLYWHEEL_STORAGES.values().toArray(Block[]::new));
	public static final BlockEntityType<HandCrankedGeneratorBlockEntity> HAND_CRANKED_GENERATOR = AWBlockEntities.register("hand_cranked_generator", HandCrankedGeneratorBlockEntity::new, AWBlocks.HAND_CRANKED_GENERATOR);
	public static final BlockEntityType<StirlingGeneratorBlockEntity> STIRLING_GENERATOR = AWBlockEntities.register("stirling_generator", StirlingGeneratorBlockEntity::new, AWBlocks.STIRLING_GENERATOR);
	public static final BlockEntityType<WaterwheelGeneratorBlockEntity> WATERWHEEL_GENERATOR = AWBlockEntities.register("waterwheel_generator", WaterwheelGeneratorBlockEntity::new, AWBlocks.WATERWHEEL_GENERATOR);
	public static final BlockEntityType<WindmillGeneratorBlockEntity> WINDMILL_GENERATOR = AWBlockEntities.register("windmill_generator", WindmillGeneratorBlockEntity::new, AWBlocks.WINDMILL_GENERATOR);
	public static final BlockEntityType<WindmillBladeBlockEntity> WINDMILL_BLADE = AWBlockEntities.register("windmill_blade", WindmillBladeBlockEntity::new, AWBlocks.WINDMILL_BLADE);

	public static final BlockEntityType<WarehouseBlockEntity> WAREHOUSE_CONTROL = AWBlockEntities.register("warehouse_control", WarehouseBlockEntity::new, AWBlocks.WAREHOUSE_CONTROL);
	public static final BlockEntityType<WarehouseStorageBlockEntity> WAREHOUSE_STORAGE = AWBlockEntities.register("warehouse_storage", WarehouseStorageBlockEntity::new, AWBlocks.WAREHOUSE_STORAGES.values().toArray(Block[]::new));
	public static final BlockEntityType<WarehouseInterfaceBlockEntity> WAREHOUSE_INTERFACE = AWBlockEntities.register("warehouse_interface", WarehouseInterfaceBlockEntity::new, AWBlocks.WAREHOUSE_INTERFACE);
	public static final BlockEntityType<WarehouseCraftingBlockEntity> WAREHOUSE_CRAFTING = AWBlockEntities.register("warehouse_crafting", WarehouseCraftingBlockEntity::new, AWBlocks.WAREHOUSE_CRAFTING);
	public static final BlockEntityType<StockViewerBlockEntity> WAREHOUSE_STOCK_VIEWER = AWBlockEntities.register("warehouse_stock_viewer", StockViewerBlockEntity::new, AWBlocks.WAREHOUSE_STOCK_VIEWER);
	public static final BlockEntityType<StockLinkerBlockEntity> WAREHOUSE_STOCK_LINKER = AWBlockEntities.register("warehouse_stock_linker", StockLinkerBlockEntity::new, AWBlocks.WAREHOUSE_STOCK_LINKER);

	public static final BlockEntityType<MailboxBlockEntity> MAILBOX = AWBlockEntities.register("mailbox", MailboxBlockEntity::new, AWBlocks.MAILBOX);
	public static final BlockEntityType<DeluxeChunkLoaderBlockEntity> CHUNK_LOADER_DELUXE = AWBlockEntities.register("chunk_loader_deluxe", DeluxeChunkLoaderBlockEntity::new, AWBlocks.CHUNK_LOADER_DELUXE);

	public static final BlockEntityType<WardedBlockEntity> WARDED_BLOCK = AWBlockEntities.register("warded_block", WardedBlockEntity::new, AWBlocks.WARDED_BLOCK);

	public static final BlockEntityType<FactionBannerBlockEntity> FACTION_BANNER = AWBlockEntities.register("faction_banner", FactionBannerBlockEntity::new, AWBlocks.FACTION_BANNER, AWBlocks.FACTION_WALL_BANNER);

	public static final BlockEntityType<ProtectionFlagBlockEntity> PROTECTION_FLAG = AWBlockEntities.register("protection_flag", ProtectionFlagBlockEntity::new, AWBlocks.PROTECTION_FLAG);
	public static final BlockEntityType<DraftingStationBlockEntity> DRAFTING_STATION = AWBlockEntities.register("drafting_station", DraftingStationBlockEntity::new, AWBlocks.DRAFTING_STATION);
	public static final BlockEntityType<StructureBuilderBlockEntity> STRUCTURE_BUILDER = AWBlockEntities.register("structure_builder", StructureBuilderBlockEntity::new, AWBlocks.STRUCTURE_BUILDER);

	public static final BlockEntityType<WorksiteMarkerBlockEntity> WORKSITE_MARKER = AWBlockEntities.register("worksite_marker", WorksiteMarkerBlockEntity::new, AWBlocks.WORKSITE_MARKER);

	public static final BlockEntityType<ResearchStationBlockEntity> RESEARCH_STATION = AWBlockEntities.register("research_station", ResearchStationBlockEntity::new, AWBlocks.RESEARCH_STATION);

	public static final BlockEntityType<EngineeringStationBlockEntity> ENGINEERING_STATION = AWBlockEntities.register("engineering_station", EngineeringStationBlockEntity::new, AWBlocks.ENGINEERING_STATION);

	public static final BlockEntityType<LootDecorBlockEntity> LOOT_DECOR = AWBlockEntities.register("loot_decor", LootDecorBlockEntity::new, AWDecorBlocks.lootBlocks());
	public static final BlockEntityType<SoundBlockEntity> SOUND_BLOCK = AWBlockEntities.register("sound_block", SoundBlockEntity::new, AWBlocks.SOUND_BLOCK);
	public static final BlockEntityType<StakeBlockEntity> STAKE = AWBlockEntities.register("stake", StakeBlockEntity::new, AWDecorBlocks.STAKE);
	public static final BlockEntityType<StatueBlockEntity> STATUE = AWBlockEntities.register("statue", StatueBlockEntity::new, AWBlocks.STATUE);
	public static final BlockEntityType<ScannerBlockEntity> SCANNER = AWBlockEntities.register("structure_scanner_block", ScannerBlockEntity::new, AWBlocks.SCANNER);
	public static final BlockEntityType<CoffinBlockEntity> COFFIN = AWBlockEntities.register("coffin", CoffinBlockEntity::new, AWDecorBlocks.coffins());

	public static <T extends BlockEntity> BlockEntityType<T> register(
			String name,
			FabricBlockEntityTypeBuilder.Factory<? extends T> entityFactory,
			Block... blocks
	) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, AncientWarfare.id(name), FabricBlockEntityTypeBuilder.<T>create(entityFactory, blocks).build());
	}

	public static void initialize() {
	}
}
