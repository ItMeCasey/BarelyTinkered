#!/usr/bin/env python3
"""Generate Barely Tinkered data-driven JSON registries, item/block models, lang, loot tables, and versioned recipes."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
COMMON_RES = ROOT / "common" / "src" / "main" / "resources"
DATA_BT = COMMON_RES / "data" / "barelytinkered" / "barely_tinkered"
ASSETS = COMMON_RES / "assets" / "barelytinkered"

for sub in ("materials", "parts", "augments", "alloy_recipes"):
    (DATA_BT / sub).mkdir(parents=True, exist_ok=True)
for sub in ("blockstates", "models/block", "models/item", "items", "lang"):
    (ASSETS / sub).mkdir(parents=True, exist_ok=True)


def write_json(path: Path, data: dict):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def metal_mat(mid: str, tier: int, pal: tuple[str, str, str], ing: dict,
              dur: int, spd: float, lvl: str, dmg: float, aspd: float,
              armor: float, tough: float, kb: float,
              traits: tuple[str, str, str, str], external: bool = False):
    t_head, t_handle, t_bind, t_plate = traits
    return {
        "id": f"barelytinkered:{mid}",
        "tier": tier,
        "color_palette": {"shadow": pal[0], "primary": pal[1], "highlight": pal[2]},
        "ingredient": ing,
        "craftable": True,
        "requires_external_tag": external,
        "parts": {
            "head": {
                "durability": dur, "mining_speed": spd, "mining_level": lvl,
                "attack_damage": dmg, "attack_speed": aspd,
                "traits": [{"id": f"barelytinkered:{t_head}", "level": 1}],
            },
            "handle": {
                "durability_multiplier": round(0.9 + tier * 0.08, 2),
                "mining_speed_multiplier": round(0.92 + tier * 0.04, 2),
                "attack_speed_multiplier": round(0.94 + (0.04 if tier <= 2 else 0.01), 2),
                "traits": [{"id": f"barelytinkered:{t_handle}", "level": 1}],
            },
            "binding": {
                "durability_flat": 30 + tier * 20,
                "upgrade_slots": 1 if tier >= 4 else 0,
                "traits": [{"id": f"barelytinkered:{t_bind}", "level": 1}],
            },
            "armor_plate": {
                "durability_multiplier": round(0.95 + tier * 0.1, 2),
                "armor": armor, "toughness": tough, "knockback_resistance": kb,
                "traits": [{"id": f"barelytinkered:{t_plate}", "level": 1}],
            },
        },
    }


def generate_materials() -> list[str]:
    mats = [
        {
            "id": "barelytinkered:wood",
            "tier": 1,
            "color_palette": {"shadow": "#4B341E", "primary": "#8B6239", "highlight": "#C49562"},
            "ingredient": {"tag": "minecraft:planks"},
            "craftable": True,
            "parts": {
                "head": {"durability": 80, "mining_speed": 2.5, "mining_level": "minecraft:wood", "attack_damage": 1.0, "attack_speed": 0.1, "traits": [{"id": "barelytinkered:lightweight", "level": 1}]},
                "handle": {"durability_multiplier": 1.0, "mining_speed_multiplier": 1.05, "attack_speed_multiplier": 1.05, "draw_speed": 0.95, "projectile_velocity": 1.0, "traits": [{"id": "barelytinkered:lightweight", "level": 1}]},
                "binding": {"durability_flat": 25, "traits": [{"id": "barelytinkered:flexible", "level": 1}]},
            },
        },
        {
            "id": "barelytinkered:flint",
            "tier": 1,
            "color_palette": {"shadow": "#242429", "primary": "#4C4E56", "highlight": "#838792"},
            "ingredients": [{"item": "minecraft:flint"}, {"tag": "minecraft:stone_tool_materials"}],
            "craftable": True,
            "parts": {
                "head": {"durability": 145, "mining_speed": 4.2, "mining_level": "minecraft:stone", "attack_damage": 2.2, "attack_speed": -0.05, "traits": [{"id": "barelytinkered:sharp", "level": 1}]},
                "handle": {"durability_multiplier": 0.9, "mining_speed_multiplier": 0.95, "attack_speed_multiplier": 0.95, "traits": [{"id": "barelytinkered:sturdy", "level": 1}]},
            },
        },
        metal_mat("copper", 2, ("#5C2E1B", "#B85C34", "#E6956A"), {"tag": "c:ingots/copper"}, 220, 5.2, "minecraft:stone", 2.2, 0.0, 2.0, 0.0, 0.0, ("conductive", "lightweight", "reinforced", "bulwark")),
        metal_mat("iron", 2, ("#4C4E52", "#9EA3A8", "#ECEFF2"), {"tag": "c:ingots/iron"}, 340, 6.2, "minecraft:iron", 2.8, -0.05, 2.5, 0.5, 0.0, ("sturdy", "sturdy", "reinforced", "bulwark")),
        metal_mat("gold", 2, ("#7B540D", "#E4AF24", "#FFF08A"), {"tag": "c:ingots/gold"}, 140, 10.5, "minecraft:stone", 2.0, 0.2, 1.5, 0.0, 0.0, ("conductive", "lightweight", "insulated", "padded")),
        metal_mat("diamond", 4, ("#165E63", "#36D8CE", "#B4FFF8"), {"tag": "c:gems/diamond"}, 1150, 8.5, "minecraft:diamond", 4.2, 0.0, 3.5, 2.5, 0.05, ("sharp", "sturdy", "reinforced", "bulwark")),
        metal_mat("netherite", 5, ("#241C20", "#4A3B42", "#7D6872"), {"tag": "c:ingots/netherite"}, 1850, 9.8, "minecraft:netherite", 5.2, -0.05, 4.0, 3.5, 0.15, ("tempered", "sturdy", "reinforced", "bulwark")),
        metal_mat("bronze", 2, ("#563218", "#B5733A", "#E6B472"), {"item": "barelytinkered:bronze_ingot"}, 430, 6.6, "minecraft:iron", 3.1, 0.0, 2.7, 1.0, 0.05, ("tempered", "sturdy", "reinforced", "bulwark")),
        metal_mat("steel", 3, ("#23272E", "#4A525D", "#8C98A8"), {"tag": "c:ingots/steel"}, 680, 7.5, "minecraft:iron", 3.5, -0.1, 3.0, 2.0, 0.1, ("tempered", "sturdy", "reinforced", "bulwark")),
        metal_mat("brass", 2, ("#584316", "#C89B32", "#F5D976"), {"tag": "c:ingots/brass"}, 360, 7.2, "minecraft:iron", 2.9, 0.1, 2.2, 0.5, 0.0, ("lightweight", "flexible", "insulated", "padded")),
        metal_mat("electrum", 3, ("#5E521C", "#DCC44A", "#FFF7A8"), {"tag": "c:ingots/electrum"}, 410, 9.6, "minecraft:iron", 3.2, 0.15, 2.4, 1.0, 0.0, ("conductive", "lightweight", "flexible", "padded")),
        metal_mat("damascus_steel", 4, ("#28303B", "#627082", "#B8C6D6"), {"item": "barelytinkered:damascus_steel_ingot"}, 1240, 8.8, "minecraft:diamond", 4.6, 0.05, 3.6, 2.8, 0.12, ("sharp", "tempered", "reinforced", "bulwark")),
        metal_mat("nethersteel", 5, ("#2A141A", "#683340", "#B06576"), {"item": "barelytinkered:nethersteel_ingot"}, 2050, 10.2, "minecraft:netherite", 5.6, 0.0, 4.2, 3.8, 0.18, ("tempered", "sturdy", "reinforced", "bulwark")),
        metal_mat("tin", 2, ("#4A545C", "#9AAAB5", "#D7E4EC"), {"tag": "c:ingots/tin"}, 210, 5.4, "minecraft:stone", 2.0, 0.05, 1.8, 0.0, 0.0, ("lightweight", "flexible", "reinforced", "padded"), external=True),
        metal_mat("silver", 3, ("#5A6472", "#C0CEDC", "#F2F8FF"), {"tag": "c:ingots/silver"}, 380, 7.8, "minecraft:iron", 3.4, 0.1, 2.4, 1.2, 0.0, ("sharp", "conductive", "reinforced", "bulwark"), external=True),
        metal_mat("lead", 2, ("#2F3440", "#5E6678", "#98A2B6"), {"tag": "c:ingots/lead"}, 260, 4.8, "minecraft:stone", 2.4, -0.1, 2.0, 0.5, 0.1, ("sturdy", "sturdy", "reinforced", "bulwark"), external=True),
        metal_mat("nickel", 2, ("#505A52", "#A8B4A4", "#E2EADC"), {"tag": "c:ingots/nickel"}, 320, 6.0, "minecraft:iron", 2.6, 0.0, 2.3, 0.5, 0.0, ("sturdy", "flexible", "reinforced", "bulwark"), external=True),
        metal_mat("zinc", 2, ("#4B5F66", "#9CB8BE", "#DDF0F2"), {"tag": "c:ingots/zinc"}, 240, 5.6, "minecraft:stone", 2.1, 0.05, 1.9, 0.0, 0.0, ("lightweight", "flexible", "reinforced", "padded"), external=True),
        metal_mat("aluminum", 2, ("#59616C", "#B8C2CE", "#EEF3F8"), {"tag": "c:ingots/aluminum"}, 230, 6.8, "minecraft:stone", 2.0, 0.15, 1.8, 0.0, 0.0, ("lightweight", "lightweight", "flexible", "padded"), external=True),
        metal_mat("invar", 3, ("#3F4F4A", "#8FA89E", "#D4E6DE"), {"tag": "c:ingots/invar"}, 560, 6.9, "minecraft:iron", 3.2, -0.05, 2.8, 1.5, 0.05, ("tempered", "sturdy", "reinforced", "bulwark"), external=True),
        metal_mat("constantan", 3, ("#6B4A30", "#C28E5A", "#F0CFA2"), {"tag": "c:ingots/constantan"}, 420, 7.0, "minecraft:iron", 2.9, 0.05, 2.5, 0.5, 0.0, ("conductive", "flexible", "reinforced", "padded"), external=True),
        metal_mat("cobalt", 4, ("#0F2F6B", "#2F6FD0", "#8EB8FF"), {"tag": "c:ingots/cobalt"}, 1000, 8.2, "minecraft:diamond", 4.0, 0.0, 3.3, 2.2, 0.05, ("sharp", "tempered", "reinforced", "bulwark"), external=True),
        metal_mat("osmium", 4, ("#2F4756", "#6B94AA", "#B4D6E6"), {"tag": "c:ingots/osmium"}, 1100, 7.9, "minecraft:diamond", 4.1, -0.05, 3.5, 2.6, 0.08, ("tempered", "sturdy", "reinforced", "bulwark"), external=True),
        {
            "id": "barelytinkered:leather",
            "tier": 1,
            "color_palette": {"shadow": "#4A2B18", "primary": "#8D5632", "highlight": "#C48454"},
            "ingredient": {"item": "minecraft:leather"},
            "craftable": True,
            "parts": {
                "binding": {"durability_flat": 55, "traits": [{"id": "barelytinkered:flexible", "level": 1}]},
                "armor_lining": {"durability_flat": 65, "movement_speed": 0.01, "projectile_reduction": 0.06, "traits": [{"id": "barelytinkered:padded", "level": 1}]},
            },
        },
        {
            "id": "barelytinkered:paper",
            "tier": 1,
            "color_palette": {"shadow": "#9C9680", "primary": "#E8E2CC", "highlight": "#FFFDF2"},
            "ingredient": {"item": "minecraft:paper"},
            "craftable": True,
            "parts": {
                "binding": {"durability_flat": 15, "traits": [{"id": "barelytinkered:lightweight", "level": 1}]},
            },
        },
        {
            "id": "barelytinkered:string",
            "tier": 1,
            "color_palette": {"shadow": "#7A7A76", "primary": "#D4D2CC", "highlight": "#FFFFFF"},
            "ingredient": {"item": "minecraft:string"},
            "craftable": True,
            "parts": {
                "binding": {"durability_flat": 35, "draw_speed": 0.9, "projectile_velocity": 1.05, "traits": [{"id": "barelytinkered:flexible", "level": 1}]},
                "armor_lining": {"durability_flat": 40, "projectile_reduction": 0.04, "traits": [{"id": "barelytinkered:lightweight", "level": 1}]},
            },
        },
        {
            "id": "barelytinkered:wool",
            "tier": 1,
            "color_palette": {"shadow": "#787880", "primary": "#C8C8D0", "highlight": "#F8F8FF"},
            "ingredient": {"tag": "minecraft:wool"},
            "craftable": True,
            "parts": {
                "binding": {"durability_flat": 40, "traits": [{"id": "barelytinkered:insulated", "level": 1}]},
                "armor_lining": {"durability_flat": 55, "projectile_reduction": 0.08, "traits": [{"id": "barelytinkered:padded", "level": 1}]},
            },
        },
        {
            "id": "barelytinkered:phantom_membrane",
            "tier": 3,
            "color_palette": {"shadow": "#464C64", "primary": "#8C98BC", "highlight": "#D4DCF4"},
            "ingredient": {"item": "minecraft:phantom_membrane"},
            "craftable": True,
            "parts": {
                "binding": {"durability_flat": 85, "draw_speed": 0.78, "projectile_velocity": 1.25, "upgrade_slots": 1, "traits": [{"id": "barelytinkered:lightweight", "level": 2}]},
                "armor_lining": {"durability_flat": 110, "movement_speed": 0.03, "projectile_reduction": 0.12, "traits": [{"id": "barelytinkered:lightweight", "level": 1}, {"id": "barelytinkered:padded", "level": 1}]},
            },
        },
    ]
    names = []
    for m in mats:
        short = m["id"].split(":")[1]
        write_json(DATA_BT / "materials" / f"{short}.json", m)
        names.append(short)
    return names


def generate_parts() -> list[str]:
    def part(pid, station, cat, cost, layer, weights, slots=0, armor_slot="", innate=None):
        d = {
            "id": f"barelytinkered:{pid}",
            "station": station,
            "category": cat,
            "material_cost": cost,
            "render_layer": layer,
            "stat_weights": weights,
        }
        if armor_slot:
            d["armor_slot"] = armor_slot
        if slots > 0:
            d["base_upgrade_slots"] = slots
        if innate:
            d["innate_properties"] = innate
        return d

    w_std = {"durability": 1.0, "mining_speed": 1.0, "attack_damage": 1.0, "attack_speed": 1.0}
    w_blade = {"durability": 1.1, "mining_speed": 0.6, "attack_damage": 1.35, "attack_speed": 1.0}
    w_heavy = {"durability": 2.2, "mining_speed": 0.45, "attack_damage": 1.6, "attack_speed": -0.45}

    parts = [
        # Forging Anvil (metal/stone heads, blades, cores, plates, tips)
        part("pickaxe_head", "forging_anvil", "head", 3, 2, w_std, slots=3),
        part("axe_blade", "forging_anvil", "head", 3, 2, {"durability": 1.05, "mining_speed": 1.0, "attack_damage": 1.25, "attack_speed": -0.2}, slots=3),
        part("shovel_head", "forging_anvil", "head", 2, 2, {"durability": 0.95, "mining_speed": 1.1, "attack_damage": 0.8, "attack_speed": 0.0}, slots=3),
        part("heavy_plate", "forging_anvil", "head", 4, 2, w_heavy, slots=3, innate={"native_aoe_width": 3, "native_aoe_height": 3, "native_aoe_depth": 1}),
        part("sword_blade", "forging_anvil", "blade_or_head", 2, 3, w_blade, slots=3),
        part("scimitar_blade", "forging_anvil", "blade_or_head", 2, 3, {"durability": 1.0, "mining_speed": 0.6, "attack_damage": 1.2, "attack_speed": 0.25}, slots=3),
        part("cleaver_blade", "forging_anvil", "blade_or_head", 4, 2, {"durability": 1.5, "mining_speed": 0.5, "attack_damage": 1.8, "attack_speed": -0.35}, slots=3),
        part("spear_tip", "forging_anvil", "blade_or_head", 2, 2, {"durability": 1.0, "mining_speed": 0.5, "attack_damage": 1.3, "attack_speed": -0.1}, slots=3),
        part("warhammer_head", "forging_anvil", "blade_or_head", 4, 2, {"durability": 1.6, "mining_speed": 0.5, "attack_damage": 1.75, "attack_speed": -0.4}, slots=3),
        part("warhammer_heavy_head", "forging_anvil", "blade_or_head", 5, 2, {"durability": 1.9, "mining_speed": 0.45, "attack_damage": 1.95, "attack_speed": -0.5}, slots=3),
        part("throwing_blade", "forging_anvil", "projectile_tip", 1, 2, {"durability": 0.8, "mining_speed": 0.4, "attack_damage": 1.15, "attack_speed": 0.2}, slots=2),
        part("throwing_knife_head", "forging_anvil", "projectile_tip", 1, 2, {"durability": 0.75, "mining_speed": 0.4, "attack_damage": 1.1, "attack_speed": 0.25}, slots=2),
        part("javelin_head", "forging_anvil", "projectile_tip", 2, 2, {"durability": 1.0, "mining_speed": 0.4, "attack_damage": 1.4, "attack_speed": -0.1}, slots=2),
        part("arrow_tip", "forging_anvil", "projectile_tip", 1, 2, {"durability": 0.5, "mining_speed": 0.2, "attack_damage": 1.1, "attack_speed": 0.0}, innate={"batch_size": 12}),
        part("bolt_tip", "forging_anvil", "projectile_tip", 1, 2, {"durability": 0.5, "mining_speed": 0.2, "attack_damage": 1.25, "attack_speed": 0.0}, innate={"batch_size": 12}),
        part("helmet_core", "forging_anvil", "armor_core", 3, 1, {"durability": 1.1, "armor": 0.65, "toughness": 0.7}, slots=3, armor_slot="head"),
        part("chest_core", "forging_anvil", "armor_core", 5, 1, {"durability": 1.6, "armor": 1.0, "toughness": 1.0}, slots=3, armor_slot="chest"),
        part("leggings_core", "forging_anvil", "armor_core", 4, 1, {"durability": 1.4, "armor": 0.85, "toughness": 0.85}, slots=3, armor_slot="legs"),
        part("boots_core", "forging_anvil", "armor_core", 3, 1, {"durability": 1.15, "armor": 0.6, "toughness": 0.65}, slots=3, armor_slot="feet"),
        part("armor_plate", "forging_anvil", "armor_plate", 2, 2, {"durability": 1.0, "armor": 0.65, "toughness": 0.75}),
        # Sewing Machine (cloth/fiber/cordage)
        part("bowstring", "sewing_machine", "bowstring", 2, 3, {"durability": 0.8, "attack_damage": 0.4}),
        part("armor_lining", "sewing_machine", "armor_lining", 2, 0, {"durability": 0.9, "armor": 0.2, "toughness": 0.1}),
        part("binding_collar", "sewing_machine", "binding", 1, 1, {"durability": 0.6}),
        # Part Bench (hafts, shafts, crossguards, ranged frames, ammo shafts)
        part("tool_handle", "part_bench", "handle", 1, 0, {"durability": 1.0}),
        part("long_shaft", "part_bench", "shaft", 2, 0, {"durability": 1.15, "attack_damage": 0.2, "attack_speed": -0.1}),
        part("sword_crossguard", "part_bench", "guard", 1, 2, {"durability": 0.8}),
        part("bow_limb", "part_bench", "bow_limb", 2, 1, {"durability": 1.0, "attack_damage": 0.5}, slots=3),
        part("crossbow_stock", "part_bench", "crossbow_stock", 3, 0, {"durability": 1.2, "attack_damage": 0.6}, slots=3),
        part("crossbow_prod", "part_bench", "crossbow_prod", 2, 1, {"durability": 1.0, "attack_damage": 0.8}),
        part("arrow_shaft", "part_bench", "shaft", 1, 0, {"durability": 0.5}),
        part("bolt_shaft", "part_bench", "shaft", 1, 0, {"durability": 0.5}),
    ]
    names = []
    for p in parts:
        short = p["id"].split(":")[1]
        write_json(DATA_BT / "parts" / f"{short}.json", p)
        names.append(short)
    return names


def generate_augments() -> list[str]:
    augs = [
        {
            "id": "barelytinkered:silken_mesh",
            "display_item": "barelytinkered:augment_silken_mesh",
            "max_level": 1, "slot_cost_per_level": 2,
            "applicable_categories": ["barelytinkered:harvest_tools"],
            "incompatible_with": ["barelytinkered:prospector_lens", "barelytinkered:thermal_core"],
            "effect": {"type": "barelytinkered:silk_touch", "enchantment_equivalent": "minecraft:silk_touch"},
        },
        {
            "id": "barelytinkered:prospector_lens",
            "display_item": "barelytinkered:augment_prospector_lens",
            "max_level": 3, "slot_cost_per_level": 1,
            "applicable_categories": ["barelytinkered:harvest_tools"],
            "incompatible_with": ["barelytinkered:silken_mesh"],
            "effect": {"type": "barelytinkered:fortune", "enchantment_equivalent": "minecraft:fortune"},
        },
        {
            "id": "barelytinkered:thermal_core",
            "display_item": "barelytinkered:augment_thermal_core",
            "max_level": 2, "slot_cost_per_level": 1,
            "applicable_categories": ["barelytinkered:harvest_tools", "barelytinkered:melee_weapons", "barelytinkered:ranged_weapons"],
            "incompatible_with": ["barelytinkered:silken_mesh"],
            "effect": {"type": "barelytinkered:auto_smelt_fire"},
        },
        {
            "id": "barelytinkered:blasting_charge",
            "display_item": "barelytinkered:augment_blasting_charge",
            "max_level": 3, "slot_cost_per_level": 1,
            "applicable_categories": ["barelytinkered:pickaxe", "barelytinkered:shovel"],
            "incompatible_with": ["barelytinkered:vein_resonator"],
            "effect": {
                "type": "barelytinkered:aoe_mining",
                "levels": [
                    {"level": 1, "radius": 1, "mining_speed_multiplier": 0.75},
                    {"level": 2, "radius": 2, "mining_speed_multiplier": 0.65},
                    {"level": 3, "radius": 3, "mining_speed_multiplier": 0.55},
                ],
            },
        },
        {
            "id": "barelytinkered:vein_resonator",
            "display_item": "barelytinkered:augment_vein_resonator",
            "max_level": 3, "slot_cost_per_level": 1,
            "applicable_categories": ["barelytinkered:harvest_tools"],
            "incompatible_with": ["barelytinkered:blasting_charge"],
            "effect": {
                "type": "barelytinkered:vein_mining",
                "levels": [
                    {"level": 1, "max_blocks": 12},
                    {"level": 2, "max_blocks": 24},
                    {"level": 3, "max_blocks": 40},
                ],
            },
        },
        {
            "id": "barelytinkered:telescopic_shaft",
            "display_item": "barelytinkered:augment_telescopic_shaft",
            "max_level": 2, "slot_cost_per_level": 1,
            "applicable_categories": ["barelytinkered:harvest_tools", "barelytinkered:melee_weapons"],
            "incompatible_with": [],
            "effect": {
                "type": "barelytinkered:reach",
                "levels": [
                    {"level": 1, "reach_bonus": 1.0},
                    {"level": 2, "reach_bonus": 2.0},
                ],
            },
        },
        {
            "id": "barelytinkered:serrated_edge",
            "display_item": "barelytinkered:augment_serrated_edge",
            "max_level": 3, "slot_cost_per_level": 1,
            "applicable_categories": ["barelytinkered:melee_weapons", "barelytinkered:ranged_weapons", "barelytinkered:throwable_weapons"],
            "incompatible_with": [],
            "effect": {"type": "barelytinkered:bleed_pierce"},
        },
        {
            "id": "barelytinkered:siphoning_fang",
            "display_item": "barelytinkered:augment_siphoning_fang",
            "max_level": 2, "slot_cost_per_level": 2,
            "applicable_categories": ["barelytinkered:melee_weapons", "barelytinkered:throwable_weapons"],
            "incompatible_with": [],
            "effect": {"type": "barelytinkered:lifesteal"},
        },
        {
            "id": "barelytinkered:kinetic_capacitor",
            "display_item": "barelytinkered:augment_kinetic_capacitor",
            "max_level": 2, "slot_cost_per_level": 1,
            "applicable_categories": ["barelytinkered:melee_weapons", "barelytinkered:ranged_weapons", "barelytinkered:throwable_weapons", "barelytinkered:boots"],
            "incompatible_with": [],
            "effect": {"type": "barelytinkered:kinetic_boost"},
        },
        {
            "id": "barelytinkered:soul_snare",
            "display_item": "barelytinkered:augment_soul_snare",
            "max_level": 3, "slot_cost_per_level": 1,
            "applicable_categories": ["barelytinkered:melee_weapons", "barelytinkered:ranged_weapons", "barelytinkered:throwable_weapons"],
            "incompatible_with": [],
            "effect": {"type": "barelytinkered:looting_xp", "enchantment_equivalent": "minecraft:looting"},
        },
        {
            "id": "barelytinkered:night_optics",
            "display_item": "barelytinkered:augment_night_optics",
            "max_level": 1, "slot_cost_per_level": 1,
            "applicable_categories": ["barelytinkered:helmet"],
            "incompatible_with": [],
            "effect": {"type": "barelytinkered:night_vision"},
        },
        {
            "id": "barelytinkered:magnet_coil",
            "display_item": "barelytinkered:augment_magnet_coil",
            "max_level": 2, "slot_cost_per_level": 1,
            "applicable_categories": ["barelytinkered:harvest_tools", "barelytinkered:chestplate", "barelytinkered:leggings"],
            "incompatible_with": [],
            "effect": {
                "type": "barelytinkered:magnet",
                "levels": [
                    {"level": 1, "radius": 4.5},
                    {"level": 2, "radius": 8.0},
                ],
            },
        },
        {
            "id": "barelytinkered:nourishing_weave",
            "display_item": "barelytinkered:augment_nourishing_weave",
            "max_level": 3, "slot_cost_per_level": 1,
            "applicable_categories": ["barelytinkered:chestplate", "barelytinkered:leggings"],
            "incompatible_with": [],
            "effect": {"type": "barelytinkered:saturation", "levels": [{"level": 1, "food_per_pulse": 1}, {"level": 2, "food_per_pulse": 1}, {"level": 3, "food_per_pulse": 2}]},
        },
        {
            "id": "barelytinkered:hunger_ward",
            "display_item": "barelytinkered:augment_hunger_ward",
            "max_level": 3, "slot_cost_per_level": 1,
            "applicable_categories": ["barelytinkered:chestplate", "barelytinkered:leggings", "barelytinkered:boots"],
            "incompatible_with": [],
            "effect": {"type": "barelytinkered:slow_hunger", "levels": [{"level": 1, "saturation_per_pulse": 0.15}, {"level": 2, "saturation_per_pulse": 0.3}, {"level": 3, "saturation_per_pulse": 0.5}]},
        },
        {
            "id": "barelytinkered:aquatic_lung",
            "display_item": "barelytinkered:augment_aquatic_lung",
            "max_level": 1, "slot_cost_per_level": 1,
            "applicable_categories": ["barelytinkered:helmet"],
            "incompatible_with": [],
            "effect": {"type": "barelytinkered:water_breathing"},
        },
        {
            "id": "barelytinkered:ember_ward",
            "display_item": "barelytinkered:augment_ember_ward",
            "max_level": 1, "slot_cost_per_level": 2,
            "applicable_categories": ["barelytinkered:chestplate", "barelytinkered:leggings"],
            "incompatible_with": [],
            "effect": {"type": "barelytinkered:fire_resistance"},
        },
        {
            "id": "barelytinkered:swift_stride",
            "display_item": "barelytinkered:augment_swift_stride",
            "max_level": 2, "slot_cost_per_level": 1,
            "applicable_categories": ["barelytinkered:leggings"],
            "incompatible_with": [],
            "effect": {"type": "barelytinkered:speed", "levels": [{"level": 1, "amplifier": 0}, {"level": 2, "amplifier": 1}]},
        },
        {
            "id": "barelytinkered:spring_heel",
            "display_item": "barelytinkered:augment_spring_heel",
            "max_level": 2, "slot_cost_per_level": 1,
            "applicable_categories": ["barelytinkered:boots"],
            "incompatible_with": [],
            "effect": {"type": "barelytinkered:jump_boost", "levels": [{"level": 1, "amplifier": 0}, {"level": 2, "amplifier": 1}]},
        },
        {
            "id": "barelytinkered:flight_core",
            "display_item": "barelytinkered:augment_flight_core",
            "max_level": 1, "slot_cost_per_level": 3,
            "applicable_categories": ["barelytinkered:chestplate"],
            "incompatible_with": [],
            "effect": {"type": "barelytinkered:creative_flight"},
        },
        {
            # Durability +25% per level up to level 4 (+100%); at level 5 the gear cannot lose durability at all. One slot at every level.
            "id": "barelytinkered:eternal_core",
            "display_item": "barelytinkered:augment_eternal_core",
            "max_level": 5, "slot_cost_per_level": 1, "flat_slot_cost": True,
            "applicable_categories": ["barelytinkered:harvest_tools", "barelytinkered:melee_weapons", "barelytinkered:ranged_weapons", "barelytinkered:throwable_weapons", "barelytinkered:helmet", "barelytinkered:chestplate", "barelytinkered:leggings", "barelytinkered:boots"],
            "incompatible_with": [],
            "effect": {"type": "barelytinkered:durability", "levels": [
                {"durability_multiplier": 1.25}, {"durability_multiplier": 1.5}, {"durability_multiplier": 1.75},
                {"durability_multiplier": 2.0}, {"durability_multiplier": 2.0, "unbreakable": 1}]},
        },
        {
            # Mining speed bonus of +25%, +50% and +100%. It takes one slot however many levels it has: socketing it again only raises the bonus.
            "id": "barelytinkered:haste_core",
            "display_item": "barelytinkered:augment_haste_core",
            "max_level": 3, "slot_cost_per_level": 1, "flat_slot_cost": True,
            "applicable_categories": ["barelytinkered:harvest_tools"],
            "incompatible_with": [],
            "effect": {"type": "barelytinkered:mining_speed", "levels": [
                {"mining_speed_multiplier": 1.25}, {"mining_speed_multiplier": 1.5}, {"mining_speed_multiplier": 2.0}]},
        },
        {
            # Permanent. Costs 1 slot and gives 2, so the gear nets +1. Its level is rolled 1 to 4 when it is socketed and is
            # the size of the penalty to the gear's base stats; it cannot be extracted.
            "id": "barelytinkered:hollow_lattice",
            "display_item": "barelytinkered:augment_hollow_lattice",
            "max_level": 4, "slot_cost_per_level": 1,
            "permanent": True, "random_level": True, "bonus_slots": 2,
            "applicable_categories": ["barelytinkered:harvest_tools", "barelytinkered:melee_weapons", "barelytinkered:ranged_weapons", "barelytinkered:throwable_weapons", "barelytinkered:helmet", "barelytinkered:chestplate", "barelytinkered:leggings", "barelytinkered:boots"],
            "incompatible_with": [],
            "effect": {"type": "barelytinkered:expansion", "levels": [
                {"base_stat_multiplier": 0.92}, {"base_stat_multiplier": 0.84}, {"base_stat_multiplier": 0.76}, {"base_stat_multiplier": 0.68}]},
        },
    ]
    names = []
    for a in augs:
        short = a["id"].split(":")[1]
        write_json(DATA_BT / "augments" / f"{short}.json", a)
        names.append(short)
    return names


def generate_alloys() -> list[str]:
    alloys = [
        {"id": "barelytinkered:bronze_ingot", "result_item": "barelytinkered:bronze_ingot", "result_count": 4, "result_material": "barelytinkered:bronze", "inputs": [{"tag": "c:ingots/copper", "count": 3}, {"tag": "c:ingots/iron", "count": 1}], "requires_flux": True, "duration": 160},
        {"id": "barelytinkered:steel_ingot", "result_item": "barelytinkered:steel_ingot", "result_count": 2, "result_material": "barelytinkered:steel", "inputs": [{"tag": "c:ingots/iron", "count": 2}, {"tag": "minecraft:coals", "count": 2}], "requires_flux": True, "duration": 200},
        {"id": "barelytinkered:brass_ingot", "result_item": "barelytinkered:brass_ingot", "result_count": 3, "result_material": "barelytinkered:brass", "inputs": [{"tag": "c:ingots/copper", "count": 2}, {"tag": "c:ingots/gold", "count": 1}], "requires_flux": True, "duration": 160},
        {"id": "barelytinkered:electrum_ingot", "result_item": "barelytinkered:electrum_ingot", "result_count": 2, "result_material": "barelytinkered:electrum", "inputs": [{"tag": "c:ingots/gold", "count": 1}, {"tag": "c:ingots/copper", "count": 1}], "requires_flux": True, "duration": 160},
        {"id": "barelytinkered:damascus_steel_ingot", "result_item": "barelytinkered:damascus_steel_ingot", "result_count": 2, "result_material": "barelytinkered:damascus_steel", "inputs": [{"tag": "c:ingots/steel", "count": 2}, {"tag": "c:ingots/iron", "count": 1}], "requires_flux": True, "duration": 240},
        {"id": "barelytinkered:nethersteel_ingot", "result_item": "barelytinkered:nethersteel_ingot", "result_count": 2, "result_material": "barelytinkered:nethersteel", "inputs": [{"tag": "c:ingots/steel", "count": 2}, {"item": "minecraft:netherite_scrap", "count": 1}], "requires_flux": True, "duration": 300},
    ]
    names = []
    for r in alloys:
        short = r["id"].split(":")[1]
        write_json(DATA_BT / "alloy_recipes" / f"{short}.json", r)
        names.append(short)
    return names


def tinted_model(model: str) -> dict:
    """Item model whose layer0 is multiplied by custom_model_data colors[0] (the material color); white when the stack has none."""
    return {"type": "minecraft:model", "model": model, "tints": [{"type": "minecraft:custom_model_data", "index": 0, "default": 16777215}]}


def generate_mc_resources(augments: list[str], alloys: list[str]):
    stations = ["forging_anvil", "smeltry", "sewing_machine", "part_bench", "assembly_table"]
    misc_items = ["forging_hammer", "thread_spool", "beeswax_resin", "extraction_catalyst", "guide_book", "modular_part"] + alloys
    aug_items = [f"augment_{a}" for a in augments]
    gear_items = [
        "modular_pickaxe", "modular_axe", "modular_shovel", "modular_hammer", "modular_trinity_tool",
        "modular_sword", "modular_scimitar", "modular_cleaver", "modular_spear", "modular_warhammer",
        "modular_bow", "modular_crossbow", "modular_throwing_knife", "modular_javelin",
        "modular_arrow", "modular_bolt",
        "modular_helmet", "modular_chestplate", "modular_leggings", "modular_boots",
    ]

    # Blockstates, block models, block item models, loot tables
    for st in stations:
        # The block models and textures come from scripts/station_cubes.py; the blockstate turns the model (front is north) to the block's facing.
        write_json(ASSETS / "blockstates" / f"{st}.json", {"variants": {
            f"facing={d}": {"model": f"barelytinkered:block/{st}", **({"y": y} if y else {})}
            for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
        write_json(ASSETS / "models" / "item" / f"{st}.json", {"parent": f"barelytinkered:block/{st}"})
        write_json(ASSETS / "items" / f"{st}.json", {"model": {"type": "minecraft:model", "model": f"barelytinkered:block/{st}"}})

        # Loot tables (compatible across 1.21.1 - 26.3)
        write_json(COMMON_RES / "data" / "barelytinkered" / "loot_table" / "blocks" / f"{st}.json", {
            "type": "minecraft:block",
            "pools": [{
                "rolls": 1,
                "bonus_rolls": 0,
                "entries": [{"type": "minecraft:item", "name": f"barelytinkered:{st}"}],
                "conditions": [{"condition": "minecraft:survives_explosion"}],
            }],
        })

    # Standard generated item models + 26.x items definitions
    for item_id in misc_items:
        tex = "barelytinkered:item/part/pickaxe_head" if item_id == "modular_part" else f"barelytinkered:item/{item_id}"
        write_json(ASSETS / "models" / "item" / f"{item_id}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": tex}})
        if item_id == "modular_part":
            continue  # written below: one model per part, picked by the stack's custom_model_data string
        write_json(ASSETS / "items" / f"{item_id}.json", {"model": {"type": "minecraft:model", "model": f"barelytinkered:item/{item_id}"}})

    # Modular parts: the stack carries custom_model_data strings[0] = short part id and colors[0] = material tint,
    # so one item shows every part in its material color with no loader or client code.
    part_dir = COMMON_RES / "data" / "barelytinkered" / "barely_tinkered" / "parts"
    tex_dir = ASSETS / "textures" / "item" / "part"
    part_cases = []
    for pf in sorted(part_dir.glob("*.json")):
        pid = pf.stem
        if not (tex_dir / f"{pid}.png").exists():
            continue
        write_json(ASSETS / "models" / "item" / "part" / f"{pid}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"barelytinkered:item/part/{pid}"}})
        part_cases.append({"when": pid, "model": tinted_model(f"barelytinkered:item/part/{pid}")})
    write_json(ASSETS / "items" / "modular_part.json", {"model": {
        "type": "minecraft:select",
        "property": "minecraft:custom_model_data",
        "index": 0,
        "cases": part_cases,
        "fallback": tinted_model("barelytinkered:item/modular_part"),
    }})

    for a in augments:
        item_id = f"augment_{a}"
        write_json(ASSETS / "models" / "item" / f"{item_id}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"barelytinkered:item/augment/{a}"}})
        write_json(ASSETS / "items" / f"{item_id}.json", {"model": {"type": "minecraft:model", "model": f"barelytinkered:item/{item_id}"}})

    # Gear item models: the head part's greyscale texture, tinted by the stack's custom_model_data color
    fallback_tex = {
        "modular_pickaxe": "part/pickaxe_head",
        "modular_axe": "part/axe_blade",
        "modular_shovel": "part/shovel_head",
        "modular_hammer": "part/heavy_plate",
        "modular_trinity_tool": "part/pickaxe_head",
        "modular_sword": "part/sword_blade",
        "modular_scimitar": "part/scimitar_blade",
        "modular_cleaver": "part/cleaver_blade",
        "modular_spear": "part/spear_tip",
        "modular_warhammer": "part/warhammer_head",
        "modular_bow": "part/bow_frame_preview",
        "modular_crossbow": "part/crossbow_stock",
        "modular_throwing_knife": "part/throwing_blade",
        "modular_javelin": "part/javelin_head",
        "modular_arrow": "part/arrow_shaft",
        "modular_bolt": "part/bolt_shaft",
        "modular_helmet": "part/helmet_core",
        "modular_chestplate": "part/chest_core",
        "modular_leggings": "part/leggings_core",
        "modular_boots": "part/boots_core",
    }
    for g in gear_items:
        if g == "modular_bow":
            continue  # only 1.21.1 uses a base model for the bow, and has its own
        parent = "minecraft:item/handheld" if ("pickaxe" in g or "trinity" in g or "axe" in g or "shovel" in g or "hammer" in g or "sword" in g or "scimitar" in g or "cleaver" in g or "spear" in g or "javelin" in g) else "minecraft:item/generated"
        write_json(ASSETS / "models" / "item" / f"{g}.json", {"parent": parent, "textures": {"layer0": f"barelytinkered:item/{fallback_tex[g]}"}})
        write_json(ASSETS / "items" / f"{g}.json", {"model": tinted_model(f"barelytinkered:item/{g}")})

    # Tags (c:ingots/*, mineable/pickaxe & axe)
    for alloy in ("bronze", "steel", "brass", "electrum", "damascus_steel", "nethersteel"):
        write_json(COMMON_RES / "data" / "c" / "tags" / "item" / "ingots" / f"{alloy}.json", {
            "replace": False,
            "values": [f"barelytinkered:{alloy}_ingot"],
        })
    # The Trinity Tool is a pickaxe, an axe and a shovel: other mods and 26.3's campfire look for these tags on the held item.
    for tool_tag in ("pickaxes", "axes", "shovels"):
        write_json(COMMON_RES / "data" / "minecraft" / "tags" / "item" / f"{tool_tag}.json", {
            "replace": False,
            "values": ["barelytinkered:modular_trinity_tool"],
        })
    write_json(COMMON_RES / "data" / "minecraft" / "tags" / "block" / "mineable" / "pickaxe.json", {
        "replace": False,
        "values": ["barelytinkered:forging_anvil", "barelytinkered:smeltry", "barelytinkered:assembly_table"],
    })
    write_json(COMMON_RES / "data" / "minecraft" / "tags" / "block" / "mineable" / "axe.json", {
        "replace": False,
        "values": ["barelytinkered:part_bench", "barelytinkered:sewing_machine"],
    })

    # Language file en_us.json
    lang = {
        "itemGroup.barelytinkered.main": "Barely Tinkered",
        "block.barelytinkered.forging_anvil": "Forging Anvil",
        "block.barelytinkered.smeltry": "Smeltry",
        "block.barelytinkered.sewing_machine": "Sewing Machine",
        "block.barelytinkered.part_bench": "Part Bench",
        "block.barelytinkered.assembly_table": "Assembly Table",
        "item.barelytinkered.forging_hammer": "Forging Hammer",
        "item.barelytinkered.thread_spool": "Thread Spool",
        "item.barelytinkered.beeswax_resin": "Beeswax Resin",
        "item.barelytinkered.guide_book": "Tinker's Guide",
        "item.barelytinkered.extraction_catalyst": "Resonance Extraction Catalyst",
        "item.barelytinkered.modular_part": "Modular Part",
        "item.barelytinkered.bronze_ingot": "Bronze Ingot",
        "item.barelytinkered.steel_ingot": "Steel Ingot",
        "item.barelytinkered.brass_ingot": "Brass Ingot",
        "item.barelytinkered.electrum_ingot": "Electrum Ingot",
        "item.barelytinkered.damascus_steel_ingot": "Damascus Steel Ingot",
        "item.barelytinkered.nethersteel_ingot": "Nethersteel Ingot",
        "viewer.barelytinkered.forging_anvil": "Forging Anvil",
        "viewer.barelytinkered.sewing_machine": "Sewing Machine",
        "viewer.barelytinkered.part_bench": "Part Bench",
        "viewer.barelytinkered.assembly_table": "Assembly Table",
        "viewer.barelytinkered.alloying": "Alloying",
        "viewer.barelytinkered.augments": "Augments",
        "viewer.barelytinkered.augment_note": "Max %s, %s slot each",
    }
    for g in gear_items:
        label = g.replace("modular_", "").replace("_", " ").title()
        lang[f"item.barelytinkered.{g}"] = label
    for a in augments:
        lang[f"item.barelytinkered.augment_{a}"] = "Augment: " + a.replace("_", " ").title()
        lang[f"augment.barelytinkered.{a}"] = a.replace("_", " ").title()
    write_json(ASSETS / "lang" / "en_us.json", lang)


def generate_versioned_recipes(augments: list[str]):
    # Crafting recipes for the 4 stations, tools, extraction catalyst, manual, and all 12 augments
    augment_recipes = {
        "silken_mesh": ["minecraft:string", "minecraft:phantom_membrane", "minecraft:gold_ingot"],
        "prospector_lens": ["minecraft:spyglass", "minecraft:amethyst_shard", "minecraft:gold_ingot"],
        "thermal_core": ["minecraft:blaze_powder", "minecraft:magma_cream", "minecraft:copper_ingot"],
        "blasting_charge": ["minecraft:tnt", "minecraft:copper_ingot", "minecraft:redstone"],
        "vein_resonator": ["minecraft:emerald", "minecraft:redstone", "minecraft:amethyst_shard"],
        "telescopic_shaft": ["minecraft:copper_ingot", "minecraft:piston", "minecraft:iron_ingot"],
        "serrated_edge": ["minecraft:flint", "minecraft:iron_ingot", "minecraft:quartz"],
        "siphoning_fang": ["minecraft:spider_eye", "minecraft:ghast_tear", "minecraft:gold_ingot"],
        "kinetic_capacitor": ["minecraft:redstone_block", "minecraft:copper_ingot", "minecraft:feather"],
        "soul_snare": ["minecraft:soul_sand", "minecraft:ender_pearl", "minecraft:amethyst_shard"],
        "night_optics": ["minecraft:golden_carrot", "minecraft:glow_ink_sac", "minecraft:glass_pane"],
        "magnet_coil": ["minecraft:iron_ingot", "minecraft:copper_ingot", "minecraft:redstone"],
        "nourishing_weave": ["minecraft:golden_carrot", "minecraft:string", "minecraft:honey_bottle"],
        "hunger_ward": ["minecraft:bread", "minecraft:gold_nugget", "minecraft:string"],
        "aquatic_lung": ["minecraft:pufferfish", "minecraft:glass_bottle", "minecraft:copper_ingot"],
        "hollow_lattice": ["minecraft:diamond", "minecraft:echo_shard", "minecraft:ender_eye"],
        "haste_core": ["minecraft:redstone_block", "minecraft:gold_ingot", "minecraft:sugar"],
        "ember_ward": ["minecraft:magma_cream", "minecraft:iron_ingot", "minecraft:string"],
        "swift_stride": ["minecraft:sugar", "minecraft:feather", "minecraft:redstone"],
        "spring_heel": ["minecraft:slime_ball", "minecraft:feather", "minecraft:iron_ingot"],
    }

    for ver in ("1.21.1", "26.1.2", "26.2", "26.3"):
        is_121 = ver == "1.21.1"
        rec_dir = ROOT / f"version-{ver}" / "src" / "main" / "resources" / "data" / "barelytinkered" / "recipe"
        rec_dir.mkdir(parents=True, exist_ok=True)

        def ing(val: str):
            if is_121:
                return {"tag": val[1:]} if val.startswith("#") else {"item": val}
            return val

        def res(item_id: str, count: int = 1):
            return {"id": item_id, "count": count}

        # Shaped recipes
        shaped = {
            "part_bench": (["PPP", "PBP", "S S"], {"P": "#minecraft:planks", "B": "minecraft:crafting_table", "S": "minecraft:stick"}, "barelytinkered:part_bench", 1),
            "forging_anvil": (["III", " S ", "CCC"], {"I": "minecraft:iron_ingot", "S": "minecraft:smooth_stone", "C": "minecraft:cobblestone"}, "barelytinkered:forging_anvil", 1),
            "sewing_machine": ([" I ", "PWP", "S S"], {"I": "minecraft:iron_ingot", "P": "#minecraft:planks", "W": "#minecraft:wool", "S": "minecraft:stick"}, "barelytinkered:sewing_machine", 1),
            "assembly_table": (["III", "PBP", "P P"], {"I": "minecraft:iron_ingot", "P": "#minecraft:planks", "B": "minecraft:smithing_table"}, "barelytinkered:assembly_table", 1),
            "smeltry": (["BBB", "BFB", "III"], {"B": "minecraft:stone_bricks", "F": "minecraft:furnace", "I": "minecraft:iron_ingot"}, "barelytinkered:smeltry", 1),
            "forging_hammer": (["III", "ISI", " S "], {"I": "minecraft:iron_ingot", "S": "minecraft:stick"}, "barelytinkered:forging_hammer", 1),
            "thread_spool": ([" S ", "SWS", " S "], {"S": "minecraft:string", "W": "minecraft:stick"}, "barelytinkered:thread_spool", 2),
            "extraction_catalyst": ([" A ", "AEA", " A "], {"A": "minecraft:amethyst_shard", "E": "minecraft:ender_pearl"}, "barelytinkered:extraction_catalyst", 2),
        }
        for name, (pattern, key_map, out_id, cnt) in shaped.items():
            write_json(rec_dir / f"{name}.json", {
                "type": "minecraft:crafting_shaped",
                "pattern": pattern,
                "key": {k: ing(v) for k, v in key_map.items()},
                "result": res(out_id, cnt),
            })

        # Shapeless recipes
        write_json(rec_dir / "guide_book.json", {
            "type": "minecraft:crafting_shapeless",
            "ingredients": [ing("minecraft:book"), ing("minecraft:iron_ingot")],
            "result": res("barelytinkered:guide_book", 1),
        })
        write_json(rec_dir / "beeswax_resin.json", {
            "type": "minecraft:crafting_shapeless",
            "ingredients": [ing("minecraft:honeycomb"), ing("minecraft:slime_ball")],
            "result": res("barelytinkered:beeswax_resin", 4),
        })
        # Eternal Core: expensive on purpose, and it is needed five times (nether stars, diamond blocks, a netherite block and a heart of the sea each time)
        write_json(rec_dir / "augment_eternal_core.json", {
            "type": "minecraft:crafting_shaped",
            "pattern": ["SDS", "DND", "DHD"],
            "key": {"S": ing("minecraft:nether_star"), "D": ing("minecraft:diamond_block"), "N": ing("minecraft:netherite_block"), "H": ing("minecraft:heart_of_the_sea")},
            "result": res("barelytinkered:augment_eternal_core", 1),
        })
        # Flight Core: deliberately brutal (elytra, two nether stars, a beacon, a totem, a heart of the sea, a netherite block, an end crystal)
        write_json(rec_dir / "augment_flight_core.json", {
            "type": "minecraft:crafting_shaped",
            "pattern": ["SNS", "TEH", "BCB"],
            "key": {"S": ing("minecraft:nether_star"), "N": ing("minecraft:netherite_block"), "T": ing("minecraft:totem_of_undying"),
                    "E": ing("minecraft:elytra"), "H": ing("minecraft:heart_of_the_sea"), "B": ing("minecraft:beacon"), "C": ing("minecraft:end_crystal")},
            "result": res("barelytinkered:augment_flight_core", 1),
        })
        for aug, ings in augment_recipes.items():
            write_json(rec_dir / f"augment_{aug}.json", {
                "type": "minecraft:crafting_shapeless",
                "ingredients": [ing(x) for x in ings],
                "result": res(f"barelytinkered:augment_{aug}", 1),
            })


def main():
    mats = generate_materials()
    parts = generate_parts()
    augs = generate_augments()
    alloys = generate_alloys()
    write_json(DATA_BT / "manifest.json", {
        "materials": mats,
        "parts": parts,
        "augments": augs,
        "alloy_recipes": alloys,
    })
    generate_mc_resources(augs, alloys)
    generate_versioned_recipes(augs)
    import build_part_sprites  # shared part sprites, their layers and the stacked gear item definitions overwrite the single-icon defaults above
    build_part_sprites.write_all()
    import build_gear_art  # tool, weapon and ammo layers (Tinkers' Construct plus our own) overwrite the single-icon defaults
    build_gear_art.write_all()
    # The armor augment icons are generated art (Pixellab) kept as files; nothing rewrites them here.
    import build_misc_items  # ingots (tinted vanilla ingot) and the forging hammer
    build_misc_items.write_all()
    import station_cubes  # the four station blocks: plain cubes with drawn 16x16 textures
    station_cubes.main()
    print(f"Generated {len(mats)} materials, {len(parts)} parts, {len(augs)} augments, {len(alloys)} alloy recipes, assets, and versioned recipes.")


if __name__ == "__main__":
    main()
