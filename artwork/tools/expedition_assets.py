"""Author the original portable Expedition Boat icons and local model studies."""
from pathlib import Path

from PIL import Image, ImageDraw

ARTWORK = Path(__file__).resolve().parents[1]
WOOD = ("#3f2a1c", "#69452a", "#95603a", "#bb854e", "#d2a66d")
STEEL = ("#292b2d", "#4d5256", "#727b7e", "#a0a9a9", "#c9ccca")


def item_atlas():
    atlas = Image.new("RGBA", (256, 256))
    for index, painter in enumerate((hull, engine, helm, alternator, belt)):
        sprite = Image.new("RGBA", (16, 16))
        painter(ImageDraw.Draw(sprite))
        atlas.paste(sprite, (16 * index, 0))
    return atlas


def hull(draw):
    draw.polygon([(0, 8), (5, 4), (12, 3), (15, 6), (13, 11), (8, 13), (3, 13)], WOOD[0])
    draw.polygon([(1, 8), (6, 5), (12, 4), (14, 6), (10, 9), (4, 10)], WOOD[4])
    draw.polygon([(2, 9), (5, 11), (10, 10), (14, 7), (12, 10), (8, 12), (4, 12)], WOOD[2])
    draw.line([(4, 9), (10, 7), (12, 5)], WOOD[1])
    draw.line([(6, 6), (8, 7), (11, 6)], WOOD[3])
    draw.line([(6, 10), (9, 9), (12, 7)], WOOD[1])


def engine(draw):
    draw.polygon([(1, 8), (7, 4), (13, 5), (14, 11), (10, 14), (2, 12)], STEEL[0])
    draw.polygon([(2, 8), (7, 5), (12, 6), (8, 9)], STEEL[4])
    draw.polygon([(3, 9), (8, 10), (8, 12), (3, 11)], STEEL[2])
    draw.polygon([(9, 9), (13, 7), (13, 11), (9, 13)], STEEL[1])
    for x, y in ((4, 7), (7, 6), (10, 5)):
        draw.rectangle((x, y - 2, x + 1, y), fill=STEEL[3], outline=STEEL[2])
    draw.rectangle((5, 2, 6, 5), fill=STEEL[0])
    draw.ellipse((10, 7, 15, 12), fill=STEEL[0], outline=STEEL[3])
    draw.point((12, 9), fill=STEEL[4])


def helm(draw):
    draw.polygon([(4, 13), (6, 11), (10, 11), (12, 13), (10, 15), (4, 15)], WOOD[0])
    draw.polygon([(5, 13), (10, 12), (11, 13), (9, 14), (5, 14)], WOOD[2])
    draw.rectangle((7, 7, 8, 13), fill=WOOD[3])
    draw.ellipse((2, 1, 13, 11), outline=WOOD[0], width=2)
    draw.arc((3, 1, 12, 10), 195, 355, WOOD[4], width=2)
    draw.line([(4, 4), (10, 8)], WOOD[3], width=2)
    draw.line([(10, 3), (5, 9)], WOOD[3], width=2)
    draw.rectangle((7, 5, 8, 6), fill=STEEL[3])


def alternator(draw):
    draw.polygon([(2, 7), (6, 3), (11, 4), (14, 7), (13, 12), (9, 14), (3, 11)], STEEL[0])
    draw.polygon([(3, 7), (7, 4), (11, 5), (9, 8), (5, 9)], STEEL[3])
    draw.polygon([(4, 8), (8, 9), (9, 13), (4, 11)], STEEL[2])
    draw.line([(5, 8), (8, 11)], "#b17c53", width=2)
    draw.ellipse((9, 6, 15, 12), fill=STEEL[1], outline=STEEL[4])
    draw.rectangle((11, 8, 13, 10), fill=STEEL[0])
    draw.point((12, 9), fill=STEEL[3])


def belt(draw):
    draw.line([(3, 10), (2, 7), (4, 4), (9, 2), (12, 3), (13, 6), (11, 9), (6, 12), (3, 10)],
              STEEL[0], width=3)
    draw.line([(3, 7), (5, 5), (9, 3), (12, 4), (12, 6), (10, 8), (6, 11), (4, 10)], STEEL[2])
    draw.line([(4, 10), (6, 11), (9, 9)], STEEL[1])


def vessel_study(equipped):
    image = Image.new("RGB", (460, 290), "#527789")
    draw = ImageDraw.Draw(image)

    def point(x, y, z):
        return int(235 + 31 * x + 18 * z), int(170 + 9 * x - 33 * y - 10 * z)

    def box(x, y, z, dx, dy, dz, colors):
        for coords, fill in (
            ([(x, y, z), (x, y + dy, z), (x + dx, y + dy, z), (x + dx, y, z)], colors[0]),
            ([(x + dx, y, z), (x + dx, y + dy, z), (x + dx, y + dy, z + dz), (x + dx, y, z + dz)], colors[1]),
            ([(x, y + dy, z), (x + dx, y + dy, z), (x + dx, y + dy, z + dz), (x, y + dy, z + dz)], colors[2]),
        ):
            draw.polygon([point(*coord) for coord in coords], fill, outline=colors[0])

    box(-2.25, -.55, -3.5, 4.5, .55, 7, WOOD[1:4])
    for z in range(-3, 4):
        draw.line([point(-2.25, .005, z - .5), point(2.25, .005, z - .5)], WOOD[2])
    box(-1.8, -.45, -4.5, 3.6, .65, 1, WOOD[0:3])
    box(-1.8, -.45, 3.5, 3.6, .65, .5, WOOD[0:3])
    box(-1.15, -.35, 4, 2.3, .6, .5, WOOD[0:3])
    for x in (-2.5, 2.25):
        box(x, -.35, .75, .25, .63, 2.75, WOOD[0:3])
        box(x, -.35, -3.5, .25, .63, 2.75, WOOD[0:3])
    if equipped:
        box(-.12, 0, 2.88, .24, .80, .24, WOOD[1:4])
        cx, cy = point(0, .8, 2.86)
        draw.ellipse((cx - 9, cy - 10, cx + 9, cy + 10), outline=WOOD[4], width=3)
        draw.line((cx - 7, cy, cx + 7, cy), WOOD[3], width=2)
        draw.line((cx, cy - 8, cx, cy + 8), WOOD[3], width=2)
        box(-1.43, 0, -1.43, .86, .875, .86, WOOD[1:4])
        box(.5, 0, -1.5, 1, 1, 1, STEEL[1:4])
        box(.5, 0, -2.5, 1, 1, 1, ("#3f472d", "#56613e", "#687b42"))
        box(-.35, 0, -3.38, .7, .47, .64, STEEL[1:4])
        for x in (-.32, -.09, .14):
            box(x, .47, -3.29, .18, .19, .48, STEEL[1:4])
        box(.72, 0, -3.28, .56, .6, .56, STEEL[1:4])
        for y in (.20, .52):
            draw.line([point(0, y, -3.5), point(1, y, -3.5)], STEEL[0], width=3)
    return image


if __name__ == "__main__":
    source = ARTWORK / "source" / "expedition"
    preview = ARTWORK / "previews"
    source.mkdir(parents=True, exist_ok=True)
    preview.mkdir(exist_ok=True)
    atlas = item_atlas()
    atlas.save(source / "items.png")
    atlas.crop((0, 0, 80, 16)).resize((640, 128), Image.Resampling.NEAREST).save(preview / "expedition-items.png")
    vessel_study(False).save(preview / "expedition-empty.png")
    vessel_study(True).save(preview / "expedition-equipped.png")
