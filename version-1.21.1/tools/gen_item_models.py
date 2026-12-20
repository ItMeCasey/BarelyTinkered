#!/usr/bin/env python3
"""Item models for the 1.21.1 build (1.21.1 has no item definitions, so layered, tinted gear is done with model overrides).

Reads scripts/build_gear_art.py (read only) for the layer tables the 26.2 item definitions are made from, and writes into
version-1.21.1/src/main/resources/assets/barelytinkered:
  gear_layers.json                       per gear: the roles it has (bit n of its custom_model_data) and the role of each layer; the part list
  models/item/modular_<gear>.json        the base model plus one override per combination of roles that have a part on the stack
  models/item/gear_variants/<gear>_m<mask>.json   the model with exactly those layers (the client tints layer n through TinkerColors)
  models/item/modular_part.json          one override per part: custom_model_data is the part's place in the part list plus one
  textures/models/armor/modular_<layer>_layer_{1,2}.png   the worn armor layers, from the 26.2 equipment textures

  python version-1.21.1/tools/gen_item_models.py
"""
import json
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
sys.path.insert(0, str(ROOT / "scripts"))
import build_gear_art as g  # noqa: E402

COMMON = ROOT / "common" / "src" / "main" / "resources" / "assets" / "barelytinkered"
OUT = ROOT / "version-1.21.1" / "src" / "main" / "resources" / "assets" / "barelytinkered"


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def main():
    g.own_layers()
    parts = sorted(p.stem for p in (COMMON / "models" / "item" / "part").glob("*.json"))
    table = {"gears": {}, "parts": parts}
    for gear, layers in g.GEARS.items():
        item = f"modular_{gear}"
        parent = "minecraft:item/handheld" if gear in g.HANDHELD else "minecraft:item/generated"
        roles = []
        for _, role in layers:
            if g.ROLE[role] not in roles:
                roles.append(g.ROLE[role])
        table["gears"][item] = {"roles": roles, "layers": [g.ROLE[r] for _, r in layers]}
        tex = [f"barelytinkered:item/gear/{gear}/{n}_{layer.replace('own:', '')}" for n, (layer, _) in enumerate(layers)]
        overrides = []
        for mask in range(1, 1 << len(roles)):
            drawn = [tex[n] for n, (_, role) in enumerate(layers) if mask & (1 << roles.index(g.ROLE[role]))]
            if not drawn:
                continue
            write_json(OUT / "models" / "item" / "gear_variants" / f"{gear}_m{mask}.json",
                       {"parent": parent, "textures": {f"layer{i}": t for i, t in enumerate(drawn)}})
            overrides.append({"predicate": {"custom_model_data": mask}, "model": f"barelytinkered:item/gear_variants/{gear}_m{mask}"})
        base_model = {"parent": parent, "textures": {f"layer{i}": t for i, t in enumerate(tex)}, "overrides": overrides}
        write_json(OUT / "models" / "item" / f"{gear}.json", base_model)
        write_json(OUT / "models" / "item" / f"{item}.json", base_model)
    # armor keeps the shared single-layer models; the entries only tell the client how to tint them
    for armor in ("helmet", "chestplate", "leggings", "boots"):
        table["gears"][f"modular_{armor}"] = {"roles": [3], "layers": [3]}
    write_json(OUT / "models" / "item" / "modular_part.json", {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "barelytinkered:item/part/pickaxe_head"},
        "overrides": [{"predicate": {"custom_model_data": i + 1}, "model": f"barelytinkered:item/part/{p}"} for i, p in enumerate(parts)],
    })
    write_json(OUT / "gear_layers.json", table)
    armor = OUT / "textures" / "models" / "armor"
    armor.mkdir(parents=True, exist_ok=True)
    for layer in ("plating", "mail", "lining"):
        shutil.copy(COMMON / "textures" / "entity" / "equipment" / "humanoid" / f"modular_{layer}.png", armor / f"modular_{layer}_layer_1.png")
        shutil.copy(COMMON / "textures" / "entity" / "equipment" / "humanoid_leggings" / f"modular_{layer}.png", armor / f"modular_{layer}_layer_2.png")
    print(f"wrote {len(g.GEARS)} gear models, {len(parts)} part overrides and the armor layers")


if __name__ == "__main__":
    main()
