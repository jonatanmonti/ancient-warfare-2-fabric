package io.github.steaf23.ancientwarfare.core.registry;

import io.github.steaf23.ancientwarfare.structure.block.factionbanner.FactionBannerItem;
import io.github.steaf23.ancientwarfare.core.item.DescribedItem;
import net.minecraft.world.food.FoodProperties;
import io.github.steaf23.ancientwarfare.core.manual.ManualItem;
import io.github.steaf23.ancientwarfare.structure.item.ConstructionToolItem;
import io.github.steaf23.ancientwarfare.structure.item.LootPlacerItem;
import io.github.steaf23.ancientwarfare.structure.item.SpawnerPlacerItem;
import io.github.steaf23.ancientwarfare.structure.town.TownBuilderItem;
import io.github.steaf23.ancientwarfare.structure.builder.StructureBuilderItem;
import io.github.steaf23.ancientwarfare.structure.builder.StructureBuilderBlock;
import io.github.steaf23.ancientwarfare.structure.scanner.StructureScannerItem;
import io.github.steaf23.ancientwarfare.vehicle.VehicleItems;
import net.minecraft.world.item.BlockItem;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import io.github.steaf23.ancientwarfare.structure.gate.GateItem;
import io.github.steaf23.ancientwarfare.structure.gate.GateType;
import io.github.steaf23.ancientwarfare.worksite.upgrade.StandardUpgrade;
import io.github.steaf23.ancientwarfare.worksite.upgrade.WorksiteUpgradeItem;
import io.github.steaf23.ancientwarfare.npc.order.RoutingOrder;
import io.github.steaf23.ancientwarfare.npc.order.TradeOrder;
import net.minecraft.core.HolderSet;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.npc.item.NpcSpawnerItem;
import io.github.steaf23.ancientwarfare.npc.order.CombatOrder;
import io.github.steaf23.ancientwarfare.npc.order.OrderItem;
import io.github.steaf23.ancientwarfare.npc.order.UpkeepOrder;
import io.github.steaf23.ancientwarfare.npc.order.WorkOrder;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.item.UnobtainableItem;
import io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities;
import io.github.steaf23.ancientwarfare.core.research.ResearchBook;
import io.github.steaf23.ancientwarfare.core.research.ResearchGoal;
import io.github.steaf23.ancientwarfare.core.research.ResearchNote;
import io.github.steaf23.ancientwarfare.core.work.HammerItem;
import io.github.steaf23.ancientwarfare.core.work.QuillItem;
import io.github.steaf23.ancientwarfare.core.util.CoinMetal;
import io.github.steaf23.ancientwarfare.core.versioned.CreativeTabManager;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.npc.faction.Faction;
import io.github.steaf23.ancientwarfare.npc.faction.FactionNpcData;
import io.github.steaf23.ancientwarfare.structure.item.CoinItem;
import io.github.steaf23.ancientwarfare.npc.item.CommandBaton;
import io.github.steaf23.ancientwarfare.structure.item.WardSealItem;
import io.github.steaf23.ancientwarfare.worksite.marker.SurveyArea;
import io.github.steaf23.ancientwarfare.worksite.surveykit.SurveyKit;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ToolMaterial;
import io.github.steaf23.ancientwarfare.core.backpack.BackpackItem;
import io.github.steaf23.ancientwarfare.npc.item.InstrumentItem;
import io.github.steaf23.ancientwarfare.npc.item.WeaponItem;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.component.Weapon;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

public class AWItems {

	public static final ResearchBook RESEARCH_BOOK = registerItem("research_book", ResearchBook::new,
			new Item.Properties()
					.stacksTo(1));

	public static final ManualItem MANUAL = registerItem("manual", ManualItem::new, new Item.Properties().stacksTo(1));

	public static final Item STEEL_INGOT = registerItem("steel_ingot",
			new Item.Properties());

	public static final ResearchNote RESEARCH_NOTE = registerItemNoCreativeTab("research_note", ResearchNote::new, new Item.Properties());

	public static final Item WOODEN_HAMMER = registerHammer("wooden_hammer", ToolMaterial.WOOD);
	public static final Item STONE_HAMMER = registerHammer("stone_hammer", ToolMaterial.STONE);
	public static final Item IRON_HAMMER = registerHammer("iron_hammer", ToolMaterial.IRON);
	public static final Item GOLD_HAMMER = registerHammer("gold_hammer", ToolMaterial.GOLD);
	public static final Item DIAMOND_HAMMER = registerHammer("diamond_hammer", ToolMaterial.DIAMOND);
	public static final Item WOODEN_QUILL = registerQuill("wooden_quill", ToolMaterial.WOOD);
	public static final Item STONE_QUILL = registerQuill("stone_quill", ToolMaterial.STONE);
	public static final Item IRON_QUILL = registerQuill("iron_quill", ToolMaterial.IRON);
	public static final Item GOLD_QUILL = registerQuill("gold_quill", ToolMaterial.GOLD);
	public static final Item DIAMOND_QUILL = registerQuill("diamond_quill", ToolMaterial.DIAMOND);

	public static final Item WOODEN_GEAR = registerItem("wooden_gear", new Item.Properties());
	public static final Item IRON_GEAR = registerItem("iron_gear", new Item.Properties());
	public static final Item STEEL_GEAR = registerItem("steel_gear", new Item.Properties());
	public static final Item WOODEN_BEARINGS = registerItem("wooden_bearings", new Item.Properties());
	public static final Item IRON_BEARINGS = registerItem("iron_bearings", new Item.Properties());
	public static final Item STEEL_BEARINGS = registerItem("steel_bearings", new Item.Properties());
	public static final Item WOODEN_SHAFT = registerItem("wooden_shaft", new Item.Properties());
	public static final Item IRON_SHAFT = registerItem("iron_shaft", new Item.Properties());
	public static final Item STEEL_SHAFT = registerItem("steel_shaft", new Item.Properties());

	public static final Map<StandardUpgrade, WorksiteUpgradeItem> WORKSITE_UPGRADES = registerUpgrades();

	public static final CoinItem COINS = registerItemNoCreativeTab("coins", CoinItem::new,
			new Item.Properties()
					.component(AWComponents.COIN_METAL, CoinMetal.GOLD));

//	public static final CoinItemStacked COIN_STACK = registerItem("coin_stack", p -> new CoinItemStacked(AWBlocks.COIN_STACK, p, CoinStackBlock.StackSize.SIZE_128), new Item.Properties());
//	public static final CoinItemStacked COIN_STACK_SLAB = registerItem("coin_stack_slab", p -> new CoinItemStacked(AWBlocks.COIN_STACK, p, CoinStackBlock.StackSize.SIZE_64), new Item.Properties());

	public static final CommandBaton WOODEN_COMMAND_BATON = registerBaton("wooden_command_baton", ToolMaterial.WOOD);
	public static final CommandBaton STONE_COMMAND_BATON = registerBaton("stone_command_baton", ToolMaterial.STONE);
	public static final CommandBaton IRON_COMMAND_BATON = registerBaton("iron_command_baton", ToolMaterial.IRON);
	public static final CommandBaton GOLD_COMMAND_BATON = registerBaton("gold_command_baton", ToolMaterial.GOLD);
	public static final CommandBaton DIAMOND_COMMAND_BATON = registerBaton("diamond_command_baton", ToolMaterial.DIAMOND);

	public static final OrderItem<WorkOrder> WORK_ORDER = registerItem("work_order", p -> new OrderItem<>(p, AWComponents.WORK_ORDER, WorkOrder.EMPTY), new Item.Properties().stacksTo(1));
	public static final OrderItem<CombatOrder> COMBAT_ORDER = registerItem("combat_order", p -> new OrderItem<>(p, AWComponents.COMBAT_ORDER, CombatOrder.EMPTY), new Item.Properties().stacksTo(1));
	public static final OrderItem<UpkeepOrder> UPKEEP_ORDER = registerItem("upkeep_order", p -> new OrderItem<>(p, AWComponents.UPKEEP_ORDER, UpkeepOrder.EMPTY), new Item.Properties().stacksTo(1));
	public static final OrderItem<RoutingOrder> ROUTING_ORDER = registerItem("routing_order", p -> new OrderItem<>(p, AWComponents.ROUTING_ORDER, RoutingOrder.EMPTY), new Item.Properties().stacksTo(1));
	public static final OrderItem<TradeOrder> TRADE_ORDER = registerItem("trade_order", p -> new OrderItem<>(p, AWComponents.TRADE_ORDER, TradeOrder.EMPTY), new Item.Properties().stacksTo(1));
	/** An ingredient of every npc, and a whole meal. */
	public static final Item FOOD_BUNDLE = registerItem("food_bundle", new Item.Properties().food(new FoodProperties.Builder().nutrition(15).saturationModifier(1).build()));

	/** Weapons of every material, in the order of WEAPON_MATERIALS. */
	public static final List<Item> SPEARS = registerWeapons("spear", 2, -3, 4.2f);
	public static final List<Item> HALBERDS = registerWeapons("halberd", 3, -3.2f, 4.5f);
	public static final List<Item> LANCES = registerWeapons("lance", 2.5f, -3.2f, 5.5f);
	public static final List<Item> CLEAVERS = registerWeapons("cleaver", 3.5f, -2.8f, 3);
	public static final Item OBSIDIAN_SPEAR = registerItem("obsidian_spear", weaponProperties(ToolMaterial.DIAMOND, 2, -3, 4.2f));
	public static final Item ICE_SPEAR = registerItem("ice_spear", p -> new WeaponItem(p, WeaponItem.Effect.FREEZE), weaponProperties(ToolMaterial.DIAMOND, 2, -3, 4.2f).rarity(Rarity.RARE));
	public static final Item GIANT_CLUB = registerItem("giant_club", p -> new WeaponItem(p, WeaponItem.Effect.KNOCKBACK), weaponProperties(ToolMaterial.DIAMOND, 3.5f, -3.6f, 4.2f)
			.component(DataComponents.WEAPON, new Weapon(1, Weapon.AXE_DISABLES_BLOCKING_FOR_SECONDS)));
	public static final Item MACUAHUITL = registerItem("macuahuitl", p -> new DescribedItem(p, "tooltip.ancientwarfare.macuahuitl"), new Item.Properties().sword(ToolMaterial.IRON, 3, -2.4f).durability(ToolMaterial.IRON.durability() - 100).repairable(Items.OBSIDIAN).rarity(Rarity.EPIC));
	public static final Item SICKLE = registerItem("sickle", new Item.Properties().sword(ToolMaterial.IRON, 0, -2.3f));
	public static final Item PITCHFORK = registerItem("pitchfork", new Item.Properties().sword(ToolMaterial.IRON, 0, -2.3f));
	public static final Item SCYTHE = registerItem("scythe", p -> new WeaponItem.Scythe(p, WeaponItem.Effect.NONE), new Item.Properties().sword(ToolMaterial.IRON, 0, -2.3f));
	public static final Item DEATH_SCYTHE = registerItem("death_scythe", p -> new WeaponItem.Scythe(p, WeaponItem.Effect.WITHER), new Item.Properties().sword(ToolMaterial.DIAMOND, 0, -2.3f));

	public static final List<Item> WEAPONS = Stream.of(SPEARS, HALBERDS, LANCES, CLEAVERS,
			List.of(OBSIDIAN_SPEAR, ICE_SPEAR, GIANT_CLUB, MACUAHUITL, SICKLE, PITCHFORK, SCYTHE, DEATH_SCYTHE)).flatMap(List::stream).toList();

	public static final List<Item> SHIELDS = List.of(
			registerShield("wooden_shield", ToolMaterial.WOOD, 336),
			registerShield("stone_shield", ToolMaterial.STONE, 506),
			registerShield("iron_shield", ToolMaterial.IRON, 759),
			registerShield("gold_shield", ToolMaterial.GOLD, 64),
			registerShield("diamond_shield", ToolMaterial.DIAMOND, 1138),
			registerShield("shield_tribal_1", ToolMaterial.WOOD, 336),
			registerShield("shield_tribal_2", ToolMaterial.WOOD, 336),
			registerShield("shield_round_1", ToolMaterial.WOOD, 336),
			registerShield("shield_round_2", ToolMaterial.WOOD, 336),
			registerShield("shield_round_3", ToolMaterial.WOOD, 336),
			registerShield("shield_round_4", ToolMaterial.WOOD, 336),
			registerShield("shield_round_5", ToolMaterial.WOOD, 336),
			registerShield("shield_round_6", ToolMaterial.WOOD, 336),
			registerShield("shield_witchbane_1", ToolMaterial.IRON, 759),
			registerShield("shield_witchbane_2", ToolMaterial.IRON, 759),
			registerShield("shield_buffloka", ToolMaterial.WOOD, 336));

	public static final BackpackItem SMALL_BACKPACK = registerBackpack("small_backpack", 1);
	public static final BackpackItem TRAVEL_BACKPACK = registerBackpack("travel_backpack", 2);
	public static final BackpackItem MEDIUM_BACKPACK = registerBackpack("medium_backpack", 3);
	public static final BackpackItem LARGE_BACKPACK = registerBackpack("large_backpack", 4);
	public static final List<Item> BACKPACKS = List.of(SMALL_BACKPACK, TRAVEL_BACKPACK, MEDIUM_BACKPACK, LARGE_BACKPACK);

	public static final Item LUTE = registerItem("lute", p -> new InstrumentItem(p, SoundEvents.NOTE_BLOCK_BASS), new Item.Properties().stacksTo(1));
	public static final Item FLUTE = registerItem("flute", p -> new InstrumentItem(p, SoundEvents.NOTE_BLOCK_FLUTE), new Item.Properties().stacksTo(1));
	public static final Item HARP = registerItem("harp", p -> new InstrumentItem(p, SoundEvents.NOTE_BLOCK_HARP), new Item.Properties().stacksTo(1));
	public static final Item DRUM = registerItem("drum", p -> new InstrumentItem(p, SoundEvents.NOTE_BLOCK_BASEDRUM), new Item.Properties().stacksTo(1));
	public static final List<Item> INSTRUMENTS = List.of(LUTE, FLUTE, HARP, DRUM);

	// Neither had anything for dispensers in the original: they come out as items. An npc without an owner is of no use.
	public static final NpcSpawnerItem NPC_SPAWNER = registerItemNoCreativeTab("npc_spawner", NpcSpawnerItem::new,
			new Item.Properties()
					.stacksTo(16).spawnEgg(AWEntities.PLAYER_NPC));

	public static final SpawnEggItem FACTION_NPC_SPAWNER = AWItems.registerItemNoCreativeTab("faction_npc_spawner", SpawnEggItem::new,
			new Item.Properties()
					.stacksTo(16).spawnEgg(AWEntities.FACTION_NPC));

	public static final WardSealItem WARD_SEAL = AWItems.registerItem("ward_seal", WardSealItem::new, new Item.Properties());

	public static final Map<GateType, GateItem> GATES = registerGates();

	public static final StructureBuilderItem STRUCTURE_BUILDER = AWItems.registerItem("structure_builder", StructureBuilderItem::new, new Item.Properties().stacksTo(1));
	public static final TownBuilderItem TOWN_BUILDER = AWItems.registerItem("town_builder", TownBuilderItem::new, new Item.Properties().stacksTo(1));
	public static final StructureScannerItem STRUCTURE_SCANNER = AWItems.registerItem("structure_scanner", StructureScannerItem::new, new Item.Properties().stacksTo(1));
	public static final ConstructionToolItem CONSTRUCTION_TOOL = AWItems.registerItem("construction_tool", ConstructionToolItem::new, new Item.Properties().stacksTo(1));
	public static final ConstructionToolItem.Lakes CONSTRUCTION_TOOL_LAKES = AWItems.registerItem("construction_tool_lakes", ConstructionToolItem.Lakes::new, new Item.Properties().stacksTo(1));
	public static final SpawnerPlacerItem SPAWNER_PLACER = AWItems.registerItem("spawner_placer", SpawnerPlacerItem::new, new Item.Properties().stacksTo(1));
	public static final LootPlacerItem LOOT_PLACER = AWItems.registerItem("loot_placer", LootPlacerItem::new, new Item.Properties().stacksTo(1));
	/** Comes out of the drafting station, with the structure that it builds. */
	public static final Item STRUCTURE_BUILDER_BLOCK = AWItems.registerItemNoCreativeTab("structure_builder_block", properties -> new StructureBuilderBlock.Placeable(AWBlocks.STRUCTURE_BUILDER, properties),
			new Item.Properties().stacksTo(1).useBlockDescriptionPrefix());

	public static final Item PROTECTION_FLAG = AWItems.registerItemNoCreativeTab("protection_flag", properties -> new FactionBannerItem.Flag(AWBlocks.PROTECTION_FLAG, properties),
			new Item.Properties().useBlockDescriptionPrefix().component(AWComponents.FACTION_ITEM, Factions.NEUTRAL_KEY));

	public static final Item FACTION_BANNER = AWItems.registerItemNoCreativeTab("faction_banner", properties -> new FactionBannerItem(AWBlocks.FACTION_BANNER, AWBlocks.FACTION_WALL_BANNER, properties),
			new Item.Properties()
					.component(AWComponents.FACTION_ITEM, Factions.NEUTRAL_KEY));

	public static final SurveyKit SURVEY_KIT = AWItems.registerItem("survey_kit", SurveyKit::new,
			new Item.Properties()
					.durability(16)
					.component(AWComponents.SURVEY_STAKES, SurveyArea.EMPTY));

	public static final Item[] COMMAND_BATONS = {
			WOODEN_COMMAND_BATON, STONE_COMMAND_BATON, IRON_COMMAND_BATON, GOLD_COMMAND_BATON, DIAMOND_COMMAND_BATON,
	};

	public static final Item TOWN_HALL_KEY_DUMMY = AWItems.registerItem("town_hall_key", UnobtainableItem::new, new Item.Properties());

	public static void initialize() {
		// They come out as items, as in the original. An npc without an owner is of no use.
		net.minecraft.world.level.block.DispenserBlock.registerBehavior(NPC_SPAWNER, new net.minecraft.core.dispenser.DefaultDispenseItemBehavior());
		net.minecraft.world.level.block.DispenserBlock.registerBehavior(FACTION_NPC_SPAWNER, new net.minecraft.core.dispenser.DefaultDispenseItemBehavior());
		VehicleItems.initialize();
		CreativeTabManager.initialize();
		CreativeTabManager.addItemsToModTab(group -> {
			ItemStack stack = new ItemStack(COINS);
			stack.set(AWComponents.COIN_METAL, CoinMetal.GOLD);
			group.addItem(stack);
			ItemStack stack2 = new ItemStack(COINS);
			stack2.set(AWComponents.COIN_METAL, CoinMetal.SILVER);
			group.addItem(stack2);
			ItemStack stack3 = new ItemStack(COINS);
			stack3.set(AWComponents.COIN_METAL, CoinMetal.COPPER);
			group.addItem(stack3);
			ItemStack stack4 = new ItemStack(COINS);
			stack4.set(AWComponents.COIN_METAL, CoinMetal.ANCIENT);
			group.addItem(stack4);

			for (Item item : List.of(FACTION_BANNER, PROTECTION_FLAG)) {
				for (Identifier factionId : AWResources.factionIds()) {
					ItemStack banner = new ItemStack(item);
					banner.set(AWComponents.FACTION_ITEM, ResourceKey.create(Factions.FACTION_REGISTRY_KEY, factionId));
					group.addItem(banner);
				}
			}
		});

		CreativeTabManager.addItemsToModTab(group -> group.context().holders().lookup(ResearchGoal.REGISTRY_KEY).ifPresent(goals ->
				goals.listElementIds().map(ResourceKey::identifier).sorted().forEach(goal -> {
					ItemStack note = new ItemStack(RESEARCH_NOTE);
					note.set(AWComponents.RESEARCH, goal);
					group.addItem(note);
				})));

		CreativeTabManager.addItemsToModTab(group -> {
			for (NpcRole role : NpcRole.values()) {
				group.addItem(NpcSpawnerItem.forRole(role));
			}
			for (Item tool : List.of(Items.IRON_PICKAXE, Items.IRON_HOE, Items.IRON_AXE, IRON_QUILL, IRON_HAMMER)) {
				group.addItem(NpcSpawnerItem.holding(NpcRole.WORKER, tool));
			}
			for (Item tool : List.of(IRON_COMMAND_BATON, Items.IRON_SWORD, Items.BOW, Items.IRON_AXE, IRON_HAMMER)) {
				group.addItem(NpcSpawnerItem.holding(NpcRole.COMBAT, tool));
			}
		});
		CreativeTabManager.addItemsToModTab(group -> {
			var factions = AWResources.factionIds();

			for (Identifier faction : factions) {
				var npcReg = AWResources.npcsInFaction(faction);
				for (FactionNpcData npc : npcReg) {
					group.addItem(FactionNpc.itemFromNpcData(group.context().holders(), npc));
				}
			}
		}, CreativeTabManager.FACTION_NPCS_KEY);
	}

	private static List<Item> registerWeapons(String type, float attackDamage, float attackSpeed, float reach) {
		return List.of(
				registerItem("wooden_" + type, weaponProperties(ToolMaterial.WOOD, attackDamage, attackSpeed, reach)),
				registerItem("stone_" + type, weaponProperties(ToolMaterial.STONE, attackDamage, attackSpeed, reach)),
				registerItem("iron_" + type, weaponProperties(ToolMaterial.IRON, attackDamage, attackSpeed, reach)),
				registerItem("golden_" + type, weaponProperties(ToolMaterial.GOLD, attackDamage, attackSpeed, reach)),
				registerItem("diamond_" + type, weaponProperties(ToolMaterial.DIAMOND, attackDamage, attackSpeed, reach)));
	}

	private static Item.Properties weaponProperties(ToolMaterial material, float attackDamage, float attackSpeed, float reach) {
		return new Item.Properties()
				.sword(material, attackDamage, attackSpeed)
				// Npcs reach one block less, measured from the edge of their hitbox.
				.component(DataComponents.ATTACK_RANGE, new AttackRange(0, reach, 0, reach + 2, 0, (reach - 1) / reach));
	}

	private static Item registerShield(String name, ToolMaterial material, int durability) {
		return registerItem(name, new Item.Properties()
				.durability(durability)
				.repairable(material.repairItems())
				.equippableUnswappable(EquipmentSlot.OFFHAND)
				.delayedComponent(DataComponents.BLOCKS_ATTACKS, registries -> new BlocksAttacks(0.25f, 1,
						List.of(new BlocksAttacks.DamageReduction(90, Optional.empty(), 0, 1)),
						new BlocksAttacks.ItemDamageFunction(3, 1, 1),
						Optional.of(registries.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
						Optional.of(SoundEvents.SHIELD_BLOCK),
						Optional.of(SoundEvents.SHIELD_BREAK))));
	}

	private static Map<StandardUpgrade, WorksiteUpgradeItem> registerUpgrades() {
		Map<StandardUpgrade, WorksiteUpgradeItem> items = new EnumMap<>(StandardUpgrade.class);
		for (StandardUpgrade upgrade : StandardUpgrade.values()) {
			items.put(upgrade, registerItem("worksite_upgrade_" + upgrade.id(), p -> new WorksiteUpgradeItem(upgrade, p), new Item.Properties()));
		}
		return Collections.unmodifiableMap(items);
	}

	private static Map<GateType, GateItem> registerGates() {
		Map<GateType, GateItem> items = new EnumMap<>(GateType.class);
		for (GateType type : GateType.values()) {
			items.put(type, registerItem("gate_" + type.getSerializedName(), p -> new GateItem(type, p), new Item.Properties().stacksTo(1)));
		}
		return Collections.unmodifiableMap(items);
	}

	private static BackpackItem registerBackpack(String name, int rows) {
		return registerItem(name, p -> new BackpackItem(p, rows), new Item.Properties().stacksTo(1));
	}

	private static CommandBaton registerBaton(String name, ToolMaterial material) {
		return registerItem(name, CommandBaton::new, workToolProperties(material, 4.0f, -2.3f).component(AWComponents.SELECTED_ENTITIES, List.of()));
	}

	/** How fast the material of a tool is, also for the tools that don't mine anything. */
	public static float getToolSpeed(ItemStack stack) {
		Tool tool = stack.get(DataComponents.TOOL);
		if (tool == null) {
			return 0;
		}
		return (float) tool.rules().stream().flatMap(rule -> rule.speed().stream()).mapToDouble(Float::doubleValue).max().orElse(tool.defaultMiningSpeed());
	}

	private static Item registerHammer(String name, ToolMaterial material) {
		return registerItem(name, HammerItem::new, workToolProperties(material, 4.0f, -3.1f));
	}

	private static Item registerQuill(String name, ToolMaterial material) {
		return registerItem(name, QuillItem::new, workToolProperties(material, 1.0f, 0.0f));
	}

	private static Item.Properties workToolProperties(ToolMaterial material, float attackDamage, float attackSpeed) {
		return new Item.Properties()
				.durability(material.durability())
				.enchantable(material.enchantmentValue())
				.repairable(material.repairItems())
				.component(DataComponents.WEAPON, new Weapon(1))
				// The rule doesn't match any block: it only tells how fast an npc works with this, see getToolSpeed.
				.component(DataComponents.TOOL, new Tool(List.of(Tool.Rule.overrideSpeed(HolderSet.empty(), material.speed())), 1.0f, 2, true))
				.attributes(ItemAttributeModifiers.builder()
						.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, attackDamage + material.attackDamageBonus(), AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
						.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, attackSpeed, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
						.build());
	}

	public static Item registerItem(String name, Item.Properties settings) {
		return registerItem(name, Item::new, settings, CreativeTabManager.ITEM_GROUP_KEY);
	}

	public static <T extends Item> T registerItem(String name, Function<Item.Properties, T> factory, Item.Properties settings) {
		return registerItem(name, factory, settings, CreativeTabManager.ITEM_GROUP_KEY);
	}

	public static <T extends Item> T registerItem(String name, Function<Item.Properties, T> factory, Item.Properties settings, ResourceKey<CreativeModeTab> tab) {
		final ResourceKey<Item> registryKey = ResourceKey.create(Registries.ITEM, AncientWarfare.id(name));
		T item = factory.apply(settings.setId(registryKey));
		Registry.register(BuiltInRegistries.ITEM, registryKey, item);
		CreativeTabManager.addItemsToModTab((group) -> group.addItem(item));
		return item;
	}

	public static Item registerItemNoCreativeTab(String name, Item.Properties settings) {
		return registerItemNoCreativeTab(name, Item::new, settings);
	}

	public static <T extends Item> T registerItemNoCreativeTab(String name, Function<Item.Properties, T> factory, Item.Properties settings) {
		final ResourceKey<Item> registryKey = ResourceKey.create(Registries.ITEM, AncientWarfare.id(name));
		T item = factory.apply(settings.setId(registryKey));
		Registry.register(BuiltInRegistries.ITEM, registryKey, item);
		return item;
	}

}
