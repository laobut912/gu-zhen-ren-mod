#!/usr/bin/env python3
"""
Trình dựng Model 3D chuẩn Blockbench / GeckoLib 4 (format 1.12.0 + animation 1.8.0)
kèm đóng gói Box-UV tự động không bao giờ chồng chéo và tô texture pixel-art từng mặt!

Sinh 4 bộ model 3D hoàn chỉnh:
  1. lightning_wolf   (Điện Nhãn Lang — sói lôi điện với bờm gai sét & mắt phát sáng)
  2. armored_bear     (Thiết Giáp Hùng — cự hùng Lực Đạo mang giáp vai đồng-đá & móng thép)
  3. blood_bat        (Huyết Sát Bức — ác dơi Huyết Đạo sải cánh 2 khớp gập mở & răng nanh)
  4. beast_phantom    (Thú Lực Hư Ảnh — cự thú hư ảnh thái cổ có hàm gầm, bờm & vuốt vàng)

Đồng thời xuất ảnh chiếu 3D kiểm chứng (/tmp/beasts_3d_preview.png) để soi hình khối trước khi build!
"""
import json
import math
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "guzhenren"


def clamp(v):
    return max(0, min(255, int(round(v))))


def shade(c, f):
    return (clamp(c[0] * f), clamp(c[1] * f), clamp(c[2] * f), c[3] if len(c) == 4 else 255)


class ModelBuilder:
    """Quản lý xương & cube, tự động đóng gói Box-UV chuẩn Bedrock/GeckoLib và tô texture từng mặt."""
    def __init__(self, identifier: str, tex_w: int, tex_h: int, bounds=(3, 3, 1.0)):
        self.identifier = identifier
        self.tex_w = tex_w
        self.tex_h = tex_h
        self.bounds = bounds
        self.bones = []
        self.img = Image.new("RGBA", (tex_w, tex_h), (0, 0, 0, 0))
        self.px = self.img.load()
        self.cur_u = 0
        self.cur_v = 0
        self.row_h = 0
        self.all_cubes_3d = []  # dùng để render ảnh kiểm chứng 3D

    def _alloc_uv(self, w: int, h: int, d: int):
        bw = 2 * (w + d)
        bh = d + h
        if self.cur_u + bw > self.tex_w:
            self.cur_u = 0
            self.cur_v += self.row_h + 1
            self.row_h = 0
        if self.cur_v + bh > self.tex_h:
            raise RuntimeError(f"Texture {self.identifier} overflow ({self.tex_w}x{self.tex_h}) at v={self.cur_v}+bh={bh}")
        u, v = self.cur_u, self.cur_v
        self.cur_u += bw + 1
        self.row_h = max(self.row_h, bh)
        return u, v

    def _paint_face(self, x0, y0, fw, fh, col, noise_seed=0, stripes=None):
        for dy in range(fh):
            for dx in range(fw):
                x, y = x0 + dx, y0 + dy
                if not (0 <= x < self.tex_w and 0 <= y < self.tex_h):
                    continue
                # Tạo vân pixel nhẹ để khối không bị phẳng đơn điệu
                edge = (dx == 0 or dy == 0 or dx == fw - 1 or dy == fh - 1)
                f = 0.90 if edge else (1.04 if ((dx * 7 + dy * 13 + noise_seed) % 5 == 0) else 1.0)
                c = shade(col, f)
                if stripes and stripes(dx, dy, fw, fh):
                    c = stripes(dx, dy, fw, fh)
                self.px[x, y] = c

    def add_bone(self, name: str, pivot, parent=None, rotation=None):
        b = {"name": name, "pivot": list(pivot), "cubes": []}
        if parent:
            b["parent"] = parent
        if rotation:
            b["rotation"] = list(rotation)
        self.bones.append(b)
        return b

    def add_cube(self, bone, origin, size, color, top_color=None, front_fn=None, side_fn=None, rotation=None, pivot=None):
        ox, oy, oz = origin
        w, h, d = size
        uw, uh, ud = max(1, int(round(w))), max(1, int(round(h))), max(1, int(round(d)))
        u, v = self._alloc_uv(uw, uh, ud)

        base_rgba = (*color, 255) if len(color) == 3 else color
        top_rgba = (*top_color, 255) if top_color and len(top_color) == 3 else (top_color or shade(base_rgba, 1.15))
        bot_rgba = shade(base_rgba, 0.70)
        side_rgba = shade(base_rgba, 0.92)
        front_rgba = shade(base_rgba, 1.02)
        back_rgba = shade(base_rgba, 0.84)

        seed = int(abs(ox * 3 + oy * 5 + oz * 7))
        # Bedrock/Minecraft Box-UV chuẩn:
        self._paint_face(u + ud, v, uw, ud, top_rgba, seed)                         # Top
        self._paint_face(u + ud + uw, v, uw, ud, bot_rgba, seed)                    # Bottom
        self._paint_face(u, v + ud, ud, uh, side_rgba, seed, side_fn)               # Right
        self._paint_face(u + ud, v + ud, uw, uh, front_rgba, seed, front_fn)        # Front (-Z)
        self._paint_face(u + ud + uw, v + ud, ud, uh, side_rgba, seed, side_fn)     # Left
        self._paint_face(u + ud + uw + ud, v + ud, uw, uh, back_rgba, seed)         # Back (+Z)

        cube = {"origin": list(origin), "size": list(size), "uv": [u, v]}
        if rotation:
            cube["rotation"] = list(rotation)
        if pivot:
            cube["pivot"] = list(pivot)
        bone["cubes"].append(cube)
        self.all_cubes_3d.append((origin, size, base_rgba, top_rgba, side_rgba))

    def build_geo_json(self):
        return {
            "format_version": "1.12.0",
            "minecraft:geometry": [
                {
                    "description": {
                        "identifier": f"geometry.{self.identifier}",
                        "texture_width": self.tex_w,
                        "texture_height": self.tex_h,
                        "visible_bounds_width": self.bounds[0],
                        "visible_bounds_height": self.bounds[1],
                        "visible_bounds_offset": [0, self.bounds[2], 0],
                    },
                    "bones": self.bones,
                }
            ],
        }

    def save(self, name: str):
        geo_path = ASSETS / "geo" / "entity" / f"{name}.geo.json"
        tex_path = ASSETS / "textures" / "entity" / f"{name}.png"
        geo_path.parent.mkdir(parents=True, exist_ok=True)
        tex_path.parent.mkdir(parents=True, exist_ok=True)
        geo_path.write_text(json.dumps(self.build_geo_json(), indent=2) + "\n", encoding="utf-8")
        self.img.save(tex_path)
        print(f"Saved {name}: geo ({len(self.bones)} bones, {len(self.all_cubes_3d)} cubes) + texture {self.tex_w}x{self.tex_h}")


def save_anim(name: str, anims: dict):
    p = ASSETS / "animations" / "entity" / f"{name}.animation.json"
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps({"format_version": "1.8.0", "animations": anims}, indent=2) + "\n", encoding="utf-8")


# ==================== 1. ĐIỆN NHÃN LANG (LIGHTNING WOLF) ====================
def build_lightning_wolf():
    m = ModelBuilder("lightning_wolf", 128, 128, bounds=(2.5, 2.0, 0.8))
    FUR = (46, 56, 78)
    FUR_DK = (28, 34, 52)
    BELLY = (92, 108, 134)
    BOLT = (90, 225, 255)
    BOLT_HI = (205, 248, 255)
    EYE = (80, 240, 255, 255)

    root = m.add_bone("root", [0, 0, 0])
    body = m.add_bone("body", [0, 10, 0], parent="root")
    # Lồng ngực nở phía trước + thân sau thon
    m.add_cube(body, [-4, 7, -8], [8, 7, 8], FUR, top_color=FUR_DK)
    m.add_cube(body, [-3.5, 7.5, 0], [7, 6, 8], FUR, top_color=FUR_DK)
    m.add_cube(body, [-3, 6.5, -7], [6, 2, 13], BELLY)
    # Bờm gai lôi điện dọc cổ & sống lưng
    m.add_cube(body, [-1, 13.5, -7], [2, 3, 4], BOLT, top_color=BOLT_HI, rotation=[-18, 0, 0], pivot=[0, 14, -5])
    m.add_cube(body, [-1, 13.0, -2], [2, 2.5, 4], BOLT, top_color=BOLT_HI, rotation=[-15, 0, 0], pivot=[0, 13, 0])
    m.add_cube(body, [-1, 12.5, 3], [2, 2, 3], BOLT, top_color=BOLT_HI, rotation=[-12, 0, 0], pivot=[0, 12.5, 4])

    head = m.add_bone("head", [0, 12, -8], parent="body")
    def wolf_face(dx, dy, fw, fh):
        if dy == 2 and (dx in (1, 5)):
            return EYE
        if dy == 1 and dx in (2, 3, 4):
            return (*BOLT, 255)
        return None
    m.add_cube(head, [-3.5, 9.5, -14], [7, 6, 6], FUR, top_color=FUR_DK, front_fn=wolf_face)
    m.add_cube(head, [-2, 10.5, -18], [4, 2.5, 4], BELLY, top_color=FUR)  # mõm trên
    m.add_cube(head, [-3.5, 15.5, -11.5], [2, 3, 1.5], FUR_DK, top_color=BOLT)  # tai trái
    m.add_cube(head, [1.5, 15.5, -11.5], [2, 3, 1.5], FUR_DK, top_color=BOLT)   # tai phải

    jaw = m.add_bone("jaw", [0, 10.2, -14], parent="head")
    m.add_cube(jaw, [-1.8, 9.0, -17.5], [3.6, 1.4, 3.8], FUR_DK, top_color=(220, 90, 105))

    # 4 chân sói thon khỏe
    for lname, ox, oz in [("leg_fl", -3.8, -7.2), ("leg_fr", 1.3, -7.2), ("leg_bl", -3.3, 4.8), ("leg_br", 0.8, 4.8)]:
        leg = m.add_bone(lname, [ox + 1.25, 8, oz + 1.25], parent="root")
        m.add_cube(leg, [ox, 0, oz], [2.5, 8, 2.5], FUR_DK, top_color=FUR)
        m.add_cube(leg, [ox - 0.2, 0, oz - 0.6], [2.9, 1.8, 3.1], BOLT)  # vuốt sét

    tail = m.add_bone("tail", [0, 12, 8], parent="body")
    m.add_cube(tail, [-1.5, 10, 8], [3, 3, 8], FUR, top_color=BOLT, rotation=[25, 0, 0], pivot=[0, 11.5, 8])

    m.save("lightning_wolf")
    save_anim("lightning_wolf", {
        "animation.lightning_wolf.idle": {
            "loop": True, "animation_length": 1.6,
            "bones": {
                "body": {"position": {"0.0": [0, 0, 0], "0.8": [0, 0.35, 0], "1.6": [0, 0, 0]}},
                "tail": {"rotation": {"0.0": [0, -12, 0], "0.8": [6, 12, 0], "1.6": [0, -12, 0]}},
                "jaw": {"rotation": {"0.0": [0, 0, 0], "0.8": [10, 0, 0], "1.6": [0, 0, 0]}},
            }
        },
        "animation.lightning_wolf.walk": {
            "loop": True, "animation_length": 0.6,
            "bones": {
                "body": {"position": {"0.0": [0, 0, 0], "0.15": [0, 0.7, 0], "0.3": [0, 0, 0], "0.45": [0, 0.7, 0], "0.6": [0, 0, 0]}},
                "leg_fl": {"rotation": {"0.0": [38, 0, 0], "0.3": [-38, 0, 0], "0.6": [38, 0, 0]}},
                "leg_br": {"rotation": {"0.0": [38, 0, 0], "0.3": [-38, 0, 0], "0.6": [38, 0, 0]}},
                "leg_fr": {"rotation": {"0.0": [-38, 0, 0], "0.3": [38, 0, 0], "0.6": [-38, 0, 0]}},
                "leg_bl": {"rotation": {"0.0": [-38, 0, 0], "0.3": [38, 0, 0], "0.6": [-38, 0, 0]}},
                "tail": {"rotation": {"0.0": [-10, -8, 0], "0.3": [5, 8, 0], "0.6": [-10, -8, 0]}},
            }
        },
        "animation.lightning_wolf.attack": {
            "loop": False, "animation_length": 0.45,
            "bones": {
                "body": {"rotation": {"0.0": [0, 0, 0], "0.18": [-18, 0, 0], "0.45": [0, 0, 0]}},
                "head": {"rotation": {"0.0": [0, 0, 0], "0.18": [-15, 0, 0], "0.32": [14, 0, 0], "0.45": [0, 0, 0]}},
                "jaw": {"rotation": {"0.0": [0, 0, 0], "0.18": [42, 0, 0], "0.35": [0, 0, 0]}},
            }
        },
    })
    return m


# ==================== 2. THIẾT GIÁP HÙNG (ARMORED BEAR) ====================
def build_armored_bear():
    m = ModelBuilder("armored_bear", 128, 128, bounds=(3.5, 3.2, 1.4))
    FUR = (62, 46, 36)
    FUR_DK = (38, 28, 22)
    IRON = (118, 126, 136)
    BRONZE = (182, 138, 56)
    CLAW = (218, 228, 238)
    EYE = (255, 185, 55, 255)

    root = m.add_bone("root", [0, 0, 0])
    torso = m.add_bone("torso", [0, 12, 0], parent="root")
    # Thân gấu to lớn + giáp ngực đồng
    m.add_cube(torso, [-8, 11, -7], [16, 15, 14], FUR, top_color=FUR_DK)
    m.add_cube(torso, [-6, 13, -7.8], [12, 9, 2], IRON, top_color=BRONZE)
    # 2 Tấm giáp vai thiết giáp cực ngầu + gai lưng
    m.add_cube(torso, [-10.5, 21, -6], [5, 6, 12], IRON, top_color=BRONZE)
    m.add_cube(torso, [5.5, 21, -6], [5, 6, 12], IRON, top_color=BRONZE)
    m.add_cube(torso, [-2, 26, -2], [4, 3.5, 4], BRONZE, top_color=CLAW)
    m.add_cube(torso, [-1.5, 25.5, 3], [3, 3, 3], BRONZE, top_color=CLAW)

    head = m.add_bone("head", [0, 24, -7], parent="torso")
    def bear_face(dx, dy, fw, fh):
        if dy == 3 and dx in (2, 7):
            return EYE
        return None
    m.add_cube(head, [-5, 20, -14], [10, 9, 8], FUR, top_color=IRON, front_fn=bear_face)
    m.add_cube(head, [-3, 20.5, -17.5], [6, 4, 4], FUR_DK, top_color=FUR)  # mõm
    m.add_cube(head, [-5.5, 28, -11], [2.5, 2.5, 2], FUR_DK)
    m.add_cube(head, [3.0, 28, -11], [2.5, 2.5, 2], FUR_DK)

    jaw = m.add_bone("jaw", [0, 20.5, -14], parent="head")
    m.add_cube(jaw, [-2.5, 18.8, -17], [5, 1.8, 3.5], FUR_DK, top_color=(210, 80, 90))

    # 2 cánh tay khổng lồ + 3 móng vuốt thép
    for aname, ox, sign in [("arm_l", -13.5, -1), ("arm_r", 8.0, 1)]:
        arm = m.add_bone(aname, [sign * 10.5, 22, 0], parent="torso")
        m.add_cube(arm, [ox, 8, -3], [5.5, 15, 6], FUR, top_color=IRON)
        m.add_cube(arm, [ox - 0.3, 12, -3.4], [6.1, 4, 6.8], BRONZE)  # vòng tay đồng
        for ci in range(3):
            m.add_cube(arm, [ox + 0.5 + ci * 1.7, 5, -3.5], [1.1, 3.5, 2.5], CLAW)

    # 2 chân trụ
    for lname, ox in [("leg_l", -6.8), ("leg_r", 1.3)]:
        leg = m.add_bone(lname, [ox + 2.75, 11, 0], parent="root")
        m.add_cube(leg, [ox, 0, -3], [5.5, 11, 6], FUR_DK, top_color=FUR)
        m.add_cube(leg, [ox - 0.3, 0, -4], [6.1, 2.5, 7], IRON)

    m.save("armored_bear")
    save_anim("armored_bear", {
        "animation.armored_bear.idle": {
            "loop": True, "animation_length": 2.0,
            "bones": {
                "torso": {"position": {"0.0": [0, 0, 0], "1.0": [0, 0.5, 0], "2.0": [0, 0, 0]}},
                "arm_l": {"rotation": {"0.0": [0, 0, 3], "1.0": [6, 0, 6], "2.0": [0, 0, 3]}},
                "arm_r": {"rotation": {"0.0": [0, 0, -3], "1.0": [6, 0, -6], "2.0": [0, 0, -3]}},
            }
        },
        "animation.armored_bear.walk": {
            "loop": True, "animation_length": 0.9,
            "bones": {
                "torso": {"rotation": {"0.0": [4, 0, -3], "0.45": [4, 0, 3], "0.9": [4, 0, -3]}},
                "leg_l": {"rotation": {"0.0": [28, 0, 0], "0.45": [-28, 0, 0], "0.9": [28, 0, 0]}},
                "leg_r": {"rotation": {"0.0": [-28, 0, 0], "0.45": [28, 0, 0], "0.9": [-28, 0, 0]}},
                "arm_l": {"rotation": {"0.0": [-26, 0, 0], "0.45": [26, 0, 0], "0.9": [-26, 0, 0]}},
                "arm_r": {"rotation": {"0.0": [26, 0, 0], "0.45": [-26, 0, 0], "0.9": [26, 0, 0]}},
            }
        },
        "animation.armored_bear.attack": {
            "loop": False, "animation_length": 0.65,
            "bones": {
                "torso": {"rotation": {"0.0": [0, 0, 0], "0.25": [-20, 0, 0], "0.45": [28, 0, 0], "0.65": [0, 0, 0]}},
                "arm_l": {"rotation": {"0.0": [0, 0, 0], "0.25": [-125, 0, -10], "0.45": [-35, 0, 8], "0.65": [0, 0, 0]}},
                "arm_r": {"rotation": {"0.0": [0, 0, 0], "0.25": [-125, 0, 10], "0.45": [-35, 0, -8], "0.65": [0, 0, 0]}},
                "jaw": {"rotation": {"0.0": [0, 0, 0], "0.25": [38, 0, 0], "0.65": [0, 0, 0]}},
            }
        },
    })
    return m


# ==================== 3. HUYẾT SÁT BỨC (BLOOD BAT) ====================
def build_blood_bat():
    m = ModelBuilder("blood_bat", 128, 128, bounds=(3.0, 2.0, 1.0))
    BODY = (52, 18, 28)
    CRIMSON = (178, 22, 42)
    MEMBRANE = (128, 16, 32)
    FANG = (248, 244, 236)
    EYE = (255, 65, 75, 255)

    root = m.add_bone("root", [0, 10, 0])
    body = m.add_bone("body", [0, 10, 0], parent="root")
    m.add_cube(body, [-3, 7, -3.5], [6, 8, 6], BODY, top_color=CRIMSON)
    m.add_cube(body, [-2, 8.5, -4], [4, 4, 1], CRIMSON)  # lõi huyết trên ngực

    head = m.add_bone("head", [0, 15, -1], parent="body")
    def bat_face(dx, dy, fw, fh):
        if dy == 2 and dx in (1, 4):
            return EYE
        return None
    m.add_cube(head, [-3, 14, -4.5], [6, 5, 5], BODY, top_color=CRIMSON, front_fn=bat_face)
    # 2 tai dơi dài nhọn
    m.add_cube(head, [-3.5, 19, -2.5], [2, 4.5, 1.5], BODY, top_color=CRIMSON, rotation=[0, 0, -14], pivot=[-2.5, 19, -2])
    m.add_cube(head, [1.5, 19, -2.5], [2, 4.5, 1.5], BODY, top_color=CRIMSON, rotation=[0, 0, 14], pivot=[2.5, 19, -2])
    # 2 răng nanh trắng sắc
    m.add_cube(head, [-1.8, 12.6, -4.8], [1, 1.8, 1], FANG)
    m.add_cube(head, [0.8, 12.6, -4.8], [1, 1.8, 1], FANG)

    # Sải cánh 2 khớp gập mở cực mượt
    wl = m.add_bone("wing_l", [-3, 13, 0], parent="body")
    m.add_cube(wl, [-12, 8, -0.5], [9, 7, 1], MEMBRANE, top_color=CRIMSON)
    m.add_cube(wl, [-12, 14.5, -1], [9, 1.5, 1.8], BODY)  # xương cánh trên
    wlt = m.add_bone("wing_l_tip", [-12, 13, 0], parent="wing_l")
    m.add_cube(wlt, [-20, 7, -0.5], [8, 8, 1], CRIMSON, top_color=BODY)

    wr = m.add_bone("wing_r", [3, 13, 0], parent="body")
    m.add_cube(wr, [3, 8, -0.5], [9, 7, 1], MEMBRANE, top_color=CRIMSON)
    m.add_cube(wr, [3, 14.5, -1], [9, 1.5, 1.8], BODY)
    wrt = m.add_bone("wing_r_tip", [12, 13, 0], parent="wing_r")
    m.add_cube(wrt, [12, 7, -0.5], [8, 8, 1], CRIMSON, top_color=BODY)

    tail = m.add_bone("tail", [0, 7, 1], parent="body")
    m.add_cube(tail, [-1, 3, 0], [2, 4, 2], BODY, top_color=CRIMSON)

    m.save("blood_bat")
    save_anim("blood_bat", {
        "animation.blood_bat.idle": {
            "loop": True, "animation_length": 0.6,
            "bones": {
                "body": {"position": {"0.0": [0, 0, 0], "0.3": [0, 1.4, 0], "0.6": [0, 0, 0]}},
                "wing_l": {"rotation": {"0.0": [0, 20, -32], "0.3": [0, -18, 36], "0.6": [0, 20, -32]}},
                "wing_r": {"rotation": {"0.0": [0, -20, 32], "0.3": [0, 18, -36], "0.6": [0, -20, 32]}},
                "wing_l_tip": {"rotation": {"0.0": [0, 35, 0], "0.3": [0, -25, 0], "0.6": [0, 35, 0]}},
                "wing_r_tip": {"rotation": {"0.0": [0, -35, 0], "0.3": [0, 25, 0], "0.6": [0, -35, 0]}},
            }
        },
        "animation.blood_bat.walk": {
            "loop": True, "animation_length": 0.42,
            "bones": {
                "body": {"rotation": {"0.0": [22, 0, 0], "0.21": [14, 0, 0], "0.42": [22, 0, 0]}},
                "wing_l": {"rotation": {"0.0": [0, 28, -45], "0.21": [0, -22, 45], "0.42": [0, 28, -45]}},
                "wing_r": {"rotation": {"0.0": [0, -28, 45], "0.21": [0, 22, -45], "0.42": [0, -28, 45]}},
                "wing_l_tip": {"rotation": {"0.0": [0, 45, 0], "0.21": [0, -30, 0], "0.42": [0, 45, 0]}},
                "wing_r_tip": {"rotation": {"0.0": [0, -45, 0], "0.21": [0, 30, 0], "0.42": [0, -45, 0]}},
            }
        },
        "animation.blood_bat.attack": {
            "loop": False, "animation_length": 0.4,
            "bones": {
                "body": {"rotation": {"0.0": [0, 0, 0], "0.18": [42, 0, 0], "0.4": [0, 0, 0]}},
                "wing_l": {"rotation": {"0.0": [0, 0, 0], "0.18": [0, 65, -20], "0.4": [0, 0, 0]}},
                "wing_r": {"rotation": {"0.0": [0, 0, 0], "0.18": [0, -65, 20], "0.4": [0, 0, 0]}},
            }
        },
    })
    return m


# ==================== 4. NÂNG CẤP THÚ LỰC HƯ ẢNH (BEAST PHANTOM) ====================
def build_upgraded_beast_phantom():
    m = ModelBuilder("beast_phantom", 128, 128, bounds=(3.6, 3.2, 1.3))
    GOLD = (248, 198, 72)
    AMBER = (212, 132, 34)
    BRIGHT = (255, 246, 184)
    EYE = (255, 255, 255, 255)

    root = m.add_bone("root", [0, 12, 0])
    chest = m.add_bone("chest", [0, 12, 0], parent="root")
    m.add_cube(chest, [-8, 8, -7], [16, 13, 14], GOLD, top_color=BRIGHT)
    # Bờm quang diễm 3 cụm uốn quanh gáy & vai
    m.add_cube(chest, [-10, 13, -8], [20, 9, 5], AMBER, top_color=BRIGHT)
    m.add_cube(chest, [-3, 21, -5], [6, 5, 10], BRIGHT)

    head = m.add_bone("head", [0, 17, -7], parent="chest")
    def phantom_face(dx, dy, fw, fh):
        if dy == 3 and dx in (2, 7):
            return EYE
        return None
    m.add_cube(head, [-5, 14, -16], [10, 8, 9], GOLD, top_color=BRIGHT, front_fn=phantom_face)
    # 2 sừng cong uy mãnh
    m.add_cube(head, [-7.5, 19, -14], [2.5, 7, 3], BRIGHT, rotation=[20, 0, -25], pivot=[-6, 19, -13])
    m.add_cube(head, [5.0, 19, -14], [2.5, 7, 3], BRIGHT, rotation=[20, 0, 25], pivot=[6, 19, -13])
    # 2 răng nanh trên
    m.add_cube(head, [-3.5, 11.5, -16.5], [1.5, 3, 1.5], BRIGHT)
    m.add_cube(head, [2.0, 11.5, -16.5], [1.5, 3, 1.5], BRIGHT)

    jaw = m.add_bone("jaw", [0, 13.5, -10], parent="head")
    m.add_cube(jaw, [-4, 10, -15.5], [8, 3, 7], AMBER, top_color=BRIGHT)

    # 2 cánh tay hư ảnh giương vuốt vồ về phía trước
    for aname, ox, sign in [("arm_l", -14, -1), ("arm_r", 8.5, 1)]:
        arm = m.add_bone(aname, [sign * 9, 15, -4], parent="chest")
        m.add_cube(arm, [ox, 10, -14], [5.5, 6, 13], GOLD, top_color=BRIGHT)
        for ci in range(3):
            m.add_cube(arm, [ox + 0.4 + ci * 1.7, 9, -18], [1.2, 4, 4.5], BRIGHT)

    m.save("beast_phantom")
    save_anim("beast_phantom", {
        "animation.beast_phantom.roar": {
            "loop": True, "animation_length": 0.9,
            "bones": {
                "root": {"scale": {"0.0": [0.88, 0.88, 0.88], "0.45": [1.14, 1.14, 1.14], "0.9": [0.94, 0.94, 0.94]}},
                "head": {"rotation": {"0.0": [8, 0, 0], "0.45": [-22, 0, 0], "0.9": [6, 0, 0]}},
                "jaw": {"rotation": {"0.0": [8, 0, 0], "0.45": [42, 0, 0], "0.9": [10, 0, 0]}},
                "arm_l": {"rotation": {"0.0": [0, 0, 0], "0.45": [-24, -12, -10], "0.9": [0, 0, 0]}},
                "arm_r": {"rotation": {"0.0": [0, 0, 0], "0.45": [-24, 12, 10], "0.9": [0, 0, 0]}},
            }
        }
    })
    return m


# ==================== ẢNH KIỂM CHỨNG 3D ISOMETRIC ====================
def render_iso_preview(models):
    canvas = Image.new("RGBA", (920, 260), (14, 24, 22, 255))
    draw = ImageDraw.Draw(canvas)
    yaw = math.radians(-35)
    pitch = math.radians(22)
    cy, sy = math.cos(yaw), math.sin(yaw)
    cp, sp = math.cos(pitch), math.sin(pitch)

    def proj(x, y, z, cx, base_y, sc):
        rx = x * cy - z * sy
        rz = x * sy + z * cy
        ry = y * cp - rz * sp
        rz2 = y * sp + rz * cp
        return (cx + rx * sc, base_y - ry * sc), rz2

    for idx, (title, mb, sc) in enumerate(models):
        cx = 115 + idx * 230
        base_y = 225
        faces = []
        for (ox, oy, oz), (w, h, d), front_c, top_c, side_c in mb.all_cubes_3d:
            # 8 corners
            pts = [
                (ox, oy, oz), (ox + w, oy, oz), (ox + w, oy + h, oz), (ox, oy + h, oz),
                (ox, oy, oz + d), (ox + w, oy, oz + d), (ox + w, oy + h, oz + d), (ox, oy + h, oz + d),
            ]
            # 3 visible-facing quads in front-left iso: Front (-Z), Top (+Y), Left/Right (+X/-X)
            quads = [
                ([pts[0], pts[1], pts[2], pts[3]], front_c),   # -Z (Front)
                ([pts[3], pts[2], pts[6], pts[7]], top_c),     # +Y (Top)
                ([pts[1], pts[5], pts[6], pts[2]], side_c),    # +X (Side)
                ([pts[0], pts[4], pts[7], pts[3]], shade(side_c, 0.85)),  # -X
            ]
            for q, col in quads:
                p2d = []
                zsum = 0.0
                for p in q:
                    pt, pz = proj(p[0], p[1], p[2], cx, base_y, sc)
                    p2d.append(pt)
                    zsum += pz
                faces.append((zsum / 4.0, p2d, col))
        faces.sort(key=lambda t: t[0], reverse=True)
        for _, poly, col in faces:
            draw.polygon(poly, fill=col[:3], outline=(16, 12, 10))
        draw.text((cx - 50, 10), title, fill=(240, 210, 115))

    canvas.save("/tmp/beasts_3d_preview.png")
    print("Saved 3D preview -> /tmp/beasts_3d_preview.png")


if __name__ == "__main__":
    m1 = build_lightning_wolf()
    m2 = build_armored_bear()
    m3 = build_blood_bat()
    m4 = build_upgraded_beast_phantom()
    render_iso_preview([
        ("Lightning Wolf", m1, 5.2),
        ("Armored Bear", m2, 4.4),
        ("Blood Bat", m3, 4.4),
        ("Beast Phantom", m4, 4.6),
    ])
