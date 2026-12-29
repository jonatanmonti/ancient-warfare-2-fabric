"""Copies the models and textures of the weapons and shields of Ancient Warfare 2 for 1.12.2, changed to the format of this mod.

Usage: python tools/convert_item_models.py <src/main/resources/assets/ancientwarfare of the original>
"""
import json
import re
import shutil
import sys
from pathlib import Path

SOURCE = Path(sys.argv[1])
OUT = Path(__file__).resolve().parent.parent / "src/client/resources/assets/ancientwarfare"
WANTED = re.compile(r".*(spear|halberd|lance|cleaver|shield.*|scythe|giant_club|macuahuitl|sickle|pitchfork)")
RENAMED = {"core/backpack": ["small_backpack", "travel_backpack", "medium_backpack", "large_backpack"]} | {f"npc/instrument_{i}": [i] for i in ("lute", "flute", "harp", "drum")}

models = OUT / "models/item/npc"
textures = OUT / "textures/item"
models.mkdir(parents=True, exist_ok=True)
used = set()
for file in sorted((SOURCE / "models/item/npc").glob("*.json")):
    if not WANTED.fullmatch(file.stem):
        continue
    model = json.loads(file.read_text("utf8"))
    model.pop("overrides", None)
    if model.get("parent", "").startswith("item/"):
        model["parent"] = "minecraft:" + model["parent"]
    for key, texture in model.get("textures", {}).items():
        model["textures"][key] = texture = texture.replace(":items/", ":item/")
        used.add(texture.split(":item/npc/")[-1])
    if model.get("textures"):
        # The particles when it breaks.
        model["textures"].setdefault("particle", next(iter(model["textures"].values())))
    for element in model.get("elements", []):
        element["faces"] = {side: face for side, face in element["faces"].items() if face["texture"] != "#missing"}
    (models / file.name).write_text(json.dumps(model, separators=(",", ":")) + "\n", encoding="utf8", newline="\n")
for name in sorted(used):
    file = SOURCE / f"textures/items/npc/{name}.png"
    if file.exists():
        shutil.copy(file, textures / "npc" / file.name)
    else:
        print("no texture", name)
for old, names in RENAMED.items():
    for name in names:
        shutil.copy(SOURCE / f"textures/items/{old}.png", textures / f"{name}.png")
print(len(list(models.glob("*.json"))), "models,", len(used), "textures")
