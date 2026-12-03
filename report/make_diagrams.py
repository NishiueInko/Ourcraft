#!/usr/bin/env python3
"""Sinh ba sơ đồ SVG gọn, dễ đọc cho báo cáo OurCraft.

Đơn vị trong viewBox là mm, nhờ đó khi chèn với width=15cm
thì cỡ chữ vẫn đúng như thiết kế.
"""
from pathlib import Path
from xml.sax.saxutils import escape

OUT = Path(__file__).resolve().parent / "assets"
OUT.mkdir(parents=True, exist_ok=True)

NAVY = "#0f3d6e"
INK = "#1e293b"
MUTED = "#64748b"
BLUE = "#2563a6"
TEAL = "#0f766e"
AMBER = "#b45309"
LINE = "#94a3b8"
FONT = "Liberation Sans, Noto Sans, Arial, sans-serif"


def svg(width, height, body):
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="{width}mm" height="{height}mm" viewBox="0 0 {width} {height}">
  <rect x="0" y="0" width="{width}" height="{height}" fill="#ffffff"/>
  <g font-family="{FONT}">
{body}
  </g>
</svg>
'''


def rect(x, y, w, h, fill="#ffffff", stroke=NAVY, sw=0.3, rx=2.2):
    return (f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}" '
            f'fill="{fill}" stroke="{stroke}" stroke-width="{sw}"/>')


def text(x, y, s, size=3.0, bold=False, italic=False, anchor="middle", fill=INK):
    weight = ' font-weight="bold"' if bold else ""
    style = ' font-style="italic"' if italic else ""
    return (f'<text x="{x}" y="{y}" font-size="{size}" text-anchor="{anchor}" '
            f'fill="{fill}"{weight}{style}>{escape(s)}</text>')


def line(x1, y1, x2, y2, stroke=LINE, sw=0.35, dash=None):
    d = f' stroke-dasharray="{dash}"' if dash else ""
    return f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{stroke}" stroke-width="{sw}"{d}/>'


def path(d, stroke=LINE, sw=0.35, fill="none"):
    return f'<path d="{d}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}"/>'


def arrow_down(x, y1, y2, stroke=MUTED):
    return (line(x, y1, x, y2 - 1.0, stroke, 0.45) +
            f'<polygon points="{x-1.1},{y2-1.7} {x+1.1},{y2-1.7} {x},{y2}" fill="{stroke}"/>')


def arrow_right(x1, x2, y, stroke=MUTED):
    return (line(x1, y, x2 - 1.0, y, stroke, 0.45) +
            f'<polygon points="{x2-1.7},{y-1.1} {x2-1.7},{y+1.1} {x2},{y}" fill="{stroke}"/>')


def chip(x, y, w, h, title, sub=None, sub2=None, color=NAVY, size=2.9, fill="#ffffff"):
    parts = [rect(x, y, w, h, fill=fill, stroke=color, sw=0.35, rx=1.8)]
    ty = y + (h * 0.40 if sub else h * 0.62)
    parts.append(text(x + w / 2, ty + 0.6, title, size, bold=True, fill=color))
    if sub:
        parts.append(text(x + w / 2, y + h * 0.72, sub, 2.4, fill=MUTED))
    if sub2:
        parts.append(text(x + w / 2, y + h * 0.93, sub2, 2.3, fill=MUTED))
    return "\n".join(parts)


def band(x, y, w, h, title, sub, color, fill):
    parts = [rect(x, y, w, h, fill=fill, stroke=color, sw=0.4, rx=2.5)]
    parts.append(line(x + 33, y + 2.2, x + 33, y + h - 2.2, color, 0.3, "1.2 1.2"))
    parts.append(text(x + 4, y + h / 2 - 1.0, title, 2.8, bold=True, anchor="start", fill=color))
    parts.append(text(x + 4, y + h / 2 + 3.4, sub, 2.4, anchor="start", fill=MUTED))
    return "\n".join(parts)


# ---------------------------------------------------------------- 1. Kiến trúc
W, H = 150, 116
b = []
# Bốn dải tầng
b.append(band(2, 2, 146, 18, "TẦNG KHỞI CHẠY", "com.voxelgame · 2 tệp", NAVY, "#eef3fa"))
b.append(band(2, 26, 146, 26, "TẦNG HIỂN THỊ", "client · 44 tệp", BLUE, "#eaf3fb"))
b.append(band(2, 58, 146, 34, "TẦNG THẾ GIỚI", "world.* · 135 tệp", TEAL, "#eaf6f1"))
b.append(band(2, 98, 146, 16, "TẦNG HỢP ĐỒNG", "core · 4 tệp", AMBER, "#fff7e8"))

# Bootstrap
b.append(chip(41, 6, 36, 10, "Main", "cấu hình LWJGL 3", color=NAVY, size=2.9))
b.append(chip(81, 6, 36, 10, "VoxelGameApp", "vòng đời game", color=NAVY, size=2.9))

# Client
cw, cg = 24.5, 2.5
for i, (t, s) in enumerate([
    ("render", "OpenGL · shader"),
    ("gui", "menu · HUD · túi đồ"),
    ("input", "bàn phím · chuột"),
    ("audio", "nhạc · 340 SFX"),
]):
    b.append(chip(38 + i * (cw + cg), 33, cw, 13, t, s, color=BLUE, size=2.8))

# World
ww, wg = 19.6, 2.0
world = [
    ("level", "World · Chunk", "ánh sáng"),
    ("block", "33 loại khối", "độ cứng riêng"),
    ("item", "56 vật phẩm", "+ 32 BlockItem"),
    ("entity", "Player · 23 mob", "AI · đạn bay"),
    ("biome", "5 biome", "3 thời tiết"),
]
for i, (t, s1, s2) in enumerate(world):
    b.append(chip(38 + i * (ww + wg), 66, ww, 18, t, s1, s2, color=TEAL, size=2.7))

# Core
kw, kg = 25.0, 3.0
for i, t in enumerate(["Tickable", "Renderable", "Interactable", "SlotAccess"]):
    b.append(chip(38 + i * (kw + kg), 102, kw, 9, t, color=AMBER, size=2.7))

# Mũi tên phụ thuộc
b.append(arrow_down(76, 20, 26))
b.append(text(78.5, 24.2, "khởi tạo", 2.3, anchor="start", fill=MUTED))
b.append(arrow_down(76, 52, 58))
b.append(text(78.5, 56.2, "gọi logic", 2.3, anchor="start", fill=MUTED))
b.append(arrow_down(76, 92, 98))
b.append(text(78.5, 96.2, "dùng hợp đồng", 2.3, anchor="start", fill=MUTED))

(OUT / "kien-truc.svg").write_text(svg(W, H, "\n".join(b)), encoding="utf-8")

# ---------------------------------------------------------------- 2. Entity
W, H = 150, 88
b = []
# Gốc
b.append(rect(53, 2, 44, 11, fill="#eef3fa", stroke=NAVY, sw=0.4, rx=2.2))
b.append(text(75, 7.2, "Entity", 4.0, bold=True, fill=NAVY))
b.append(text(75, 10.9, "lớp gốc của mọi đối tượng", 2.15, fill=MUTED))

# Tầng 1
l1 = [
    (2, 32, "ItemEntity", ["vật phẩm rơi", "hút nam châm"], 18),
    (37, 32, "FallingBlockEntity", ["cát, sỏi rơi", "đặt lại khối"], 53),
    (72, 34, "ProjectileEntity", ["Arrow · Potion", "Ender Pearl · Egg"], 89),
    (109, 40, "LivingEntity", ["máu · giáp", "hiệu ứng trạng thái"], 129),
]
for x, w, t, subs, cx in l1:
    b.append(rect(x, 20, w, 17, fill="#ffffff", stroke=NAVY, sw=0.35, rx=2.0))
    b.append(text(cx, 26.2, t, 2.75, bold=True, fill=NAVY))
    b.append(text(cx, 30.6, subs[0], 2.2, fill=MUTED))
    b.append(text(cx, 34.0, subs[1], 2.2, fill=MUTED))

# Nối gốc -> tầng 1
b.append(path("M 75 13 L 75 17 L 18 17 L 18 20", LINE))
b.append(path("M 75 17 L 53 17 L 53 20", LINE))
b.append(path("M 75 17 L 89 17 L 89 20", LINE))
b.append(path("M 75 17 L 129 17 L 129 20", LINE))

# Tầng 2: Player + MobEntity
b.append(rect(76, 41, 28, 9, fill="#ffffff", stroke=NAVY, sw=0.35, rx=1.8))
b.append(text(90, 45.1, "Player", 2.9, bold=True, fill=NAVY))
b.append(text(90, 48.4, "túi đồ 36 ô", 2.15, fill=MUTED))
b.append(rect(112, 40, 36, 10, fill="#ffffff", stroke=NAVY, sw=0.35, rx=1.8))
b.append(text(130, 44.5, "MobEntity", 2.9, bold=True, fill=NAVY))
b.append(text(130, 48.0, "AI · 23 loài", 2.15, fill=MUTED))
b.append(path("M 129 37 L 129 39 L 90 39 L 90 41", LINE))
b.append(path("M 129 39 L 130 39 L 130 40", LINE))

# Tầng 3: bốn nhánh hành vi
branches = [
    (2, "HostileMob", "tấn công người chơi", [
        "Zombie · Husk", "Creeper · Skeleton", "Stray · Parched", "Witch · ZombieVillager"
    ]),
    (39, "PassiveMob", "bỏ chạy khi bị đánh", [
        "Cow · Sheep · Pig", "Chicken · Rabbit"
    ]),
    (76, "NeutralMob", "nổi giận khi bị kích động", [
        "Spider · Enderman", "Wolf · Snow Fox", "Goat · Polar Bear"
    ]),
    (113, "MountableMob", "thuần hóa · cưỡi", [
        "Horse · Donkey", "Camel · CamelHusk"
    ]),
]
for x, title, behavior, species in branches:
    b.append(rect(x, 54, 34, 32, fill="#ffffff", stroke=TEAL, sw=0.4, rx=2.2))
    b.append(rect(x, 54, 34, 0.9, fill=TEAL, stroke=TEAL, sw=0, rx=0.4))
    b.append(text(x + 17, 59.2, title, 2.95, bold=True, fill=TEAL))
    yy = 64.2
    for s in species:
        b.append(text(x + 17, yy, s, 2.7, fill=INK))
        yy += 4.2
    b.append(text(x + 17, yy + 1.4, behavior, 2.25, italic=True, fill=MUTED))

# Nối MobEntity -> bốn nhánh
b.append(path("M 130 50 L 130 52 L 19 52 L 19 54", LINE))
b.append(path("M 56 52 L 56 54", LINE))
b.append(path("M 93 52 L 93 54", LINE))
b.append(path("M 130 52 L 130 54", LINE))

(OUT / "cay-entity.svg").write_text(svg(W, H, "\n".join(b)), encoding="utf-8")

# ---------------------------------------------------------------- 3. Block
W, H = 120, 86
b = []
b.append(rect(2, 31, 32, 20, fill="#eef3fa", stroke=NAVY, sw=0.4, rx=2.2))
b.append(text(18, 39.5, "Block", 4.2, bold=True, fill=NAVY))
b.append(text(18, 44.1, "33 loại khối", 2.5, fill=MUTED))
b.append(text(18, 48.0, "ID 0..32", 2.2, fill=MUTED))

blocks = [
    (2, "SolidBlock", "khối rắn, đục", [
        "GravityBlock: Sand, Gravel",
        "LogBlock: Oak, Spruce",
        "Dirt, Stone, Grass, Sandstone…",
    ]),
    (23, "LiquidBlock", "chất lỏng", [
        "WaterBlock, LavaBlock",
        "chảy lan; nước + dung nham → đá",
    ]),
    (44, "LeavesBlock", "lá cây", [
        "OakLeaves, SpruceLeaves",
        "rụng khi thân gỗ bị chặt",
    ]),
    (65, "PlantBlock", "cây trồng", [
        "Grass, Flower, Cactus",
        "SugarCane, DeadBush",
    ]),
]
for y, title, sub, rows in blocks:
    b.append(rect(44, y, 73, 19, fill="#ffffff", stroke=TEAL, sw=0.4, rx=2.2))
    b.append(rect(44, y, 0.9, 19, fill=TEAL, stroke=TEAL, sw=0, rx=0.4))
    b.append(text(47, y + 5.0, title, 3.2, bold=True, anchor="start", fill=TEAL))
    b.append(text(47, y + 8.4, sub, 2.2, anchor="start", fill=MUTED))
    yy = y + 12.0
    for row in rows:
        b.append(text(47, yy, row, 2.45, anchor="start", fill=INK))
        yy += 2.6

# Nối Block -> 4 nhánh
b.append(path("M 34 41 L 39 41 L 39 11.5 L 44 11.5", LINE))
b.append(path("M 39 11.5 L 39 32.5 L 44 32.5", LINE))
b.append(path("M 39 32.5 L 39 53.5 L 44 53.5", LINE))
b.append(path("M 39 53.5 L 39 74.5 L 44 74.5", LINE))

(OUT / "cay-block.svg").write_text(svg(W, H, "\n".join(b)), encoding="utf-8")

print("Đã tạo:")
for name in ("kien-truc.svg", "cay-entity.svg", "cay-block.svg"):
    print(" ", OUT / name)
