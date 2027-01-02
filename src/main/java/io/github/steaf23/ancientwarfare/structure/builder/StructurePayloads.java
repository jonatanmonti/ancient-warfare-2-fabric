package io.github.steaf23.ancientwarfare.structure.builder;

import io.github.steaf23.ancientwarfare.structure.loot.LootSettings;
import net.minecraft.resources.ResourceKey;
import net.minecraft.nbt.NbtAccounter;
import io.github.steaf23.ancientwarfare.structure.town.TownBuilderItem;
import io.github.steaf23.ancientwarfare.structure.town.TownTemplate;
import io.github.steaf23.ancientwarfare.structure.town.TownLibrary;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.structure.item.LootPlacerItem;
import io.github.steaf23.ancientwarfare.structure.scanner.ScanSettings;
import io.github.steaf23.ancientwarfare.structure.scanner.ScannerBlockEntity;
import io.github.steaf23.ancientwarfare.structure.scanner.StructureScannerItem;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.List;

public final class StructurePayloads {

	private StructurePayloads() {
	}

	public record Entry(Identifier id, String name) {
		private static final StreamCodec<ByteBuf, Entry> CODEC = StreamCodec.composite(
				Identifier.STREAM_CODEC, Entry::id,
				ByteBufCodecs.STRING_UTF8, Entry::name,
				Entry::new);
	}

	/** The structures to choose from. The client doesn't know them otherwise. */
	public record StructureList(List<Entry> structures) implements CustomPacketPayload {
		public static final Type<StructureList> ID = new Type<>(AncientWarfare.id("structure_list"));
		public static final StreamCodec<ByteBuf, StructureList> CODEC = Entry.CODEC.apply(ByteBufCodecs.list()).map(StructureList::new, StructureList::structures);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	/** A player at a drafting station wants to see the structures. */
	public record RequestList() implements CustomPacketPayload {
		public static final Type<RequestList> ID = new Type<>(AncientWarfare.id("request_structures"));
		public static final StreamCodec<ByteBuf, RequestList> CODEC = StreamCodec.unit(new RequestList());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	/** The choice of a player, for the drafting station that is open or for the builder in the hand. */
	public record Choose(Identifier id) implements CustomPacketPayload {
		public static final Type<Choose> ID = new Type<>(AncientWarfare.id("choose_structure"));
		public static final StreamCodec<ByteBuf, Choose> CODEC = Identifier.STREAM_CODEC.map(Choose::new, Choose::id);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	/**
	 * Shows the settings of a scanner.
	 *
	 * @param block the block that keeps the scanner, or nothing when the player holds it
	 * @param ready whether it knows what to save
	 */
	public record OpenScanner(Optional<BlockPos> block, ScanSettings settings, boolean ready, boolean showsBox) implements CustomPacketPayload {
		public static final Type<OpenScanner> ID = new Type<>(AncientWarfare.id("open_scanner"));
		public static final StreamCodec<ByteBuf, OpenScanner> CODEC = StreamCodec.composite(
				ByteBufCodecs.optional(BlockPos.STREAM_CODEC), OpenScanner::block,
				ByteBufCodecs.fromCodec(ScanSettings.CODEC, NbtAccounter::defaultQuota), OpenScanner::settings,
				ByteBufCodecs.BOOL, OpenScanner::ready,
				ByteBufCodecs.BOOL, OpenScanner::showsBox,
				OpenScanner::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public enum ScanAction {
		/** Only remembers the settings. */
		KEEP,
		SAVE,
		/** Builds what was saved with that name again, only for the block. */
		RESTORE
	}

	public record SaveScan(Optional<BlockPos> block, ScanSettings settings, boolean showsBox, ScanAction action) implements CustomPacketPayload {
		public static final Type<SaveScan> ID = new Type<>(AncientWarfare.id("save_scan"));
		public static final StreamCodec<ByteBuf, SaveScan> CODEC = StreamCodec.composite(
				ByteBufCodecs.optional(BlockPos.STREAM_CODEC), SaveScan::block,
				ByteBufCodecs.fromCodec(ScanSettings.CODEC, NbtAccounter::defaultQuota), SaveScan::settings,
				ByteBufCodecs.BOOL, SaveScan::showsBox,
				ByteBufCodecs.VAR_INT.map(id -> ScanAction.values()[Math.floorMod(id, ScanAction.values().length)], ScanAction::ordinal), SaveScan::action,
				SaveScan::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	/** Shows the settings of the item that places loot. */
	public record OpenLootPlacer(List<Identifier> tables) implements CustomPacketPayload {
		public static final Type<OpenLootPlacer> ID = new Type<>(AncientWarfare.id("open_loot_placer"));
		public static final StreamCodec<ByteBuf, OpenLootPlacer> CODEC = Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()).map(OpenLootPlacer::new, OpenLootPlacer::tables);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public record SaveLootPlacer(LootSettings settings, Identifier container) implements CustomPacketPayload {
		public static final Type<SaveLootPlacer> ID = new Type<>(AncientWarfare.id("save_loot_placer"));
		public static final StreamCodec<ByteBuf, SaveLootPlacer> CODEC = StreamCodec.composite(
				ByteBufCodecs.fromCodec(LootSettings.CODEC, NbtAccounter::defaultQuota), SaveLootPlacer::settings,
				Identifier.STREAM_CODEC, SaveLootPlacer::container,
				SaveLootPlacer::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	/** What a drafting station does right now. */
	public record DraftingStatus(int containerId, String name, boolean started, int total, List<BuildMaterials.Material> missing) implements CustomPacketPayload {
		public static final Type<DraftingStatus> ID = new Type<>(AncientWarfare.id("drafting_status"));
		private static final StreamCodec<RegistryFriendlyByteBuf, List<BuildMaterials.Material>> MATERIALS_CODEC = BuildMaterials.Material.STREAM_CODEC.apply(ByteBufCodecs.list());
		public static final StreamCodec<RegistryFriendlyByteBuf, DraftingStatus> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, DraftingStatus::containerId,
				ByteBufCodecs.STRING_UTF8, DraftingStatus::name,
				ByteBufCodecs.BOOL, DraftingStatus::started,
				ByteBufCodecs.VAR_INT, DraftingStatus::total,
				MATERIALS_CODEC, DraftingStatus::missing,
				DraftingStatus::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(StructureList.ID, StructureList.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenScanner.ID, OpenScanner.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(DraftingStatus.ID, DraftingStatus.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenLootPlacer.ID, OpenLootPlacer.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SaveLootPlacer.ID, SaveLootPlacer.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(SaveLootPlacer.ID, (payload, context) -> LootPlacerItem.save(context.player(), payload.settings(), payload.container()));
		PayloadTypeRegistry.serverboundPlay().register(RequestList.ID, RequestList.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Choose.ID, Choose.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SaveScan.ID, SaveScan.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(RequestList.ID, (_, context) -> {
			if (context.player().containerMenu instanceof DraftingStationMenu) {
				sendList(context.player(), true);
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(Choose.ID, (payload, context) -> choose(context.player(), payload.id()));
		ServerPlayNetworking.registerGlobalReceiver(SaveScan.ID, (payload, context) -> handleScan(context.player(), payload));
		PayloadTypeRegistry.serverboundPlay().register(StructurePreview.Request.ID, StructurePreview.Request.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(StructurePreview.Blocks.ID, StructurePreview.Blocks.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(StructurePreview.Request.ID, (payload, context) -> {
			StructurePreview.Blocks preview = StructurePreview.create(context.player(), payload.id());
			if (preview != null) {
				context.responseSender().sendPacket(preview);
			}
		});
	}

	/** For a scanner in the hand of the player. */
	public static void openScanner(ServerPlayer player, ItemStack scanner) {
		ServerPlayNetworking.send(player, new OpenScanner(Optional.empty(), scanner.getOrDefault(AWComponents.SCAN_SETTINGS, ScanSettings.DEFAULT), StructureScannerItem.isReady(scanner), false));
	}

	public static void openScanner(ServerPlayer player, ScannerBlockEntity block) {
		ItemStack scanner = block.scanner();
		ServerPlayNetworking.send(player, new OpenScanner(Optional.of(block.getBlockPos()), scanner.getOrDefault(AWComponents.SCAN_SETTINGS, ScanSettings.DEFAULT), StructureScannerItem.isReady(scanner), block.showsBox()));
	}

	private static void handleScan(ServerPlayer player, SaveScan payload) {
		ScanSettings settings = payload.settings().forPlayer(player.isCreative());
		if (payload.block().isEmpty()) {
			ItemStack held = StructureScannerItem.held(player);
			if (held.is(AWItems.STRUCTURE_SCANNER)) {
				held.set(AWComponents.SCAN_SETTINGS, settings);
				if (payload.action() == ScanAction.SAVE) {
					StructureScannerItem.save(player, settings);
				}
			}
			return;
		}
		BlockPos pos = payload.block().get();
		if (!player.level().isLoaded(pos) || !player.isWithinBlockInteractionRange(pos, 4) || !(player.level().getBlockEntity(pos) instanceof ScannerBlockEntity block) || block.scanner().isEmpty()) {
			return;
		}
		block.scanner().set(AWComponents.SCAN_SETTINGS, settings);
		block.setShowsBox(payload.showsBox());
		if (payload.action() == ScanAction.SAVE) {
			StructureScannerItem.save(player, block.scanner(), settings);
		} else if (payload.action() == ScanAction.RESTORE && player.isCreative() && !block.restore((ServerLevel) player.level(), settings.name())) {
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.structure.not_found", settings.name()));
		}
	}

	/** Every loot table, for the item that places loot. */
	public static void openLootPlacer(ServerPlayer player) {
		ServerPlayNetworking.send(player, new OpenLootPlacer(player.level().getServer().reloadableRegistries().lookup().lookupOrThrow(Registries.LOOT_TABLE).listElementIds()
				.map(ResourceKey::identifier).filter(id -> !id.getPath().startsWith("blocks/") && !id.getPath().startsWith("entities/")).toList()));
	}

	static void sendList(ServerPlayer player, boolean onlySurvival) {
		Collection<StructureHeader> structures = onlySurvival ? StructureLibrary.survival() : StructureLibrary.all();
		ServerPlayNetworking.send(player, new StructureList(structures.stream().map(header -> new Entry(header.id(), header.name())).toList()));
	}

	public static void sendTowns(ServerPlayer player) {
		ServerPlayNetworking.send(player, new StructureList(TownLibrary.all().stream().map(entry -> new Entry(entry.getKey(), entry.getValue().name())).toList()));
	}

	private static void choose(ServerPlayer player, Identifier id) {
		ItemStack held = player.getMainHandItem().is(AWItems.TOWN_BUILDER) ? player.getMainHandItem() : player.getOffhandItem();
		TownTemplate town = TownLibrary.get(id);
		if (town != null && player.isCreative() && held.is(AWItems.TOWN_BUILDER)) {
			held.set(AWComponents.TOWN_PLAN, new TownBuilderItem.Plan(id, town.name(), town.selection().maxSize()));
			return;
		}
		StructureHeader header = StructureLibrary.header(id);
		if (header == null) {
			return;
		}
		if (player.containerMenu instanceof DraftingStationMenu menu) {
			menu.choose(player, header);
			return;
		}
		ItemStack stack = player.getMainHandItem().is(AWItems.STRUCTURE_BUILDER) ? player.getMainHandItem() : player.getOffhandItem();
		if (player.isCreative() && stack.is(AWItems.STRUCTURE_BUILDER)) {
			stack.set(AWComponents.STRUCTURE_PLAN, StructurePlan.of(header));
		}
	}
}
