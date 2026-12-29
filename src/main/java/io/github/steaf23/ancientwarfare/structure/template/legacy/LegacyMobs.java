package io.github.steaf23.ancientwarfare.structure.template.legacy;

import io.github.steaf23.ancientwarfare.vehicle.VehicleType;
import com.mojang.serialization.DynamicOps;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStackTemplate;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;

/** Turns the entities of 1.12 into the current ones. */
public class LegacyMobs {
	/** Creatures of mods that no longer exist, and what stands in for them. */
	private static final Map<String, String> REPLACEMENTS = Map.ofEntries(
			Map.entry("primitivemobs:skeleton_warrior", "skeleton"),
			Map.entry("primitivemobs:haunted_tool", "vex"),
			Map.entry("primitivemobs:support_creeper", "creeper"),
			Map.entry("primitivemobs:rocket_creeper", "creeper"),
			Map.entry("primitivemobs:treasure_slime", "slime"),
			Map.entry("primitivemobs:baby_spider", "cave_spider"),
			Map.entry("primitivemobs:mother_spider", "spider"),
			Map.entry("primitivemobs:dodo", "chicken"),
			Map.entry("primitivemobs:trollager", "vindicator"),
			Map.entry("primitivemobs:traveling_merchant", "wandering_trader"),
			Map.entry("primitivemobs:lost_miner", "villager"),
			Map.entry("mocreatures:silverskeleton", "skeleton"),
			Map.entry("mocreatures:werewolf", "zombie"),
			Map.entry("mocreatures:horsemob", "zombie_horse"),
			Map.entry("mocreatures:scorpion", "spider"),
			Map.entry("mocreatures:wwolf", "wolf"),
			Map.entry("mocreatures:kitty", "cat"),
			Map.entry("mocreatures:bee", "bee"),
			Map.entry("mocreatures:wraith", "vex"),
			Map.entry("mocreatures:flamewraith", "blaze"),
			Map.entry("mod_lavacow:raven", "parrot"),
			Map.entry("mod_lavacow:banshee", "vex"),
			Map.entry("mod_lavacow:undertaker", "zombie"),
			Map.entry("thesummoner:summoner", "evoker"),
			Map.entry("vampirism:vampire", "zombie"),
			Map.entry("vampirism:advanced_vampire", "zombie_villager"),
			Map.entry("vampirism:converted_sheep", "sheep"),
			Map.entry("ebwizardry:evil_wizard", "evoker"),
			Map.entry("ebwizardry:shadow_wraith", "vex"),
			Map.entry("gravestone-extended:gsvampirebat", "bat"),
			Map.entry("gravestone-extended:gsskeletonraider", "skeleton"),
			Map.entry("gravestone-extended:gspossessedarmor", "zombie"),
			Map.entry("iceandfire:dread_knight", "wither_skeleton"),
			Map.entry("betteranimalsplus:crab", "turtle"),
			Map.entry("betteranimalsplus:horseshoecrab", "turtle"),
			Map.entry("betteranimalsplus:nautilus", "nautilus"),
			Map.entry("betteranimalsplus:shark", "dolphin"),
			Map.entry("betteranimalsplus:jellyfish", "glow_squid"),
			Map.entry("betteranimalsplus:eel_saltwater", "squid"),
			Map.entry("betteranimalsplus:feralwolf", "wolf"),
			Map.entry("betteranimalsplus:goat", "goat"),
			Map.entry("betteranimalsplus:goose", "chicken"),
			Map.entry("betteranimalsplus:pheasant", "chicken"),
			Map.entry("betteranimalsplus:turkey", "chicken"),
			Map.entry("betteranimalsplus:hirschgeist", "stray"),
			Map.entry("dungeonmobs:dmghoul", "husk"),
			Map.entry("dungeonmobs:dmhookhorror", "zombie"),
			Map.entry("dungeonmobs:dmshrieker", "creeper"),
			Map.entry("dungeonmobs:dmcavefisher", "spider"),
			Map.entry("dungeonmobs:dmvampire", "zombie"),
			Map.entry("dungeonmobs:dmbeholder", "blaze"),
			Map.entry("dungeonmobs:dmrustmonster", "silverfish"),
			Map.entry("dungeonmobs:dmeldermob", "witch"),
			Map.entry("dungeonmobs:dmghost", "vex"),
			Map.entry("dungeonmobs:dmillithid", "witch"),
			Map.entry("dungeonmobs:dmumberhulk", "ravager"),
			Map.entry("dungeonmobs:dmrakshasa", "vindicator"),
			Map.entry("dungeonmobs:dmmanticore", "ravager"),
			Map.entry("dungeonmobs:dmrevenant", "zombie"),
			Map.entry("dungeonmobs:dmdestrachan", "ravager"),
			Map.entry("grimoireofgaia:goblin_feral", "zombie"),
			Map.entry("grimoireofgaia:goblin", "vindicator"),
			Map.entry("grimoireofgaia:orc", "vindicator"),
			Map.entry("grimoireofgaia:naga", "drowned"),
			Map.entry("grimoireofgaia:sharko", "drowned"),
			Map.entry("grimoireofgaia:cyan_flower", "creeper"),
			Map.entry("grimoireofgaia:gelatinous_slime", "slime"),
			Map.entry("grimoireofgaia:chest", "zombie"),
			Map.entry("grimoireofgaia:butler", "zombie"),
			Map.entry("grimoireofgaia:dryad", "witch"),
			Map.entry("grimoireofgaia:witch", "witch"),
			Map.entry("grimoireofgaia:minotaur", "ravager"),
			Map.entry("grimoireofgaia:mimic", "zombie"),
			Map.entry("grimoireofgaia:mermaid", "drowned"),
			Map.entry("grimoireofgaia:illager_inquisitor", "evoker"),
			Map.entry("grimoireofgaia:illager_fire", "illusioner"),
			Map.entry("grimoireofgaia:beholder", "blaze"),
			Map.entry("grimoireofgaia:gryphon", "ravager"),
			Map.entry("grimoireofgaia:valkyrie", "vindicator"),
			Map.entry("grimoireofgaia:siren", "drowned"),
			Map.entry("grimoireofgaia:yeti", "polar_bear"),
			Map.entry("grimoireofgaia:harpy_wizard", "witch"),
			Map.entry("grimoireofgaia:harpy", "phantom"),
			Map.entry("grimoireofgaia:spriggan", "skeleton"),
			Map.entry("grimoireofgaia:centaur", "skeleton"),
			Map.entry("grimoireofgaia:satyress", "witch"),
			Map.entry("grimoireofgaia:toad", "frog"),
			Map.entry("grimoireofgaia:trader", "wandering_trader"),
			Map.entry("grimoireofgaia:matango", "zombie"),
			Map.entry("grimoireofgaia:dwarf", "vindicator"),
			Map.entry("grimoireofgaia:bone_knight", "wither_skeleton"),
			Map.entry("grimoireofgaia:ant_hill", "silverfish"),
			Map.entry("grimoireofgaia:selkie", "drowned"),
			Map.entry("grimoireofgaia:cobble_golem", "iron_golem"),
			Map.entry("grimoireofgaia:cobblestone_golem", "iron_golem"),
			Map.entry("grimoireofgaia:cyclops", "ravager"),
			Map.entry("grimoireofgaia:flesh_lich", "zombie"),
			Map.entry("grimoireofgaia:mummy", "husk"),
			Map.entry("grimoireofgaia:vampire", "zombie"),
			Map.entry("grimoireofgaia:spawner_vampire", "zombie"),
			Map.entry("grimoireofgaia:mandragora", "creeper"),
			Map.entry("grimoireofgaia:hunter", "pillager"),
			Map.entry("grimoireofgaia:werecat", "zombie"),
			Map.entry("grimoireofgaia:creep", "creeper"),
			Map.entry("iceandfire:dread_ghoul", "husk"),
			Map.entry("iceandfire:dread_thrall", "skeleton"),
			Map.entry("iceandfire:dread_scuttler", "spider"),
			Map.entry("iceandfire:dread_beast", "wolf"),
			Map.entry("iceandfire:dread_lich", "evoker"),
			Map.entry("iceandfire:dread_horse", "skeleton_horse"),
			Map.entry("iceandfire:cyclops", "ravager"),
			Map.entry("iceandfire:seaserpent", "guardian"),
			Map.entry("iceandfire:snowvillager", "villager"),
			Map.entry("iceandfire:amphithere", "phantom"),
			Map.entry("iceandfire:if_troll", "ravager"),
			Map.entry("iceandfire:firedragon", "blaze"),
			Map.entry("iceandfire:icedragon", "stray"),
			Map.entry("iceandfire:hippocampus", "dolphin"),
			Map.entry("iceandfire:if_hydra", "ravager"),
			Map.entry("iceandfire:siren", "drowned"),
			Map.entry("iceandfire:hippogryph", "horse"),
			Map.entry("iceandfire:if_pixie", "allay"),
			Map.entry("iceandfire:gorgon", "witch"),
			Map.entry("iceandfire:stymphalianbird", "phantom"),
			Map.entry("mocreatures:cod", "cod"),
			Map.entry("mocreatures:crab", "turtle"),
			Map.entry("mocreatures:crocodile", "turtle"),
			Map.entry("mocreatures:komododragon", "turtle"),
			Map.entry("mocreatures:mantaray", "dolphin"),
			Map.entry("mocreatures:manticore", "ravager"),
			Map.entry("mocreatures:rat", "silverfish"),
			Map.entry("mocreatures:mouse", "rabbit"),
			Map.entry("mocreatures:shark", "dolphin"),
			Map.entry("mocreatures:deer", "goat"),
			Map.entry("mocreatures:duck", "chicken"),
			Map.entry("mocreatures:ostrich", "chicken"),
			Map.entry("mocreatures:boar", "pig"),
			Map.entry("mocreatures:fishy", "cod"),
			Map.entry("mocreatures:clownfish", "tropical_fish"),
			Map.entry("mocreatures:fireogre", "ravager"),
			Map.entry("mocreatures:greenogre", "ravager"),
			Map.entry("mocreatures:ant", "endermite"),
			Map.entry("mocreatures:roach", "silverfish"),
			Map.entry("mocreatures:maggot", "silverfish"),
			Map.entry("mod_lavacow:unburied", "zombie"),
			Map.entry("mod_lavacow:zombiemushroom", "zombie"),
			Map.entry("mod_lavacow:mimic", "zombie"),
			Map.entry("mod_lavacow:ptera", "phantom"),
			Map.entry("mod_lavacow:scarecrow", "zombie"),
			Map.entry("mod_lavacow:boneworm", "silverfish"),
			Map.entry("mod_lavacow:undeadswine", "zombified_piglin"),
			Map.entry("mod_lavacow:ghostray", "vex"),
			Map.entry("mod_lavacow:foglet", "vex"),
			Map.entry("mod_lavacow:ithaqua", "stray"),
			Map.entry("mod_lavacow:piranha", "pufferfish"),
			Map.entry("mowziesmobs:naga", "phantom"),
			Map.entry("mowziesmobs:foliaath", "creeper"),
			Map.entry("mowziesmobs:barakoaya", "vindicator"),
			Map.entry("mowziesmobs:barakoana", "pillager"),
			Map.entry("mowziesmobs:barako", "evoker"),
			Map.entry("mowziesmobs:frostmaw", "polar_bear"),
			Map.entry("mowziesmobs:ferrous_wroughtnaut", "wither_skeleton"),
			Map.entry("mowziesmobs:grottol", "silverfish"),
			Map.entry("primitivemobs:mimic", "zombie"),
			Map.entry("primitivemobs:bewitched_tome", "vex"),
			Map.entry("primitivemobs:lily_lurker", "drowned"),
			Map.entry("primitivemobs:goblin", "vindicator"),
			Map.entry("primitivemobs:flame_spewer", "blaze"),
			Map.entry("primitivemobs:sheepman", "zombified_piglin"),
			Map.entry("primitivemobs:grovesprite", "allay"),
			Map.entry("primitivemobs:harpy", "phantom"),
			Map.entry("eerieentities:cursed_armor", "zombie"),
			Map.entry("eerieentities:nether_knight", "wither_skeleton"),
			Map.entry("ebwizardry:wizard", "villager"),
			Map.entry("ebwizardry:vex_minion", "vex"),
			Map.entry("explorercraft:wizard", "villager"),
			Map.entry("exoticbirds:seagull", "parrot"),
			Map.entry("exoticbirds:parrot", "parrot"),
			Map.entry("exoticbirds:owl", "parrot"),
			Map.entry("exoticbirds:roadrunner", "chicken"),
			Map.entry("exoticbirds:water_phoenix", "parrot"),
			Map.entry("owls:owl", "parrot"),
			Map.entry("faunanatural:grants_gazelle", "goat"),
			Map.entry("reptilemod:largecroc", "turtle"),
			Map.entry("reptilemod:croc", "turtle"),
			Map.entry("reptilemod:alligator", "turtle"),
			Map.entry("zawa:americanbison", "cow"),
			Map.entry("zawa:nilehippopotamus", "cow"),
			Map.entry("zawa:greenanaconda", "spider"),
			Map.entry("zawa:orca", "dolphin"),
			Map.entry("zawa:albatross", "parrot"),
			Map.entry("zawa:marineiguana", "turtle"),
			Map.entry("zawa:rattlesnake", "cave_spider"),
			Map.entry("rats:rat", "silverfish"),
			Map.entry("rats:black_death", "zombie"),
			Map.entry("rats:plague_doctor", "witch"),
			Map.entry("twilightforest:skeleton_druid", "skeleton"),
			Map.entry("twilightforest:tower_golem", "iron_golem"),
			Map.entry("pirates:mermaid", "drowned"),
			Map.entry("quark:wraith", "vex"),
			Map.entry("vampirism:converted_creature", "zombie"),
			Map.entry("vampirism:converted_horse", "zombie_horse"),
			Map.entry("familiarfauna:familiarfauna.turkey", "chicken"),
			Map.entry("familiarfauna:familiarfauna.deer", "goat"),
			Map.entry("familiarfauna:familiarfauna.pixie", "allay"),
			Map.entry("familiarfauna:familiarfauna.butterfly", "bee"),
			Map.entry("harvestersnight:harvester", "wither_skeleton"),
			Map.entry("minefantasyreforged:dragon", "phantom"),
			Map.entry("dungeonmobs:dmtroll", "ravager"));

	private static final List<String> KEPT = List.of("Age", "Sheared", "Color", "Size", "IsBaby", "PersistenceRequired", "RabbitType", "Variant", "Saddle",
			"NoGravity", "Invisible", "ShowArms", "NoBasePlate", "Small", "Marker", "Pose", "powered", "ExplosionRadius", "Fuse", "Value", "NoAI", "Silent", "CanPickUpLoot", "BatFlags", "Tame", "ChestedHorse");
	private static final String[] ARMOR_SLOTS = {"feet", "legs", "chest", "head"};
	private static final String[] HAND_SLOTS = {"mainhand", "offhand"};

	public static final String VEHICLE = "ancientwarfarevehicle:vehicle";

	public static @Nullable Identifier convertId(String oldId) {
		if (oldId.isEmpty() || oldId.equals("minecraft:")) {
			return null;
		}
		Identifier id = Identifier.tryParse(oldId);
		if (id == null) {
			return null;
		}
		if (id.getNamespace().equals("minecraft")) {
			id = Identifier.withDefaultNamespace(switch (id.getPath()) {
				case "evocation_illager" -> "evoker";
				case "vindication_illager" -> "vindicator";
				case "illusion_illager" -> "illusioner";
				case "zombie_pigman" -> "zombified_piglin";
				case "snowman" -> "snow_golem";
				case "villager_golem" -> "iron_golem";
				case "xp_orb" -> "experience_orb";
				case "boat" -> "oak_boat";
				default -> id.getPath();
			});
		} else if (REPLACEMENTS.containsKey(oldId)) {
			id = Identifier.withDefaultNamespace(REPLACEMENTS.get(oldId));
		}
		return BuiltInRegistries.ENTITY_TYPE.containsKey(id) ? id : null;
	}

	/** The current data of a creature, with its id, or null when it doesn't exist any more. */
	public static @Nullable CompoundTag convert(HolderLookup.Provider registries, String oldId, CompoundTag old) {
		CompoundTag tag = new CompoundTag();
		if (oldId.startsWith("ancientwarfarenpc:faction.")) {
			String npc = switch (oldId.substring("ancientwarfarenpc:faction.".length())) {
				case "soldier.elite" -> "elite_soldier";
				case "leader.elite" -> "elite_leader";
				case "archer.elite" -> "elite_archer";
				case "mounted_archer" -> "mounted_archer";
				case "civilian.male" -> "male_civilian";
				case "civilian.female" -> "female_civilian";
				case String type -> type.replace('.', '_');
			};
			String faction = old.getStringOr("factionName", "neutral");
			tag.putString("id", "ancientwarfare:faction_npc");
			tag.putString("npc_data", AncientWarfare.id(faction + "/" + npc).toString());
			return tag;
		}
		if (oldId.equals(VEHICLE)) {
			return convertVehicle(registries, old);
		}
		Identifier id = convertId(oldId);
		if (id == null) {
			return null;
		}
		tag.putString("id", id.toString());
		for (String key : KEPT) {
			Tag value = old.get(key);
			if (value != null) {
				tag.put(key, value.copy());
			}
		}
		if (id.getPath().equals("item")) {
			ItemStackTemplate item = LegacyItems.convert(registries, old.getCompoundOrEmpty("Item"));
			if (item == null) {
				return null;
			}
			tag.store("Item", ItemStackTemplate.CODEC, ops(registries), item);
		}
		if (id.getPath().equals("falling_block") || id.getPath().endsWith("minecart") && !id.getPath().equals("minecart")) {
			return null;
		}
		CompoundTag equipment = new CompoundTag();
		addEquipment(registries, equipment, old.getListOrEmpty("ArmorItems"), ARMOR_SLOTS);
		addEquipment(registries, equipment, old.getListOrEmpty("HandItems"), HAND_SLOTS);
		if (!equipment.isEmpty()) {
			tag.put("equipment", equipment);
		}
		return tag;
	}

	private static CompoundTag convertVehicle(HolderLookup.Provider registries, CompoundTag old) {
		CompoundTag tag = new CompoundTag();
		tag.putString("id", "ancientwarfare:vehicle");
		tag.store("vehicle_type", VehicleType.CODEC, VehicleType.byIndex(old.getIntOr("vehType", 0)));
		tag.putInt("material_level", old.getIntOr("matLvl", 0));
		old.getFloat("health").ifPresent(health -> tag.putFloat("health", health));
		CompoundTag inventory = old.getCompoundOrEmpty("inventory");
		for (String kind : new String[]{"ammo", "upgrade", "armor", "storage"}) {
			ListTag items = new ListTag();
			for (Tag entry : inventory.getCompoundOrEmpty(kind + "Inventory").getListOrEmpty("Items")) {
				ItemStackTemplate item = LegacyItems.convert(registries, (CompoundTag) entry);
				if (item != null) {
					CompoundTag slot = (CompoundTag) ItemStackTemplate.CODEC.encodeStart(ops(registries), item).getOrThrow();
					slot.putByte("Slot", (byte) ((CompoundTag) entry).getIntOr("Slot", 0));
					items.add(slot);
				}
			}
			if (!items.isEmpty()) {
				CompoundTag container = new CompoundTag();
				container.put("Items", items);
				tag.put(kind + "_items", container);
			}
		}
		return tag;
	}

	/** A painting or an item frame, without where it hangs. */
	public static CompoundTag convertHanging(HolderLookup.Provider registries, String oldId, CompoundTag old) {
		CompoundTag tag = new CompoundTag();
		if (oldId.equals("minecraft:painting")) {
			tag.putString("id", oldId);
			String motive = old.getStringOr("Motive", "Kebab").replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase(java.util.Locale.ROOT);
			tag.putString("variant", "minecraft:" + motive);
			return tag;
		}
		tag.putString("id", "minecraft:item_frame");
		ItemStackTemplate item = LegacyItems.convert(registries, old.getCompoundOrEmpty("Item"));
		if (item != null) {
			tag.store("Item", ItemStackTemplate.CODEC, ops(registries), item);
		}
		tag.putByte("ItemRotation", (byte) old.getIntOr("ItemRotation", 0));
		return tag;
	}

	private static void addEquipment(HolderLookup.Provider registries, CompoundTag equipment, ListTag items, String[] slots) {
		for (int i = 0; i < Math.min(items.size(), slots.length); i++) {
			ItemStackTemplate item = LegacyItems.convert(registries, items.getCompoundOrEmpty(i));
			if (item != null) {
				equipment.store(slots[i], ItemStackTemplate.CODEC, ops(registries), item);
			}
		}
	}

	static DynamicOps<Tag> ops(HolderLookup.Provider registries) {
		return RegistryOps.create(NbtOps.INSTANCE, registries);
	}
}
