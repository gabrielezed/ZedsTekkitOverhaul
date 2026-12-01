"""Render original isometric README illustrations of the expedition deck."""

import math
import random
import re
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/minecraft/zed/tekkitoverhaul/exploration/expedition"
WOOD = (165, 121, 71)
RAIL = (128, 88, 52)
STEEL = (121, 134, 140)
IRON = (170, 179, 176)
RUBBER = (48, 48, 44)
COPPER = (176, 113, 59)


def mesh_boxes(name, method):
    """Read the fixed cuboids from the same model source that Minecraft uses."""
    source = (JAVA / name).read_text(encoding="utf-8").split(method, 1)[1]
    source = source.split("\n    }", 1)[0].split("\n    };", 1)[0]
    for coordinates in re.findall(r"box\(([0-9., -]+)\)", source):
        axes = tuple(float(part) for part in coordinates.split(","))
        if len(axes) == 6:
            yield axes


class Scene:
    def __init__(self, size, origin, scale):
        self.image = Image.new("RGB", size)
        self.pen = ImageDraw.Draw(self.image, "RGBA")
        self.origin = origin
        self.scale = scale
        self.faces = []

    def project(self, point):
        x, y, z = point
        a, b = self.origin
        s = self.scale
        return a + s * (x * .88 + z * .61), b + s * (.33 * x - .47 * z - y)

    def water(self, seed):
        rng = random.Random(seed)
        w, h = self.image.size
        for y in range(h):
            ratio = y / h
            tint = (int(26 - 12 * ratio), int(84 - 32 * ratio), int(112 - 32 * ratio))
            self.pen.line((0, y, w, y), fill=tint)
        for _ in range(w * h // 950):
            x, y = rng.randrange(w), rng.randrange(h)
            length = rng.randrange(5, 65)
            self.pen.line((x, y, x + length, y - length * .18),
                          fill=(94, 172, 190, rng.randrange(12, 47)), width=rng.randrange(1, 3))

    def face(self, corners, tint, shade, grain=False, glass=False):
        depth = sum(x * .61 - z * .88 + y * .50 for x, y, z in corners) / 4
        self.faces.append((depth, corners, tint, shade, grain, glass))

    def box(self, axes, tint, grain=False, glass=False, offset=(0, 0, 0)):
        x, y, z, xx, yy, zz = axes
        ox, oy, oz = offset
        points = [(a + ox, b + oy, c + oz) for a, b, c in
                  ((x, y, z), (xx, y, z), (xx, yy, z), (x, yy, z),
                   (x, y, zz), (xx, y, zz), (xx, yy, zz), (x, yy, zz))]
        for indices, shade in (((3, 7, 6, 2), 1.15), ((1, 2, 6, 5), .79), ((0, 3, 2, 1), .92)):
            self.face([points[i] for i in indices], tint, shade, grain, glass)

    def render(self):
        rng = random.Random(12)
        for _, corners, tint, shade, grain, glass in sorted(self.faces, key=lambda face: face[0]):
            points = [self.project(point) for point in corners]
            color = tuple(min(255, int(shade * part)) for part in tint)
            self.pen.polygon(points, fill=(*color, 72 if glass else 255),
                             outline=(*color, 205) if glass else tuple(int(v * .69) for v in color))
            if not grain:
                continue
            a, b, _, d = points
            for i in range(1, 7):
                t = i / 7
                base = (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)
                direction = (d[0] - a[0], d[1] - a[1])
                for _ in range(3):
                    start = rng.uniform(.04, .72)
                    end = min(.97, start + rng.uniform(.12, .38))
                    coords = [base[j] + direction[j] * p for p in (start, end) for j in (0, 1)]
                    self.pen.line(coords, fill=(56, 35, 18, rng.randint(12, 48)))
        self.faces.clear()


def hull(scene):
    for x, y, z, xx, yy, zz in mesh_boxes("EntityExpeditionBoat.java", "AxisAlignedBB[] HULL ="):
        tint = WOOD if yy <= 0 else RAIL
        for row in range(math.ceil(zz - z)):
            low, high = z + row, min(z + row + 1, zz)
            color = tuple(value + (row % 3 - 1) * 5 for value in tint)
            scene.box((x, y, low, xx, yy, high), color, True)


def station(scene):
    renderer = "RenderExpeditionBoat.java"
    for method, offset in (("engine(float turns, double vibration)", (0, 0, -3)),
                           ("alternator(float turns)", (1, 0, -3)),
                           ("helm(float angle)", (0, 0, 3))):
        for index, box in enumerate(mesh_boxes(renderer, method)):
            tint = (WOOD if offset[2] == 3 else STEEL) if index == 0 else IRON if offset[2] == -3 else RAIL
            scene.box(box, tint, offset[2] == 3, offset=offset)
    for cylinder in (-.23, 0, .23):
        scene.box((cylinder - .09, .47, -3.29, cylinder + .09, .66, -2.81), IRON)
    for center, height in ((0, .19), (1, .14)):
        scene.box((center - height, .36 - height, -3.48, center + height, .36 + height, -3.40), RUBBER)
        scene.box((center - .065, .295, -3.505, center + .065, .425, -3.39), COPPER)
    for y in (.22, .50):
        scene.box((-.06, y - .021, -3.46, 1.08, y + .021, -3.40), RUBBER)
    for i in range(8):
        angle = math.pi * i / 4
        x, y = math.cos(angle) * .25, .80 + math.sin(angle) * .25
        scene.box((x - .065, y - .065, 2.77, x + .065, y + .065, 2.89), WOOD, True)
    scene.box((-.24, .777, 2.80, .24, .823, 2.87), RAIL)
    scene.box((-.025, .57, 2.80, .025, 1.03, 2.87), WOOD)
    scene.box((.5, 0, -2.5, 1.5, 1, -1.5), (102, 122, 72))
    scene.box((.62, .25, -2.528, 1.38, .69, -2.49), (65, 78, 47))
    scene.box((.69, .37, -2.535, 1.30, .47, -2.525), (184, 209, 113))
    scene.box((.5, 0, -1.5, 1.5, 1, -.5), STEEL)
    scene.box((.68, .25, -.505, 1.32, .76, -.47), IRON)
    for x in (.74, .83, .92, 1.01, 1.10, 1.19):
        scene.box((x, .31, -.467, x + .03, .69, -.458), RUBBER)
    scene.box((-1.43, 0, -1.43, -.56, .875, -.56), RAIL, True)
    scene.box((-1.44, .68, -1.44, -.55, .88, -.55), WOOD, True)
    scene.box((-.63, .49, -1.10, -.51, .69, -.91), COPPER)
    scene.box((-1.5, 0, .56, -.5, .25, 2.52), WOOD, True)
    scene.box((-1.46, .23, .62, -1.35, 1.14, 2.44), (131, 199, 205), glass=True)
    scene.box((-1.5, 1.14, .56, -1.31, 1.24, 2.52), RAIL, True)


def render_scene(path, equipped):
    scene = Scene((1000, 530), (500, 271 if equipped else 270), 70 if equipped else 68)
    scene.water(75 if equipped else 27)
    silhouette = [scene.project(point) for point in
                  ((-2.5, -.60, -4.5), (2.5, -.60, -4.5), (2.5, -.60, 4.5), (-2.5, -.60, 4.5))]
    scene.pen.polygon(silhouette, fill=(0, 19, 39, 101))
    hull(scene)
    scene.render()
    if equipped:
        station(scene)
        scene.render()
    scene.image.save(path, optimize=True)


if __name__ == "__main__":
    export = ROOT / "docs" / "agents" / "images"
    render_scene(export / "offshore-expedition.png", True)
    render_scene(export / "offshore-empty-hull.png", False)
