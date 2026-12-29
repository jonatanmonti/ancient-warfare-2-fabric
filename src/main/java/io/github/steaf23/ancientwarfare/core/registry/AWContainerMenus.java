package io.github.steaf23.ancientwarfare.core.registry;

import io.github.steaf23.ancientwarfare.structure.builder.DraftingStationMenu;
import io.github.steaf23.ancientwarfare.automation.chunkloader.ChunkLoaderMenu;
import io.github.steaf23.ancientwarfare.automation.mail.MailboxMenu;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockSignMenu;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseCraftingMenu;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseInterfaceMenu;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseStorageMenu;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseMenu;
import io.github.steaf23.ancientwarfare.automation.crafting.AutoCraftingMenu;
import io.github.steaf23.ancientwarfare.automation.torque.StirlingGeneratorMenu;
import io.github.steaf23.ancientwarfare.worksite.menu.WorksiteMenu;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.crafting.EngineeringStationMenu;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationMenu;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.EntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import io.github.steaf23.ancientwarfare.npc.menu.NpcContainerMenu;
import io.github.steaf23.ancientwarfare.npc.menu.TownHallContainerMenu;
import io.github.steaf23.ancientwarfare.structure.menu.AdvancedSpawnerContainerMenu;
//? if <= 1.21.11 {
/*import net.fabricmc.fabric.api.screenhandler.v1.ExtendedMenuType;
*///?} else {
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
//?}
import io.github.steaf23.ancientwarfare.npc.trade.TradeMenu;
import io.github.steaf23.ancientwarfare.vehicle.VehicleMenu;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

public class AWContainerMenus {

	public static MenuType<AdvancedSpawnerContainerMenu> ADVANCED_SPAWNER = registerBlockEntityHandlerType("advanced_spawner", AdvancedSpawnerContainerMenu::new);
	public static MenuType<NpcContainerMenu> NPC = registerEntityHandlerType("npc", NpcContainerMenu::new);
	public static MenuType<TownHallContainerMenu> TOWN_HALL = registerBlockEntityHandlerType("town_hall", TownHallContainerMenu::new);
	public static MenuType<WorksiteMenu> WORKSITE = registerBlockEntityHandlerType("worksite", WorksiteMenu::new);

	public static MenuType<ResearchStationMenu> RESEARCH_STATION = registerBlockEntityHandlerType("research_station", ResearchStationMenu::new);
	public static MenuType<EngineeringStationMenu> ENGINEERING_STATION = registerBlockEntityHandlerType("engineering_station", EngineeringStationMenu::new);

	public static final MenuType<AutoCraftingMenu> AUTO_CRAFTING = registerBlockEntityHandlerType("auto_crafting", AutoCraftingMenu::new);
	public static final MenuType<StirlingGeneratorMenu> STIRLING_GENERATOR = registerBlockEntityHandlerType("stirling_generator", StirlingGeneratorMenu::new);

	public static final MenuType<WarehouseMenu> WAREHOUSE_CONTROL = registerBlockEntityHandlerType("warehouse_control", WarehouseMenu::new);
	public static final MenuType<WarehouseStorageMenu> WAREHOUSE_STORAGE = registerBlockEntityHandlerType("warehouse_storage", WarehouseStorageMenu::new);
	public static final MenuType<WarehouseInterfaceMenu> WAREHOUSE_INTERFACE = registerBlockEntityHandlerType("warehouse_interface", WarehouseInterfaceMenu::new);
	public static final MenuType<WarehouseCraftingMenu> WAREHOUSE_CRAFTING = registerBlockEntityHandlerType("warehouse_crafting", WarehouseCraftingMenu::new);
	public static final MenuType<MailboxMenu> MAILBOX = registerBlockEntityHandlerType("mailbox", MailboxMenu::new);
	public static final MenuType<ChunkLoaderMenu> CHUNK_LOADER = registerBlockEntityHandlerType("chunk_loader", ChunkLoaderMenu::new);
	public static final MenuType<StockSignMenu> STOCK_SIGN = registerBlockEntityHandlerType("stock_sign", StockSignMenu::new);

	public static final MenuType<DraftingStationMenu> DRAFTING_STATION = registerBlockEntityHandlerType("drafting_station", DraftingStationMenu::new);

	public static final MenuType<VehicleMenu> VEHICLE = registerEntityHandlerType("vehicle", VehicleMenu::new);

	public static final MenuType<TradeMenu> TRADE = Registry.register(BuiltInRegistries.MENU, AncientWarfare.id("trade"), new ExtendedMenuType<>(TradeMenu::new, TradeMenu.OpeningData.CODEC));

	public static <T extends ExtendedContainerMenu> MenuType<T> registerBlockEntityHandlerType(String name, BlockEntityHandlerTypeFactory<T> factory) {

		ExtendedMenuType<T, BlockEntityScreenData> type = new ExtendedMenuType<>(factory::create, BlockEntityScreenData.PACKET_CODEC);
		return Registry.register(BuiltInRegistries.MENU, AncientWarfare.id(name), type);
	}

	public static <T extends ExtendedContainerMenu> MenuType<T> registerEntityHandlerType(String name, EntityHandlerTypeFactory<T> factory) {

		ExtendedMenuType<T, EntityScreenData> type = new ExtendedMenuType<>(factory::create, EntityScreenData.PACKET_CODEC);
		return Registry.register(BuiltInRegistries.MENU, AncientWarfare.id(name), type);
	}

	@FunctionalInterface
	public interface BlockEntityHandlerTypeFactory<T> {

		T create(int syncId, Inventory playerInventory, BlockEntityScreenData screenData);
	}

	@FunctionalInterface
	public interface EntityHandlerTypeFactory<T> {

		T create(int syncId, Inventory playerInventory, EntityScreenData screenData);
	}

	public static void initialize() {

	}

}
