#!/usr/bin/env python3
"""
Nâng cấp 14 sprite Cổ Trùng Tứ–Ngũ Chuyển (32x32 pixel-art đa tầng ánh sáng + hào quang),
sinh skin riêng cho Thương Nhân Cổ Sư (64x64 VillagerModel UV áo choàng Ngọc Bích - Viền Vàng),
và bổ sung các khóa ngôn ngữ mới cho v0.5.0-alpha.
"""
import json
import math
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "guzhenren"


def clamp(v):
    return max(0, min(255, int(round(v))))


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3))


def shade(c, f):
    return tuple(clamp(x * f) for x in c)


def render_shaded_sprite(out_path: Path, mask_fn, base_col, dark_col, hi_col, rim_col, accent_fn=None):
    """Sinh sprite 32x32 có đổ bóng hướng sáng trên-trái, viền tối 1px và hào quang tinh tế."""
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = img.load()
    grid = [[mask_fn(x, y) for x in range(32)] for y in range(32)]

    # Lớp hào quang nhẹ cách viền 1-2px
    for y in range(1, 31):
        for x in range(1, 31):
            if grid[y][x] > 0:
                continue
            near1 = any(grid[y + dy][x + dx] > 0 for dx, dy in [(-1,0),(1,0),(0,-1),(0,1)])
            near2 = any(0 <= y+dy < 32 and 0 <= x+dx < 32 and grid[y + dy][x + dx] > 0
                        for dx, dy in [(-2,0),(2,0),(0,-2),(0,2),(-1,-1),(1,-1),(-1,1),(1,1)])
            if near1:
                px[x, y] = (18, 12, 10, 255)  # viền đen pixel-art chuẩn
            elif near2:
                px[x, y] = (*rim_col, 65)      # hào quang mảnh quanh cổ

    # Tô khối có chiếu sáng 3D (nguồn sáng góc trên-trái)
    for y in range(32):
        for x in range(32):
            v = grid[y][x]
            if v <= 0:
                continue
            nx = (x - 13.0) / 11.0
            ny = (y - 12.0) / 11.0
            light = max(0.0, min(1.0, 0.58 - 0.35 * nx - 0.42 * ny))
            if v == 2:
                c = mix(base_col, hi_col, 0.55 + 0.45 * light)
            elif v == 3:
                c = hi_col
            else:
                if light > 0.65:
                    c = mix(base_col, hi_col, (light - 0.65) / 0.35)
                else:
                    c = mix(dark_col, base_col, light / 0.65)
            # Lượng tử hóa nhẹ để giữ cảm giác pixel-art sắc nét
            c = tuple((ch // 12) * 12 for ch in c)
            px[x, y] = (*c, 255)

    if accent_fn:
        accent_fn(px)

    out_path.parent.mkdir(parents=True, exist_ok=True)
    img.save(out_path)


def make_relic_mask(x, y):
    dx, dy = x - 15.5, y - 15.5
    r = math.hypot(dx, dy)
    if r <= 8.8:
        if math.hypot(x - 12.5, y - 12.0) <= 2.4:
            return 3
        return 1
    # 4 cánh hoa sen vàng ôm lấy viên Xá Lợi
    if r <= 12.2 and (abs(dx) <= 2.4 or abs(dy) <= 2.4):
        return 2
    return 0


def make_beetle_mask(x, y):
    dx, dy = x - 15.5, y - 17.0
    # thân giáp bầu dục
    if (dx / 7.5) ** 2 + (dy / 9.2) ** 2 <= 1.0:
        if abs(dx) < 0.8 and dy > -4:
            return 2  # rãnh cánh
        if abs(abs(dx) - 3.0) < 1.3 and -2 < dy < 4:
            return 3  # vân sáng trên giáp
        return 1
    # 2 càng sừng lực đạo
    if 3 <= y <= 10 and (abs(abs(dx) - (6.0 - (10 - y) * 0.45)) <= 1.3):
        return 2
    # 6 chân bọ đối xứng
    for ly in (13, 18, 23):
        if abs(y - ly) <= 0.8 and 7.2 <= abs(dx) <= 11.2:
            return 2
    return 0


def make_crescent_mask(x, y):
    r1 = math.hypot(x - 14.0, y - 16.0)
    r2 = math.hypot(x - 19.5, y - 15.0)
    if r1 <= 11.2 and r2 >= 8.2:
        return 2 if r1 > 9.3 else 1
    # ngôi sao tinh quang ở khuyết trăng
    if abs(x - 21) + abs(y - 15) <= 2:
        return 3
    return 0


def make_lotus_mask(x, y):
    dx, dy = x - 15.5, y - 17.0
    # 5 cánh sen
    centers = [(0, -5, 4.5, 6.5), (-5.5, -1, 4.8, 5.2), (5.5, -1, 4.8, 5.2), (-7.5, 4, 4.5, 3.8), (7.5, 4, 4.5, 3.8)]
    for cx, cy, rx, ry in centers:
        if ((dx - cx) / rx) ** 2 + ((dy - cy) / ry) ** 2 <= 1.0:
            return 2 if cx == 0 and dy < -5 else 1
    if math.hypot(dx, dy - 1) <= 3.2:
        return 3
    return 0


def make_bell_mask(x, y):
    dx = abs(x - 15.5)
    if 3 <= y <= 6 and dx <= 2.3:
        return 2  # quai chuông
    if 7 <= y <= 23:
        half_w = 3.5 + (y - 7) * 0.48
        if dx <= half_w:
            if y in (12, 18) or dx > half_w - 1.5:
                return 2
            return 1
    if 23 <= y <= 25 and dx <= 11.5:
        return 2
    if 25 <= y <= 28 and dx <= 2.2:
        return 3  # quả lắc chuông
    return 0


def make_star_mask(x, y):
    dx, dy = x - 15.5, y - 15.5
    ang = math.atan2(dy, dx)
    r = math.hypot(dx, dy)
    # Ngôi sao 8 cánh sắc bén
    arm = 5.2 + 7.2 * (abs(math.cos(ang * 2.0)) ** 2.2)
    if r <= arm:
        if r <= 3.5:
            return 3
        return 2 if r > arm - 2.0 else 1
    return 0


def make_skull_mask(x, y):
    dx, dy = x - 15.5, y - 14.0
    if (dx / 8.5) ** 2 + (dy / 7.8) ** 2 <= 1.0:
        # hốc mắt sâu
        if math.hypot(abs(dx) - 3.3, dy - 0.5) <= 2.1:
            return 0
        return 1
    if 20 <= y <= 26 and abs(dx) <= 5.2:
        if int(x) in (13, 16, 18) and y >= 22:
            return 0
        return 2
    # vương miện huyết tinh trên đỉnh
    if 2 <= y <= 7 and abs(dx) <= (7 - y) * 0.7 + 1.2:
        return 3
    return 0


def make_dragon_wings_mask(x, y):
    dx, dy = x - 15.5, y - 16.0
    # thân rồng giữa
    if (dx / 3.4) ** 2 + (dy / 9.5) ** 2 <= 1.0:
        return 2 if dy < -2 else 1
    # cánh lửa vươn 2 bên
    adx = abs(dx)
    if 3.0 <= adx <= 13.0:
        top = -8.5 + (adx - 3.0) * 0.35
        bot = 5.5 - (adx - 3.0) * 0.45 + math.sin(adx * 0.9) * 2.0
        if top <= dy <= bot:
            return 3 if dy < top + 2.2 else 1
    return 0


def upgrade_sprites():
    specs = [
        ("white_silver_relic_gu", make_relic_mask, (215, 228, 244), (110, 132, 162), (255, 255, 255), (180, 220, 255)),
        ("yellow_gold_relic_gu", make_relic_mask, (245, 198, 52), (148, 92, 16), (255, 250, 188), (255, 215, 80)),
        ("purple_crystal_relic_gu", make_relic_mask, (186, 86, 248), (88, 24, 148), (246, 214, 255), (210, 120, 255)),

        ("bitter_strength_gu", make_beetle_mask, (176, 98, 42), (78, 36, 16), (248, 192, 96), (225, 140, 60)),
        ("self_reliance_gu", make_lotus_mask, (216, 174, 68), (116, 74, 24), (146, 252, 196), (110, 230, 168)),
        ("pulling_mountain_gu", make_beetle_mask, (132, 104, 78), (58, 42, 32), (252, 212, 118), (240, 190, 88)),

        ("blood_qi_gu", make_relic_mask, (214, 28, 46), (92, 10, 18), (255, 148, 156), (235, 45, 65)),
        ("blood_moon_gu", make_crescent_mask, (226, 36, 62), (98, 12, 32), (255, 198, 194), (240, 55, 80)),
        ("blood_sea_ancestral_gu", make_skull_mask, (194, 22, 42), (76, 6, 18), (255, 112, 122), (235, 30, 55)),

        ("crimson_moon_gu", make_crescent_mask, (252, 86, 68), (154, 24, 34), (255, 230, 168), (255, 120, 85)),
        ("golden_bell_shield_gu", make_bell_mask, (242, 194, 58), (132, 84, 20), (255, 248, 184), (255, 220, 95)),
        ("fixed_immortal_star_gu", make_star_mask, (96, 192, 255), (34, 64, 158), (245, 252, 255), (140, 225, 255)),
        ("dragon_fire_gu", make_dragon_wings_mask, (252, 110, 24), (158, 28, 10), (255, 240, 120), (255, 145, 40)),
        ("blizzard_core_gu", make_star_mask, (112, 222, 255), (32, 106, 168), (240, 254, 255), (150, 240, 255)),
    ]
    out_dir = ASSETS / "textures" / "item"
    for name, fn, bc, dc, hc, rc in specs:
        accent = None
        if name == "blood_sea_ancestral_gu":
            def accent(px):
                px[12, 14] = (255, 235, 120, 255)
                px[19, 14] = (255, 235, 120, 255)
        render_shaded_sprite(out_dir / f"{name}.png", fn, bc, dc, hc, rc, accent)
    print(f"Upgraded {len(specs)} shaded 32x32 Gu sprites.")


def generate_caravan_merchant_skin():
    """Sinh texture 64x64 chuẩn VillagerModel: áo choàng Cổ Sư Huyền Ngọc, viền đồng mạ vàng, mũ cổ phong."""
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    px = img.load()

    def fill(x0, y0, w, h, col):
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                if 0 <= x < 64 and 0 <= y < 64:
                    px[x, y] = (*col, 255)

    SKIN = (224, 186, 154)
    SKIN_DK = (196, 156, 124)
    HAIR = (28, 26, 30)
    JADE_DK = (15, 46, 40)
    JADE = (24, 72, 62)
    JADE_LT = (44, 118, 98)
    GOLD = (224, 182, 74)
    BRONZE = (132, 96, 42)
    GEM = (88, 222, 182)
    BOOT = (38, 28, 22)

    # Head UV (0,0) size 8x10x8 -> occupies x:0..32, y:0..18
    fill(0, 0, 32, 18, SKIN)
    fill(8, 0, 8, 8, HAIR)     # top hair
    fill(0, 8, 8, 10, HAIR)    # side hair
    fill(16, 8, 16, 10, HAIR)  # side & back hair
    # Face front at (8,8) 8x10
    fill(8, 8, 8, 2, HAIR)     # hairline
    fill(9, 11, 2, 1, (30, 36, 44))  # left eye
    fill(13, 11, 2, 1, (30, 36, 44)) # right eye
    fill(10, 15, 4, 2, HAIR)   # goatee beard
    # Nose UV (24,0)
    fill(24, 0, 8, 6, SKIN_DK)

    # Headwear / Mũ Cổ Sư (x:32..64, y:0..18) + Brim (x:30..62, y:47..63)
    fill(32, 0, 32, 18, JADE_DK)
    fill(32, 14, 32, 2, GOLD)  # vành vàng quanh mũ
    fill(43, 12, 2, 2, GEM)    # viên ngọc bích giữa trán

    # Body UV (16,20) size 8x12x6
    fill(16, 20, 28, 18, JADE)
    # Robe overlay / Áo choàng dài (0,38) size 8x18x6 -> x:0..28, y:38..62
    fill(0, 38, 28, 24, JADE_DK)
    for y in range(44, 62):
        px[9, y] = (*GOLD, 255)
        px[10, y] = (*GOLD, 255)
        px[6, y] = (*JADE_LT, 255)
        px[13, y] = (*JADE_LT, 255)
    # Đai lưng vàng + ngọc Nguyên Thạch
    fill(0, 51, 28, 2, BRONZE)
    fill(8, 50, 4, 3, GOLD)
    fill(9, 51, 2, 1, GEM)
    # Viền gấu áo vàng
    fill(0, 60, 28, 2, GOLD)

    # Arms UV (44,22) & (40,38)
    fill(40, 22, 24, 16, JADE)
    fill(40, 34, 24, 2, GOLD)
    fill(40, 38, 20, 12, JADE_LT)

    # Legs UV (0,22)
    fill(0, 22, 16, 16, BOOT)
    fill(0, 26, 16, 6, JADE_DK)

    out = ASSETS / "textures" / "entity" / "caravan_merchant.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    img.save(out)
    print(f"Created custom Caravan Merchant texture: {out}")


def update_lang_keys():
    vi_new = {
        "message.guzhenren.primeval_stone_assisted": "Đã tự động rút thêm %s Nguyên Thạch hỗ trợ Chân Nguyên luyện cổ!",
        "tooltip.guzhenren.star_anchor_hint": "Shift + Kích hoạt: Khắc Ấn Ký tọa độ • Kích hoạt: Thuấn di trở về",
        "tooltip.guzhenren.curios_passive_hint": "Đeo vào ô Curios (Charm/Belt) khi đã Luyện Hóa 100% để kích hoạt nội tại",
        "jade.guzhenren.beast_king_parasite": "Cổ Ký Sinh: %s (Chắc chắn rơi khi hạ gục)",
    }
    en_new = {
        "message.guzhenren.primeval_stone_assisted": "Automatically drew %s Primeval Stone(s) to assist essence refinement!",
        "tooltip.guzhenren.star_anchor_hint": "Sneak + Use: Set Star Anchor • Use: Teleport back to anchor",
        "tooltip.guzhenren.curios_passive_hint": "Equip in Curios (Charm/Belt) at 100% refinement for passive bonus",
        "jade.guzhenren.beast_king_parasite": "Parasitic Gu: %s (Guaranteed drop on defeat)",
    }
    for fname, adds in [("vi_vn.json", vi_new), ("en_us.json", en_new)]:
        p = ASSETS / "lang" / fname
        d = json.loads(p.read_text(encoding="utf-8"))
        d.update(adds)
        p.write_text(json.dumps(d, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print("Updated vi_vn.json and en_us.json.")


if __name__ == "__main__":
    upgrade_sprites()
    generate_caravan_merchant_skin()
    update_lang_keys()
