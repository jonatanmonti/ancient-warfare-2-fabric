package io.github.steaf23.ancientwarfare.client.core.registry;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.WritableRegistry;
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
	private static final WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> SCREENS = (WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;

	public static void initialize() {
		MenuScreens.<AdvancedSpawnerContainerMenu, AdvancedSpawnerScreen>register(SCREENS, AWContainerMenus.ADVANCED_SPAWNER,  (container, inv, title) -> new AdvancedSpawnerScreen(container, title));
		MenuScreens.register(SCREENS, AWContainerMenus.TOWN_HALL, TownHallScreen::new);
		MenuScreens.register(SCREENS, AWContainerMenus.WORKSITE, WorksiteScreen::new);
		MenuScreens.register(SCREENS, AWContainerMenus.RESEARCH_STATION, ResearchStationScreen::new);
		MenuScreens.register(SCREENS, AWContainerMenus.DRAFTING_STATION, DraftingStationScreen::new);
		MenuScreens.register(SCREENS, AWContainerMenus.ENGINEERING_STATION, EngineeringStationScreen::new);
		MenuScreens.register(SCREENS, AWContainerMenus.AUTO_CRAFTING, AutoCraftingScreen::new);
		MenuScreens.register(SCREENS, AWContainerMenus.STIRLING_GENERATOR, StirlingGeneratorScreen::new);

		MenuScreens.register(SCREENS, AWContainerMenus.WAREHOUSE_CONTROL, WarehouseScreen::new);
		MenuScreens.register(SCREENS, AWContainerMenus.WAREHOUSE_STORAGE, WarehouseStorageScreen::new);
		MenuScreens.register(SCREENS, AWContainerMenus.WAREHOUSE_INTERFACE, WarehouseInterfaceScreen::new);
		MenuScreens.register(SCREENS, AWContainerMenus.WAREHOUSE_CRAFTING, WarehouseCraftingScreen::new);
		MenuScreens.register(SCREENS, AWContainerMenus.MAILBOX, MailboxScreen::new);
		MenuScreens.register(SCREENS, AWContainerMenus.CHUNK_LOADER, ChunkLoaderScreen::new);
		MenuScreens.register(SCREENS, AWContainerMenus.STOCK_SIGN, StockSignScreen::new);

		MenuScreens.register(SCREENS, AWContainerMenus.TRADE, TradeScreen::new);
		MenuScreens.register(SCREENS, AWContainerMenus.VEHICLE, VehicleScreen::new);
		MenuScreens.register(SCREENS, AWContainerMenus.NPC, PlayerOwnedNpcScreen::new);
	}

}
