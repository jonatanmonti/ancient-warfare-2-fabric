"""Converts the research goals and recipes of Ancient Warfare 2 for 1.12.2 to the format of this mod.

Usage: python tools/convert_recipes.py <src/main/resources/assets/ancientwarfare of the original>

Only recipes whose items exist in this mod are converted, the rest is listed. Add the new items to ITEMS when they are ported and run it again.
"""
import json
import re
import sys
from collections import Counter
from pathlib import Path

SOURCE = Path(sys.argv[1])
DATA = Path(__file__).resolve().parent.parent / "src/main/resources/data"
OUT = DATA / "ancientwarfare"

ORES = {
    "string": "#c:strings", "paper": "minecraft:paper", "torch": "minecraft:torch", "leather": "#c:leathers", "feather": "#c:feathers",
    "ingotIron": "#c:ingots/iron", "ingotGold": "#c:ingots/gold", "ingotSteel": "#c:ingots/steel", "gemDiamond": "#c:gems/diamond", "gemEmerald": "#c:gems/emerald",
    "stickWood": "#c:rods/wooden", "plankWood": "#minecraft:planks", "logWood": "#minecraft:logs", "fenceWood": "#minecraft:wooden_fences",
    "cropWheat": "#c:crops/wheat", "netherrack": "#c:netherracks", "gunpowder": "#c:gunpowders", "dustRedstone": "#c:dusts/redstone", "sand": "#c:sands",
    "stone": "minecraft:stone", "chest": "#c:chests/wooden", "paneGlass": "#c:glass_panes", "obsidian": "#c:obsidians/normal",
    "workbench": "#c:player_workstations/crafting_tables", "enderpearl": "#c:ender_pearls",
    "cobblestone": "#c:cobblestones", "dyeWhite": "#c:dyes/white", "dyeYellow": "#c:dyes/yellow", "dyeRed": "#c:dyes/red", "dyeBlack": "#c:dyes/black", "dyeBlue": "#c:dyes/blue", "dyeGreen": "#c:dyes/green", "dyeGray": "#c:dyes/gray", "dyeLightGray": "#c:dyes/light_gray",
    "foodBundle": "ancientwarfare:food_bundle",
    "gearWood": "ancientwarfare:wooden_gear", "gearIron": "ancientwarfare:iron_gear", "gearSteel": "ancientwarfare:steel_gear",
    "bearingWood": "ancientwarfare:wooden_bearings", "bearingIron": "ancientwarfare:iron_bearings", "bearingSteel": "ancientwarfare:steel_bearings",
    "shaftWood": "ancientwarfare:wooden_shaft", "shaftIron": "ancientwarfare:iron_shaft", "shaftSteel": "ancientwarfare:steel_shaft",
}

# Items of the original, with their metadata when it matters, and what they are called now.
COMPONENTS = ["wooden_gear", "iron_gear", "steel_gear", "wooden_bearings", "iron_bearings", "steel_bearings", "wooden_shaft", "iron_shaft", "steel_shaft"]
ITEMS = {f"ancientwarfare:component:{i}": f"ancientwarfare:{name}" for i, name in enumerate(COMPONENTS)}
ITEMS |= {f"ancientwarfare:{m}_{t}": f"ancientwarfare:{m}_{t}" for m in ("wooden", "stone", "iron", "gold", "diamond") for t in ("hammer", "quill")}
ITEMS |= {f"ancientwarfare:{name}": f"ancientwarfare:{name}" for name in ("research_book", "manual", "steel_ingot", "research_station", "engineering_station")}
ITEMS |= {
    "ancientwarfarenpc:town_hall": "ancientwarfare:town_hall",
    "ancientwarfarenpc:npc_spawner": "ancientwarfare:npc_spawner",
}
AUTOMATION = ("animal_farm", "crop_farm", "tree_farm", "fruit_farm", "fish_farm", "quarry", "auto_crafting", "warehouse_control", "warehouse_crafting", "warehouse_interface",
              "warehouse_stock_linker", "warehouse_stock_viewer", "mailbox", "chunk_loader_simple", "chunk_loader_deluxe",
              "hand_cranked_generator", "stirling_generator", "waterwheel_generator", "windmill_blade", "windmill_generator")
ITEMS |= {f"ancientwarfareautomation:{name}": f"ancientwarfare:{name}" for name in AUTOMATION}
ITEMS |= {f"ancientwarfareautomation:{name}:{i}": f"ancientwarfare:{tier}_{name}" for i, tier in enumerate(("light", "medium", "heavy"))
          for name in ("torque_shaft", "torque_junction", "torque_distributor", "flywheel_controller", "flywheel_storage")}
ITEMS |= {f"ancientwarfareautomation:warehouse_storage:{i}": f"ancientwarfare:{size}_warehouse_storage" for i, size in enumerate(("small", "medium", "large"))}
ITEMS |= {f"ancientwarfareautomation:worksite_upgrade:{i}": f"ancientwarfare:worksite_upgrade_{name}" for i, name in enumerate((
    "size_medium", "size_large", "quarry_medium", "quarry_large", "enchanted_tools_1", "enchanted_tools_2",
    "tool_quality_1", "tool_quality_2", "tool_quality_3", "basic_chunk_loader", "quarry_chunk_loader"))}
ITEMS |= {f"ancientwarfarenpc:{m}_command_baton": f"ancientwarfare:{m}_command_baton" for m in ("wooden", "stone", "iron", "gold", "diamond")}
ITEMS |= {f"ancientwarfarenpc:{name}": f"ancientwarfare:{name}" for name in ("work_order", "combat_order", "upkeep_order", "routing_order", "trade_order", "food_bundle")}
ITEMS |= {f"ancientwarfarenpc:{m}_{t}": f"ancientwarfare:{m}_{t}" for m in ("wooden", "stone", "iron", "golden", "diamond") for t in ("spear", "halberd", "lance", "cleaver")}
ITEMS |= {f"ancientwarfarenpc:{name}": f"ancientwarfare:{name}" for name in (
    "obsidian_spear", "ice_spear", "giant_club", "macuahuitl", "sickle", "pitchfork", "scythe", "death_scythe",
    "wooden_shield", "stone_shield", "iron_shield", "gold_shield", "diamond_shield", "shield_buffloka",
    "shield_tribal_1", "shield_tribal_2", "shield_witchbane_1", "shield_witchbane_2", *(f"shield_round_{i}" for i in range(1, 7)))}
ITEMS |= {f"ancientwarfarenpc:bard_instrument:{i}": f"ancientwarfare:{name}" for i, name in enumerate(("lute", "flute", "harp", "drum"))}
ITEMS |= {f"ancientwarfare:backpack:{i}": f"ancientwarfare:{name}_backpack" for i, name in enumerate(("small", "travel", "medium", "large"))}
ITEMS |= {"ancientwarfarestructure:drafting_station": "ancientwarfare:drafting_station"}
ITEMS |= {f"ancientwarfarestructure:gate_spawner:{i}": f"ancientwarfare:gate_{name}" for i, name in {
    0: "vertical_wooden", 1: "vertical_iron", 4: "single_wood", 5: "single_iron", 8: "double_wood", 9: "double_iron", 12: "drawbridge"}.items()}
# Items that were one with a variant in their data.
VARIANTS = {
    ("ancientwarfarestructure:fire_pit", "default"): "fire_pit", ("ancientwarfarestructure:fire_pit", "log"): "fire_pit_log", ("ancientwarfarestructure:fire_pit", "square"): "fire_pit_square",
    ("ancientwarfarestructure:totem_part", "0"): "totem_base", ("ancientwarfarestructure:totem_part", "1"): "totem_mid",
    ("ancientwarfarestructure:totem_part", "2"): "totem_mid_alt", ("ancientwarfarestructure:totem_part", "3"): "totem_top",
}
VARIANTS |= {(f"ancientwarfarestructure:{name}", wood): f"{wood}_{name}" for name in ("bench", "stool", "table", "chair") for wood in ("oak", "spruce", "birch", "jungle", "acacia", "dark_oak")}
ITEMS |= {"ancientwarfarestructure:loot_basket": "ancientwarfare:loot_basket", "ancientwarfarestructure:urn": "ancientwarfare:urn", "ancientwarfare:research_note": "ancientwarfare:research_note"}
VEHICLES = ("catapult_stand", "catapult_stand_turret", "catapult_mobile", "catapult_mobile_turret", "ballista_stand", "ballista_stand_turret", "ballista_mobile", "ballista_mobile_turret",
            "battering_ram", "cannon_stand", "cannon_stand_turret", "cannon_mobile", "hwacha", "trebuchet_stand", "trebuchet_stand_turret", "trebuchet_mobile", "trebuchet_giant",
            "chest_cart", "boat_ballista", "boat_catapult", "boat_transport")
VEHICLE_PARTS = {"armor_stone", "armor_iron", "armor_obsidian", *(f"vehicle_upgrade_{name}" for name in ("speed", "aim", "reload", "power", "turret_pitch", "pitch_up", "pitch_down")),
                 "flame_charge", "explosive_charge", "rocket_charge", "cluster_charge", "napalm_charge", "clay_casing", "iron_casing", "mobility_unit", "turret_components", "torsion_unit",
                 "counter_weight_unit", "powder_case", "equipment_bay", "rough_wood", "treated_wood", "ironshod_wood", "iron_core_wood", "rough_iron", "fine_iron", "tempered_iron",
                 "minor_alloy", "major_alloy"}
for kind, sizes in {**dict.fromkeys(("stone", "flame", "explosive", "napalm", "cluster", "pebble"), (10, 15, 30, 45)), **dict.fromkeys(("iron", "canister", "grape"), (5, 10, 15, 25))}.items():
    VEHICLE_PARTS |= {f"ammo_{kind}_shot_{size}" for size in sizes} | ({f"ammo_{kind}_shot_{size}_big" for size in sizes} if kind == "explosive" else set())
VEHICLE_PARTS |= {f"ammo_ballista_bolt{kind}" for kind in ("", "_flame", "_explosive", "_iron")} | {f"ammo_hwacha_rocket{kind}" for kind in ("", "_flame", "_explosive", "_airburst")}
ITEMS |= {f"ancientwarfarevehicle:{name}": f"ancientwarfare:{name}" for name in VEHICLE_PARTS}
# Npcs that can be hired.
ROLES = ("worker", "combat", "priest", "courier", "trader", "bard", "siege_engineer")

# Vanilla items that were renamed or split since 1.12.2.
VANILLA = {
    "stonebrick:0": "stone_bricks", "sign:0": "#signs", "wool:32767": "#wool",
    "coal:1": "charcoal", "coal:0": "coal", "fish:0": "cod", "fish": "cod", "noteblock": "note_block", "golden_rail": "powered_rail", "wool:0": "white_wool", "wool": "white_wool",
    "golden_apple:0": "golden_apple", "stone:0": "stone", "dye:0": "ink_sac", "dye:4": "lapis_lazuli", "dye:15": "bone_meal",
}

COLORS = ("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black")
WOODS = ("oak", "spruce", "birch", "jungle", "acacia", "dark_oak")
for i, color in enumerate(COLORS):
    VANILLA |= {f"wool:{i}": f"{color}_wool", f"carpet:{i}": f"{color}_carpet", f"bed:{i}": f"{color}_bed", f"stained_hardened_clay:{i}": f"{color}_terracotta",
                f"banner:{15 - i}": f"{color}_banner", f"stained_glass:{i}": f"{color}_stained_glass"}
for i, wood in enumerate(WOODS):
    VANILLA |= {f"planks:{i}": f"{wood}_planks", f"sapling:{i}": f"{wood}_sapling", f"wooden_slab:{i}": f"{wood}_slab"}
    VANILLA[f"log:{i}" if i < 4 else f"log2:{i - 4}"] = f"{wood}_log"
VANILLA |= {f"red_flower:{i}": name for i, name in enumerate(("poppy", "blue_orchid", "allium", "azure_bluet", "red_tulip", "orange_tulip", "white_tulip", "pink_tulip", "oxeye_daisy"))}
VANILLA |= {f"double_plant:{i}": name for i, name in enumerate(("sunflower", "lilac", "tall_grass", "large_fern", "rose_bush", "peony"))}
VANILLA |= {f"fish:{i}": name for i, name in enumerate(("cod", "salmon", "tropical_fish", "pufferfish"))}
VANILLA |= {f"stone:{i}": name for i, name in enumerate(("stone", "granite", "polished_granite", "diorite", "polished_diorite", "andesite", "polished_andesite"))}
VANILLA |= {
    "cooked_fish:0": "cooked_cod", "cooked_fish:1": "cooked_salmon", "dirt:1": "coarse_dirt", "sand:1": "red_sand", "boat:0": "oak_boat", "dye:2": "green_dye", "dye:3": "cocoa_beans",
    "fence:0": "oak_fence", "fence_gate:0": "oak_fence_gate", "wooden_door:0": "oak_door", "hardened_clay:0": "terracotta", "melon:0": "melon_slice", "speckled_melon:0": "glistering_melon_slice",
    "reeds:0": "sugar_cane", "waterlily:0": "lily_pad", "web:0": "cobweb", "yellow_flower:0": "dandelion",
}

skipped = Counter()


class Missing(Exception):
    pass


def item(entry):
    name, data = entry["item"], entry.get("data")
    if name == "ancientwarfarevehicle:spawner":
        level = re.search(r"level:(\d)", str(entry["nbt"]))[1]
        return f"ancientwarfare:{VEHICLES[int(data)]}_{level}"
    if variant := re.search(r'variant:"?(\w+?)(?:"|b|\})', str(entry.get("nbt"))):
        if (name, variant[1]) in VARIANTS:
            return "ancientwarfare:" + VARIANTS[name, variant[1]]
    keys = [f"{name}:{data}", name] if data is not None else [name, f"{name}:0"]
    namespace, path = name.split(":")
    if namespace == "minecraft":
        for key in keys:
            if key.split(":", 1)[1] in VANILLA:
                new = VANILLA[key.split(":", 1)[1]]
                return "#minecraft:" + new[1:] if new.startswith("#") else "minecraft:" + new
        if data:
            raise Missing(keys[0])
        return name
    for key in keys:
        if key in ITEMS:
            return ITEMS[key]
    raise Missing(keys[0])


def ingredient(entry, constants):
    if isinstance(entry, list):
        parts = [ingredient(e, constants) for e in entry]
        return [p[0] for p in parts], parts[0][1]
    if entry.get("item", "").startswith("#"):
        return ingredient(constants[entry["item"][1:]] | {k: v for k, v in entry.items() if k == "count"}, constants)
    count = entry.get("count", 1)
    if "ore" in entry:
        if entry["ore"] not in ORES:
            raise Missing("ore " + entry["ore"])
        return ORES[entry["ore"]], count
    if entry.get("nbt") == {"Potion": "minecraft:water"}:
        return {"fabric:type": "fabric:components", "base": "minecraft:potion", "components": {"minecraft:potion_contents": {"potion": "minecraft:water"}}}, count
    if entry["item"] == "minecraft:enchanted_book" and (fortune := re.search(r"lvl:(\d)s,id:35s", str(entry.get("nbt")))):
        return {"fabric:type": "fabric:components", "base": "minecraft:enchanted_book", "components": {"minecraft:stored_enchantments": {"minecraft:fortune": int(fortune[1])}}}, count
    if entry.get("type", "minecraft:item") not in ("minecraft:item", "ancientwarfare:item_count"):
        raise Missing("ingredient type " + entry["type"])
    return item(entry), count


def counted(entry, constants):
    value, count = ingredient(entry, constants)
    return value if count == 1 else {"ingredient": value, "count": count}


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n", encoding="utf8", newline="\n")


def constants_of(directory):
    file = directory / "_constants.json"
    return {c["name"]: c["ingredient"] for c in json.loads(file.read_text("utf8"))} if file.exists() else {}


def goals():
    count = 0
    for file in sorted((SOURCE / "registry/research").glob("*.json")):
        old = json.loads(file.read_text("utf8"))
        if old.get("type") != "research":
            continue
        write(OUT / f"ancientwarfare/research/{old['name']}.json", {
            "dependencies": ["ancientwarfare:" + d for d in old["dependencies"]],
            "resources": [counted(r, {}) for r in old["resources"]],
            "time": old["time"],
        })
        count += 1
    print(count, "goals")


def recipes(directory, constants):
    count = 0
    for file in sorted(directory.rglob("*.json")):
        if file.name.startswith("_"):
            continue
        old = json.loads(file.read_text("utf8"))
        try:
            result = {"id": item(old["result"])}
            name = result["id"].split(":")[1]
            if name == "npc_spawner":
                role = re.search(r'npcType:"(\w+)"', old["result"]["nbt"])[1]
                if role not in ROLES:
                    raise Missing("npc " + role)
                result["components"] = {"minecraft:entity_data": {"id": "ancientwarfare:player_owned_npc", "role": role}}
                name += "_" + role
            if old["result"].get("count", 1) != 1:
                result["count"] = old["result"]["count"]
            shaped = "pattern" in old
            if "research" in old:
                convert = lambda e: counted(e, constants)
                new = {"type": "ancientwarfare:research_" + ("shaped" if shaped else "shapeless"), "research": "ancientwarfare:" + old["research"].split(":")[-1]}
            else:
                convert = lambda e: ingredient(e, constants)[0]
                new = {"type": "minecraft:crafting_" + ("shaped" if shaped else "shapeless"), "category": "misc"}
            if shaped:
                used = set("".join(old["pattern"]))
                new |= {"pattern": old["pattern"], "key": {k: convert(v) for k, v in old["key"].items() if k in used}}
            else:
                new["ingredients"] = [convert(e) for e in old["ingredients"]]
        except Missing as missing:
            skipped[str(missing)] += 1
            continue
        write(OUT / "recipe" / f"{name}.json", new | {"result": result})
        count += 1
    print(count, "recipes from", directory.name)


def traded(entry):
    """An item in a trade. Things that only make sense in 1.12.2 or in another mod are skipped."""
    nbt = entry.get("nbt", "")
    result = {}
    if entry["name"] == "ancientwarfarenpc:coin":
        result = {"id": "ancientwarfare:coins", "components": {"ancientwarfare:coin_metal": re.search(r'metal:"(\w+)"', nbt)[1]}}
    elif entry["name"] == "minecraft:spawn_egg":
        result = {"id": re.search(r'id:"([\w:]+)"', nbt)[1] + "_spawn_egg"}
    elif entry["name"] == "minecraft:potion":
        result = {"id": "minecraft:potion", "components": {"minecraft:potion_contents": {"potion": re.search(r'Potion:"([\w:]+)"', nbt)[1]}}}
    else:
        # Damaged tools are sold as new ones.
        data = entry.get("data", 0) if not re.search("boots|helmet|chestplate|leggings", entry["name"]) else 0
        result = {"id": item({"item": entry["name"], "data": data, "nbt": nbt})}
        if name := re.search(r'Name:"((?:[^"\\\\]|\\\\.)*)"', nbt):
            result["components"] = {"minecraft:custom_name": name[1]}
    return result | {"amount": entry.get("count", 1)}


def trade_lists():
    count = trades = 0
    source = json.loads((SOURCE / "registry/npc/faction_trade_lists.json").read_text("utf8"))
    # The name of the faction has to be in the name of the file, that is how a trader finds its list.
    own = [old | {"name": old["name"] if faction in old["name"].lower() else f"{faction} {old['name']}"} for faction, lists in source["faction_defaults"].items() for old in lists]
    for old in source["defaults"] + own:
        converted = []
        for trade in old["trades"]:
            try:
                value = {side: [traded(e) for e in trade[side]] for side in ("input", "output")}
            except Missing as missing:
                skipped[str(missing)] += 1
                continue
            if value["input"] and value["output"]:
                converted.append({"trade": value, "refill_time": trade["refill_frequency"], "max_trades": max(1, trade["max_trades"])})
        if converted:
            name = re.sub(r"[^a-z0-9]+", "_", old["name"].lower()).strip("_")
            write(DATA / "ancientwarfare/trade_lists" / f"{name}.json", {"trades": converted})
            count += 1
            trades += len(converted)
    print(count, "trade lists with", trades, "trades")


ENCHANTMENTS = {
    0: "protection", 1: "fire_protection", 2: "feather_falling", 3: "blast_protection", 4: "projectile_protection", 5: "respiration", 6: "aqua_affinity", 7: "thorns", 8: "depth_strider",
    9: "frost_walker", 10: "binding_curse", 16: "sharpness", 17: "smite", 18: "bane_of_arthropods", 19: "knockback", 20: "fire_aspect", 21: "looting", 22: "sweeping_edge",
    32: "efficiency", 33: "silk_touch", 34: "unbreaking", 35: "fortune", 48: "power", 49: "punch", 50: "flame", 51: "infinity", 61: "luck_of_the_sea", 62: "lure", 70: "mending", 71: "vanishing_curse",
}
EFFECTS = {1: "speed", 3: "haste", 9: "nausea", 11: "resistance", 23: "saturation", 27: "unluck"}
# Random colors and kinds.
TAGS = {"wool": "minecraft:wool", "carpet": "minecraft:wool_carpets", "fish": "minecraft:fishes"}
LOOT_ITEMS = {
    "skull:2": "zombie_head", "log2:0": "acacia_log", "log2:1": "dark_oak_log", "grass": "grass_block", "brick_block": "bricks", "netherbrick": "nether_brick", "boat": "oak_boat",
    "wooden_door": "oak_door", "fence": "oak_fence", "fence_gate": "oak_fence_gate", "melon": "melon_slice", "melon_block": "melon", "speckled_melon": "glistering_melon_slice", "reeds": "sugar_cane",
    "sign": "oak_sign", "bed": "red_bed", "cooked_fish": "cooked_cod", "dye": "ink_sac", "yellow_flower": "dandelion", "red_flower": "poppy", "web": "cobweb", "waterlily": "lily_pad",
    "hardened_clay": "terracotta", **{f"record_{disc}": f"music_disc_{disc}" for disc in ("11", "13", "blocks", "cat", "chirp", "far", "mall", "mellohi", "stal", "strad", "wait", "ward")}, "firework_charge": "firework_star", "fireworks": "firework_rocket", "lit_pumpkin": "jack_o_lantern",
    "trapdoor": "oak_trapdoor", "leaves": "oak_leaves", "log": "oak_log", "planks": "oak_planks", "sapling": "oak_sapling", "wooden_slab": "oak_slab", "tallgrass": "short_grass", "stone_slab": "smooth_stone_slab",
    "wooden_pressure_plate": "oak_pressure_plate", "wooden_button": "oak_button", "slime": "slime_block", "stonebrick": "stone_bricks", "mob_spawner": "spawner", "snow_layer": "snow", "map": "map",
    "skull": "skeleton_skull", "double_plant": "sunflower", "nether_brick": "nether_bricks", "quartz_ore": "nether_quartz_ore", "banner": "white_banner", "silver_glazed_terracotta": "light_gray_glazed_terracotta",
    "stained_glass": "white_stained_glass", "stained_glass_pane": "white_stained_glass_pane", "stained_hardened_clay": "white_terracotta", "concrete": "white_concrete",
}
for i, wood in enumerate(WOODS[:4]):
    LOOT_ITEMS[f"log:{i}"] = f"{wood}_log"
for i, color in enumerate(COLORS):
    LOOT_ITEMS[f"stained_glass_pane:{i}"] = f"{color}_stained_glass_pane"


def number(value):
    if isinstance(value, dict):
        return value["min"] if value["min"] == value["max"] else {"type": "minecraft:uniform", "min": value["min"], "max": value["max"]}
    return value


def loot_components(name, tag):
    components = {}
    if display := re.search(r'Name:"([^"]*)"', tag):
        components["minecraft:custom_name"] = {"text": display[1], "italic": False}
    if lore := re.search(r'Lore:\["([^"]*)"\]', tag):
        components["minecraft:lore"] = [lore[1]]
    if potion := re.search(r'[{,]Potion:"(?:minecraft:)?(\w+)"', tag):
        components["minecraft:potion_contents"] = {"potion": "minecraft:" + potion[1]}
    if "CustomPotionEffects" in tag:
        effects = re.findall(r"Duration:(\d+),Id:(\d+)b,Amplifier:(\d+)b", tag)
        components["minecraft:potion_contents"] = {"custom_color": int(re.search(r"CustomPotionColor:(\d+)", tag)[1]),
            "custom_effects": [{"id": "minecraft:" + EFFECTS[int(i)], "duration": int(d), "amplifier": int(a), "show_particles": False} for d, i, a in effects]}
    if stored := re.search(r"StoredEnchantments:\[\{lvl:(\d+)s,id:(\d+)s", tag):
        components["minecraft:stored_enchantments"] = {"minecraft:" + ENCHANTMENTS[int(stored[2])]: int(stored[1])}
    if metal := re.search(r'metal:"(\w+)"', tag):
        components["ancientwarfare:coin_metal"] = metal[1]
    if research := re.search(r'researchName:"(\w+)"', tag):
        components["ancientwarfare:research"] = "ancientwarfare:" + research[1]
    if not components and "variant:" not in tag:
        raise Missing("loot tag " + tag[:40])
    return components


def loot_entry(old):
    kind = old["type"].replace("minecraft:", "")
    weight = {"weight": old["weight"]} if old.get("weight", 1) != 1 else {}
    if weapon := next((c["properties"]["ancientwarfarenpc:rides_vehicle"] for c in old.get("conditions", []) if c["condition"].endswith("entity_properties")), None):
        weight["condition"] = {"type": "minecraft:entity_properties", "entity": "this", "predicate": {"minecraft:vehicle": {
            "minecraft:entity_type": "ancientwarfare:vehicle", "minecraft:nbt": f'{{weapon:"{weapon}"}}'}}}
    if chance := next((c["chance"] for c in old.get("conditions", []) if c["condition"].endswith("random_chance")), None):
        weight["condition"] = {"type": "minecraft:random_chance", "chance": chance}
    if kind == "empty":
        return {"type": "minecraft:empty"} | weight
    if kind == "loot_table":
        return {"type": "minecraft:loot_table", "value": loot_name(old["name"])} | weight
    name = old["name"] if ":" in old["name"] else "minecraft:" + old["name"]
    functions = {f["function"].replace("minecraft:", ""): f for f in old.get("functions", [])}
    data = functions.get("set_data", {}).get("data")
    tag = functions.get("set_nbt", {}).get("tag", "")
    path = name.split(":")[1]
    if isinstance(data, dict):
        entry = {"type": "minecraft:tag", "items": "#" + TAGS[path], "expand": True}
    elif name.startswith("minecraft:"):
        keys = [f"{path}:{data or 0}", path]
        found = next((LOOT_ITEMS[k] for k in keys if k in LOOT_ITEMS), None) if data is None or keys[0] in LOOT_ITEMS else None
        if found is None:
            found = item({"item": name, "data": data} if data else {"item": name}).removeprefix("minecraft:")
        if found.startswith("#"):
            entry = {"type": "minecraft:tag", "items": "#minecraft:" + found.split(":")[-1].lstrip("#"), "expand": True}
        else:
            entry = {"type": "minecraft:item", "name": "minecraft:" + found}
    elif name == "ancientwarfarenpc:coin":
        entry = {"type": "minecraft:item", "name": "ancientwarfare:coins"}
    else:
        entry = {"type": "minecraft:item", "name": item({"item": name, "nbt": tag})}
    modifiers = []
    for function_name, function in functions.items():
        if function.get("count") is not None and function_name in ("set_count", "set_data", "set_nbt"):
            modifiers.append({"type": "minecraft:set_count", "count": number(function["count"])})
        if function_name == "set_damage":
            modifiers.append({"type": "minecraft:set_damage", "damage": number(function["damage"])})
        elif function_name == "enchant_with_levels":
            modifiers.append({"type": "minecraft:enchant_with_levels", "levels": number(function["levels"]), "options": "#minecraft:on_random_loot"})
        elif function_name == "enchant_randomly":
            modifiers.append({"type": "minecraft:enchant_randomly", "options": ["minecraft:" + e for e in function["enchantments"]], "only_compatible": False})
        elif function_name == "looting_enchant":
            modifiers.append({"type": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}, "limit": function["limit"]})
        elif function_name == "set_attributes":
            modifiers.append({"type": "minecraft:set_attributes", "modifiers": [{"attribute": "minecraft:movement_speed", "id": "ancientwarfare:loot_speed", "amount": m["amount"],
                "operation": "add_multiplied_total", "slot": m["slot"]} for m in function["modifiers"]]})
        elif function_name == "set_nbt" and (components := loot_components(name, tag)):
            modifiers.append({"type": "minecraft:set_components", "components": components})
        elif function_name not in ("set_count", "set_data", "set_nbt"):
            raise Missing("loot function " + function_name)
    # Items that don't stack lose their components when there are already several of them.
    modifiers.sort(key=lambda modifier: modifier["type"] == "minecraft:set_count")
    if modifiers:
        entry["modifier"] = modifiers if len(modifiers) > 1 else modifiers[0]
    return entry | weight


def loot_name(name):
    return re.sub(r"^ancientwarfare:entities/(\w+)_elite$", r"ancientwarfare:entities/\1_elite", name)


def loot_tables():
    count = empty = 0
    for file in sorted((SOURCE / "loot_tables").rglob("*.json")):
        try:
            old = json.loads(file.read_text("utf-8-sig"))
        except UnicodeDecodeError:
            old = json.loads(file.read_text("cp1252"))
        pools = []
        for pool in old["pools"]:
            entries = []
            for entry in pool["entries"]:
                try:
                    entries.append(loot_entry(entry))
                except Missing as missing:
                    skipped[str(missing)] += 1
            if any(e["type"] != "minecraft:empty" for e in entries):
                pools.append({"rolls": number(pool["rolls"]), "entries": entries})
        path = file.relative_to(SOURCE / "loot_tables").as_posix()
        kind = "entity" if path.startswith("entities/") else "chest"
        table = {"type": "minecraft:" + kind} | ({"pools": pools} if pools else {})
        write(OUT / "loot_table" / path, table)
        # The npcs have the words the other way around.
        if swapped := re.fullmatch(r"entities/(\w+)_elite\.json", path):
            write(OUT / "loot_table/entities" / f"elite_{swapped[1]}.json", table)
        count += 1
        empty += not pools
    print(count, "loot tables,", empty, "of them empty")


def smelting():
    """The iron of the shots can be melted again."""
    for size, nuggets in {5: 3, 10: 6, 15: 13, 25: 19}.items():
        write(OUT / f"recipe/iron_nuggets_from_shot_{size}.json", {"type": "minecraft:smelting", "category": "misc", "ingredient": f"ancientwarfare:ammo_iron_shot_{size}",
            "result": {"id": "minecraft:iron_nugget", "count": nuggets}, "experience": 0.1, "cookingtime": 200})


research_constants = constants_of(SOURCE / "research_recipes")
goals()
recipes(SOURCE / "recipes", constants_of(SOURCE / "recipes") or research_constants)
recipes(SOURCE / "research_recipes", research_constants)
smelting()
trade_lists()
loot_tables()
print(sum(skipped.values()), "recipes and trades skipped because of:", ", ".join(f"{k} ({v})" for k, v in skipped.most_common()))
