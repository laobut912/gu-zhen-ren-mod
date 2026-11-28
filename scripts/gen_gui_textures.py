#!/usr/bin/env python3
"""
Sinh texture GUI pixel-art (Ngọc Bích & Thanh Đồng) với KÍCH THƯỚC CHÍNH XÁC 1:1 như khi vẽ trên màn hình.

Quy tắc vàng: mọi texture được blit với width/height == kích thước file PNG, nên không bao giờ
bị cắt (crop) hay co giãn lệch pixel. Hình học (tâm, viền, vùng an toàn) được ghi rõ ở đây và
được dùng y hệt trong Java.

Chạy:  python3 scripts/gen_gui_textures.py
"""
import math
import os
import random

from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources",
                   "assets", "guzhenren", "textures", "gui")

# ---- Bảng màu ----
OUTLINE = (20, 12, 6)
BRONZE_DK = (70, 50, 22)
BRONZE = (122, 90, 40)
BRONZE_LT = (184, 144, 62)
GOLD = (240, 208, 112)
JADE_DEEP = (11, 28, 25)
JADE = (20, 52, 46)
JADE_LT = (42, 106, 90)
JADE_GEM = (72, 201, 160)


def clamp(v):
    return max(0, min(255, int(round(v))))


def shade(c, f):
    return tuple(clamp(x * f) for x in c)


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3))


def rgba(c, a=255):
    return (c[0], c[1], c[2], a)


# ----------------------------------------------------------------------------------
# 1. Bảng Ngọc Thạch nền màn hình [K]  — 320 x 228, viền 7px, vùng nội dung an toàn x,y >= 10
# ----------------------------------------------------------------------------------
def value_noise(w, h, cell, seed):
    rnd = random.Random(seed)
    gw, gh = w // cell + 2, h // cell + 2
    grid = [[rnd.random() for _ in range(gw)] for _ in range(gh)]

    def smooth(t):
        return t * t * (3 - 2 * t)

    out = [[0.0] * w for _ in range(h)]
    for y in range(h):
        gy, fy = divmod(y / cell, 1)
        gy = int(gy)
        sy = smooth(fy)
        for x in range(w):
            gx, fx = divmod(x / cell, 1)
            gx = int(gx)
            sx = smooth(fx)
            a = grid[gy][gx] + (grid[gy][gx + 1] - grid[gy][gx]) * sx
            b = grid[gy + 1][gx] + (grid[gy + 1][gx + 1] - grid[gy + 1][gx]) * sx
            out[y][x] = a + (b - a) * sy
    return out


def draw_cloud(px, ox, oy, w, h, color, alpha_mix):
    """Hoa văn Tường Vân (mây xoắn) dạng pixel, rất mờ để không làm rối chữ."""
    pattern = [
        "..####......",
        ".#....#.....",
        "#..##..#....",
        "#.#..#.#.##.",
        "#..#.#.##..#",
        ".#...#....#.",
        "..###.####..",
    ]
    for j, row in enumerate(pattern):
        for i, ch in enumerate(row):
            if ch == "#":
                x, y = ox + i, oy + j
                if 0 <= x < w and 0 <= y < h:
                    r, g, b, a = px[x, y]
                    c = mix((r, g, b), color, alpha_mix)
                    px[x, y] = rgba(c)


def gen_tablet(w=320, h=228, name="aperture_tablet.png", seed=7):
    img = Image.new("RGBA", (w, h))
    px = img.load()
    n1 = value_noise(w, h, 24, seed)
    n2 = value_noise(w, h, 7, seed + 1)
    rnd = random.Random(seed + 2)

    for y in range(h):
        for x in range(w):
            d = min(x, y, w - 1 - x, h - 1 - y)  # khoảng cách tới mép
            if d == 0 or d == 6:
                c = OUTLINE
            elif d == 1:
                c = GOLD if (x == 1 or y == 1) and not (x == w - 2 or y == h - 2) else BRONZE_DK
            elif d == 5:
                c = BRONZE_DK if (x == 5 or y == 5) and not (x == w - 6 or y == h - 6) else BRONZE_LT
            elif 2 <= d <= 4:
                base = BRONZE
                # Hồi văn: chuỗi đinh tán vàng chạy dọc giữa viền
                along = x if (y < 7 or y >= h - 7) else y
                if d == 3 and along % 6 == 0:
                    c = GOLD
                elif d == 3 and along % 6 in (1, 5):
                    c = BRONZE_LT
                else:
                    c = shade(base, 0.9 + 0.2 * n2[y][x] + (0.06 if d == 2 else -0.04 if d == 4 else 0))
            else:
                # Lòng bảng ngọc: sắc độ trầm + vân ngọc mịn
                t = 0.25 + 0.5 * n1[y][x] + 0.15 * (n2[y][x] - 0.5)
                c = mix(JADE_DEEP, JADE, t)
                # Hắt sáng nhẹ phía trên, tối dần xuống dưới
                c = shade(c, 1.06 - 0.14 * (y / h))
                if rnd.random() < 0.012:
                    c = mix(c, JADE_LT, 0.35)
                # Bóng trong viền (inner shadow) 2px
                if d == 7:
                    c = shade(c, 0.6)
                elif d == 8:
                    c = shade(c, 0.8)
            px[x, y] = rgba(c)

    # Tường Vân rất mờ ở các vùng trống
    for (cx, cy) in [(18, 200), (290, 200), (150, 205), (24, 118), (284, 104), (200, 112)]:
        draw_cloud(px, cx, cy, w, h, JADE_LT, 0.22)

    # Khóa góc vàng (chỉ nằm trong viền 0..9 => không bao giờ đè nội dung đặt ở >= 10)
    clasp = [
        "GGGGGGGGG.",
        "GLLLLLLLO.",
        "GLOOOOOLO.",
        "GLO....LO.",
        "GLO....LO.",
        "GLO....LO.",
        "GLLLLLLLO.",
        "GOOOOOOOGG",
        "........GG",
        "..........",
    ]
    cmap = {"G": GOLD, "L": BRONZE_LT, "O": OUTLINE}
    for j, row in enumerate(clasp):
        for i, ch in enumerate(row):
            if ch in cmap and ch != ".":
                c = cmap[ch]
                for (x, y) in [(i, j), (w - 1 - i, j), (i, h - 1 - j), (w - 1 - i, h - 1 - j)]:
                    if not (ch == "." ):
                        # chỉ ghi đè trong vùng ô vuông khóa (bên trong bỏ trống giữ nền viền)
                        px[x, y] = rgba(c)
    # Viên ngọc bích khảm giữa khóa góc
    for (gx, gy) in [(4, 4), (w - 5, 4), (4, h - 5), (w - 5, h - 5)]:
        for dx in (-1, 0):
            for dy in (-1, 0):
                px[gx + dx + (1 if gx > w // 2 else 0), gy + dy + (1 if gy > h // 2 else 0)] = rgba(JADE_GEM)
        px[gx - 1 + (1 if gx > w // 2 else 0), gy - 1 + (1 if gy > h // 2 else 0)] = rgba((200, 255, 230))

    img.save(os.path.join(OUT, name))


# ----------------------------------------------------------------------------------
# 2. Ô Slot: 18x18 (container, item ở +1,+1), 22x22 (HUD, item ở +3,+3), 24x24 (JEI, item ở +4,+4)
# ----------------------------------------------------------------------------------
def gen_slot(size, name):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    inner0 = (size - 16) // 2  # vị trí item 16x16
    inner1 = inner0 + 16       # exclusive
    for y in range(size):
        for x in range(size):
            if inner0 <= x < inner1 and inner0 <= y < inner1:
                c = JADE_DEEP
                if y == inner0 or x == inner0:
                    c = shade(JADE_DEEP, 0.55)  # bóng lõm
                elif y == inner1 - 1 or x == inner1 - 1:
                    c = mix(JADE_DEEP, JADE, 0.6)
                px[x, y] = rgba(c, 235)
                continue
            d = min(x, y, size - 1 - x, size - 1 - y)
            topleft = (x <= y and x < size // 2) or (y < x and y < size // 2)
            topleft = (x + y) < (size - 1)
            if size == 18:
                # 1 lớp viền lõm kiểu vanilla nhưng màu đồng
                c = shade(BRONZE_DK, 0.7) if topleft else BRONZE_LT
            else:
                if d == 0:
                    c = OUTLINE
                elif d == inner0 - 1:
                    c = OUTLINE if topleft else BRONZE_DK
                else:
                    c = BRONZE_LT if topleft else BRONZE
                    if d == 1 and topleft and (x == 1 or y == 1):
                        c = GOLD if (x + y) % 4 == 0 else BRONZE_LT
            px[x, y] = rgba(c)
    if size > 18:
        # 4 đinh vàng ở góc, bỏ pixel góc ngoài cùng cho mềm mại
        for (x, y) in [(0, 0), (size - 1, 0), (0, size - 1), (size - 1, size - 1)]:
            px[x, y] = (0, 0, 0, 0)
        for (x, y) in [(1, 1), (size - 2, 1), (1, size - 2), (size - 2, size - 2)]:
            px[x, y] = rgba(GOLD)
    img.save(os.path.join(OUT, name))


# ----------------------------------------------------------------------------------
# 3. Medallion Song Long 53x53, tâm pixel (26,26), lỗ trong suốt bán kính < 17.5
#    (orb HUD bán kính 18 vẽ ở tâm => mép orb bị viền đồng che khít)
# ----------------------------------------------------------------------------------
def gen_medallion(size=53, name="hud_medallion.png"):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    c0 = size // 2
    lx, ly = -0.6, -0.8
    for y in range(size):
        for x in range(size):
            dx, dy = x - c0, y - c0
            r = math.hypot(dx, dy)
            if r < 17.5 or r >= 26.5:
                continue
            nx, ny = (dx / r, dy / r) if r > 0 else (0, 0)
            light = nx * lx + ny * ly  # -1..1
            ang = (math.degrees(math.atan2(dy, dx)) + 360) % 360
            if r < 18.5:
                c = OUTLINE
            elif r < 20.5:
                # mép vàng trong, sáng ở dưới-phải (vì là mặt lõm)
                c = shade(GOLD, 0.8 - 0.25 * light)
            elif r < 24.0:
                c = shade(BRONZE, 1.0 + 0.3 * light)
                # vảy rồng: vạch tối mỗi 15 độ
                if int(ang) % 15 in (0, 1):
                    c = shade(BRONZE_DK, 1.0 + 0.2 * light)
            elif r < 25.5:
                c = shade(BRONZE_LT, 1.0 + 0.35 * light)
            else:
                c = OUTLINE
            px[x, y] = rgba(c)
    # 4 viên ngọc bích ở 45/135/225/315 độ + 1 viên vàng ở đỉnh
    for deg, col in [(45, JADE_GEM), (135, JADE_GEM), (225, JADE_GEM), (315, JADE_GEM), (270, GOLD)]:
        gx = c0 + round(math.cos(math.radians(deg)) * 22.2)
        gy = c0 + round(math.sin(math.radians(deg)) * 22.2)
        for ddx in range(-2, 3):
            for ddy in range(-2, 3):
                if abs(ddx) + abs(ddy) <= 2:
                    edge = abs(ddx) + abs(ddy) == 2
                    px[gx + ddx, gy + ddy] = rgba(OUTLINE if edge else col)
        px[gx - 1, gy - 1] = rgba((235, 255, 245))
    img.save(os.path.join(OUT, name))


# ----------------------------------------------------------------------------------
# 4. Mặt cầu thủy tinh phản quang (kích thước 2r+1, tâm pixel r)
# ----------------------------------------------------------------------------------
def gen_orb_glass(radius, name):
    size = radius * 2 + 1
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    c0 = radius
    hx, hy = c0 - 0.32 * radius, c0 - 0.46 * radius
    for y in range(size):
        for x in range(size):
            dx, dy = x - c0, y - c0
            r = math.hypot(dx, dy)
            if r > radius + 0.3:
                continue
            a = 0
            col = (255, 255, 255)
            # viền sáng rìa
            if r > radius - 1.2:
                a = 60
            # bóng tối nửa dưới tạo khối 3D
            if dy > 0 and r > radius * 0.72:
                col, a = (0, 0, 0), int(55 * (r - radius * 0.72) / (radius * 0.28))
            # vệt phản quang trên-trái (ellipse), lượng tử hóa 3 bậc kiểu pixel art
            ex = (x - hx) / (0.46 * radius)
            ey = (y - hy) / (0.24 * radius)
            e = ex * ex + ey * ey
            if e < 1.0:
                col = (255, 255, 255)
                a = 150 if e < 0.25 else (95 if e < 0.6 else 50)
            # đốm phản quang nhỏ dưới-phải
            sx, sy = c0 + 0.5 * radius, c0 + 0.5 * radius
            if math.hypot(x - sx, y - sy) < max(1.0, radius * 0.07):
                col, a = (255, 255, 255), 110
            if a > 0:
                px[x, y] = (col[0], col[1], col[2], clamp(a))
    img.save(os.path.join(OUT, name))


def main():
    os.makedirs(OUT, exist_ok=True)
    gen_tablet()
    gen_slot(18, "hud_slot.png")
    gen_slot(22, "hud_slot_22.png")
    gen_slot(24, "hud_slot_24.png")
    gen_medallion()
    gen_orb_glass(18, "orb_glass_hud.png")
    gen_orb_glass(46, "orb_glass_sphere.png")
    # dọn texture cũ không còn dùng
    for old in ("hud_banner.png", "hud_orb_glass.png"):
        p = os.path.join(OUT, old)
        if os.path.exists(p):
            os.remove(p)
    for f in sorted(os.listdir(OUT)):
        im = Image.open(os.path.join(OUT, f))
        print(f, im.size)


if __name__ == "__main__":
    main()
