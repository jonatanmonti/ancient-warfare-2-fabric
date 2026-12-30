package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.ArrayList;
import java.util.List;

/** Goes through every tab of the creative inventory, and draws every item of the mod with its tooltip. */
class CreativeTest {

	static void run(ClientGameTestContext context, TestSingleplayerContext game) {
		if (!SmokeTest.shouldRun("creative")) {
			return;
		}
		game.getServer().runCommand("gamemode creative @a");
		context.waitTicks(10);
		context.runOnClient(client -> client.setScreenAndShow(new CreativeModeInventoryScreen(client.player, client.player.connection.enabledFeatures(), true)));
		context.waitTicks(5);

		List<CreativeModeTab> tabs = context.computeOnClient(_ -> List.copyOf(CreativeModeTabs.tabs()));
		List<ItemStack> ours = new ArrayList<>();
		int own = 0;
		for (CreativeModeTab tab : tabs) {
			context.runOnClient(client -> {
				CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) client.gui.screen();
				screen.switchToPage(screen.getPage(tab));
				screen.setSelectedTab(tab);
				SmokeTest.check(screen.getSelectedTab() == tab, "The tab " + tab.getDisplayName().getString() + " did not open");
			});
			context.waitTicks(2);
			if (!BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab).getNamespace().equals(AncientWarfare.MOD_ID)) {
				continue;
			}
			own++;
			ours.addAll(tab.getDisplayItems());
			context.takeScreenshot("creative_tab_" + own);
			// Every page, because an item only fails when it is drawn.
			for (int row = 0; row < tab.getDisplayItems().size() / 9; row += 5) {
				context.runOnClient(client -> {
					for (int i = 0; i < 5; i++) {
						client.gui.screen().mouseScrolled(client.gui.screen().width / 2.0, client.gui.screen().height / 2.0, 0, -1);
					}
				});
				context.waitTick();
			}
			context.takeScreenshot("creative_tab_" + own + "_end");
		}
		SmokeTest.check(own == 2 && ours.size() > 300, "Expected the two tabs of the mod, found " + own + " with " + ours.size() + " items");
		context.runOnClient(client -> {
			for (ItemStack stack : ours) {
				stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.ADVANCED);
			}
		});
		context.setScreen(() -> null);
		System.out.println("CREATIVE " + tabs.size() + " tabs, " + ours.size() + " items of the mod");
	}
}
