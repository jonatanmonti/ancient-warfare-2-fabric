"""Converts the manual of the original Ancient Warfare 2 (GPL-3.0), and corrects what works differently here.

Usage: python tools/convert_manual.py <folder of the original repository>
"""
import json
import pathlib
import re
import shutil
import sys

from PIL import Image

ORIGINAL = pathlib.Path(sys.argv[1]) / "src/main/resources/assets/ancientwarfare/registry/manual"
OUT = pathlib.Path(__file__).parent.parent / "src/main/resources/assets/ancientwarfare"
IMAGE_WIDTH = 512

TIERS = ("light", "medium", "heavy")
UPGRADES = ("size_medium", "size_large", "quarry_medium", "quarry_large", "enchanted_tools_1", "enchanted_tools_2",
            "tool_quality_1", "tool_quality_2", "tool_quality_3", "basic_chunk_loader", "quarry_chunk_loader")
# What makes an npc a farmer and so on.
TOOLS = {"farmer": "minecraft:iron_hoe", "lumberjack": "minecraft:iron_axe", "miner": "minecraft:iron_pickaxe", "craftsman": "ancientwarfare:iron_hammer",
         "researcher": "ancientwarfare:iron_quill", "soldier": "minecraft:iron_sword", "archer": "minecraft:bow", "commander": "ancientwarfare:iron_command_baton"}

# Chapter and element: either the whole new text, None to leave it out, or pairs of what to replace.
FIXES = {
    ("research", 7): [(r"NOTE: AW uses OreDict for many of the ingredients", "NOTE: many of the ingredients can be one of several similar items")],
    ("torque", 1): [(r"other power systems such as RF", "the power systems of other mods"), (r"\nRF is converted.*", "\nThe energy of other mods is converted into Torque at a 10:1 ratio, with full input and output connectivity. "
                                            "This works with every mod that uses the energy of Team Reborn (E), which is the common one on Fabric.")],
    ("torque", 5): "The Ancient Warfare Hammer item can be used by the player to produce torque, to rotate blocks including Torque tiles and machines, or as a weapon. "
                   "Sneak and right click in the air to switch between working and rotating, and right click on a block to do it. Hover over the Hammer to see its mode.",
    ("machines", 1): [(r"\nAncient Warfare strives.*", "")],
    ("machines", 32): [(r"20 ticks/block, configurable/60 seconds cross dimension, configurable", "20 ticks per block, 60 seconds to another dimension")],
    ("npcs", 1): [(r" *Use JEI/NEI for the recipes\.", "")],
    ("npcs", 4): [(r"The specific food value granted by an item.*?configuration file\.",
                   "Anything that a player can eat is food for them, and what is more nourishing lasts longer. They refuse rotten flesh, poisonous potatoes and spider eyes.")],
    ("npcs", 7): [(r"press the .z. key with the Upkeep Order in your hand while looking at", "right click with the Upkeep Order in your hand on"), (r"right click to open the order", "right click in the air to open the order")],
    ("npcs", 14): [(r"To cycle between commands, hold sneak.*?selected Command\.", "To change the command, sneak and right click in the air."),
                   (r"press the .Z. key", "press the “Z” key (it can be changed in the controls)")],
    ("npcs", 22): [(r"press the .z. key with the work order in your hand while looking at", "right click with the work order in your hand on"), (r"right click to open the order", "right click in the air to open the order")],
    ("npcs", 39): [(r" *Under default configs, the Researcher.*", " Research goes on by itself while the Researcher works, so the player is free to do something else.")],
    ("npcs", 46): [(r"simply hold the order in your hand, and press the .z. key", "simply right click on the ground with the order in your hand"), (r"by right-clicking", "by right clicking in the air")],
    ("npcs", 70): [(r"pressing the .z. key while looking at", "right clicking on")],
    ("npcs", 77): [(r"clicking the .z. key", "right clicking on the ground"),
                   (r"Adding points to the Deposit/Withdraw list.*?respectively\.", "Right clicking on a chest adds it to the Restock list instead."),
                   (r"right click to open the GUI", "right click in the air to open the GUI"), (r"added by the .z. key", "added by right clicking")],
    ("npcs", 86): [(r" \(configurable in configuration file\)", ""), (r" *The time delay between heals.*", "")],
    ("structures", 1): [(r"\nAW comes with some very useful commands.*",
                         "\nThe /awstructure command is for server operators. /awstructure build builds a structure and /awstructure delete deletes one that was scanned, "
                         "/awstructure name tells which structure you are in and /awstructure nearest finds one. /awstructure town nearest and /awstructure town build do the same for towns.")],
    ("structures", 4): [(r"Choose top left.*", "Right click with the Gate on a block, to mark the top left of where you want the gate to be. A white bounding box will appear.\n"
                                              "Now mark the bottom right in the same way. The bounding box will show the whole gate. Sneak and right click if you want to start again.\n"
                                              "Then right click once more, and the Gate should appear.")],
    ("structures", 10): [(r"First, look at the lower left corner.*?the wrong way\.",
                          "First, right click to mark the lower left corner of where you want to put the Drawbridge. Next, mark the top left corner in the same way, "
                          "and looking over the whole gateway, you should see the bounding box in proper setting. Then right click once more to build it.\n"
                          "NOTE: Make sure to be facing out towards the way you want the Drawbridge to rotate down towards, if you’re facing the wrong way, the Drawbridge will open the wrong way.")],
    ("structures", 13): [(r"\nBefore we look at how.*", "")],
    ("structures", 14): None,
    ("structures", 15): "The Loot Chest Placer is available only in Creative. Right click in the air to open its GUI, which displays all the available kinds of loot, from the game and from every mod. "
                        "Click on the one you want, and adjust the amount of loot rolls: 1 gives what this loot usually has, 2 is double, 3 is triple, and so on.\n"
                        "Right click on the ground to place the loot chest. Right click on a creature to let it guard the loot. "
                        "Sneak and right click on a chest to copy its loot, or in the air to forget it.\n"
                        "You should NOT open these chests, since the loot is chosen the first time that someone opens them.",
    ("structures", 19): [(r"\nBefore we look at how to use spawner blocks.*", "")],
    ("structures", 20): None,
    ("structures", 21): [(r"\nThe placement tool method.*", "\nThe placement tool method, which allows for rapidly stocking a structure with many of the same type of a mob, is the easiest method. "
                                                            "It is only for Creative. Spawn the mob, and right click it with the tool: the mob will disappear, and the tool will place spawners of that mob where you right click.")],
    ("structures", 25): [(r"^With an empty hand, you can", "In Creative, with an empty hand, you can")],
    ("structures", 27): "AW has a few building tools to assist in large scale construction. They are only for Creative.",
    ("structures", 30): "The Construction tool has four different modes: Solid Fill, Box Fill, Lake Fill, and Layer Fill. Sneak and right click in the air to change the mode, "
                        "and hover over the tool in your inventory to see it. Sneak and right click on a block to choose what to fill with.\n"
                        "Solid Fill\nRight click to mark one corner and then the opposite one, and right click once more to fill everything between them. "
                        "Sneak and right click in the air to forget the corners.\n"
                        "Box Fill\nBox Fill works like Solid Fill, but only does the outer edge of the box, leaving the inside hollow.\n"
                        "Lake Fill\nLake Fill fills all connected air blocks from where you right click, at that height and below.\n"
                        "Layer Fill\nLayer Fill is useful to swap all connected blocks of the same type in one layer. Right click on the layer to change them.",
    ("structures", 33): [(r"\(Which is where.*?handy\)\.?", "")],
    ("structures", 40): [(r"Hovering over this block.*?appear\.", "Right click on this block to mark the first corner, and a white bounding box will appear around it."),
                         (r"Now press .Z. again on this block, and a message will appear .*?\.", "Right click on this block to mark the second corner.")],
    ("structures", 43): "Once you have marked the second corner, you may fly around and make use of the white bounding box to make sure everything you want included is included.\n"
                        "Now stand in front of the structure, look at it, and right click on the ground. This sets the “ground level”, and also the “offset” position: when someone builds the structure, "
                        "this block will be the one that they click on. Sneak and right click in the air if you want to start again.",
    ("structures", 45): [(r"Now, you can right click with the Scanner Item anywhere in the air to open a GUI\.", "Now, you can right click with the Scanner Item once more to open a GUI.")],
    ("structures", 47): [(r"\nNext, you can choose to check.*", "\nThe GUI has four pages, General, Terrain, Biomes and Dimensions, which determine how the structure spawns in, whether it can be built in survival, and so on. "
                                                                "The pictures show the GUI of the original mod, which looked different.")],
    ("structures", 49): [(r" *Note that the main structures config sets.*?obvious reasons\.", " This does not apply to Unique Structures, for obvious reasons."),
                         (r" \(radius configurable in world-gen config\)", ""), (r"specified in the config file\. The default Cluster Value in the mod is 500\.", "of 500."),
                         (r" \(Currently WIP and disabled\)", "")],
    ("structures", 53): "This page allows you to select the dimensions that the structure should spawn in. If you want your structure to spawn in the Overworld only, simply ignore this page. "
                        "Otherwise, mark the ones you want, or those where it should not be.",
    ("structures", 54): None,
    ("structures", 55): "Now that we’ve gone over every option, and you have them setup as you like, hit “Save” to finish the structure. You can check it out using the Structure Builder, check its section to learn more. "
                        "If you’re using the Scanner Block, you can make changes to your structure, and then save it again to copy the changes over the template. "
                        "If you made changes and want to revert the structure back to how it was in the template, hit “Restore”.",
    ("structures", 57): [(r"right click to open the GUI", "right click in the air to open the GUI")],
    ("structures", 59): [(r"You may hit the .Z. key to place the structure", "Right click on the ground to place the structure"), (r"shift right-click", "sneak and right click")],
    ("structures", 65): "Instant Town Building Tool",
    ("structures", 66): None,
    ("structures", 67): "This tool is used to instantly spawn in Towns. It is only for Creative. Right click in the air to pick what kind of town you’d like, "
                        "sneak and right click in the air to change its size, and right click on the ground to build it. The town begins where you click, and grows in the direction you look.",
}

# The translations describe the controls of the original: say first what is different.
NOTES = {
    "de_de": {
        "npcs": "Hinweis zu dieser Version: Befehle (Orders) bekommen einen Punkt mit Rechtsklick auf den Block statt mit der Taste Z, und öffnen sich mit Rechtsklick in die Luft. "
                "Beim Kommandostab wechselt Schleichen und Rechtsklick in die Luft den Befehl, und Z gibt ihn. Es gibt keine Konfigurationsdateien.",
        "torque": "Hinweis zu dieser Version: Schleichen und Rechtsklick in die Luft wechselt den Modus des Hammers, statt der Taste Z. "
                  "Statt RF wird die Energie von Team Reborn (E) umgewandelt, 10 zu 1.",
        "machines": "Hinweis zu dieser Version: Es gibt keine Konfigurationsdateien, und die Liste der unterstützten Mods gilt für das Original.",
    },
    "zh_cn": {
        "npcs": "本版本说明：手持命令书右键点击方块即可添加位置（不再使用 Z 键），对空气右键打开界面。指挥棒：潜行并对空气右键切换命令，按 Z 键下达命令。没有配置文件。",
        "torque": "本版本说明：潜行并对空气右键切换锤子的模式（不再使用 Z 键）。以 10:1 的比例转换 Team Reborn 能量（E），而不是 RF。",
        "machines": "本版本说明：没有配置文件，文中列出的兼容模组只适用于原版模组。",
        "structures": "本版本说明：所有工具都用右键代替 Z、X、C、V 键：右键点击方块标记两个角，再次右键完成；潜行并对空气右键重新开始或切换模式。"
                      "没有配置文件和 /awutils 命令，请使用 /awstructure。",
    },
}


def convert_item(entry):
    name = entry["name"]
    if ":" not in name:
        # A name that the translators translated.
        return "ancientwarfare:gate_vertical_wooden" if "大门" in name else None
    space, name = name.split(":", 1)
    if space == "minecraft":
        return f"minecraft:{name}"
    data = entry.get("data", 0)
    if name == "worksite_upgrade":
        name = f"worksite_upgrade_{UPGRADES[data]}"
    elif name in ("torque_shaft", "torque_junction", "torque_distributor"):
        name = f"{TIERS[data]}_{name}"
    elif name == "warehouse_storage":
        name = f"{('small', 'medium', 'large')[data]}_{name}"
    elif name == "gate_spawner":
        name = "gate_vertical_wooden"
    elif name == "npc_spawner":
        kind, subtype = (re.search(rf'{key}:"(\w*)"', entry["nbt"]).group(1) for key in ("npcType", "npcSubtype"))
        return [{"id": "ancientwarfare:npc_spawner", "role": kind}] + ([TOOLS[subtype]] if subtype in TOOLS else [])
    elif name == "structure_builder_world_gen":
        return None
    return f"ancientwarfare:{name}"


def fix(chapter, index, text):
    fixes = FIXES[(chapter, index)]
    if isinstance(fixes, str):
        return fixes
    for old, new in fixes:
        text, count = re.subn(old, lambda _: new, text, flags=re.S)
        if count == 0:
            print(f"NOT FOUND in {chapter} {index}: {old}")
    return text


def convert(lang, path, images):
    chapter = path.stem
    result = []
    for index, element in enumerate(json.loads(path.read_text("utf8"), strict=False)["content"]):
        kind = element["content_type"]
        fixed = lang == "en_us" and (chapter, index) in FIXES
        if fixed and FIXES[(chapter, index)] is None:
            continue
        if kind in ("heading", "text"):
            text = fix(chapter, index, element["text"]) if fixed else element["text"]
            text = "\n".join(re.sub(r"[ \t\r]+", " ", line).strip() for line in text.split("\n")).strip("\n")
            if text:
                result.append({"heading": text.replace("_", " "), "level": element.get("level", 1)} if kind == "heading" else {"text": text})
        elif kind == "toc_list":
            result.append({"links": [{"text": entry["text"], "chapter": entry["category_link"]} for entry in element["items"]]})
        elif kind == "image":
            name = pathlib.PurePosixPath(element["path"]).stem.lower()
            source = next((ORIGINAL / "images" / f"{pathlib.PurePosixPath(element['path']).stem}{end}" for end in (".jpg", ".png")
                           if (ORIGINAL / "images" / f"{pathlib.PurePosixPath(element['path']).stem}{end}").exists()), None)
            if source is None:
                print("NO IMAGE", lang, chapter, element["path"])
                continue
            images[name] = source
            result.append({"image": name})
        elif kind == "item":
            items = [item for item in map(convert_item, element.get("items", [element])) if item]
            items = [part for item in items for part in (item if isinstance(item, list) else [item])]
            if items:
                result.append({"items": items})
        else:
            print("UNKNOWN", kind)
    if chapter in NOTES.get(lang, {}):
        result.insert(1, {"text": NOTES[lang][chapter]})
    return result


def write(path, content):
    path.write_bytes((json.dumps(content, ensure_ascii=False, indent="\t") + "\n").encode("utf8"))


def main():
    images = {}
    shutil.rmtree(OUT / "manual", ignore_errors=True)
    for path in sorted(ORIGINAL.glob("*/*.json")):
        lang = path.parent.name
        target = OUT / "manual" / lang / path.name
        target.parent.mkdir(parents=True, exist_ok=True)
        write(target, convert(lang, path, images))
    folder = OUT / "textures/gui/manual"
    folder.mkdir(parents=True, exist_ok=True)
    sizes = {}
    for name, source in sorted(images.items()):
        image = Image.open(source).convert("RGB")
        image = image.resize((IMAGE_WIDTH, round(image.height * IMAGE_WIDTH / image.width)), Image.LANCZOS)
        image.quantize(256, dither=Image.Dither.FLOYDSTEINBERG).save(folder / f"{name}.png", optimize=True)
        sizes[name] = [image.width, image.height]
    write(OUT / "manual" / "images.json", sizes)
    print(len(images), "images")


main()
