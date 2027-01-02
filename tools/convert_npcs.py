"""Converts the registry of the factions and their npcs of Ancient Warfare 2 for 1.12.2 to aw2_data/npcs.json, which the data generators read.

Usage: python tools/convert_npcs.py <src/main/resources/assets/ancientwarfare of the original>
"""
import json
import sys
from collections import defaultdict
from pathlib import Path

SOURCE = Path(sys.argv[1])
ROOT = Path(__file__).resolve().parent.parent
TEXTURES = next(p for p in (ROOT / "src" / s / "resources/assets/ancientwarfare/textures/entity/npc/skin_pack" for s in ("client", "main")) if p.exists())
MOD = "ancientwarfare:"

# What the kinds of npcs of the original are called now.
TYPES = {
    "soldier": "soldier", "soldier.elite": "elite_soldier", "archer": "archer", "archer.elite": "elite_archer", "cavalry": "cavalry",
    "mounted_archer": "mounted_archer", "leader": "leader", "leader.elite": "elite_leader", "siege_engineer": "siege_engineer", "priest": "priest",
    "spellcaster": "spell_caster", "spellcaster.1": "spell_caster_1", "spellcaster.2": "spell_caster_2", "spellcaster.3": "spell_caster_3",
    "spellcaster.4": "spell_caster_4", "bard": "bard", "trader": "trader", "civilian.female": "female_civilian", "civilian.male": "male_civilian",
}
ATTRIBUTES = {
    "generic.maxHealth": "max_health", "generic.movementSpeed": "movement_speed", "generic.followRange": "follow_range",
    "generic.attackDamage": "attack_damage", "generic.armor": "armor", "generic.knockbackResistance": "knockback_resistance",
}
ITEMS = {"minecraft:skull": "minecraft:skeleton_skull", "ancientwarfarenpc:bard_instrument": "ancientwarfare:lute"}
ENTITIES = {
    "evocation_illager": "evoker", "vindication_illager": "vindicator", "illusion_illager": "illusioner", "zombie_pigman": "zombified_piglin",
    "snowman": "snow_golem", "villager_golem": "iron_golem",
}
# What the game has got since then, that is like what is in each of the lists.
NEW_ENTITIES = {
    "hostile": {"bogged", "breeze", "drowned", "hoglin", "parched", "phantom", "piglin_brute", "pillager", "ravager", "warden", "zoglin"},
    "friendly": {"wandering_trader"},
}
# They are written in two ways in the original.
FACTIONS = {"lizardmen": "lizardman"}
SOUNDS = {"coven_puppetd": "coven_puppet"}


def load(name):
    return json.loads((SOURCE / "registry/npc" / name).read_text("utf-8"))


def merge(base, changes):
    result = dict(base)
    for key, value in changes.items():
        if key != "npc_subtypes":
            result[key] = {**result.get(key, {}), **value} if key in ("attributes", "additional_attributes", "equipment") else value
    return result


def item(name):
    if name is None or name == "minecraft:air":
        return None
    name = ITEMS.get(name, name)
    return name if name.startswith("minecraft:") else MOD + name.split(":")[1]


def npcs():
    registry = load("faction_npc_defaults.json")
    defaults = registry["defaults"]
    base = merge({}, defaults)
    types = {t: merge(base, defaults["npc_subtypes"].get(t, {})) for t in TYPES}
    result = {}
    for faction, changes in registry["factions"].items():
        for old, new in TYPES.items():
            npc = merge(merge(types[old], changes), changes.get("npc_subtypes", {}).get(old, {}))
            if not npc["enabled"]:
                continue
            extra = npc["additional_attributes"]
            sound = extra.get("entity_sound", "none")
            equipment = {hand: item(npc.get("equipment", {}).get(hand)) for hand in ("mainhand", "offhand")}
            equipment = {hand: name for hand, name in equipment.items() if name}
            result[f"{MOD}{faction}/{new}"] = {
                "default_attributes": {"minecraft:" + ATTRIBUTES[name]: float(value) for name, value in npc["attributes"].items()},
                "experience_dropped": npc["experience_drop"],
                "can_swim": npc["can_swim"],
                # This never made them break doors, only walk through them.
                "can_open_doors": npc["can_break_doors"],
                "loot_table": npc["loot_table"],
                "equipment": {"type": "fixed", **equipment} if equipment else {"type": "empty"},
                "size": {"min_height": npc["height"]["min"], "max_height": npc["height"]["max"], "thinness": npc["thinness"]},
                "additional_attributes": {
                    "burns_in_sun": extra.get("burns_in_sun", False), "undead": extra.get("undead", False),
                    "heal_per_try": float(extra.get("heal_per_try", 0)), "sound_set": MOD + SOUNDS.get(sound, sound),
                },
            }
    return result


def factions():
    registry = load("factions.json")
    lists = load("target_lists.json")
    defaults = registry["defaults"]
    result = {}
    for faction in registry["factions"]:
        standing = merge(defaults["standing_settings"], faction.get("standing_settings", {}))
        hostile = {**defaults["hostile_towards_factions"], **faction.get("hostile_towards_factions", {})}
        targets = {**defaults["targets"], **faction.get("targets", {})}
        found = {name for key in targets["lists"] for name in lists[key]} | set(targets.get("include", []))
        found -= set(targets.get("exclude", []))
        found = {name.split(":")[1] for name in found if name.startswith("minecraft:")}
        color = int(faction["color"], 16) | 0xFF000000
        result[MOD + faction["name"]] = {
            "id": MOD + faction["name"],
            "color": color - (1 << 32),
            "hostile_towards": sorted({MOD + FACTIONS.get(name, name) for name, value in hostile.items() if value} - {MOD + faction["name"]}),
            "default_reputation": standing["player_default_standing"],
            "reputation_can_change": standing["standing_can_change"],
            "reputation_modifiers": {MOD + name: value for name, value in standing["standing_changes"].items()},
            "targets": sorted("minecraft:" + name for name in {ENTITIES.get(name, name) for name in found}.union(*(NEW_ENTITIES[key] for key in targets["lists"]))),
        }
    return result


def models(npc_ids):
    files = {path.name for path in TEXTURES.glob("*.png")}
    skins = defaultdict(set)
    for line in (SOURCE / "skin_pack/skin_pack.meta").read_text("utf-8").splitlines():
        name, _, texture = line.partition("=")
        if texture.strip() in files:
            faction, _, kind = name.partition(".")
            kind = {"leader_elite": "leader.elite"}.get(kind, kind)
            if kind in TYPES:  # The looks of the npcs of the players are in src/client/resources.
                skins[f"{faction}/{TYPES[kind]}"].add(texture.strip()[:-4])
    for npc in npc_ids:
        name = npc.split(":")[1]
        if name not in skins:
            # They look like others of their faction instead.
            skins[name] = skins[name.split("/")[0] + ("/spell_caster" if "spell_caster" in name else "/male_civilian")]
    return {name: {"model_type": MOD + ("slim" if name.endswith("/female_civilian") else "humanoid"), "textures": [f"{MOD}textures/entity/npc/skin_pack/{t}.png" for t in sorted(found)]}
            for name, found in skins.items() if found}


if __name__ == "__main__":
    converted = npcs()
    data = {"factions": factions(), "npcs": converted, "models": models(converted)}
    (ROOT / "aw2_data/npcs.json").write_text(json.dumps(data, indent=1, sort_keys=True) + "\n", "utf-8", newline="\n")
    print(", ".join(f"{len(value)} {name}" for name, value in data.items()))
