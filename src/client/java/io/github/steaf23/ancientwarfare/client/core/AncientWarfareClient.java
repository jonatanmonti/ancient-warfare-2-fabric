package io.github.steaf23.ancientwarfare.client.core;

import io.github.steaf23.ancientwarfare.structure.block.decor.StakeBlockEntity;
import io.github.steaf23.ancientwarfare.client.structure.editor.StakeScreen;
import io.github.steaf23.ancientwarfare.client.structure.gate.GateScreen;
import io.github.steaf23.ancientwarfare.structure.gate.GateControl;
import io.github.steaf23.ancientwarfare.npc.faction.FactionSync;
import io.github.steaf23.ancientwarfare.client.structure.LootLabelOverlay;
import io.github.steaf23.ancientwarfare.client.npc.gui.TradeSetupScreen;
import io.github.steaf23.ancientwarfare.npc.trade.TradeSetup;
import io.github.steaf23.ancientwarfare.client.automation.warehouse.FilterScreen;
import io.github.steaf23.ancientwarfare.structure.item.LootPlacerItem;
import io.github.steaf23.ancientwarfare.client.structure.gui.LootPlacerScreen;
import io.github.steaf23.ancientwarfare.structure.level.StructureBoxes;
import io.github.steaf23.ancientwarfare.client.structure.StructureBoxOverlay;
import io.github.steaf23.ancientwarfare.client.npc.render.item.OrderOverlay;
import net.minecraft.client.Minecraft;
import io.github.steaf23.ancientwarfare.client.core.manual.ManualScreen;
import io.github.steaf23.ancientwarfare.core.manual.ManualItem;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePayloads;
import io.github.steaf23.ancientwarfare.structure.builder.DraftingStationMenu;
import io.github.steaf23.ancientwarfare.structure.protection.StructureProtection;
import io.github.steaf23.ancientwarfare.client.structure.builder.SelectStructureScreen;
import io.github.steaf23.ancientwarfare.client.structure.builder.SaveScanScreen;
import io.github.steaf23.ancientwarfare.client.structure.builder.StructurePreviewRenderer;
import io.github.steaf23.ancientwarfare.client.structure.editor.SoundBlockScreen;
import io.github.steaf23.ancientwarfare.client.structure.editor.StatueScreen;
import io.github.steaf23.ancientwarfare.structure.block.sound.SoundBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.statue.StatueBlockEntity;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePreview;
import io.github.steaf23.ancientwarfare.structure.editor.EditorPayloads;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import io.github.steaf23.ancientwarfare.client.vehicle.SelectAmmoScreen;
import io.github.steaf23.ancientwarfare.client.vehicle.VehicleHud;
import io.github.steaf23.ancientwarfare.client.vehicle.VehicleKeys;
import io.github.steaf23.ancientwarfare.client.vehicle.VehicleOverlay;
import io.github.steaf23.ancientwarfare.vehicle.VehiclePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import java.util.List;
import io.github.steaf23.ancientwarfare.client.structure.CornerOverlay;
import io.github.steaf23.ancientwarfare.automation.mail.MailboxMenu;
import io.github.steaf23.ancientwarfare.automation.mail.MailboxNamesPayload;
import io.github.steaf23.ancientwarfare.automation.warehouse.StoredItemsMenu;
import io.github.steaf23.ancientwarfare.automation.warehouse.StoredItemsPayload;
import io.github.steaf23.ancientwarfare.npc.order.OpenOrderPayload;
import io.github.steaf23.ancientwarfare.client.npc.gui.OrderScreen;
import io.github.steaf23.ancientwarfare.client.npc.NpcCommandKey;
import com.google.gson.Gson;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import io.github.steaf23.ancientwarfare.client.core.registry.AWBlockEntityRenderers;
import io.github.steaf23.ancientwarfare.client.core.registry.AWRenderer;
import io.github.steaf23.ancientwarfare.client.core.registry.AWScreens;
import io.github.steaf23.ancientwarfare.client.core.research.ResearchScreen;
import io.github.steaf23.ancientwarfare.client.datagen.ModelDatagenHelper;
import io.github.steaf23.ancientwarfare.client.npc.gui.SelectedUnitsElement;
import io.github.steaf23.ancientwarfare.client.npc.render.entity.NpcModel;
import io.github.steaf23.ancientwarfare.client.npc.render.entity.NpcModels;
import io.github.steaf23.ancientwarfare.client.npc.render.item.CommandBatonOverlay;
import io.github.steaf23.ancientwarfare.client.worksite.surveykit.DrawSurveyKitInWorld;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.research.ResearchBookPayload;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationMenu;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationPayload;
import net.fabricmc.api.ClientModInitializer;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
//? if <=1.21.11 {
/*import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
*///?} else {
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
//?}
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import io.github.steaf23.ancientwarfare.npc.trade.TradeMenu;
import io.github.steaf23.ancientwarfare.npc.trade.TradeOffersPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;

import java.io.IOException;
import java.text.ParseException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Predicate;

public class AncientWarfareClient implements ClientModInitializer {
	private static final int HIGHLIGHT_MILLIS = 10_000;


	@Override
	public void onInitializeClient() {
		FilterScreen.initialize();
		ModelDatagenHelper.initialize();

		AWScreens.initialize();
		AWRenderer.initialize();
		AWBlockEntityRenderers.initialize();
		ManualItem.setOpener(() -> Minecraft.getInstance().setScreenAndShow(new ManualScreen()));
		NpcCommandKey.initialize();
		LootLabelOverlay.initialize();
		VehicleKeys.initialize();

		//?if <=1.21.11 {
		/*BlockRenderLayerMap.putBlock(AWBlocks.ADVANCED_SPAWNER, ChunkSectionLayer.CUTOUT);

		WorldRenderEvents.AFTER_ENTITIES.register(CommandBatonOverlay::renderOutlineBoxes);
		*///?} else {
		LevelRenderEvents.COLLECT_SUBMITS.register(CommandBatonOverlay::renderOutlineBoxes);
		LevelRenderEvents.COLLECT_SUBMITS.register(OrderOverlay::draw);
		LevelRenderEvents.COLLECT_SUBMITS.register(DrawSurveyKitInWorld::drawSurveyKit);
		LevelRenderEvents.COLLECT_SUBMITS.register(CornerOverlay::draw);
		LevelRenderEvents.COLLECT_SUBMITS.register(StructureBoxOverlay::draw);
		LevelRenderEvents.COLLECT_SUBMITS.register(VehicleOverlay::draw);
		//?}

		ClientPlayNetworking.registerGlobalReceiver(ResearchBookPayload.ID, (payload, context) -> {
			context.client().setScreenAndShow(new ResearchScreen(payload, null));
		});
		ClientPlayNetworking.registerGlobalReceiver(OpenOrderPayload.ID, (payload, context) -> {
			context.client().setScreenAndShow(new OrderScreen(payload.hand(), context.player().getItemInHand(payload.hand())));
		});
		ClientPlayNetworking.registerGlobalReceiver(TradeSetup.Show.ID, (payload, context) -> TradeSetupScreen.onShow(context.client(), payload));
		ClientPlayNetworking.registerGlobalReceiver(TradeOffersPayload.ID, (payload, context) -> {
			if (context.player().containerMenu instanceof TradeMenu menu && menu.containerId == payload.containerId()) {
				menu.setOffers(payload.offers());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(MailboxNamesPayload.ID, (payload, context) -> {
			if (context.player().containerMenu instanceof MailboxMenu menu && menu.containerId == payload.containerId()) {
				menu.setNames(payload.names());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(StoredItemsPayload.ID, (payload, context) -> {
			if (context.player().containerMenu instanceof StoredItemsMenu menu && menu.containerId == payload.containerId()) {
				menu.update(payload);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(StructureBoxes.Shown.ID, (payload, _) -> StructureBoxOverlay.setBoxes(payload.boxes()));
		ClientPlayConnectionEvents.DISCONNECT.register((_, _) -> StructureBoxOverlay.setBoxes(List.of()));
		ClientPlayNetworking.registerGlobalReceiver(StructurePayloads.StructureList.ID, (payload, context) ->
				context.client().setScreenAndShow(new SelectStructureScreen(context.client().gui.screen(), payload.structures())));
		ClientPlayNetworking.registerGlobalReceiver(VehiclePayloads.AmmoList.ID, (payload, context) -> context.client().setScreenAndShow(new SelectAmmoScreen(payload.counts())));
		ClientPlayNetworking.registerGlobalReceiver(StructurePayloads.OpenLootPlacer.ID, (payload, context) -> context.client().setScreenAndShow(new LootPlacerScreen(payload.tables(), LootPlacerItem.held(context.player()))));
		ClientPlayNetworking.registerGlobalReceiver(StructurePayloads.OpenScanner.ID, (payload, context) -> context.client().setScreenAndShow(new SaveScanScreen(payload)));
		ClientPlayNetworking.registerGlobalReceiver(StructurePreview.Blocks.ID, (payload, _) -> StructurePreviewRenderer.receive(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((_, _) -> StructurePreviewRenderer.clear());
		ClientPlayNetworking.registerGlobalReceiver(GateControl.Open.ID, (payload, context) -> context.client().setScreenAndShow(new GateScreen(payload)));
		ClientPlayNetworking.registerGlobalReceiver(FactionSync.Known.ID, (payload, _) -> payload.receive());
		ClientPlayNetworking.registerGlobalReceiver(FactionSync.Hostile.ID, (payload, _) -> payload.receive());
		ClientPlayNetworking.registerGlobalReceiver(EditorPayloads.Open.ID, (payload, context) -> {
			switch (context.player().level().getBlockEntity(payload.pos())) {
				case SoundBlockEntity sounds -> context.client().setScreenAndShow(new SoundBlockScreen(payload.pos(), sounds.settings()));
				case StakeBlockEntity stake -> context.client().setScreenAndShow(new StakeScreen(stake));
				case StatueBlockEntity statue -> context.client().setScreenAndShow(new StatueScreen(statue));
				case null, default -> {
				}
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(EditorPayloads.Highlight.ID, (payload, context) -> {
			try (var _ = context.client().collectPerTickGizmos()) {
				Gizmos.cuboid(payload.pos(), GizmoStyle.stroke(0xffff4040, 4)).setAlwaysOnTop().persistForMillis(HIGHLIGHT_MILLIS);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(StructurePayloads.DraftingStatus.ID, (payload, context) -> {
			if (context.player().containerMenu instanceof DraftingStationMenu menu && menu.containerId == payload.containerId()) {
				menu.setStatus(payload);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(StructureProtection.ProtectedBoxes.ID, (payload, _) -> StructureProtection.clientBoxes = payload.boxes());
		ClientPlayConnectionEvents.DISCONNECT.register((_, _) -> StructureProtection.clientBoxes = List.of());
		ClientPlayNetworking.registerGlobalReceiver(ResearchStationPayload.ID, (payload, context) -> {
			if (context.player().containerMenu instanceof ResearchStationMenu menu && menu.containerId == payload.containerId()) {
				menu.setStatus(payload.status());
			}
		});

		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(AncientWarfare.id("npc_models"),
				(currentReload, taskExecutor, preparationBarrier, reloadExecutor) -> {
					ResourceManager manager = currentReload.resourceManager();
					return CompletableFuture.supplyAsync(() -> {
							Map<Identifier, NpcModel> models = new HashMap<>();
							Map<Identifier, Resource> files = manager.listResources("npcs", _ -> true);
							for (Identifier file : files.keySet()) {
								Identifier npcId = Identifier.fromNamespaceAndPath(file.getNamespace(), file.getPath().substring("npcs/".length(), file.getPath().length() - ".json".length()));
								try {
									NpcModel model = NpcModel.CODEC.decode(JsonOps.INSTANCE, GsonHelper.parse(files.get(file).openAsReader())).getOrThrow().getFirst();
									models.put(npcId, model);
								} catch (IOException e) {
									throw new RuntimeException("Could not parse ancientwarfare npc model with id " + npcId);
								}
							}
							return models;
						}, reloadExecutor)
							.thenCompose(preparationBarrier::wait)
							.thenAcceptAsync(NpcModels::setModels);
				});

		SelectedUnitsElement element = new SelectedUnitsElement();
		HudElementRegistry.addLast(AncientWarfare.id("selected_units"), element);
		HudElementRegistry.addLast(AncientWarfare.id("vehicle"), new VehicleHud());
	}
}
