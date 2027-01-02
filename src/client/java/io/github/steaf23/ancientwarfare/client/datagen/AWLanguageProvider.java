package io.github.steaf23.ancientwarfare.client.datagen;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.resources.Identifier;
import java.util.HashSet;
import java.util.Set;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueTier;
import java.util.List;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import com.mojang.datafixers.util.Pair;
import io.github.steaf23.ancientwarfare.client.datagen.faction.FactionNpcDefinitions;
import io.github.steaf23.ancientwarfare.automation.warehouse.WarehouseStorageBlock;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities;
import io.github.steaf23.ancientwarfare.core.util.CoinMetal;
import io.github.steaf23.ancientwarfare.core.versioned.CreativeTabManager;
import io.github.steaf23.ancientwarfare.vehicle.VehicleItems;
import java.util.Locale;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.fabricmc.fabric.api.tag.FabricTagKey;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public class AWLanguageProvider extends FabricLanguageProvider {

	private static final String[] RESEARCH_GOALS = {
			"advanced_siege_warfare", "agriculture", "animal_husbandry", "ballistics", "chemistry", "combustion",
			"command", "conscription", "construction", "engineering", "explosives", "farming",
			"fishing", "gunpowder", "invention", "leadership", "machinery", "mass_production",
			"mathematics", "mining", "naval_warfare", "navigation", "refining", "rocketry",
			"seafaring", "siege_warfare", "tactics", "the_wheel", "theory_of_gravity", "trade",
	};

	private final FactionNpcDefinitions npcs;

	protected AWLanguageProvider(FactionNpcDefinitions npcs, FabricPackOutput packOutput, CompletableFuture<HolderLookup.Provider> registryLookup) {
		super(packOutput, registryLookup);
		this.npcs = npcs;
	}

	@Override
	public void generateTranslations(HolderLookup.Provider registryLookup, TranslationBuilder translationBuilder) {
		AWTranslationBuilder builder = new AWTranslationBuilder(translationBuilder);
		// Names that are not just the id.
		builder
				.custom("item.ancientwarfare.manual", "Treatise on the Principles of Ruling")
				.custom("item.ancientwarfare.small_backpack", "Small Pack")
				.custom("item.ancientwarfare.travel_backpack", "Travel Pack")
				.custom("item.ancientwarfare.medium_backpack", "Medium Pack")
				.custom("item.ancientwarfare.large_backpack", "Large Pack")
				.custom("item.ancientwarfare.death_scythe", "Death's Scythe")
				.custom("item.ancientwarfare.spawner_placer", "Mob Spawner Placement Tool")
				.custom("item.ancientwarfare.npc_spawner", "NPC Spawner")
				.custom("item.ancientwarfare.faction_npc_spawner", "Faction NPC Spawner")
				.custom("block.ancientwarfare.advanced_spawner", "Advanced Monster Spawner")
				.custom("block.ancientwarfare.engineering_station", "Engineering Bench")
				.custom("block.ancientwarfare.research_station", "Research Bench")
				.custom("block.ancientwarfare.drafting_station", "Drafting Bench")
				.custom("block.ancientwarfare.structure_scanner_block", "Structure Scanner")
				.custom("block.ancientwarfare.fire_pit_log", "Wood Only Fire Pit")
				.custom("block.ancientwarfare.fire_pit_square", "Square Fire Pit")
				.custom("block.ancientwarfare.brazier_ember", "Ember Brazier")
				.custom("block.ancientwarfare.brazier_flame", "Flame Brazier")
				.custom("block.ancientwarfare.loot_basket", "Basket")
				.custom("block.ancientwarfare.totem_mid", "Totem Middle")
				.custom("block.ancientwarfare.totem_mid_alt", "Totem Alternate Middle")
				.custom("block.ancientwarfare.totem_irminsul_base", "Irminsul Base")
				.custom("block.ancientwarfare.totem_irminsul_mid", "Irminsul Middle")
				.custom("block.ancientwarfare.totem_irminsul_side", "Irminsul Side")
				.custom("block.ancientwarfare.totem_irminsul_top", "Irminsul Top")
				.custom("block.ancientwarfare.totem_elephant", "Elephant Statue")
				.custom("block.ancientwarfare.totem_xoltec_idol", "Xoltec Idol")
				.custom("block.ancientwarfare.stone_sarcophagus", "Stone Coffin")
				.custom("block.ancientwarfare.prismarine_sarcophagus", "Prismarine Coffin")
				.custom("block.ancientwarfare.demonic_sarcophagus", "Demonic Coffin")
				.custom("block.ancientwarfare.gravestone_1", "Gravestone")
				.custom("block.ancientwarfare.gravestone_2", "Mossy Gravestone")
				.custom("block.ancientwarfare.gravestone_3", "Gravestone")
				.custom("block.ancientwarfare.gravestone_4", "Mossy Gravestone")
				.custom("block.ancientwarfare.gravestone_5", "Sandstone Gravestone")
				.custom("block.ancientwarfare.gravestone_6", "Runestone")
				.custom("block.ancientwarfare.gravestone_7", "Runestone")
				.custom("block.ancientwarfare.gravestone_8", "Runestone");
		builder.forBlocks().auto(
				AWBlocks.ADVANCED_SPAWNER, AWBlocks.TOWN_HALL, AWBlocks.ANIMAL_FARM, AWBlocks.INVALID_CONVERSION, AWBlocks.WORKSITE_MARKER,
				AWBlocks.RESEARCH_STATION, AWBlocks.ENGINEERING_STATION, AWBlocks.DRAFTING_STATION, AWBlocks.PROTECTION_FLAG,
				AWBlocks.CROP_FARM, AWBlocks.TREE_FARM, AWBlocks.FRUIT_FARM, AWBlocks.FISH_FARM, AWBlocks.QUARRY,
				AWBlocks.STIRLING_GENERATOR, AWBlocks.WATERWHEEL_GENERATOR, AWBlocks.WINDMILL_BLADE,
				AWBlocks.WAREHOUSE_INTERFACE, AWBlocks.WAREHOUSE_STOCK_VIEWER, AWBlocks.WAREHOUSE_STOCK_LINKER, AWBlocks.MAILBOX
		).forItems().auto(
				AWItems.STEEL_INGOT, AWItems.WOODEN_COMMAND_BATON, AWItems.STONE_COMMAND_BATON, AWItems.IRON_COMMAND_BATON, AWItems.GOLD_COMMAND_BATON, AWItems.DIAMOND_COMMAND_BATON,
				AWItems.WORK_ORDER, AWItems.COMBAT_ORDER, AWItems.UPKEEP_ORDER, AWItems.ROUTING_ORDER, AWItems.TRADE_ORDER, AWItems.FOOD_BUNDLE, AWItems.NPC_SPAWNER, AWItems.FACTION_NPC_SPAWNER, AWItems.WARD_SEAL, AWItems.STRUCTURE_SCANNER, AWItems.SURVEY_KIT, AWItems.RESEARCH_NOTE,
				AWItems.WOODEN_HAMMER, AWItems.STONE_HAMMER, AWItems.IRON_HAMMER, AWItems.GOLD_HAMMER, AWItems.DIAMOND_HAMMER,
				AWItems.WOODEN_QUILL, AWItems.STONE_QUILL, AWItems.IRON_QUILL, AWItems.GOLD_QUILL, AWItems.DIAMOND_QUILL,
				AWItems.LUTE, AWItems.FLUTE, AWItems.HARP, AWItems.DRUM,
				AWItems.SMALL_BACKPACK, AWItems.TRAVEL_BACKPACK, AWItems.MEDIUM_BACKPACK, AWItems.LARGE_BACKPACK
		).forEntityTypes().auto(
				AWEntities.PLAYER_NPC, AWEntities.FACTION_NPC, AWEntities.GATE
		).forCreativeTabs().auto(
				CreativeTabManager.ITEM_GROUP_KEY, CreativeTabManager.FACTION_NPCS_KEY
		)
				.custom(AWItems.COINS.getDescriptionId(), "%s")
				.custom("text.ancientwarfare.belongs_to", "This belongs to %s")
				.custom("metal.ancientwarfare." + CoinMetal.SILVER.getSerializedName(), "Silver Stag")
				.custom("metal.ancientwarfare." + CoinMetal.COPPER.getSerializedName(), "Copper Owl")
				.custom("metal.ancientwarfare." + CoinMetal.GOLD.getSerializedName(), "Gold Dragon")
				.custom("metal.ancientwarfare." + CoinMetal.ANCIENT.getSerializedName(), "Ancient Coin")
				.custom("item.ancientwarfare.faction_banner", "%s Banner")
				.custom("block.ancientwarfare.protection_flag.of", "%s Protection Flag")
				.custom("block.ancientwarfare.structure_builder_block", "Structure Builder")
				.custom("block.ancientwarfare.gate_proxy", "Gate")
				.custom("item.ancientwarfare.structure_builder", "Creative Structure Builder")
				.custom("item.ancientwarfare.town_builder", "Creative Town Builder")
				.custom("message.ancientwarfare.gate.first_corner", "First corner marked, now mark the opposite one")
				.custom("message.ancientwarfare.gate.second_corner", "Both corners are marked, use it again to build the gate")
				.custom("message.ancientwarfare.gate.invalid_corner", "A gate has to be flat, and at least that wide")
				.custom("message.ancientwarfare.gate.too_far", "The corners are too far away")
				.custom("message.ancientwarfare.gate.exists", "There is a gate already")
				.custom("message.ancientwarfare.gate.not_clear", "There are blocks in the way")
				.custom("message.ancientwarfare.gate.not_yours", "This gate belongs to someone else")
				.custom("message.ancientwarfare.flag.owner", "This place belongs to %s")
				.custom("message.ancientwarfare.flag.conquered", "You conquered %s")
				.custom("message.ancientwarfare.flag.not_claimed", "Claim the flag of this place first")
				.custom("message.ancientwarfare.flag.defended", "Members of the faction %s still defend this place")
				.custom("message.ancientwarfare.flag.hostile", "There is still an enemy at %s")
				.custom("message.ancientwarfare.flag.spawner", "There is still a spawner of enemies at %s")
				.custom("message.ancientwarfare.flag.not_loaded", "Part of this place is too far away")
				.custom("message.ancientwarfare.structure.not_found", "The structure %s does not exist any more")
				.custom("message.ancientwarfare.structure.clearing", "Clearing the place: %s%%")
				.custom("message.ancientwarfare.structure.building", "Building: %s%% (pass %s of %s)")
				.custom("message.ancientwarfare.scanner.second_corner", "First corner marked, now mark the opposite one")
				.custom("message.ancientwarfare.scanner.key", "Now use it on the ground in front of the structure, looking at it")
				.custom("message.ancientwarfare.scanner.ready", "Use it once more to save the structure")
				.custom("message.ancientwarfare.scanner.too_big", "This is too big")
				.custom("message.ancientwarfare.scanner.not_loaded", "Part of this place is too far away")
				.custom("message.ancientwarfare.scanner.exists", "There is already a structure called %s")
				.custom("message.ancientwarfare.scanner.failed", "The structure could not be saved")
				.custom("message.ancientwarfare.scanner.saved", "Saved %s as %s")
				.custom("tooltip.ancientwarfare.structure.none", "No structure chosen")
				.custom("tooltip.ancientwarfare.structure.selected", "Structure: %s")
				.custom("tooltip.ancientwarfare.structure_builder", "Use in the air to choose, on the ground to build. Sneak to mark the place first")
				.custom("tooltip.ancientwarfare.town_builder", "Use in the air to choose, on the ground to build. Sneak and use in the air to change the size")
				.custom("tooltip.ancientwarfare.town.none", "No town chosen")
				.custom("tooltip.ancientwarfare.town.selected", "%s, %s chunks")
				.custom("message.ancientwarfare.town.started", "Building %s, this takes a moment")
				.custom("tooltip.ancientwarfare.structure_scanner", "Mark two corners and the ground in front. Sneak and use in the air to start again")
				.custom("gui.ancientwarfare.loot.select", "Choose the loot")
				.custom("gui.ancientwarfare.loot.page.loot", "Loot")
				.custom("gui.ancientwarfare.loot.page.trap", "Trap")
				.custom("gui.ancientwarfare.loot.container", "Place this:")
				.custom("gui.ancientwarfare.loot.table", "Loot: %s")
				.custom("gui.ancientwarfare.loot.none", "none")
				.custom("gui.ancientwarfare.loot.clear", "Remove")
				.custom("gui.ancientwarfare.loot.rolls", "How many times")
				.custom("gui.ancientwarfare.loot.message", "Message")
				.custom("gui.ancientwarfare.loot.entity", "Creature: %s")
				.custom("gui.ancientwarfare.loot.entity.select", "Choose the creature")
				.custom("gui.ancientwarfare.loot.effects", "Splash potion")
				.custom("gui.ancientwarfare.loot.effect.select", "Choose the effect")
				.custom("gui.ancientwarfare.loot.effect.seconds", "Seconds")
				.custom("gui.ancientwarfare.loot.effect.level", "Level")
				.custom("gui.ancientwarfare.loot.effect.add", "Add effect")
				.custom("gui.ancientwarfare.town.select", "Choose a town")
				.custom("tooltip.ancientwarfare.macuahuitl", "A wooden club with razor-sharp obsidian blades.")
				.custom("tooltip.ancientwarfare.coins.ancient", "\"Of Minossia, only its coins remain - Sic transit gloria mundi.\"")
				.custom("tooltip.ancientwarfare.gate.mark", "Use it on two blocks to mark opposite corners of the gate")
				.custom("tooltip.ancientwarfare.gate.build", "Use it to build the gate")
				.custom("tooltip.ancientwarfare.gate.clear", "Sneak and use it to forget the corners")
				.custom("tooltip.ancientwarfare.npc_spawner", "Use on the ground to place the npc")
				.custom("tooltip.ancientwarfare.manual", "Everything about Ancient Warfare")
				.custom("gui.ancientwarfare.structure.select", "Choose a structure")
				.custom("gui.ancientwarfare.scanner", "Save structure")
				.custom("gui.ancientwarfare.scanner.name", "Name")
				.custom("gui.ancientwarfare.spawner.light_sensitive", "Light Sensitive")
				.custom("gui.ancientwarfare.spawner.light_sensitive.tooltip", "Does not spawn Monsters if it's bright around the spawner.")
				.custom("gui.ancientwarfare.spawner.react_to_redstone", "React to Redstone")
				.custom("gui.ancientwarfare.spawner.react_to_redstone.tooltip", "Only spawns creatures when powered by redstone.")
				.custom("gui.ancientwarfare.spawner.transparent", "Transparent")
				.custom("gui.ancientwarfare.spawner.transparent.tooltip", "Makes the spawner invisible.")
				.custom("gui.ancientwarfare.spawner.debug", "Debug")
				.custom("gui.ancientwarfare.spawner.debug.tooltip", "Spawn creatures even when the player is in creative mode.")
				.custom("gui.ancientwarfare.spawner.req_player_range", "Req. Player Range")
				.custom("gui.ancientwarfare.spawner.req_player_range.tooltip", "Players have to be within range to trigger the spawner.")
				.custom("gui.ancientwarfare.spawner.max_nearby_creatures", "Max Nearby Creatures")
				.custom("gui.ancientwarfare.spawner.max_nearby_creatures.tooltip", "The spawner waits while there are this many creatures nearby. 0 for no limit.")
				.custom("gui.ancientwarfare.spawner.range_of_nearby_creatures", "Range of Nearby Creatures")
				.custom("gui.ancientwarfare.spawner.range_of_nearby_creatures.tooltip", "Distance between a creature and the spawner to be considered nearby.")
				.custom("gui.ancientwarfare.spawner.spawn_range", "Spawn Range")
				.custom("gui.ancientwarfare.spawner.spawn_range.tooltip", "Total range around the spawner that determines where creatures can spawn.")
				.custom("gui.ancientwarfare.spawner.minimum_delay", "Minimum Delay")
				.custom("gui.ancientwarfare.spawner.minimum_delay.tooltip", "Minimum delay that it can take for the spawner to trigger again (in game ticks).")
				.custom("gui.ancientwarfare.spawner.maximum_delay", "Maximum Delay")
				.custom("gui.ancientwarfare.spawner.maximum_delay.tooltip", "Maximum delay that it can take for the spawner to trigger again (in game ticks).")
				.custom("gui.ancientwarfare.spawner.xp_to_drop", "Xp to drop")
				.custom("gui.ancientwarfare.spawner.xp_to_drop.tooltip", "Amount of Experience Points to drop when the spawner is broken.")
				.custom("gui.ancientwarfare.spawner.vertical_spawn_offset", "Vertical Spawn Offset")
				.custom("gui.ancientwarfare.spawner.vertical_spawn_offset.tooltip", "Used to spawn creatures above or below from the spawner.")
				.custom("gui.ancientwarfare.spawner.advanced_spawner", "Advanced Spawner")
				.custom("gui.ancientwarfare.spawner.settings", "Settings")
				.custom("gui.ancientwarfare.spawner.spawn_groups", "Spawn groups")
				.custom("gui.ancientwarfare.spawner.group_weight", "Group weight")
				.custom("gui.ancientwarfare.spawner.type", "Type")
				.custom("gui.ancientwarfare.spawner.min", "Min")
				.custom("gui.ancientwarfare.spawner.max", "Max")
				.custom("gui.ancientwarfare.spawner.total", "Total")
				.custom("gui.ancientwarfare.spawner.add_group", "Add group")
				.custom("gui.ancientwarfare.spawner.click_to_change", "Click to change")
				.custom("gui.ancientwarfare.spawner.redstone_pulse", "Redstone Pulse")
				.custom("gui.ancientwarfare.spawner.redstone_pulse.tooltip", "Spawns creatures once every time that it gets powered, instead of all the time that it is. Only when it reacts to Redstone.")
				.custom("gui.ancientwarfare.spawner.total.tooltip", "How many of them it makes until it is done. 0 for no limit.")
				.custom("gui.ancientwarfare.spawner.data", "Data of the creature")
				.custom("gui.ancientwarfare.spawner.data.tooltip", "Change the data of the creature")
				.custom("gui.ancientwarfare.spawner.data.hint", "Written like in commands, for example {CustomName:\"Bob\"}")
				.custom("gui.ancientwarfare.spawner.data.invalid", "This is not valid")
				.custom("tooltip.ancientwarfare.spawner.group", "Group %s, weight %s")
				.custom("tooltip.ancientwarfare.spawner.entry", "%s, %s to %s")
				.custom("tooltip.ancientwarfare.spawner.entry.total", "%s, %s to %s (%s in total)")
				.custom("gui.ancientwarfare.options.title", "Select Creature")
				.custom("gui.ancientwarfare.options.filter", "Filter: ")
				.custom("gui.ancientwarfare.options.none", "No creature like: \"%s\"")
				.custom("gui.ancientwarfare.scanner.survival", "In drafting station")
				.custom("gui.ancientwarfare.scanner.save", "Save")
				.custom("gui.ancientwarfare.scanner.keep", "Keep")
				.custom("gui.ancientwarfare.scanner.restore", "Restore")
				.custom("gui.ancientwarfare.scanner.not_ready", "Mark the structure with the scanner first")
				.custom("gui.ancientwarfare.scanner.shows_box", "Show the box")
				.custom("gui.ancientwarfare.scanner.world_gen", "In the world")
				.custom("gui.ancientwarfare.scanner.unique", "Only once")
				.custom("gui.ancientwarfare.scanner.peaceful", "No monsters")
				.custom("gui.ancientwarfare.scanner.adapts", "Adapts to biome")
				.custom("gui.ancientwarfare.scanner.biome", "Biome of the land")
				.custom("gui.ancientwarfare.scanner.biome.tooltip", "The land that the structure stands on turns into this biome, like minecraft:desert. Nothing changes when it is empty.")
				.custom("gui.ancientwarfare.scanner.weight", "Weight")
				.custom("gui.ancientwarfare.scanner.cluster", "Value")
				.custom("gui.ancientwarfare.scanner.spacing", "Distance")
				.custom("gui.ancientwarfare.scanner.territory", "Territory")
				.custom("gui.ancientwarfare.scanner.page.general", "General")
				.custom("gui.ancientwarfare.scanner.page.terrain", "Terrain")
				.custom("gui.ancientwarfare.scanner.page.biomes", "Biomes")
				.custom("gui.ancientwarfare.scanner.page.dimensions", "Dimensions")
				.custom("gui.ancientwarfare.scanner.type", "Place")
				.custom("gui.ancientwarfare.scanner.keeps_terrain", "Keep terrain")
				.custom("gui.ancientwarfare.scanner.leveling", "Leveling")
				.custom("gui.ancientwarfare.scanner.fill", "Fill")
				.custom("gui.ancientwarfare.scanner.border", "Border")
				.custom("gui.ancientwarfare.scanner.min_height", "Lowest")
				.custom("gui.ancientwarfare.scanner.max_height", "Highest")
				.custom("gui.ancientwarfare.scanner.min_water_depth", "Min. water")
				.custom("gui.ancientwarfare.scanner.max_water_depth", "Max. water")
				.custom("gui.ancientwarfare.scanner.whitelist", "Only the marked ones")
				.custom("gui.ancientwarfare.scanner.blacklist", "All but the marked ones")
				.custom("gui.ancientwarfare.scanner.type.ground", "Ground")
				.custom("gui.ancientwarfare.scanner.type.water", "Water")
				.custom("gui.ancientwarfare.scanner.type.island", "Island")
				.custom("gui.ancientwarfare.scanner.type.harbor", "Harbor")
				.custom("gui.ancientwarfare.scanner.type.underground", "Underground")
				.custom("gui.ancientwarfare.scanner.type.sky", "Sky")
				.custom("gui.ancientwarfare.scanner.type.underwater", "Underwater")
				.custom("gui.ancientwarfare.sound_block", "Sounds")
				.custom("gui.ancientwarfare.sound_block.mode", "Plays")
				.custom("gui.ancientwarfare.sound_block.on_entry", "When a player comes near")
				.custom("gui.ancientwarfare.sound_block.loop", "All the time")
				.custom("gui.ancientwarfare.sound_block.once", "Only once")
				.custom("gui.ancientwarfare.sound_block.in_range", "With players near")
				.custom("gui.ancientwarfare.sound_block.player_range", "Player range")
				.custom("gui.ancientwarfare.sound_block.sound_range", "Sound range")
				.custom("gui.ancientwarfare.sound_block.min_delay", "Min. pause (s)")
				.custom("gui.ancientwarfare.sound_block.max_delay", "Max. pause (s)")
				.custom("gui.ancientwarfare.sound_block.repetitions", "Repetitions")
				.custom("gui.ancientwarfare.sound_block.time", "Time")
				.custom("gui.ancientwarfare.sound_block.time.any", "Any")
				.custom("gui.ancientwarfare.sound_block.time.day", "Day")
				.custom("gui.ancientwarfare.sound_block.time.night", "Night")
				.custom("gui.ancientwarfare.sound_block.random", "Random order")
				.custom("gui.ancientwarfare.sound_block.stops_when_claimed", "Ends when claimed")
				.custom("gui.ancientwarfare.sound_block.add", "Add")
				.custom("gui.ancientwarfare.sound_block.change", "Change")
				.custom("gui.ancientwarfare.sound_block.play", "Listen")
				.custom("gui.ancientwarfare.sound_block.volume", "Volume")
				.custom("gui.ancientwarfare.sound_block.up", "Up")
				.custom("gui.ancientwarfare.sound_block.down", "Down")
				.custom("gui.ancientwarfare.sound_block.remove", "Remove")
				.custom("gui.ancientwarfare.sound_block.choose", "Choose a sound")
				.custom("gui.ancientwarfare.gate", "Gate")
				.custom("gui.ancientwarfare.gate.repack", "Repack Gate")
				.custom("gui.ancientwarfare.gate.owner", "Owner")
				.custom("gui.ancientwarfare.stake", "Stake")
				.custom("gui.ancientwarfare.stake.show_entity", "Show Entity")
				.custom("gui.ancientwarfare.stake.entity_on_fire", "Entity On Fire")
				.custom("gui.ancientwarfare.stake.burns", "Burns")
				.custom("gui.ancientwarfare.statue", "Statue")
				.custom("gui.ancientwarfare.statue.model", "Creature")
				.custom("gui.ancientwarfare.statue.part", "Part")
				.custom("gui.ancientwarfare.statue.everything", "Everything")
				.custom("gui.ancientwarfare.statue.offset_x", "Move X")
				.custom("gui.ancientwarfare.statue.offset_y", "Move Y")
				.custom("gui.ancientwarfare.statue.offset_z", "Move Z")
				.custom("gui.ancientwarfare.statue.rotation_x", "Turn X")
				.custom("gui.ancientwarfare.statue.rotation_y", "Turn Y")
				.custom("gui.ancientwarfare.statue.rotation_z", "Turn Z")
				.custom("gui.ancientwarfare.statue.scale", "Size")
				.custom("gui.ancientwarfare.statue.reset", "Reset")
				.custom("gui.ancientwarfare.construction.solid", "Fill between corners")
				.custom("gui.ancientwarfare.construction.box", "Walls between corners")
				.custom("gui.ancientwarfare.construction.lake", "Fill a hole")
				.custom("gui.ancientwarfare.construction.layer", "Replace a layer")
				.custom("message.ancientwarfare.construction.block", "It fills with %s now")
				.custom("message.ancientwarfare.construction.second_corner", "First corner marked, now mark the opposite one")
				.custom("message.ancientwarfare.construction.ready", "Use it once more to fill")
				.custom("message.ancientwarfare.construction.filled", "%s blocks changed")
				.custom("message.ancientwarfare.spawner_placer.taken", "%s is in there now")
				.custom("message.ancientwarfare.spawner_placer.empty", "Use it on a creature first")
				.custom("message.ancientwarfare.invalid_conversion", "Why this block could not be converted:")
				.custom("message.ancientwarfare.loot_placer.copied", "Loot copied")
				.custom("message.ancientwarfare.loot_placer.empty", "Choose the loot first")
				.custom("message.ancientwarfare.loot_placer.filled", "The loot is in there now")
				.custom("tooltip.ancientwarfare.construction_tool", "Sneak and use it on a block to fill with that one")
				.custom("tooltip.ancientwarfare.construction_tool.mode", "Sneak and use in the air to forget the corners or change the mode")
				.custom("tooltip.ancientwarfare.construction_tool_lakes", "Fills a hole with water. It can be used once")
				.custom("tooltip.ancientwarfare.spawner_placer.empty", "Empty")
				.custom("tooltip.ancientwarfare.spawner_placer.creature", "Creature: %s")
				.custom("tooltip.ancientwarfare.spawner_placer", "Use on a creature to take it, on the ground to place a spawner")
				.custom("tooltip.ancientwarfare.loot_placer.table", "Loot: %s")
				.custom("tooltip.ancientwarfare.loot_placer.rolls", "Loot: %s, %s times")
				.custom("tooltip.ancientwarfare.loot_placer.container", "Places: %s")
				.custom("tooltip.ancientwarfare.loot_placer.message", "Message: %s")
				.custom("tooltip.ancientwarfare.loot_placer", "Use in the air to choose the loot, on a creature to let it guard, on a chest to fill it, on the ground to place one")
				.custom("tooltip.ancientwarfare.loot_placer.copy", "Sneak and use on a chest to copy its loot, in the air to forget it")
				.custom("gui.ancientwarfare.drafting.choose", "Choose")
				.custom("gui.ancientwarfare.drafting.start", "Start")
				.custom("gui.ancientwarfare.drafting.stop", "Stop")
				.custom("gui.ancientwarfare.drafting.needed", "Still needed")
				.custom("gui.ancientwarfare.drafting.progress", "Used %s of %s")
				.custom("gui.ancientwarfare.drafting.missing", "%s more needed")
				.custom("command.ancientwarfare.structure.unknown", "There is no structure %s")
				.custom("command.ancientwarfare.structure.not_scanned", "%s was not scanned in this world")
				.custom("command.ancientwarfare.structure.none", "There is no structure here")
				.custom("command.ancientwarfare.structure.built", "Built %s at %s")
				.custom("command.ancientwarfare.structure.deleted", "Deleted %s")
				.custom("command.ancientwarfare.structure.here", "This is %s")
				.custom("command.ancientwarfare.structure.nearest", "The nearest known structure is %s, at %s")
				.custom("item.ancientwarfare.gate_vertical_wooden", "Wooden Gate (vert. open)")
				.custom("item.ancientwarfare.gate_vertical_iron", "Iron Gate (vert. open)")
				.custom("item.ancientwarfare.gate_single_wood", "Wooden Gate (slide open)")
				.custom("item.ancientwarfare.gate_single_iron", "Iron Gate (slide open)")
				.custom("item.ancientwarfare.gate_double_wood", "Wooden Gate (split open)")
				.custom("item.ancientwarfare.gate_double_iron", "Iron Gate (split open)")
				.custom("item.ancientwarfare.gate_drawbridge", "Drawbridge (rotate open)")
				.custom(AWItems.WOODEN_GEAR.getDescriptionId(), "Wooden Gear Set")
				.custom(AWItems.IRON_GEAR.getDescriptionId(), "Iron Gear Set")
				.custom(AWItems.STEEL_GEAR.getDescriptionId(), "Steel Gear Set")
				.custom(AWItems.WOODEN_BEARINGS.getDescriptionId(), "Wooden Bushing Set")
				.custom(AWItems.IRON_BEARINGS.getDescriptionId(), "Iron Bushing Set")
				.custom(AWItems.STEEL_BEARINGS.getDescriptionId(), "Steel Bushing Set")
				.custom(AWItems.WOODEN_SHAFT.getDescriptionId(), "Wooden Torque Shaft")
				.custom(AWItems.IRON_SHAFT.getDescriptionId(), "Iron Torque Shaft")
				.custom(AWItems.STEEL_SHAFT.getDescriptionId(), "Steel Torque Shaft")
				.custom("gui.ancientwarfare.research.no_researcher", "No researcher")
				.custom("gui.ancientwarfare.research.use_to_bind", "Use to write your name in it")
				.custom("gui.ancientwarfare.research.researcher", "Researcher: %s")
				.custom("gui.ancientwarfare.research.use_to_view", "Use to read")
				.custom("gui.ancientwarfare.research.book_bound", "Your name is now in this book")
				.custom("gui.ancientwarfare.research.use_to_learn", "Use to learn, or to help with your current research")
				.custom("gui.ancientwarfare.research.learned", "Learned %s from the research note!")
				.custom("gui.ancientwarfare.research.added_progress", "The research note helped with your current research")
				.custom("gui.ancientwarfare.research.known_count", "Known research: %s of %s")
				.custom("gui.ancientwarfare.research.select", "Select a subject on the left page to read about it.")
				.custom("gui.ancientwarfare.research.known", "Known")
				.custom("gui.ancientwarfare.research.in_queue", "Being researched")
				.custom("gui.ancientwarfare.research.unknown", "Unknown")
				.custom("gui.ancientwarfare.research.time", "Research time: %s seconds")
				.custom("gui.ancientwarfare.research.research_needed", "Research needed:")
				.custom("gui.ancientwarfare.research.resources_needed", "Resources needed:")
				.custom("gui.ancientwarfare.research.info", "Open")
				.custom("gui.ancientwarfare.research.research_queue", "Research queue")
				.custom("gui.ancientwarfare.research.queued_research", "Queued research")
				.custom("gui.ancientwarfare.research.learnable_research", "Learnable research")
				.custom("gui.ancientwarfare.research.current_goal", "Goal: %s")
				.custom("gui.ancientwarfare.research.no_research", "None")
				.custom("gui.ancientwarfare.research.progress", "Progress")
				.custom("gui.ancientwarfare.research.input", "Input")
				.custom("gui.ancientwarfare.research.needed", "Needed")
				.custom("gui.ancientwarfare.research.adjacent", "Nearby: %s")
				.custom("gui.ancientwarfare.research.use_adjacent_inventory", "Also take resources from the inventory next to the station")
				.custom("gui.ancientwarfare.research.inventory_direction", "Where the inventory is, seen from the station")
				.custom("gui.ancientwarfare.research.inventory_side", "Which side of the inventory to take from")
				.custom("gui.ancientwarfare.research.energy", "Energy: %s / %s")
				.custom("gui.ancientwarfare.quill.work", "Use on a research station to speed it up")
				.custom("gui.ancientwarfare.hammer.work_mode", "Mode: work")
				.custom("gui.ancientwarfare.hammer.rotate_mode", "Mode: rotate blocks")
				.custom("gui.ancientwarfare.hammer.switch_mode", "Sneak and use in the air to switch mode")
				.custom("key.ancientwarfare.command", "Command of the Baton, Settings of a Spawner")
				.custom("key.ancientwarfare.work_bounds", "Show or Hide Work Areas")
				.custom("message.ancientwarfare.work_bounds.shown", "The areas of work sites are shown")
				.custom("message.ancientwarfare.work_bounds.hidden", "The areas of work sites are hidden")
				.custom("key.category.ancientwarfare.npc", "Ancient Warfare")
				.custom("gui.ancientwarfare.baton.mode", "Command: %s")
				.custom("gui.ancientwarfare.baton.select", "Use on your NPCs to select them")
				.custom("gui.ancientwarfare.baton.command", "Press %s to command them")
				.custom("gui.ancientwarfare.baton.switch_mode", "Sneak and use in the air, or sneak and turn the mouse wheel, to switch command")
				.custom("gui.ancientwarfare.baton.commanding", "Commanding (%s):")
				.custom("gui.ancientwarfare.baton.target", "Target:")
				.custom("gui.ancientwarfare.baton.clear", "Clear command")
				.custom("gui.ancientwarfare.baton.attack", "Attack")
				.custom("gui.ancientwarfare.baton.move", "Move or guard")
				.custom("gui.ancientwarfare.baton.set_home", "Set home")
				.custom("gui.ancientwarfare.baton.clear_home", "Clear home")
				.custom("gui.ancientwarfare.baton.set_upkeep", "Set upkeep point")
				.custom("gui.ancientwarfare.baton.clear_upkeep", "Clear upkeep point")
				.custom("gui.ancientwarfare.order.point_count", "Points: %s")
				.custom("gui.ancientwarfare.order.add_position", "Use on a block to add it")
				.custom("gui.ancientwarfare.order.open", "Use in the air to edit")
				.custom("gui.ancientwarfare.order.position_added", "Added to the order")
				.custom("gui.ancientwarfare.order.position_refused", "This can't be added to the order")
				.custom("gui.ancientwarfare.order.remove", "Remove")
				.custom("gui.ancientwarfare.order.move_up", "Move up")
				.custom("gui.ancientwarfare.order.move_down", "Move down")
				.custom("gui.ancientwarfare.order.less_time", "One minute less")
				.custom("gui.ancientwarfare.order.more_time", "One minute more")
				.custom("gui.ancientwarfare.order.minutes", "%s min")
				.custom("gui.ancientwarfare.order.priority", "When the NPC goes to another site")
				.custom("gui.ancientwarfare.order.priority.site_need", "Most needed")
				.custom("gui.ancientwarfare.order.priority.route", "Route")
				.custom("gui.ancientwarfare.order.priority.timed", "Timed")
				.custom("gui.ancientwarfare.order.shift", "When the NPC works")
				.custom("gui.ancientwarfare.order.shift.day", "Day shift")
				.custom("gui.ancientwarfare.order.shift.night", "Night shift")
				.custom("gui.ancientwarfare.route.fill_target_to", "Fill Upto")
				.custom("gui.ancientwarfare.route.fill_target_to.tooltip", "Try to FILL target inventory TO these amounts. Courier will not deposit anything if the inventory already has these stack sizes (or more).")
				.custom("gui.ancientwarfare.route.fill_courier_to", "Take Upto")
				.custom("gui.ancientwarfare.route.fill_courier_to.tooltip", "Try to TAKE these amounts FROM target inventory. Courier will not take anything if they are already carrying the specified numbers (or more) in the backpack.")
				.custom("gui.ancientwarfare.route.deposit_all_of", "Put Any")
				.custom("gui.ancientwarfare.route.deposit_all_of.tooltip", "Try to PUT ANY matches TO the target inventory. Stack sizes are ignored - will fill until target is full of matches or courier no longer holds any.")
				.custom("gui.ancientwarfare.route.withdraw_all_of", "Take Any")
				.custom("gui.ancientwarfare.route.withdraw_all_of.tooltip", "Try to TAKE ANY matches FROM the target inventory. Stack sizes are ignored - courier will take all matches until backpack full or inventory no longer has any.")
				.custom("gui.ancientwarfare.route.deposit_all_except", "Put Except")
				.custom("gui.ancientwarfare.route.deposit_all_except.tooltip", "Try to PUT ALL items EXCEPT the matches TO the target inventory. Stack sizes are ignored - will fill until target with non-matches until full or courier no longer has any.")
				.custom("gui.ancientwarfare.route.withdraw_all_except", "Take Except")
				.custom("gui.ancientwarfare.route.withdraw_all_except.tooltip", "Try to TAKE ALL items EXCEPT the matches FROM the target inventory. Stack sizes are ignored - courier will take all non-matches until backpack full or inventory no longer has any.")
				.custom("gui.ancientwarfare.route.deposit_ratio", "Put Ratio")
				.custom("gui.ancientwarfare.route.deposit_ratio.tooltip", "Try to PUT a specified ratio of matching items TO the target inventory. Item stack size in the filter determines the ratio where a stack of 2 is half, 3 is a third, etc.")
				.custom("gui.ancientwarfare.route.withdraw_ratio", "Take Ratio")
				.custom("gui.ancientwarfare.route.withdraw_ratio.tooltip", "Try to TAKE a specified ratio of matching items FROM the target inventory. Item stack size in the filter determines the ratio where a stack of 2 is half, 3 is a third, etc.")
				.custom("gui.ancientwarfare.route.deposit_exact", "Put Exact")
				.custom("gui.ancientwarfare.route.deposit_exact.tooltip", "Try to PUT the EXACT amount(s) specified TO the target inventory. If the courier does not have the stack EXACTLY, or it cannot COMPLETELY fit in the destination, it will NOT transfer.")
				.custom("gui.ancientwarfare.route.withdraw_exact", "Take Exact")
				.custom("gui.ancientwarfare.route.withdraw_exact.tooltip", "Try to TAKE the EXACT amount(s) specified FROM the target inventory. If a stack does not exist EXACTLY in the target, or the courier cannot COMPLETELY hold it, it will NOT transfer.")
				.custom("gui.ancientwarfare.route.fill_minimum", "Fill Minimum")
				.custom("gui.ancientwarfare.route.fill_minimum.tooltip", "Try to FILL a MINIMUM of the amount(s) specified TO the target inventory. Same as 'Fill Upto', except it will only put items if the target will result in having AT LEAST this amount. This check if performed PER STACK.")
				.custom("gui.ancientwarfare.route.take_minimum", "Take Minimum")
				.custom("gui.ancientwarfare.route.take_minimum.tooltip", "Try to TAKE a MINIMUM of the amount(s) specified FROM the target inventory. Same as 'Take Upto', except it will only take items if the courier will result in having AT LEAST this amount. This check if performed PER STACK.")
				.custom("gui.ancientwarfare.backpack.size", "Slots: %s")
				.custom("gui.ancientwarfare.order.trades", "Trades")
				.custom("gui.ancientwarfare.order.trades.tooltip", "What the trader sells")
				.custom("gui.ancientwarfare.order.stops", "Stops")
				.custom("gui.ancientwarfare.order.stops.tooltip", "Where the trader waits for customers. Use the order on the ground to add a place")
				.custom("gui.ancientwarfare.order.restock", "Restock")
				.custom("gui.ancientwarfare.order.restock.tooltip", "Where the trader gets its goods and leaves its earnings. Use the order on a chest to add it")
				.custom("gui.ancientwarfare.order.add_trade", "Add trade")
				.custom("gui.ancientwarfare.order.toggle_restock", "Restock after this stop")
				.custom("gui.ancientwarfare.order.items", "Choose the items")
				.custom("gui.ancientwarfare.order.items.help", "Left click: +1, right click: -1")
				.custom("gui.ancientwarfare.order.input", "Player gives")
				.custom("gui.ancientwarfare.order.output", "Player gets")
				.custom("gui.ancientwarfare.order.choose_side", "Add the items you click to this side")
				.custom("gui.ancientwarfare.order.add_inventory", "Use on a chest to add it")
				.custom("gui.ancientwarfare.order.damage", "Whether a damaged item is the same item")
				.custom("gui.ancientwarfare.order.damage.ignored", "Ignore damage")
				.custom("gui.ancientwarfare.order.damage.checked", "Same damage")
				.custom("gui.ancientwarfare.order.components", "Whether an item with another name or enchantment is the same item")
				.custom("gui.ancientwarfare.order.components.ignored", "Ignore data")
				.custom("gui.ancientwarfare.order.components.checked", "Same data")
				.custom("gui.ancientwarfare.trade.none", "This trader has no trades")
				.custom("gui.ancientwarfare.trade.no_backpack", "This trader is missing a backpack")
				.custom("gui.ancientwarfare.trade.left", "%s available")
				.custom("gui.ancientwarfare.trade.refills", "There will be more after the time below")
				.custom("gui.ancientwarfare.trade.setup", "Trade setup")
				.custom("gui.ancientwarfare.trade.new", "New trade")
				.custom("gui.ancientwarfare.trade.use_list", "Use a list")
				.custom("gui.ancientwarfare.trade.save_list", "Save as list")
				.custom("gui.ancientwarfare.trade.list_name", "Name of the list")
				.custom("gui.ancientwarfare.trade.only_faction", "Only for this faction")
				.custom("gui.ancientwarfare.trade.max", "Trades until it is sold out")
				.custom("gui.ancientwarfare.trade.refill", "Ticks until one more (-1: never)")
				.custom("message.ancientwarfare.trade_list.saved", "Saved the trades as %s")
				.custom("message.ancientwarfare.trade_list.not_saved", "The trades could not be saved as %s")
				.custom("gui.ancientwarfare.trade.trade", "Trade")
				.custom("gui.ancientwarfare.trade.sold_out", "Sold out")
				.custom("gui.ancientwarfare.trade.too_expensive", "You don't have enough")
				.custom("gui.ancientwarfare.songs", "Songs")
				.custom("gui.ancientwarfare.songs.random", "Random order")
				.custom("gui.ancientwarfare.songs.only_for_players", "Only when players are near")
				.custom("gui.ancientwarfare.songs.pause", "Pause: %s s")
				.custom("tune.ancientwarfare.drums", "Drums")
				.custom("tune.ancientwarfare.lord", "The Lord")
				.custom("tune.ancientwarfare.master", "The Master")
				.custom("tune.ancientwarfare.lute_player", "The Lute Player")
				.custom("tune.ancientwarfare.teller", "The Teller")
				.custom("tune.ancientwarfare.storyteller", "The Storyteller")
				.custom("gui.ancientwarfare.town_hall.deaths", "Dead NPCs: %s")
				.custom("gui.ancientwarfare.town_hall.clear_deaths", "Clear list")
				.custom("command.ancientwarfare.structure.not_ready", "Hold a structure scanner that has two corners, the place in front of the structure and a name")
				.custom("command.ancientwarfare.structure.no_scanner", "There is no scanner of %s in the land that is loaded")
				.custom("command.ancientwarfare.structure.scanners", "Saving the structures of %s scanners again")
				.custom("command.ancientwarfare.structure.exporting", "%s of %s structures saved")
				.custom("command.ancientwarfare.structure.not_exported", "Could not save %s")
				.custom("command.ancientwarfare.research.unknown", "There is no research called %s")
				.custom("command.ancientwarfare.research.added", "%s knows %s now")
				.custom("command.ancientwarfare.research.removed", "%s doesn't know %s any more")
				.custom("command.ancientwarfare.research.filled", "%s knows everything now")
				.custom("command.ancientwarfare.research.cleared", "%s doesn't know anything any more")
				.custom("command.ancientwarfare.faction.changed_all", "The reputation of %s with every faction that changes its mind is now %s")
				.custom("command.ancientwarfare.faction.unknown", "There is no faction called %s")
				.custom("command.ancientwarfare.faction.player", "Reputation of %s:")
				.custom("command.ancientwarfare.faction.value", "%s: %s")
				.custom("command.ancientwarfare.faction.changed", "The reputation of %s with %s is now %s")
				.custom("gui.ancientwarfare.order.side", "Side to take from")
				.custom("gui.ancientwarfare.order.upkeep_amount", "Food to take")
				.custom("gui.ancientwarfare.npc.follow", "Toggle follow. You can also sneak and use the NPC")
				.custom("command.ancientwarfare.faction.fixed", "What %s thinks of players never changes")
				.custom("subtitles.ancientwarfare.npc.hurt", "NPC hurts")
				.custom("subtitles.ancientwarfare.npc.death", "NPC dies")
				.custom("subtitles.ancientwarfare.npc.attack", "NPC attacks")
				.custom("gui.ancientwarfare.skin", "Appearance")
				.custom("gui.ancientwarfare.skin.default", "Default")
				.custom("gui.ancientwarfare.skin.player", "Skin of a player")
				.custom("gui.ancientwarfare.skin.of_player", "Skin of %s")
				.custom("gui.ancientwarfare.skin.npc", "Another NPC")
				.custom("gui.ancientwarfare.skin.player_name", "Name of the player")
				.custom("gui.ancientwarfare.skin.choose_type", "Choose a type of NPC")
				.custom("gui.ancientwarfare.skin.choose_texture", "Choose a skin")
				.custom("gui.ancientwarfare.skin.random", "Random skin")
				.custom("gui.ancientwarfare.skin.slim", "Slim arms")
				.custom("gui.ancientwarfare.npc.creative", "Creative controls")
				.custom("gui.ancientwarfare.npc.owner", "Owner")
				.custom("gui.ancientwarfare.npc.health_override", "Max health (-1: default)")
				.custom("gui.ancientwarfare.npc.damage_override", "Attack damage (-1: default)")
				.custom("gui.ancientwarfare.npc.armor_override", "Armor (-1: default)")
				.custom("gui.ancientwarfare.npc.can_move", "Can move")
				.custom("gui.ancientwarfare.npc.stands_ground", "Hold position")
				.custom("gui.ancientwarfare.npc.stands_ground.tooltip", "Shoots at enemies, but does not walk after them")
				.custom("gui.ancientwarfare.npc.slot.main_hand", "Weapon or tool")
				.custom("gui.ancientwarfare.npc.slot.offhand", "Shield or other item")
				.custom("gui.ancientwarfare.npc.slot.helmet", "Helmet")
				.custom("gui.ancientwarfare.npc.slot.chest", "Chestplate")
				.custom("gui.ancientwarfare.npc.slot.legs", "Leggings")
				.custom("gui.ancientwarfare.npc.slot.boots", "Boots")
				.custom("gui.ancientwarfare.npc.slot.order", "Orders")
				.custom("gui.ancientwarfare.npc.slot.upkeep_order", "Upkeep order")
				.custom("gui.ancientwarfare.town_hall.name", "Town name")
				.custom("gui.ancientwarfare.town_hall.range", "Range")
				.custom("gui.ancientwarfare.town_hall.death_list", "Fallen NPCs")
				.custom("gui.ancientwarfare.town_hall.death.name", "%s (%s)")
				.custom("gui.ancientwarfare.town_hall.death.position", "At %s, %s, %s")
				.custom("gui.ancientwarfare.town_hall.death.resurrected", "Resurrected")
				.custom("gui.ancientwarfare.town_hall.death.can_be_resurrected", "Can be resurrected by a priest")
				.custom("gui.ancientwarfare.town_hall.not_yours", "This town hall belongs to somebody else")
				.custom("gui.ancientwarfare.npc.set_home", "Set home")
				.custom("gui.ancientwarfare.npc.clear_home", "Clear home")
				.custom("gui.ancientwarfare.npc.recall", "Recall NPC to inventory")
				.custom("gui.ancientwarfare.npc.level", "Level: %s (total %s)")
				.custom("gui.ancientwarfare.npc.health", "Health: %s / %s")
				.custom("gui.ancientwarfare.npc.food", "Food: %s")
				.custom("gui.ancientwarfare.npc.hungry", "Hungry")
				.custom("gui.ancientwarfare.worksite.sides", "Sides")
				.custom("gui.ancientwarfare.worksite.bounds", "Work area")
				.custom("gui.ancientwarfare.worksite.settings", "Other settings")
				.custom("gui.ancientwarfare.worksite.max_size", "Up to %s wide")
				.custom("gui.ancientwarfare.worksite.section.output", "Output")
				.custom("gui.ancientwarfare.worksite.section.plants", "Plants")
				.custom("gui.ancientwarfare.worksite.section.supplies", "Supplies")
				.custom("gui.ancientwarfare.worksite.section.food", "Food")
				.custom("gui.ancientwarfare.worksite.section.tools", "Tools")
				.custom("gui.ancientwarfare.worksite.section.none", "Nothing")
				.custom("gui.ancientwarfare.worksite.setting.harvest_fish", "Harvest fish")
				.custom("gui.ancientwarfare.worksite.setting.harvest_ink", "Harvest ink")
				.custom("gui.ancientwarfare.worksite.setting.max_pigs", "Max pigs")
				.custom("gui.ancientwarfare.worksite.setting.max_cows", "Max cows")
				.custom("gui.ancientwarfare.worksite.setting.max_sheep", "Max sheep")
				.custom("gui.ancientwarfare.worksite.setting.max_chickens", "Max chickens")
				.custom("gui.ancientwarfare.side.top", "Top")
				.custom("gui.ancientwarfare.side.bottom", "Bottom")
				.custom("gui.ancientwarfare.side.front", "Front")
				.custom("gui.ancientwarfare.side.rear", "Rear")
				.custom("gui.ancientwarfare.side.left", "Left")
				.custom("gui.ancientwarfare.side.right", "Right")
				.custom("gui.ancientwarfare.energy", "Energy: %s / %s")
				.custom("gui.ancientwarfare.auto_crafting.ingredients", "Ingredients")
				.custom("gui.ancientwarfare.crafting.other_recipe", "Recipe %s of %s with these items")
				.custom("gui.ancientwarfare.torque.status", "Stored | In | Out | Loss :: %s | %s | %s | %s")
				.custom("gui.ancientwarfare.warehouse.search", "Search")
				.custom("gui.ancientwarfare.warehouse.sort_type", "Sort by")
				.custom("gui.ancientwarfare.warehouse.sort_order", "Sort order")
				.custom("gui.ancientwarfare.warehouse.sort.name", "Name")
				.custom("gui.ancientwarfare.warehouse.sort.quantity", "Quantity")
				.custom("gui.ancientwarfare.warehouse.sort.damage", "Damage")
				.custom("gui.ancientwarfare.warehouse.storage", "Storage: %s / %s")
				.custom("gui.ancientwarfare.warehouse.stored", "Stored: %s")
				.custom("gui.ancientwarfare.warehouse.filters", "Only stores:")
				.custom("gui.ancientwarfare.warehouse.requested", "Items to keep here")
				.custom("gui.ancientwarfare.warehouse.contents", "Contents")
				.custom("gui.ancientwarfare.warehouse.type_amount", "Type a number to set the amount")
				.custom("tooltip.ancientwarfare.linked", "Linked to warehouse at %s")
				.custom("tooltip.ancientwarfare.not_linked", "Use on a warehouse to link it")
				.custom(AWBlocks.WAREHOUSE_CONTROL.getDescriptionId(), "Warehouse Control Block")
				.custom(AWBlocks.WAREHOUSE_CRAFTING.getDescriptionId(), "Warehouse Crafting Table")
				.custom(AWBlocks.CHUNK_LOADER_SIMPLE.getDescriptionId(), "Simple Chunk Loader")
				.custom(AWBlocks.CHUNK_LOADER_DELUXE.getDescriptionId(), "Deluxe Chunk Loader")
				.custom(AWBlocks.WAREHOUSE_STORAGES.get(WarehouseStorageBlock.Size.SMALL).getDescriptionId(), "Small Warehouse Storage")
				.custom(AWBlocks.WAREHOUSE_STORAGES.get(WarehouseStorageBlock.Size.MEDIUM).getDescriptionId(), "Medium Warehouse Storage")
				.custom(AWBlocks.WAREHOUSE_STORAGES.get(WarehouseStorageBlock.Size.LARGE).getDescriptionId(), "Large Warehouse Storage")
				.custom("gui.ancientwarfare.mailbox.name", "This mailbox")
				.custom("gui.ancientwarfare.mailbox.target", "Send to")
				.custom("gui.ancientwarfare.mailbox.public", "Public")
				.custom("gui.ancientwarfare.mailbox.private", "Private")
				.custom("gui.ancientwarfare.mailbox.private.tooltip", "Private names are only for you. Everyone can use public names")
				.custom("gui.ancientwarfare.mailbox.new_name", "New name")
				.custom("gui.ancientwarfare.mailbox.add", "Add")
				.custom("gui.ancientwarfare.mailbox.delete", "Delete")
				.custom("gui.ancientwarfare.worksite.section.received", "Received")
				.custom("gui.ancientwarfare.worksite.section.to_send", "To send")
				.custom("gui.ancientwarfare.chunk_loader.help", "Click the chunks that should stay loaded")
				.custom(AWBlocks.AUTO_CRAFTING.getDescriptionId(), "Auto Crafting Table")
				.custom(AWBlocks.HAND_CRANKED_GENERATOR.getDescriptionId(), "Hand Cranked Torque Generator")
				.custom(AWBlocks.WINDMILL_GENERATOR.getDescriptionId(), "Windmill Controller")
				.custom("gui.ancientwarfare.direction.down", "Down")
				.custom("gui.ancientwarfare.direction.up", "Up")
				.custom("gui.ancientwarfare.direction.north", "North")
				.custom("gui.ancientwarfare.direction.south", "South")
				.custom("gui.ancientwarfare.direction.west", "West")
				.custom("gui.ancientwarfare.direction.east", "East")
		;

		for (TorqueTier tier : TorqueTier.values()) {
			String name = ConventionText.snakeCaseToTitleCase(tier.id());
			builder.custom(AWBlocks.TORQUE_SHAFTS.get(tier).getDescriptionId(), name + " Torque Shaft");
			builder.custom(AWBlocks.TORQUE_JUNCTIONS.get(tier).getDescriptionId(), name + " Torque Junction");
			builder.custom(AWBlocks.TORQUE_DISTRIBUTORS.get(tier).getDescriptionId(), name + " Torque Distributor");
			builder.custom(AWBlocks.FLYWHEEL_CONTROLLERS.get(tier).getDescriptionId(), name + " Flywheel Controller");
			builder.custom(AWBlocks.FLYWHEEL_STORAGES.get(tier).getDescriptionId(), name + " Flywheel Energy Storage");
		}
		AWItems.WORKSITE_UPGRADES.forEach((upgrade, item) -> builder.custom(item.getDescriptionId(), switch (upgrade) {
			case SIZE_MEDIUM -> "Medium Bounds";
			case SIZE_LARGE -> "Large Bounds";
			case QUARRY_MEDIUM -> "Medium Quarry";
			case QUARRY_LARGE -> "Large Quarry";
			case ENCHANTED_TOOLS_1 -> "Lightly Enchanted Tools";
			case ENCHANTED_TOOLS_2 -> "Highly Enchanted Tools";
			case TOOL_QUALITY_1 -> "Basic Tool Quality";
			case TOOL_QUALITY_2 -> "Intermediate Tool Quality";
			case TOOL_QUALITY_3 -> "Advanced Tool Quality";
			case BASIC_CHUNK_LOADER -> "Basic Chunkloader";
			case QUARRY_CHUNK_LOADER -> "Quarry Chunkloader";
		} + " Upgrade"));

		for (NpcRole role : NpcRole.values()) {
			String name = ConventionText.snakeCaseToTitleCase(role.getSerializedName());
			builder.custom("item.ancientwarfare.npc_spawner." + role.getSerializedName(), name + " NPC");
			builder.custom("npc.ancientwarfare." + role.getSerializedName(), name);
		}
		for (String job : List.of("farmer", "lumberjack", "miner", "craftsman", "researcher", "soldier", "archer", "medic", "engineer", "commander")) {
			builder.custom("npc.ancientwarfare." + job, ConventionText.snakeCaseToTitleCase(job));
		}
		for (String goal : RESEARCH_GOALS) {
			builder.custom("research.ancientwarfare." + goal, ConventionText.snakeCaseToTitleCase(goal));
		}

		for (Item item : Stream.concat(AWItems.WEAPONS.stream(), AWItems.SHIELDS.stream()).toList()) {
			String name = BuiltInRegistries.ITEM.getKey(item).getPath();
			// Variants of a shield have a number.
			String base = name.replaceAll("_\\d+$", "");
			if (builder.named.contains(item.getDescriptionId())) {
				continue;
			}
			builder.custom(item.getDescriptionId(), base.startsWith("shield_") ? ConventionText.snakeCaseToTitleCase(base.substring(7)) + " Shield" : ConventionText.snakeCaseToTitleCase(base));
		}
		npcs.factions().forEach(faction -> {
			switch (faction.id().getPath()) {
				case "coven" -> builder.custom(faction.getDescription(), "Witch's Coven");
				case "guild" -> builder.custom(faction.getDescription(), "Merchant Guild");
				default -> {
					builder.custom(faction.getDescription(), ConventionText.snakeCaseToTitleCase(faction.id().getPath()));
				}
			}
		});
		addVehicles(builder);
		npcs.forEach(npc -> builder.custom(npc.getTranslationKey(), npc.getName()));
		builder.custom("item.ancientwarfare.construction_tool_lakes", "Lake Construction Tool");
		builder.custom("item.ancientwarfare.loot_placer", "Loot Chest Placer");
		builder.rest();
	}

	private static void addVehicles(AWTranslationBuilder builder) {
		String[] names = {"Catapult Stand Fixed", "Catapult Stand Turret", "Catapult Mobile Fixed", "Catapult Mobile Turret", "Ballista Stand Fixed", "Ballista Stand Turret", "Ballista Mobile Fixed", "Ballista Mobile Turret",
				"Battering Ram", "Cannon Stand Fixed", "Cannon Stand Turret", "Cannon Mobile Fixed", "Hwacha", "Trebuchet Stand Fixed", "Trebuchet Stand Turret", "Trebuchet Mobile Fixed", "Giant Trebuchet",
				"Chest Cart", "Boat Ballista", "Boat Catapult", "Boat Transport"};
		VehicleItems.VEHICLES.forEach((type, items) -> items.forEach(item -> builder.custom(item.getDescriptionId(), names[type.ordinal()])));
		VehicleItems.AMMO.forEach((ammo, item) -> builder.custom(item.getDescriptionId(), ammoName(ammo.name())));
		VehicleItems.ARMOR.forEach((armor, item) -> builder.custom(item.getDescriptionId(), ConventionText.snakeCaseToTitleCase(armor.name().toLowerCase(Locale.ROOT)) + " Vehicle Armor"));
		VehicleItems.MATERIALS.forEach((name, item) -> {
			if (!List.of("mobility_unit", "turret_components", "counter_weight_unit").contains(name)) {
				builder.custom(item.getDescriptionId(), ConventionText.snakeCaseToTitleCase(name));
			}
		});
		builder
				.custom("entity.ancientwarfare.vehicle", "Vehicle")
				.custom("entity.ancientwarfare.vehicle_missile", "Missile")
				.custom("item.ancientwarfare.mobility_unit", "Mobility Unit")
				.custom("item.ancientwarfare.turret_components", "Turret Unit")
				.custom("item.ancientwarfare.counter_weight_unit", "Counterweight Unit")
				.custom("item.ancientwarfare.vehicle_upgrade_speed", "Iron Bearings Upgrade")
				.custom("item.ancientwarfare.vehicle_upgrade_aim", "Basic Trajectory Calculator")
				.custom("item.ancientwarfare.vehicle_upgrade_reload", "Spring-Fed Reloader")
				.custom("item.ancientwarfare.vehicle_upgrade_power", "Power Upgrade")
				.custom("item.ancientwarfare.vehicle_upgrade_turret_pitch", "Pitch Extension")
				.custom("item.ancientwarfare.vehicle_upgrade_pitch_up", "Turret Wedge: +3°")
				.custom("item.ancientwarfare.vehicle_upgrade_pitch_down", "Turret Wedge: -3°")
				.custom("message.ancientwarfare.vehicle.setup", "It will be ready in %s seconds")
				.custom("message.ancientwarfare.vehicle.no_room", "There is not enough room for it here")
				.custom("key.category.ancientwarfare.vehicle", "Ancient Warfare Vehicles")
				.custom("key.ancientwarfare.vehicle.aim_up", "Aim Higher")
				.custom("key.ancientwarfare.vehicle.aim_down", "Aim Lower")
				.custom("key.ancientwarfare.vehicle.turret_left", "Turn Turret Left")
				.custom("key.ancientwarfare.vehicle.turret_right", "Turn Turret Right")
				.custom("key.ancientwarfare.vehicle.mouse_aim", "Aim With Mouse or Keys")
				.custom("key.ancientwarfare.vehicle.list_ammo", "Choose Ammunition")
				.custom("key.ancientwarfare.vehicle.previous_ammo", "Previous Ammunition")
				.custom("key.ancientwarfare.vehicle.next_ammo", "Next Ammunition")
				.custom("gui.ancientwarfare.vehicle.name", "%s (%s/%s)")
				.custom("gui.ancientwarfare.vehicle.health", "Health: %s/%s")
				.custom("gui.ancientwarfare.vehicle.range", "Range: %s m")
				.custom("gui.ancientwarfare.vehicle.pitch", "Pitch: %s°")
				.custom("gui.ancientwarfare.vehicle.power", "Power: %s m/s")
				.custom("gui.ancientwarfare.vehicle.aim_mouse", "Aims with the mouse")
				.custom("gui.ancientwarfare.vehicle.aim_keys", "Aims with the keys")
				.custom("gui.ancientwarfare.vehicle.speed", "Speed: %s m/s")
				.custom("gui.ancientwarfare.vehicle.no_ammo", "No ammunition")
				.custom("gui.ancientwarfare.vehicle.select_ammo", "Choose Ammunition")
				.custom("gui.ancientwarfare.vehicle.stats", "Stats")
				.custom("gui.ancientwarfare.vehicle.pack", "Pack")
				.custom("gui.ancientwarfare.vehicle.pack.tooltip", "Turns it into an item again and drops what is inside")
				.custom("gui.ancientwarfare.vehicle.ammo", "Ammo")
				.custom("gui.ancientwarfare.vehicle.upgrades", "Upgrades")
				.custom("gui.ancientwarfare.vehicle.armor_slots", "Armor")
				.custom("gui.ancientwarfare.vehicle.storage", "Storage (rows %s-%s of %s)")
				.custom("gui.ancientwarfare.vehicle.weight", "Weight: %s kg")
				.custom("gui.ancientwarfare.vehicle.max_speed", "Top speed: %s m/s")
				.custom("gui.ancientwarfare.vehicle.max_range", "Range: %s m")
				.custom("gui.ancientwarfare.vehicle.max_power", "Launch speed: %s m/s")
				.custom("gui.ancientwarfare.vehicle.accuracy", "Accuracy: %s%%")
				.custom("gui.ancientwarfare.vehicle.reload", "Reload time: %s s")
				.custom("gui.ancientwarfare.vehicle.pitch_limits", "Pitch: %s° to %s°")
				.custom("gui.ancientwarfare.vehicle.turret_limit", "Turret: %s° to each side")
				.custom("gui.ancientwarfare.vehicle.armor", "Protection: %s%%, explosions %s%%, fire %s%%")
				.custom("tooltip.ancientwarfare.vehicle.material", "%s (level %s)")
				.custom("tooltip.ancientwarfare.vehicle.health", "Health: %s/%s")
				.custom("tooltip.ancientwarfare.vehicle.torsion", "Torsion powered")
				.custom("tooltip.ancientwarfare.vehicle.gunpowder", "Gunpowder powered")
				.custom("tooltip.ancientwarfare.vehicle.weight", "Counterweight powered")
				.custom("tooltip.ancientwarfare.vehicle.ram", "Breaks gates and walls")
				.custom("tooltip.ancientwarfare.vehicle.no_weapon", "Has no weapon")
				.custom("tooltip.ancientwarfare.vehicle.boat", "Boat")
				.custom("tooltip.ancientwarfare.vehicle.mobile", "Can be driven")
				.custom("tooltip.ancientwarfare.vehicle.fixed", "Can only turn")
				.custom("tooltip.ancientwarfare.vehicle.no_turret", "Has no turret")
				.custom("tooltip.ancientwarfare.vehicle.small_turret", "Its turret turns a bit to both sides")
				.custom("tooltip.ancientwarfare.vehicle.full_turret", "Its turret turns all the way around")
				.custom("tooltip.ancientwarfare.vehicle.barrage", "Shoots a barrage of rockets")
				.custom("tooltip.ancientwarfare.vehicle.storage", "Has room for cargo")
				.custom("tooltip.ancientwarfare.vehicle.large", "Very large")
				.custom("tooltip.ancientwarfare.vehicle.component", "Vehicle component")
				.custom("tooltip.ancientwarfare.vehicle.ammo_material", "Vehicle ammo material")
				.custom("tooltip.ancientwarfare.vehicle.upgrade", "Vehicle upgrade")
				.custom("tooltip.ancientwarfare.vehicle.ammo.spread", "Spawns %s submunitions on firing")
				.custom("tooltip.ancientwarfare.vehicle.ammo.cluster", "Spawns %s submunitions on impact")
				.custom("tooltip.ancientwarfare.vehicle.ammo.flame", "Flammable oil")
				.custom("tooltip.ancientwarfare.vehicle.ammo.napalm", "Liquid fire")
				.custom("tooltip.ancientwarfare.vehicle.ammo.explosive", "Explosives")
				.custom("tooltip.ancientwarfare.vehicle.ammo.high_explosive", "High explosives")
				.custom("tooltip.ancientwarfare.vehicle.ammo.flame_bolt", "Soaked in flammable oil")
				.custom("tooltip.ancientwarfare.vehicle.ammo.explosive_bolt", "Has an explosive tip")
				.custom("tooltip.ancientwarfare.vehicle.ammo.explosive_rocket", "Has an explosive tip")
				.custom("tooltip.ancientwarfare.vehicle.ammo.airburst", "Proximity detonator")
				.custom("tooltip.ancientwarfare.vehicle.ammo_weight", "Weight: %s kg")
				.custom("tooltip.ancientwarfare.vehicle.ammo_damage", "Damage: %s")
				.custom("tooltip.ancientwarfare.vehicle.for_catapult", "Can be fired from: Catapult, Trebuchet")
				.custom("tooltip.ancientwarfare.vehicle.for_ballista", "Can be fired from: Ballista")
				.custom("tooltip.ancientwarfare.vehicle.for_cannon", "Can be fired from: Cannon")
				.custom("tooltip.ancientwarfare.vehicle.for_hwacha", "Can be fired from: Hwacha")
				.custom("tooltip.ancientwarfare.vehicle.armor", "Protects against damage by %s%%, explosions by %s%% and fire by %s%%")
				.custom("tooltip.ancientwarfare.vehicle.armor_weight", "Weight: %s kg")
				.custom("tooltip.ancientwarfare.vehicle.upgrade_speed", "Top speed +0.25 m/s")
				.custom("tooltip.ancientwarfare.vehicle.upgrade_aim", "Halves how much it misses")
				.custom("tooltip.ancientwarfare.vehicle.upgrade_reload", "Reloads 10%% faster")
				.custom("tooltip.ancientwarfare.vehicle.upgrade_power", "Launch speed +10%%")
				.custom("tooltip.ancientwarfare.vehicle.upgrade_turret_pitch", "Can aim 3° higher and lower")
				.custom("tooltip.ancientwarfare.vehicle.upgrade_pitch_up", "Aims 3° higher")
				.custom("tooltip.ancientwarfare.vehicle.upgrade_pitch_down", "Aims 3° lower")
				.custom("death.attack.ancientwarfare.vehicle_missile", "%s was hit by a siege engine")
				.custom("death.attack.ancientwarfare.vehicle_missile.player", "%s was hit by a siege engine of %s")
				.custom("death.attack.ancientwarfare.vehicle_flame_missile", "%s was burned by a siege engine")
				.custom("death.attack.ancientwarfare.vehicle_flame_missile.player", "%s was burned by a siege engine of %s")
				.custom("death.attack.ancientwarfare.vehicle_explosive_missile", "%s was blown up by a siege engine")
				.custom("death.attack.ancientwarfare.vehicle_explosive_missile.player", "%s was blown up by a siege engine of %s")
				.custom("death.attack.ancientwarfare.battering_ram", "%s was rammed")
				.custom("death.attack.ancientwarfare.battering_ram.player", "%s was rammed by %s");
	}

	private static String ammoName(String name) {
		name = name.substring("ammo_".length()).replace("napalm_shot", "dragon_fire").replace("iron_shot", "cannonball").replace("canister_shot", "canister").replace("grape_shot", "grapeshot");
		if (name.endsWith("_big")) {
			name = "high_" + name.replace("_big", "");
		}
		// The kind comes before the bolt or the rocket.
		name = name.replaceAll("_(bolt|rocket)_(\\w+)$", "_$2_$1");
		return ConventionText.snakeCaseToTitleCase(name) + (Character.isDigit(name.charAt(name.length() - 1)) ? "kg" : "");
	}

	static class AWTranslationBuilder {

		private final TranslationBuilder translationBuilder;
		private Function<Object, String> keyFunction;

		private final Set<String> named = new HashSet<>();

		private AWTranslationBuilder(TranslationBuilder translationBuilder) {
			this.translationBuilder = translationBuilder;
		}

		static AWTranslationBuilder start(TranslationBuilder translationBuilder) {
			return new AWTranslationBuilder(translationBuilder);
		}

		public AWTranslationBuilder forBlocks() {
			this.keyFunction = o -> ((Block) o).getDescriptionId();
			return this;
		}

		public AWTranslationBuilder forItems() {
			this.keyFunction = o -> ((Item) o).getDescriptionId();
			return this;
		}

		public AWTranslationBuilder forEntityTypes() {
			this.keyFunction = o -> ((EntityType<?>) o).getDescriptionId();
			return this;
		}

		public AWTranslationBuilder forTags() {
			this.keyFunction = o -> ((FabricTagKey) o).getTranslationKey();
			return this;
		}

		public AWTranslationBuilder forCreativeTabs() {
			this.keyFunction = o -> "itemGroup." + ((ResourceKey<?>) o).identifier().getPath();
			return this;
		}

		public AWTranslationBuilder custom(String key, String value) {
			add(key, value);
			return this;
		}

		public AWTranslationBuilder customPair(Pair<MutableComponent, MutableComponent> pair, String left, String right) {
			add(((TranslatableContents) pair.getFirst().getContents()).getKey(), left);
			add(((TranslatableContents) pair.getSecond().getContents()).getKey(), right);
			return this;
		}

		private void add(String key, String value) {
			named.add(key);
			translationBuilder.add(key, value);
		}

		/** Blocks and items that nobody named are called like their id. */
		public void rest() {
			BuiltInRegistries.BLOCK.stream().filter(block -> isOurs(BuiltInRegistries.BLOCK.getKey(block)) && !named.contains(block.getDescriptionId())).forEach(block -> forBlocks().auto(block));
			BuiltInRegistries.ITEM.stream().filter(item -> isOurs(BuiltInRegistries.ITEM.getKey(item)) && !named.contains(item.getDescriptionId())).forEach(item -> forItems().auto(item));
		}

		private static boolean isOurs(Identifier id) {
			return id.getNamespace().equals(AncientWarfare.MOD_ID);
		}

		private String lastSegment(String key) {
			int idx = key.lastIndexOf('.');
			return (idx == -1) ? key : key.substring(idx + 1);
		}

		private void addAuto(Object obj, Function<String, String> transform) {
			String key = keyFunction.apply(obj);
			if (named.contains(key)) {
				return;
			}
			String base = lastSegment(key);
			add(key, transform.apply(ConventionText.snakeCaseToTitleCase(base)));
		}

		@SafeVarargs
		public final <T> AWTranslationBuilder auto(T... objects) {
			return auto(s -> s, objects);
		}

		@SafeVarargs
		public final <T> AWTranslationBuilder auto(Function<String, String> transform, T... objects) {
			for (var o : objects) {
				addAuto(o, transform);
			}
			return this;
		}

		@SafeVarargs
		public final <T> AWTranslationBuilder autoWith(Function<String, String> transform, T... objects) {
			return auto(transform, objects);
		}
	}
}
