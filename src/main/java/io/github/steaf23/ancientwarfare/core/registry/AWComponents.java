package io.github.steaf23.ancientwarfare.core.registry;

import net.minecraft.world.item.Item;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerSettings;
import io.github.steaf23.ancientwarfare.structure.item.ConstructionToolItem;
import io.github.steaf23.ancientwarfare.structure.loot.LootSettings;
import io.github.steaf23.ancientwarfare.structure.scanner.ScanSettings;
import io.github.steaf23.ancientwarfare.structure.town.TownBuilderItem;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePlan;
import net.minecraft.core.GlobalPos;
import io.github.steaf23.ancientwarfare.npc.item.CommandBaton;
import io.github.steaf23.ancientwarfare.npc.order.CombatOrder;
import io.github.steaf23.ancientwarfare.npc.order.UpkeepOrder;
import io.github.steaf23.ancientwarfare.npc.order.WorkOrder;
import com.mojang.serialization.Codec;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.util.CoinMetal;
import io.github.steaf23.ancientwarfare.npc.faction.Faction;
import io.github.steaf23.ancientwarfare.structure.component.CapturedBlockInfo;
import io.github.steaf23.ancientwarfare.worksite.marker.SurveyArea;
import io.github.steaf23.ancientwarfare.npc.order.RoutingOrder;
import io.github.steaf23.ancientwarfare.npc.order.TradeOrder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.players.NameAndId;

import java.util.List;
import java.util.UUID;

public class AWComponents {

	public static final DataComponentType<List<UUID>> SELECTED_ENTITIES = AWComponents.register("selected_entities", Codec.list(UUIDUtil.CODEC));

	public static final DataComponentType<CoinMetal> COIN_METAL = AWComponents.register("coin_metal", CoinMetal.CODEC);

	public static final DataComponentType<CapturedBlockInfo> BLOCK_CAPTURE = AWComponents.register("block_capture", CapturedBlockInfo.CODEC);

	public static final DataComponentType<ResourceKey<Faction>> FACTION_ITEM = AWComponents.register("faction_item", ResourceKey.codec(Factions.FACTION_REGISTRY_KEY));

	public static final DataComponentType<SurveyArea> SURVEY_STAKES = AWComponents.register("survey_stakes", SurveyArea.CODEC);

	/** The owner of a research book. */
	public static final DataComponentType<NameAndId> RESEARCHER = AWComponents.register("researcher", NameAndId.CODEC);

	/** The goal that a research note teaches. */
	public static final DataComponentType<Identifier> RESEARCH = AWComponents.register("research", Identifier.CODEC);

	public static final DataComponentType<CommandBaton.Mode> BATON_MODE = AWComponents.register("baton_mode", CommandBaton.Mode.CODEC);
	public static final DataComponentType<WorkOrder> WORK_ORDER = AWComponents.register("work_order", WorkOrder.CODEC);
	public static final DataComponentType<CombatOrder> COMBAT_ORDER = AWComponents.register("combat_order", CombatOrder.CODEC);
	public static final DataComponentType<UpkeepOrder> UPKEEP_ORDER = AWComponents.register("upkeep_order", UpkeepOrder.CODEC);
	public static final DataComponentType<RoutingOrder> ROUTING_ORDER = AWComponents.register("routing_order", RoutingOrder.CODEC);
	public static final DataComponentType<TradeOrder> TRADE_ORDER = AWComponents.register("trade_order", TradeOrder.CODEC);
	/** The warehouse that a stock linker looks at. */
	public static final DataComponentType<GlobalPos> LINKED_WAREHOUSE = AWComponents.register("linked_warehouse", GlobalPos.CODEC);
	/** The corners that were marked with an item, at most two. */
	public static final DataComponentType<List<BlockPos>> SELECTED_CORNERS = AWComponents.register("selected_corners", BlockPos.CODEC.listOf(0, 2));
	/** The structure that an item builds. */
	public static final DataComponentType<StructurePlan> STRUCTURE_PLAN = AWComponents.register("structure_plan", StructurePlan.CODEC);
	/** Which town an item builds, and how many chunks long it is. */
	public static final DataComponentType<TownBuilderItem.Plan> TOWN_PLAN = AWComponents.register("town_plan", TownBuilderItem.Plan.CODEC);
	/** The place where a structure will be built, or the ground where a scanned one begins. */
	public static final DataComponentType<StructurePlan.Place> MARKED_PLACE = AWComponents.register("marked_place", StructurePlan.Place.CODEC);
	/** What a scanner is going to call a structure, and where it appears. */
	public static final DataComponentType<ScanSettings> SCAN_SETTINGS = AWComponents.register("scan_settings", ScanSettings.CODEC);
	public static final DataComponentType<ConstructionToolItem.Settings> CONSTRUCTION = AWComponents.register("construction", ConstructionToolItem.Settings.CODEC);
	/** The spawner that an item places. */
	public static final DataComponentType<AdvancedSpawnerSettings> SPAWNER_SETTINGS = AWComponents.register("spawner_settings", AdvancedSpawnerSettings.CODEC);
	/** What an item puts into containers. */
	public static final DataComponentType<LootSettings> LOOT_SETTINGS = AWComponents.register("loot_settings", LootSettings.CODEC);
	/** What an item places to put the loot into. */
	public static final DataComponentType<Item> LOOT_CONTAINER = AWComponents.register("loot_container", BuiltInRegistries.ITEM.byNameCodec());
	/** What a block that builds had done when it was taken away. */
	public static final DataComponentType<StructurePlan.Progress> BUILD_PROGRESS = AWComponents.register("build_progress", StructurePlan.Progress.CODEC);

	/** What was left of a vehicle when it was packed. */
	public static final DataComponentType<Float> VEHICLE_HEALTH = AWComponents.register("vehicle_health", Codec.FLOAT);

	public static final DataComponentType<Boolean> HAMMER_WORK_MODE = AWComponents.register("hammer_work_mode", Codec.BOOL);

	public static <T> DataComponentType<T> register(String name, Codec<T> codec) {
		return Registry.register(
				BuiltInRegistries.DATA_COMPONENT_TYPE,
				AncientWarfare.id(name),
				DataComponentType.<T>builder().persistent(codec).build()
		);
	}

	public static void initialize() {

	}
}
