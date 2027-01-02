package io.github.steaf23.ancientwarfare.core;

import io.github.steaf23.ancientwarfare.structure.gate.GateControl;
import io.github.steaf23.ancientwarfare.npc.faction.FactionSync;
import io.github.steaf23.ancientwarfare.structure.loot.LootLabel;
import io.github.steaf23.ancientwarfare.npc.trade.TradeSetup;
import io.github.steaf23.ancientwarfare.core.util.Ownership;
import io.github.steaf23.ancientwarfare.structure.item.LootPlacerItem;
import io.github.steaf23.ancientwarfare.structure.item.SpawnerItemPayload;
import io.github.steaf23.ancientwarfare.structure.level.StructureBoxes;
import io.github.steaf23.ancientwarfare.structure.scanner.ScannerTracker;
import io.github.steaf23.ancientwarfare.core.research.ResearchCommand;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.SpawnerRespawn;
import io.github.steaf23.ancientwarfare.npc.command.BatonModePayload;
import io.github.steaf23.ancientwarfare.automation.torque.ForeignEnergy;
import io.github.steaf23.ancientwarfare.structure.editor.EditorPayloads;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePayloads;
import io.github.steaf23.ancientwarfare.structure.loot.InjectedLoot;
import io.github.steaf23.ancientwarfare.structure.protection.StructureProtection;
import io.github.steaf23.ancientwarfare.structure.template.StructureCommand;
import io.github.steaf23.ancientwarfare.automation.mail.MailboxNamesPayload;
import io.github.steaf23.ancientwarfare.automation.warehouse.StoredItemsPayload;
import io.github.steaf23.ancientwarfare.core.util.ChunkLoaders;
import io.github.steaf23.ancientwarfare.npc.command.NpcCommandPayload;
import io.github.steaf23.ancientwarfare.npc.order.EditOrderPayload;
import io.github.steaf23.ancientwarfare.npc.order.OpenOrderPayload;
import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import io.github.steaf23.ancientwarfare.core.network.ExtendedScreenUpdatePayload;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.registry.AWRecipes;
import io.github.steaf23.ancientwarfare.core.registry.AWSounds;
import io.github.steaf23.ancientwarfare.core.registry.AWStructures;
import io.github.steaf23.ancientwarfare.core.registry.Factions;
import io.github.steaf23.ancientwarfare.core.registry.WorksiteRequirements;
import io.github.steaf23.ancientwarfare.core.registry.WorksiteUpgrades;
import io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities;
import io.github.steaf23.ancientwarfare.core.research.ResearchBookPayload;
import io.github.steaf23.ancientwarfare.core.research.ResearchGoal;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationPayload;
import io.github.steaf23.ancientwarfare.structure.block.wardedblock.WardedBlockEntity;
import io.github.steaf23.ancientwarfare.vehicle.VehiclePayloads;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import io.github.steaf23.ancientwarfare.npc.entity.ai.MonsterTargets;
import io.github.steaf23.ancientwarfare.npc.faction.FactionCommand;
import io.github.steaf23.ancientwarfare.npc.faction.NpcSounds;
import io.github.steaf23.ancientwarfare.npc.order.OrderItem;
import io.github.steaf23.ancientwarfare.npc.trade.TradeOffersPayload;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;

public class AncientWarfare implements ModInitializer {

	public static final String MOD_ID = "ancientwarfare";

	public static final int ONE_SECOND = 20;

	@Override
	public void onInitialize() {
		AWConfig.load();
		WorksiteRequirements.initialize();
		WorksiteUpgrades.initialize();
		ChunkLoaders.initialize();
		AWSounds.initialize();
		NpcSounds.initialize();
		AWComponents.initialize();
		AWItems.initialize();
		AWBlocks.initialize();
		AWBlockEntities.initialize();
		AWContainerMenus.initialize();
		AWRecipes.initialize();
		ResearchGoal.initialize();
		Factions.initialize();
		AWEntities.initialize();
		AWStructures.initialize();

		//~ if <=1.21.11 'serverboundPlay' -> 'playC2S' {
		PayloadTypeRegistry.serverboundPlay().register(ExtendedScreenUpdatePayload.ID, ExtendedScreenUpdatePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(NpcCommandPayload.ID, NpcCommandPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(BatonModePayload.ID, BatonModePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SpawnerItemPayload.ID, SpawnerItemPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(EditOrderPayload.ID, EditOrderPayload.CODEC);
		//~}
		//~ if <=1.21.11 'clientboundPlay' -> 'playS2C' {
		PayloadTypeRegistry.clientboundPlay().register(ResearchBookPayload.ID, ResearchBookPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ResearchStationPayload.ID, ResearchStationPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenOrderPayload.ID, OpenOrderPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(TradeOffersPayload.ID, TradeOffersPayload.CODEC);
		TradeSetup.initialize();
		LootLabel.initialize();
		FactionSync.initialize();
		PayloadTypeRegistry.clientboundPlay().register(MailboxNamesPayload.ID, MailboxNamesPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(StoredItemsPayload.ID, StoredItemsPayload.CODEC);
		//~}
		ServerPlayNetworking.registerGlobalReceiver(ExtendedScreenUpdatePayload.ID, (payload, context) -> {
			context.server().execute(() -> {
				AbstractContainerMenu handler = context.player().containerMenu;
				if (handler.containerId == payload.syncId() && handler instanceof ExtendedContainerMenu extendedHandler) {
					extendedHandler.applyClientUpdate(context.player(), payload.update());
				}
			});
		});

		ServerPlayNetworking.registerGlobalReceiver(SpawnerItemPayload.ID, (payload, context) -> payload.handle(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(BatonModePayload.ID, (payload, context) -> payload.handle(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(NpcCommandPayload.ID, (payload, context) -> payload.command().handle(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(EditOrderPayload.ID, (payload, context) -> payload.handle(context.player()));

		FactionCommand.initialize();
		ResearchCommand.initialize();
		ScannerTracker.initialize();
		StructureBoxes.initialize();
		MonsterTargets.initialize();

		// An order is written by using it on a block, so that shouldn't open a chest.
		UseBlockCallback.EVENT.register((player, _, hand, hit) -> {
			ItemStack stack = player.getItemInHand(hand);
			return (stack.getItem() instanceof OrderItem<?> || LootPlacerItem.fills(stack, player, hit.getBlockPos())) && !player.isSpectator() ? stack.useOn(new UseOnContext(player, hand, hit)) : InteractionResult.PASS;
		});

		ForeignEnergy.initialize();
		StructurePayloads.initialize();
		EditorPayloads.initialize();
		GateControl.initialize();
		VehiclePayloads.initialize();
		InjectedLoot.initialize();
		StructureProtection.initialize();
		SpawnerRespawn.initialize();
		Ownership.initialize();
		StructureCommand.initialize();

		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> {
			if (!level.isClientSide() && player.isCreative()) {
				if (be instanceof WardedBlockEntity wardedBlockEntity) {
					wardedBlockEntity.restore();
					return false;
				}
			}
			return true;
		});
	}

	public static Identifier id(String name) {
		return Identifier.fromNamespaceAndPath(MOD_ID, name);
	}
}
