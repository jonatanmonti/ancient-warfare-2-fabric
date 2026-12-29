"""Copies the models, textures and sounds of the vehicles of Ancient Warfare 2 for 1.12.2, changed to the format of this mod.

Usage: python tools/convert_vehicles.py <src/main of the original>
"""
import json
import re
import shutil
import sys
from pathlib import Path

SOURCE = Path(sys.argv[1])
ASSETS = SOURCE / "resources/assets/ancientwarfare"
MODELS = SOURCE / "java/net/shadowmage/ancientwarfare/vehicle/model"
OUT = Path(__file__).resolve().parent.parent / "src/client/resources/assets/ancientwarfare"
NAMES = {"Arrow2": "arrow", "BallistaMobile": "ballista_mobile", "BallistaStand": "ballista_stand", "CannonMobileFixed": "cannon_mobile", "CannonStandFixed": "cannon_stand",
         "TrebuchetMobileFixed": "trebuchet_mobile", "TrebuchetStandFixed": "trebuchet_stand", "CatapultMobileFixed": "catapult_mobile", "CatapultStandFixed": "catapult_stand"}
NUMBER = r"\s*(-?[\d.eE-]+)[fF]?\s*"


def numbers(text):
    return [round(float(re.sub("[fF]$", "", part.strip())), 5) for part in text.split(",")]


def model(file):
    text = file.read_text("utf8")
    text = text[:text.index("void render(")]
    parts, children, size = {}, set(), set()
    for name, method, arguments in re.findall(r"^\s*(?:this\.)?(\w+)\.(setTextureOffset|setTextureSize|setRotationPoint|addBox|addChild)\((.*?)\);", text, re.M):
        part = parts.setdefault(name, {"offset": [0, 0], "boxes": [], "children": []})
        if method == "addChild":
            part["children"].append(arguments.strip())
            children.add(arguments.strip())
        elif method == "setTextureOffset":
            part["offset"] = [int(n) for n in numbers(arguments)]
        elif method == "setTextureSize":
            size.add(tuple(int(n) for n in numbers(arguments)))
        elif method == "setRotationPoint":
            part["pos"] = numbers(arguments)
        else:
            part["boxes"].append(part["offset"] + numbers(arguments))
    for name, arguments in re.findall(r"setPieceRotation\((\w+),(.*?)\);", text):
        parts[name]["rot"] = numbers(arguments)
    assert len(size) == 1, (file, size)

    def tree(name):
        part = parts[name]
        result = {"boxes": part["boxes"]}
        if any(part.get("pos", [])):
            result["pos"] = part["pos"]
        if any(part.get("rot", [])):
            result["rot"] = part["rot"]
        if part["children"]:
            result["children"] = {child: tree(child) for child in part["children"]}
        return result

    # Some pieces are never drawn by the original.
    drawn = re.findall(r"^\s*(\w+)\.render\(f6\);", file.read_text("utf8"), re.M)
    unused = [name for name in parts if name not in children and name not in drawn]
    if unused:
        print(file.stem, "doesn't draw", unused)
    return {"texture_size": size.pop(), "parts": {name: tree(name) for name in drawn}}


models = OUT / "vehicle_models"
models.mkdir(exist_ok=True)
for file in sorted(MODELS.glob("Model*.java")):
    name = file.stem[5:]
    name = NAMES.get(name) or re.sub(r"(?<!^)(?=[A-Z])", "_", name).lower()
    (models / f"{name}.json").write_text(json.dumps(model(file), separators=(",", ":")) + "\n", encoding="utf8", newline="\n")
print(len(list(models.glob("*.json"))), "models")

textures = OUT / "textures/entity/vehicle"
textures.mkdir(parents=True, exist_ok=True)
for file in (ASSETS / "textures/model/vehicle").rglob("*.png"):
    shutil.copy(file, textures / file.name.replace("_fixed", ""))

items = OUT / "textures/item"
count = 0
for file in ("ammo", "misc", "armor", "upgrade"):
    variants = json.loads((ASSETS / f"blockstates/vehicle/{file}.json").read_text("utf8"))["variants"]
    for name, variant in variants.get("variant", variants).items():
        # These two and the arrow were not used by anything.
        if name in ("ammo_ball_shot", "ammo_iron_ball_shot", "ammo_arrow"):
            continue
        texture = re.search(r'items/vehicle/([^"]+)', json.dumps(variant))[1]
        shutil.copy(ASSETS / f"textures/items/vehicle/{texture}.png", items / f"{name}.png")
        count += 1
for file in (ASSETS / "textures/items/vehicle").glob("*.png"):
    shutil.copy(file, items / file.name)
    count += 1
print(count, "item textures")

sounds = OUT / "sounds/vehicle"
sounds.mkdir(exist_ok=True)
for file in (SOURCE / "resources/assets/ancientwarfarevehicle/sounds").glob("*.ogg"):
    shutil.copy(file, sounds / file.name)
