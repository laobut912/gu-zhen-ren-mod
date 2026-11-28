#!/usr/bin/env python3
"""
Sinh toàn bộ datapack JSON, blockstate, model, worldgen, texture pixel-art 32x32
và bản dịch vi_vn / en_us cho Giai đoạn 2B (Cổ Tứ–Ngũ Chuyển Đỉnh Phong) & Giai đoạn 3 (Sinh Thái Thế Giới Mở).
"""
import json
import math
import os
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / "guzhenren"
DATA = RES / "data" / "guzhenren"

# ==================== 1. 14 CỔ TRÙNG MỚI (RANK 3 -> RANK 5 PEAK) ====================
NEW_GUS = [
    # (id, rank, path, category, essence, cd, feed, restore, decay, action, mag, consumable, vi, en, palette, shape)
    ("white_silver_relic_gu", "rank_3", "heaven", "cultivation", 10.0, 40, "guzhenren:primeval_stone", 45.0, 12.0, "relic_rank_3", 1.0, True,
     "Bạch Ngân Xá Lợi Cổ (Tam Chuyển)", "White Silver Relic Gu (Rank 3)", ((220,232,245), (140,165,195), (255,255,255)), "orb"),
    ("yellow_gold_relic_gu", "rank_4", "heaven", "cultivation", 12.0, 40, "guzhenren:primeval_stone", 45.0, 12.0, "relic_rank_4", 1.0, True,
     "Hoàng Kim Xá Lợi Cổ (Tứ Chuyển)", "Yellow Gold Relic Gu (Rank 4)", ((255,215,65), (185,125,20), (255,250,190)), "orb"),
    ("purple_crystal_relic_gu", "rank_5", "heaven", "cultivation", 14.0, 40, "guzhenren:primeval_stone", 45.0, 12.0, "relic_rank_5", 1.0, True,
     "Tử Tinh Xá Lợi Cổ (Ngũ Chuyển)", "Purple Crystal Relic Gu (Rank 5)", ((195,95,255), (105,30,165), (245,215,255)), "orb"),

    ("bitter_strength_gu", "rank_4", "strength", "attack", 14.0, 80, "guzhenren:beast_tendon", 40.0, 32.0, "bitter_strength_burst", 20.0, False,
     "Khổ Lực Cổ (Tứ Chuyển)", "Bitter Strength Gu (Rank 4)", ((165,95,45), (85,42,18), (245,185,95)), "beetle"),
    ("self_reliance_gu", "rank_4", "strength", "healing", 13.0, 110, "guzhenren:beast_tendon", 40.0, 28.0, "self_reliance_heal", 18.0, False,
     "Tự Lực Cánh Sinh Cổ (Tứ Chuyển)", "Self-Reliance Gu (Rank 4)", ((220,175,75), (135,90,30), (140,255,185)), "lotus"),
    ("pulling_mountain_gu", "rank_5", "strength", "attack", 18.0, 120, "guzhenren:beast_tendon", 38.0, 38.0, "pulling_mountain_crush", 28.0, False,
     "Bạt Sơn Cổ (Ngũ Chuyển)", "Pulling Mountain Gu (Rank 5)", ((130,100,75), (65,45,35), (255,210,115)), "beetle"),

    ("blood_qi_gu", "rank_4", "blood", "attack", 13.0, 75, "guzhenren:blood_essence", 42.0, 34.0, "blood_qi_nova", 20.0, False,
     "Huyết Khí Cổ (Tứ Chuyển)", "Blood Qi Gu (Rank 4)", ((210,30,45), (105,12,20), (255,140,150)), "orb"),
    ("blood_moon_gu", "rank_4", "blood", "attack", 14.0, 65, "guzhenren:blood_essence", 42.0, 30.0, "blood_moon_crescent", 21.0, False,
     "Huyết Nguyệt Cổ (Tứ Chuyển)", "Blood Moon Gu (Rank 4)", ((225,35,60), (110,15,35), (255,200,190)), "crescent"),
    ("blood_sea_ancestral_gu", "rank_5", "blood", "attack", 18.0, 130, "guzhenren:blood_essence", 38.0, 42.0, "blood_sea_vortex", 28.0, False,
     "Huyết Hải Chân Truyền Cổ (Ngũ Chuyển)", "Blood Sea Ancestral Gu (Rank 5)", ((185,15,35), (75,5,15), (255,95,110)), "skull"),

    ("crimson_moon_gu", "rank_4", "moon", "attack", 14.0, 60, "guzhenren:moon_orchid_petal", 42.0, 30.0, "crimson_moon_fan", 19.0, False,
     "Xích Nguyệt Cổ (Tứ Chuyển)", "Crimson Moon Gu (Rank 4)", ((255,80,75), (165,25,35), (255,220,165)), "crescent"),
    ("golden_bell_shield_gu", "rank_4", "earth", "defense", 14.0, 140, "minecraft:gold_ingot", 45.0, 26.0, "golden_bell_barrier", 18.0, False,
     "Kim Chung Tráo Cổ (Tứ Chuyển)", "Golden Bell Shield Gu (Rank 4)", ((245,198,60), (150,102,22), (255,248,180)), "bell"),
    ("fixed_immortal_star_gu", "rank_5", "space", "movement", 16.0, 160, "minecraft:ender_pearl", 40.0, 32.0, "star_anchor_teleport", 15.0, False,
     "Cố Định Tinh Quang Cổ (Ngũ Chuyển)", "Fixed Starlight Gu (Rank 5)", ((110,200,255), (40,70,165), (245,250,255)), "star"),
    ("dragon_fire_gu", "rank_4", "fire", "attack", 14.0, 75, "minecraft:blaze_powder", 45.0, 30.0, "dragon_fire_breath", 21.0, False,
     "Long Viêm Cổ (Tứ Chuyển)", "Dragon Fire Gu (Rank 4)", ((255,115,25), (175,35,10), (255,235,110)), "wings"),
    ("blizzard_core_gu", "rank_5", "ice", "attack", 17.0, 120, "minecraft:blue_ice", 42.0, 36.0, "blizzard_cataclysm", 26.0, False,
     "Băng Bạo Cổ (Ngũ Chuyển)", "Blizzard Core Gu (Rank 5)", ((120,225,255), (35,115,175), (235,252,255)), "star"),
]

# ==================== 2. 12 CỔ PHƯƠNG HỢP LUYỆN TỨ - NGŨ CHUYỂN ====================
NEW_RECIPES = [
    ("refine_white_silver_relic", "guzhenren:white_silver_relic_gu", "guzhenren:red_steel_relic_gu",
     ["guzhenren:primeval_stone", "guzhenren:primeval_stone", "minecraft:iron_block"], "rank_3", 48.0, 0.55, 6.0, False),
    ("refine_yellow_gold_relic", "guzhenren:yellow_gold_relic_gu", "guzhenren:white_silver_relic_gu",
     ["guzhenren:primeval_stone", "guzhenren:primeval_stone", "minecraft:gold_block"], "rank_4", 60.0, 0.45, 8.0, True),
    ("refine_purple_crystal_relic", "guzhenren:purple_crystal_relic_gu", "guzhenren:yellow_gold_relic_gu",
     ["guzhenren:primeval_stone", "minecraft:amethyst_block", "minecraft:diamond"], "rank_5", 72.0, 0.38, 10.0, True),

    ("refine_bitter_strength", "guzhenren:bitter_strength_gu", "guzhenren:all_out_effort_gu",
     ["guzhenren:beast_tendon", "guzhenren:beast_tendon", "minecraft:blaze_powder"], "rank_3", 54.0, 0.50, 7.5, False),
    ("refine_self_reliance", "guzhenren:self_reliance_gu", "guzhenren:vitality_leaf_gu",
     ["guzhenren:beast_tendon", "guzhenren:beast_tendon", "minecraft:golden_apple"], "rank_3", 52.0, 0.52, 7.0, False),
    ("refine_pulling_mountain", "guzhenren:pulling_mountain_gu", "guzhenren:bitter_strength_gu",
     ["guzhenren:all_out_effort_gu", "guzhenren:beast_tendon", "minecraft:obsidian"], "rank_4", 68.0, 0.40, 10.0, True),

    ("refine_blood_qi", "guzhenren:blood_qi_gu", "guzhenren:blood_blade_gu",
     ["guzhenren:blood_essence", "guzhenren:blood_essence", "minecraft:redstone_block"], "rank_3", 54.0, 0.50, 7.5, False),
    ("refine_blood_moon", "guzhenren:blood_moon_gu", "guzhenren:golden_moon_gu",
     ["guzhenren:blood_blade_gu", "guzhenren:blood_essence", "guzhenren:moon_orchid_petal"], "rank_3", 56.0, 0.48, 8.0, False),
    ("refine_blood_sea_ancestral", "guzhenren:blood_sea_ancestral_gu", "guzhenren:blood_skull_gu",
     ["guzhenren:blood_qi_gu", "guzhenren:blood_essence", "minecraft:nether_wart"], "rank_4", 70.0, 0.38, 11.0, True),

    ("refine_crimson_moon", "guzhenren:crimson_moon_gu", "guzhenren:golden_moon_gu",
     ["guzhenren:moon_orchid_petal", "guzhenren:moon_orchid_petal", "minecraft:blaze_powder"], "rank_3", 54.0, 0.50, 7.5, False),
    ("refine_golden_bell_shield", "guzhenren:golden_bell_shield_gu", "guzhenren:white_jade_gu",
     ["minecraft:gold_ingot", "minecraft:gold_ingot", "minecraft:bell"], "rank_3", 52.0, 0.52, 7.0, False),
    ("refine_dragon_fire", "guzhenren:dragon_fire_gu", "guzhenren:fire_seed_gu",
     ["minecraft:blaze_powder", "minecraft:blaze_powder", "minecraft:magma_cream"], "rank_3", 54.0, 0.50, 7.5, False),
    ("refine_blizzard_core", "guzhenren:blizzard_core_gu", "guzhenren:frost_breath_gu",
     ["minecraft:blue_ice", "minecraft:blue_ice", "minecraft:diamond"], "rank_4", 66.0, 0.42, 9.5, True),
    ("refine_fixed_immortal_star", "guzhenren:fixed_immortal_star_gu", "guzhenren:flower_cloth_bag_gu",
     ["minecraft:ender_pearl", "minecraft:ender_pearl", "minecraft:amethyst_shard"], "rank_4", 68.0, 0.40, 10.0, True),
]

# ==================== 3. 3 SÁT CHIÊU PHÀM ĐẠO NGŨ CHUYỂN MỚI ====================
NEW_KILLER_MOVES = [
    {
        "id": "guzhenren:mountain_shattering_palm",
        "translation_key": "killermove.guzhenren.mountain_shattering_palm",
        "path": "strength",
        "min_rank": "rank_5",
        "core_gu": "guzhenren:pulling_mountain_gu",
        "support_gus": ["guzhenren:all_out_effort_gu", "guzhenren:bitter_strength_gu"],
        "essence_cost": 46.0,
        "cooldown_ticks": 180,
        "backlash_damage": 10.0,
        "effect_type": "mountain_shattering_palm",
        "base_power": 42.0,
    },
    {
        "id": "guzhenren:crimson_blood_sea_domain",
        "translation_key": "killermove.guzhenren.crimson_blood_sea_domain",
        "path": "blood",
        "min_rank": "rank_5",
        "core_gu": "guzhenren:blood_sea_ancestral_gu",
        "support_gus": ["guzhenren:blood_qi_gu", "guzhenren:blood_moon_gu"],
        "essence_cost": 48.0,
        "cooldown_ticks": 190,
        "backlash_damage": 11.0,
        "effect_type": "crimson_blood_sea_domain",
        "base_power": 44.0,
    },
    {
        "id": "guzhenren:absolute_frost_inferno",
        "translation_key": "killermove.guzhenren.absolute_frost_inferno",
        "path": "ice",
        "min_rank": "rank_5",
        "core_gu": "guzhenren:blizzard_core_gu",
        "support_gus": ["guzhenren:dragon_fire_gu", "guzhenren:golden_bell_shield_gu"],
        "essence_cost": 46.0,
        "cooldown_ticks": 185,
        "backlash_damage": 10.0,
        "effect_type": "absolute_frost_inferno",
        "base_power": 42.0,
    },
]


def draw_gu_sprite(path: Path, palette, shape: str):
    """Vẽ sprite pixel-art 32x32 sắc nét, có viền đen & điểm sáng nổi bật theo từng hình dáng Cổ Trùng."""
    main_c, dark_c, glow_c = palette
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    out = (18, 12, 10, 255)
    mc = (*main_c, 255)
    dc = (*dark_c, 255)
    gc = (*glow_c, 255)

    if shape == "orb":
        d.ellipse((5, 5, 26, 26), fill=dc, outline=out)
        d.ellipse((7, 6, 24, 23), fill=mc)
        d.ellipse((10, 9, 17, 15), fill=gc)
        d.rectangle((14, 2, 17, 5), fill=gc, outline=out)
        d.rectangle((14, 26, 17, 29), fill=dc, outline=out)
    elif shape == "beetle":
        # cánh bọ giáp + càng sừng
        d.polygon([(11, 5), (8, 2), (10, 9)], fill=gc, outline=out)
        d.polygon([(20, 5), (23, 2), (21, 9)], fill=gc, outline=out)
        d.ellipse((7, 8, 24, 27), fill=dc, outline=out)
        d.ellipse((9, 10, 22, 24), fill=mc)
        d.line((15, 11, 15, 25), fill=out, width=2)
        d.ellipse((11, 12, 14, 16), fill=gc)
        d.ellipse((17, 12, 20, 16), fill=gc)
        for y in (13, 18, 23):
            d.line((4, y, 7, y + 1), fill=out, width=2)
            d.line((24, y + 1, 27, y), fill=out, width=2)
    elif shape == "crescent":
        d.pieslice((3, 3, 28, 28), 35, 325, fill=mc, outline=out)
        d.ellipse((11, 7, 27, 24), fill=(0, 0, 0, 0))
        d.arc((5, 5, 26, 26), 115, 245, fill=gc, width=2)
        d.ellipse((8, 12, 12, 16), fill=gc)
    elif shape == "bell":
        d.rectangle((13, 3, 18, 7), fill=gc, outline=out)
        d.polygon([(11, 7), (20, 7), (26, 23), (5, 23)], fill=mc, outline=out)
        d.polygon([(13, 9), (18, 9), (21, 21), (10, 21)], fill=gc)
        d.rectangle((4, 22, 27, 26), fill=dc, outline=out)
        d.ellipse((13, 25, 18, 29), fill=gc, outline=out)
    elif shape == "star":
        pts = []
        for i in range(10):
            ang = -math.pi / 2 + i * math.pi / 5
            r = 13 if i % 2 == 0 else 5.5
            pts.append((16 + math.cos(ang) * r, 16 + math.sin(ang) * r))
        d.polygon(pts, fill=mc, outline=out)
        d.ellipse((12, 12, 19, 19), fill=gc, outline=dc)
    elif shape == "wings":
        d.polygon([(15, 10), (3, 5), (5, 18), (13, 19)], fill=mc, outline=out)
        d.polygon([(16, 10), (28, 5), (26, 18), (18, 19)], fill=mc, outline=out)
        d.polygon([(15, 14), (7, 10), (9, 17)], fill=gc)
        d.polygon([(16, 14), (24, 10), (22, 17)], fill=gc)
        d.ellipse((12, 8, 19, 25), fill=dc, outline=out)
        d.ellipse((14, 11, 17, 17), fill=gc)
    elif shape == "skull":
        d.ellipse((6, 5, 25, 22), fill=mc, outline=out)
        d.rectangle((10, 20, 21, 27), fill=dc, outline=out)
        d.ellipse((9, 11, 14, 16), fill=out)
        d.ellipse((17, 11, 22, 16), fill=out)
        d.point((11, 13), fill=gc)
        d.point((19, 13), fill=gc)
        d.line((13, 22, 13, 26), fill=out)
        d.line((16, 22, 16, 26), fill=out)
        d.line((19, 22, 19, 26), fill=out)
        d.polygon([(12, 5), (16, 1), (20, 5)], fill=gc, outline=out)
    else:  # lotus
        for dx, dy in [(-6, 4), (6, 4), (-9, 0), (9, 0), (0, -5)]:
            d.ellipse((11 + dx, 11 + dy, 20 + dx, 22 + dy), fill=mc, outline=out)
        d.ellipse((11, 12, 20, 22), fill=gc, outline=dc)

    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def draw_stele_texture(path: Path, glowing: bool):
    """Vẽ texture 16x16 cho Bia Truyền Thừa Cổ Sư (đá huyền thiết khắc phù văn vàng hoặc xám khi đã nhận)."""
    img = Image.new("RGBA", (16, 16), (26, 30, 34, 255))
    px = img.load()
    rune = (245, 208, 92, 255) if glowing else (95, 112, 108, 255)
    rune_glow = (120, 235, 195, 255) if glowing else (68, 80, 78, 255)
    border = (140, 102, 42, 255) if glowing else (58, 62, 66, 255)

    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                px[x, y] = (16, 18, 20, 255)
            elif x in (1, 14) or y in (1, 14):
                px[x, y] = border
            elif (x + y) % 3 == 0:
                px[x, y] = (32, 38, 42, 255)

    # Hoa văn phù văn giữa bia
    for y in range(3, 13):
        px[7, y] = rune
        px[8, y] = rune
    for x in range(4, 12):
        px[x, 5] = rune
        px[x, 10] = rune
    for p in [(5, 7), (10, 7), (5, 8), (10, 8), (7, 7), (8, 8)]:
        px[p[0], p[1]] = rune_glow

    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def write_json(path: Path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def main():
    # 1. Gu Worms JSON + item models + 32x32 sprites
    for g in NEW_GUS:
        gid, rank, gpath, cat, ess, cd, feed, restore, decay, action, mag, cons, vi, en, pal, shape = g
        write_json(DATA / "guzhenren" / "gu_worms" / f"{gid}.json", {
            "item": f"guzhenren:{gid}",
            "rank": rank,
            "path": gpath,
            "category": cat,
            "essence_cost": ess,
            "cooldown_ticks": cd,
            "feed_item": feed,
            "feed_restore": restore,
            "hunger_decay_per_day": decay,
            "action_type": action,
            "magnitude": mag,
            "consumable": cons,
        })
        write_json(ASSETS / "models" / "item" / f"{gid}.json", {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"guzhenren:item/{gid}"},
        })
        draw_gu_sprite(ASSETS / "textures" / "item" / f"{gid}.png", pal, shape)

    # 2. Refinement Recipes JSON
    for r in NEW_RECIPES:
        rid, res_gu, prim_gu, secs, min_rank, ess, chance, backlash, unlock = r
        write_json(DATA / "guzhenren" / "refinement_recipes" / f"{rid}.json", {
            "id": f"guzhenren:{rid}",
            "result_gu": res_gu,
            "primary_gu": prim_gu,
            "secondary_ingredients": secs,
            "min_rank": min_rank,
            "essence_cost": ess,
            "base_success_chance": chance,
            "backlash_damage": backlash,
            "requires_unlock": unlock,
        })

    # 3. Killer Moves JSON
    for km in NEW_KILLER_MOVES:
        slug = km["id"].split(":")[1]
        write_json(DATA / "guzhenren" / "killer_moves" / f"{slug}.json", km)

    # 4. Inheritance Stele blockstate, models, textures, loot table & worldgen
    draw_stele_texture(ASSETS / "textures" / "block" / "inheritance_stele.png", True)
    draw_stele_texture(ASSETS / "textures" / "block" / "inheritance_stele_claimed.png", False)
    write_json(ASSETS / "models" / "block" / "inheritance_stele.json", {
        "parent": "minecraft:block/cube_all",
        "textures": {"all": "guzhenren:block/inheritance_stele"},
    })
    write_json(ASSETS / "models" / "block" / "inheritance_stele_claimed.json", {
        "parent": "minecraft:block/cube_all",
        "textures": {"all": "guzhenren:block/inheritance_stele_claimed"},
    })
    write_json(ASSETS / "blockstates" / "inheritance_stele.json", {
        "variants": {
            "claimed=false": {"model": "guzhenren:block/inheritance_stele"},
            "claimed=true": {"model": "guzhenren:block/inheritance_stele_claimed"},
        }
    })
    write_json(ASSETS / "models" / "item" / "inheritance_stele.json", {
        "parent": "guzhenren:block/inheritance_stele",
    })

    # Worldgen: Bia Truyền Thừa sinh hiếm trên bề mặt thế giới Overworld
    write_json(DATA / "worldgen" / "configured_feature" / "inheritance_stele_monument.json", {
        "type": "minecraft:simple_block",
        "config": {
            "to_place": {
                "type": "minecraft:simple_state_provider",
                "state": {
                    "Name": "guzhenren:inheritance_stele",
                    "Properties": {"claimed": "false"},
                },
            }
        },
    })
    write_json(DATA / "worldgen" / "placed_feature" / "inheritance_stele_placed.json", {
        "feature": "guzhenren:inheritance_stele_monument",
        "placement": [
            {"type": "minecraft:rarity_filter", "chance": 96},
            {"type": "minecraft:in_square"},
            {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"},
            {
                "type": "minecraft:block_predicate_filter",
                "predicate": {
                    "type": "minecraft:all_of",
                    "predicates": [
                        {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
                        {"type": "minecraft:solid", "offset": [0, -1, 0]},
                    ],
                },
            },
            {"type": "minecraft:biome"},
        ],
    })
    write_json(DATA / "neoforge" / "biome_modifier" / "add_inheritance_stele.json", {
        "type": "neoforge:add_features",
        "biomes": "#minecraft:is_overworld",
        "features": "guzhenren:inheritance_stele_placed",
        "step": "surface_structures",
    })

    # 5. Cập nhật vi_vn.json & en_us.json (xoá Nhân Tổ Truyện / Patchouli & thêm toàn bộ chuỗi mới)
    vi_add = {
        "block.guzhenren.inheritance_stele": "Bia Truyền Thừa Cổ Sư",
        "item.guzhenren.inheritance_stele": "Bia Truyền Thừa Cổ Sư",
        "entity.guzhenren.wild_gu": "Cổ Trùng Hoang Dã",
        "entity.guzhenren.caravan_merchant": "Thương Nhân Cổ Sư",

        "killermove.guzhenren.mountain_shattering_palm": "Bạt Sơn Khai Thiên Chưởng",
        "killermove.guzhenren.crimson_blood_sea_domain": "Huyết Hải Thao Thiên Trận",
        "killermove.guzhenren.absolute_frost_inferno": "Băng Hỏa Cửu Trọng Thiên",

        "inheritance.guzhenren.blood_sea": "Huyết Hải Chân Truyền",
        "inheritance.guzhenren.ancient_strength": "Thái Cổ Lực Đạo Truyền Thừa",
        "inheritance.guzhenren.moon_clan": "Nguyệt Quang Cổ Tộc Di Bảo",
        "inheritance.guzhenren.frost_flame": "Băng Viêm Song Tuyệt Truyền Thừa",

        "beast_king.guzhenren.hundred": "★ Bách Thú Vương",
        "beast_king.guzhenren.thousand": "★★ Thiên Thú Vương",
        "beast_king.guzhenren.myriad": "★★★ Vạn Thú Vương",

        "message.guzhenren.wild_gu_captured": "Đã thu phục Cổ Hoang Dã: %s! Hãy đưa vào Không Khiếu để Luyện Hóa.",
        "message.guzhenren.wild_gu_escaped": "Cổ Hoang Dã vùng vẫy bay thoát! Hãy tiếp cận và bắt lại.",
        "message.guzhenren.beast_king_slain": "Đã trảm sát %s! Cổ Hoang Dã ký sinh và Nguyên Thạch đã rơi ra!",
        "message.guzhenren.caravan_arrived": "Một vị Thương Nhân Cổ Sư mang theo Nguyên Thạch và Cổ Tài vừa xuất hiện gần đây!",
        "message.guzhenren.inheritance_already_claimed": "Bia Truyền Thừa này đã cạn linh cơ, truyền thừa đã có chủ.",
        "message.guzhenren.inheritance_need_awakened": "Phàm nhân không thể cảm ứng Truyền Thừa — hãy Khai Khiếu trước!",
        "message.guzhenren.inheritance_claimed": "Chấn động! Bạn đã kế thừa [%s], nhận được %s và %s cùng Nguyên Thạch!",
        "message.guzhenren.star_anchor_set": "Cố Định Tinh Quang Cổ đã khắc Ấn Ký Không Gian tại (%s, %s, %s)!",
        "message.guzhenren.star_anchor_wrong_dim": "Ấn Ký Tinh Quang nằm ở chiều không gian khác!",
        "message.guzhenren.star_anchor_warped": "Tinh quang lóe sáng — thuấn di trở về điểm đánh dấu!",

        "jade.guzhenren.stele_ready": "✦ Truyền Thừa Chưa Khai Mở (Chuột phải kế thừa)",
        "jade.guzhenren.stele_claimed": "Truyền Thừa đã được kế thừa",
        "jade.guzhenren.wild_gu_hint": "Dã Sinh: %s (Chuột phải để bắt sống)",
        "jade.guzhenren.caravan_merchant": "Chuột phải giao dịch Cổ Tài & Xá Lợi bằng Nguyên Thạch",
    }
    en_add = {
        "block.guzhenren.inheritance_stele": "Gu Master Inheritance Stele",
        "item.guzhenren.inheritance_stele": "Gu Master Inheritance Stele",
        "entity.guzhenren.wild_gu": "Wild Gu Worm",
        "entity.guzhenren.caravan_merchant": "Gu Master Caravan Merchant",

        "killermove.guzhenren.mountain_shattering_palm": "Mountain-Shattering Heaven Palm",
        "killermove.guzhenren.crimson_blood_sea_domain": "Crimson Blood Sea Domain",
        "killermove.guzhenren.absolute_frost_inferno": "Absolute Frostfire Cataclysm",

        "inheritance.guzhenren.blood_sea": "Blood Sea True Inheritance",
        "inheritance.guzhenren.ancient_strength": "Ancient Strength Path Inheritance",
        "inheritance.guzhenren.moon_clan": "Moon Clan Legacy",
        "inheritance.guzhenren.frost_flame": "Twin Frost-Flame Inheritance",

        "beast_king.guzhenren.hundred": "★ Hundred Beast King",
        "beast_king.guzhenren.thousand": "★★ Thousand Beast King",
        "beast_king.guzhenren.myriad": "★★★ Myriad Beast King",

        "message.guzhenren.wild_gu_captured": "Captured Wild Gu: %s! Place it in your Aperture to refine it.",
        "message.guzhenren.wild_gu_escaped": "The wild Gu darted away! Chase it and try again.",
        "message.guzhenren.beast_king_slain": "Slain %s! Its parasitic Wild Gu and Primeval Stones dropped!",
        "message.guzhenren.caravan_arrived": "A Gu Master Caravan Merchant has arrived nearby!",
        "message.guzhenren.inheritance_already_claimed": "This Inheritance Stele has already been claimed.",
        "message.guzhenren.inheritance_need_awakened": "Only an awakened Gu Master can resonate with this Inheritance!",
        "message.guzhenren.inheritance_claimed": "You inherited [%s], obtaining %s, %s, and Primeval Stones!",
        "message.guzhenren.star_anchor_set": "Fixed Starlight Gu anchored coordinates at (%s, %s, %s)!",
        "message.guzhenren.star_anchor_wrong_dim": "Your Star Anchor is in another dimension!",
        "message.guzhenren.star_anchor_warped": "Starlight flashed — teleported back to your anchor!",

        "jade.guzhenren.stele_ready": "✦ Unclaimed Inheritance (Right-click to inherit)",
        "jade.guzhenren.stele_claimed": "Inheritance already claimed",
        "jade.guzhenren.wild_gu_hint": "Wild Gu: %s (Right-click to capture)",
        "jade.guzhenren.caravan_merchant": "Right-click to trade with Primeval Stones",
    }

    for g in NEW_GUS:
        gid, _, _, _, _, _, _, _, _, _, _, _, vi, en, _, _ = g
        vi_add[f"item.guzhenren.{gid}"] = vi
        en_add[f"item.guzhenren.{gid}"] = en

    for lang_file, additions in [("vi_vn.json", vi_add), ("en_us.json", en_add)]:
        p = ASSETS / "lang" / lang_file
        data = json.loads(p.read_text(encoding="utf-8"))
        # Xoá sạch các key Nhân Tổ Truyện / Patchouli
        for k in list(data.keys()):
            if "ren_zu" in k or "patchouli" in k:
                del data[k]
        data.update(additions)
        write_json(p, data)

    print(f"Generated {len(NEW_GUS)} Gu worms, {len(NEW_RECIPES)} recipes, {len(NEW_KILLER_MOVES)} killer moves, Inheritance Stele & lang updates.")


if __name__ == "__main__":
    main()
