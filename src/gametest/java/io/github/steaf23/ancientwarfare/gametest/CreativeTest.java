package io.github.steaf23.ancientwarfare.gametest;

import java.util.TreeSet;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Set;
import java.util.Map;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.Minecraft;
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
		browse(context);
	}

	static void browse(ClientGameTestContext context) {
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
			int page = 0;
			for (int row = 0; row < tab.getDisplayItems().size() / 9; row += 5) {
				context.takeScreenshot("creative_page_" + own + "_" + page++);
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
				String text = String.join(" | ", stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL).stream().map(line -> line.getString()).toList());
				System.out.println("TOOLTIP " + BuiltInRegistries.ITEM.getKey(stack.getItem()) + ": " + text);
				SmokeTest.check(!text.contains("ancientwarfare."), "Text without translation: " + text);
			}
		});
		context.runOnClient(client -> testLooks(client, ours));
		context.setScreen(() -> null);
		System.out.println("CREATIVE " + tabs.size() + " tabs, " + ours.size() + " items of the mod");
	}

	/** Whatever has another name has to look different too. Npcs of a faction only show what they do, and research notes say it in their name, like in the original. */
	private static void testLooks(Minecraft client, List<ItemStack> ours) {
		Map<Object, Set<String>> looks = new HashMap<>();
		Set<Object> npcs = new HashSet<>();
		for (ItemStack stack : ours) {
			TrackingItemStackRenderState state = new TrackingItemStackRenderState();
			client.getItemModelResolver().updateForTopItem(state, stack, ItemDisplayContext.GUI, client.level, null, 0);
			SmokeTest.check(!state.isEmpty(), stack.getHoverName().getString() + " looks like nothing");
			if (stack.is(AWItems.FACTION_NPC_SPAWNER)) {
				npcs.add(state.getModelIdentity());
			} else if (!stack.is(AWItems.RESEARCH_NOTE)) {
				looks.computeIfAbsent(state.getModelIdentity(), _ -> new TreeSet<>()).add(stack.getHoverName().getString());
			}
		}
		List<Set<String>> same = looks.values().stream().filter(names -> names.size() > 1).toList();
		System.out.println("CREATIVE " + looks.size() + " looks and " + npcs.size() + " of npcs of factions, the same are " + same);
		SmokeTest.check(npcs.size() > 250, "The npcs of the factions look the same: " + npcs.size());
		SmokeTest.check(same.stream().allMatch(names -> names.size() == 2 && names.contains("Worker NPC") || names.size() == 2 && names.contains("Combat NPC")), "These look the same: " + same);
	}
}
