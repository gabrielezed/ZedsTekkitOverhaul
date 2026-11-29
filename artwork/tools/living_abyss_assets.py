"""Author the seven Living Abyss atlas cells and their pixel-art review sheet."""
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ATLAS = ROOT / "source/abyssal/materials.png"


def cell(atlas, index):
    x, y = 16 * (index % 16), 16 * (index // 16)
    return atlas.crop((x, y, x + 16, y + 16))


def bark(stone):
    image = Image.new("RGBA", (16, 16))
    ribs = (0, 1, -1, 0, 2, 1, 0, -1, 0, 1, 2, 0, -1, 1, 0, -1)
    for y in range(16):
        for x in range(16):
            deviation = (stone.getpixel((x, y))[1] - 61) // 8
            channel = (x + (1 if y in (3, 4, 5, 6, 7, 12, 13) else 0)) % 16
            grain = ribs[channel] * 6 + deviation
            image.putpixel((x, y), (30 + grain, 44 + grain, 47 + grain, 255))
    draw = ImageDraw.Draw(image)
    draw.line([(3, 1), (3, 5), (4, 6), (4, 9)], fill=(26, 36, 37))
    draw.line([(10, 8), (9, 11), (9, 14), (8, 15)], fill=(30, 45, 45))
    return image


def cut_end(side):
    image = side.transpose(Image.Transpose.TRANSPOSE)
    draw = ImageDraw.Draw(image)
    for shape, color in (
        ([(2, 5), (5, 2), (10, 2), (14, 6), (13, 11), (9, 14), (4, 12)], (44, 62, 60)),
        ([(4, 6), (7, 4), (11, 5), (12, 9), (9, 12), (5, 10)], (34, 49, 50)),
        ([(6, 7), (8, 6), (10, 8), (9, 10), (7, 9)], (55, 70, 64)),
    ):
        draw.line(shape + shape[:1], fill=color)
    return image


def crown():
    image = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(image)
    draw.line([(7, 15), (8, 11), (7, 6), (8, 2)], fill=(46, 73, 67), width=2)
    for shape, color in (
        ([(7, 12), (3, 10), (1, 6), (3, 7), (6, 8), (8, 10)], (43, 64, 60)),
        ([(8, 11), (11, 8), (15, 8), (13, 11), (10, 12)], (56, 76, 64)),
        ([(7, 8), (4, 7), (2, 3), (6, 4), (8, 7)], (54, 75, 65)),
        ([(8, 7), (9, 4), (13, 1), (13, 4), (10, 7)], (42, 66, 66)),
        ([(7, 5), (5, 2), (6, 0), (9, 1), (9, 3)], (64, 85, 73)),
        ([(7, 15), (3, 15), (2, 13), (5, 13)], (34, 61, 63)),
    ):
        draw.polygon(shape, fill=color)
    for start, stop in (((2, 7), (7, 11)), ((9, 11), (13, 9)), ((3, 4), (7, 7)), ((9, 5), (12, 2))):
        draw.line([start, stop], fill=(74, 91, 76))
    return image


def chimney(stone):
    image = Image.new("RGBA", (16, 16))
    random = Random(6581)
    for y in range(16):
        for x in range(16):
            rock = (stone.getpixel((x, y))[1] - 64) // 3 + random.randrange(-3, 4)
            bands = (1, 7, 10, 3, -7, -2, 1, -3, 4, 11, 7, 1, -3, 2, -2, 0)
            deposit = bands[(y + (x // 4) % 2) & 15]
            image.putpixel((x, y), (48 + rock + deposit, 56 + rock + deposit // 2, 58 + rock, 255))
    return image


def opening(side):
    image = side.copy()
    draw = ImageDraw.Draw(image)
    draw.polygon([(3, 5), (7, 3), (11, 4), (13, 7), (12, 11), (8, 13), (4, 11), (2, 8)], fill=(82, 86, 78))
    draw.polygon([(5, 6), (8, 5), (11, 6), (11, 10), (8, 12), (5, 10), (4, 8)], fill=(24, 33, 36))
    draw.line([(5, 9), (7, 10), (9, 9)], fill=(47, 55, 53))
    return image


def skeletal_shell(shellstone):
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            red, green, blue, _ = shellstone.getpixel((x, y))
            grain = (red + green + blue - 220) // 7
            lamina = (0, 8, 5, -6, -10, -5, 4, 10)[(y + (x + 1) // 5) % 8]
            image.putpixel((x, y), (126 + grain + lamina, 123 + grain + lamina, 103 + grain + lamina, 255))
    draw = ImageDraw.Draw(image)
    draw.line([(0, 5), (3, 5), (5, 6), (7, 6), (8, 7)], fill=(91, 93, 83))
    draw.line([(8, 10), (9, 11), (13, 11), (15, 12)], fill=(151, 140, 115))
    return image


def reef_coral(petrified):
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            red, green, blue, _ = petrified.getpixel((x, y))
            matrix = (red + green + blue - 240) // 6
            tissue = 5 if y < 2 or (x + y * 3) % 7 < 3 else -7
            image.putpixel((x, y), (117 + matrix + tissue, 79 + matrix + tissue, 75 + matrix + tissue, 255))
    draw = ImageDraw.Draw(image)
    for x, y in ((2, 2), (6, 10), (11, 4), (14, 13), (0, 7), (9, 0), (3, 14)):
        draw.point((x, y), fill=(74, 55, 59))
        draw.point((x - 1, y - 1), fill=(142, 104, 94))
    return image


def main():
    atlas = Image.open(ATLAS).convert("RGBA")
    trunk = bark(cell(atlas, 0))
    vent = chimney(cell(atlas, 0))
    tiles = (trunk, cut_end(trunk), crown(), vent, opening(vent), skeletal_shell(cell(atlas, 2)),
             reef_coral(cell(atlas, 3)))
    labels = ("Abysswood bark", "Cut end", "Crown fronds", "Vent crust", "Vent opening", "Fossil ribs", "Reef branches")
    preview = Image.new("RGB", (1032, 174), (28, 49, 55))
    draw = ImageDraw.Draw(preview)
    for offset, (tile, label) in enumerate(zip(tiles, labels)):
        atlas.paste(tile, ((25 + offset) % 16 * 16, 16))
        display = tile.resize((112, 112), Image.Resampling.NEAREST)
        preview.paste(display, (18 + offset * 146, 16), display)
        draw.text((18 + offset * 146, 140), label, fill=(196, 211, 204))
    atlas.save(ATLAS)
    directory = ROOT / "previews"
    directory.mkdir(exist_ok=True)
    preview.save(directory / "living-abyss-tiles.png")


if __name__ == "__main__":
    main()
