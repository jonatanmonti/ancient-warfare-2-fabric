package io.github.steaf23.ancientwarfare.client.core.registry;

import io.github.steaf23.ancientwarfare.client.structure.builder.DraftingStationScreen;
import io.github.steaf23.ancientwarfare.client.automation.chunkloader.ChunkLoaderScreen;
import io.github.steaf23.ancientwarfare.client.automation.mail.MailboxScreen;
import io.github.steaf23.ancientwarfare.client.automation.warehouse.StockSignScreen;
import io.github.steaf23.ancientwarfare.client.automation.warehouse.WarehouseCraftingScreen;
import io.github.steaf23.ancientwarfare.client.automation.warehouse.WarehouseInterfaceScreen;
import io.github.steaf23.ancientwarfare.client.automation.warehouse.WarehouseStorageScreen;
import io.github.steaf23.ancientwarfare.client.automation.warehouse.WarehouseScreen;
import io.github.steaf23.ancientwarfare.client.automation.AutoCraftingScreen;
import io.github.steaf23.ancientwarfare.client.automation.StirlingGeneratorScreen;
import io.github.steaf23.ancientwarfare.client.core.crafting.EngineeringStationScreen;
import io.github.steaf23.ancientwarfare.client.core.research.ResearchStationScreen;
import io.github.steaf23.ancientwarfare.client.worksite.core.WorksiteScreen;
import io.github.steaf23.ancientwarfare.client.npc.gui.PlayerOwnedNpcScreen;
import io.github.steaf23.ancientwarfare.client.npc.gui.TownHallScreen;
import io.github.steaf23.ancientwarfare.client.structure.gui.AdvancedSpawnerScreen;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import io.github.steaf23.ancientwarfare.structure.menu.AdvancedSpawnerContainerMenu;
import io.github.steaf23.ancientwarfare.client.npc.gui.TradeScreen;
import io.github.steaf23.ancientwarfare.client.vehicle.VehicleScreen;
import net.minecraft.client.gui.screens.MenuScreens;

public class AWScreens {

	public static void initialize() {
		MenuScreens.<AdvancedSpawnerContainerMenu, AdvancedSpawnerScreen>register(AWContainerMenus.ADVANCED_SPAWNER,  (container, inv, title) -> new AdvancedSpawnerScreen(container, title));
		MenuScreens.register(AWContainerMenus.TOWN_HALL, TownHallScreen::new);
		MenuScreens.register(AWContainerMenus.WORKSITE, WorksiteScreen::new);
		MenuScreens.register(AWContainerMenus.RESEARCH_STATION, ResearchStationScreen::new);
		MenuScreens.register(AWContainerMenus.DRAFTING_STATION, DraftingStationScreen::new);
		MenuScreens.register(AWContainerMenus.ENGINEERING_STATION, EngineeringStationScreen::new);
		MenuScreens.register(AWContainerMenus.AUTO_CRAFTING, AutoCraftingScreen::new);
		MenuScreens.register(AWContainerMenus.STIRLING_GENERATOR, StirlingGeneratorScreen::new);

		MenuScreens.register(AWContainerMenus.WAREHOUSE_CONTROL, WarehouseScreen::new);
		MenuScreens.register(AWContainerMenus.WAREHOUSE_STORAGE, WarehouseStorageScreen::new);
		MenuScreens.register(AWContainerMenus.WAREHOUSE_INTERFACE, WarehouseInterfaceScreen::new);
		MenuScreens.register(AWContainerMenus.WAREHOUSE_CRAFTING, WarehouseCraftingScreen::new);
		MenuScreens.register(AWContainerMenus.MAILBOX, MailboxScreen::new);
		MenuScreens.register(AWContainerMenus.CHUNK_LOADER, ChunkLoaderScreen::new);
		MenuScreens.register(AWContainerMenus.STOCK_SIGN, StockSignScreen::new);

		MenuScreens.register(AWContainerMenus.TRADE, TradeScreen::new);
		MenuScreens.register(AWContainerMenus.VEHICLE, VehicleScreen::new);
		MenuScreens.register(AWContainerMenus.NPC, PlayerOwnedNpcScreen::new);
	}

}
