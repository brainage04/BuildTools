#!/usr/bin/env python3
"""Draws the BuildTools icon from the textures in a Minecraft 26.3 client jar.

    python3 render.py <minecraft 26.3 client jar>
"""
import sys
import zipfile
from pathlib import Path

from pngio import Img, decode_png, scale, write_png

ROOT = Path(__file__).resolve().parents[3]
TEXTURES = "assets/minecraft/textures/"
SIZE = 16
LAST = SIZE - 1
CORNER = 6
BLOCK_BRIGHTNESS = 0.62
WAND_OUTLINE = (20, 22, 48, 255)
# SelectionRenderer's colours: green for Pos 1, red for Pos 2, white for the box.
FIRST = (0x55, 0xFF, 0x55, 0xFF)
SECOND = (0xFF, 0x55, 0x55, 0xFF)
BOX = (0xFF, 0xFF, 0xFF, 0xFF)
OUTPUTS = {
    "docs/icon/icon.png": 1024,
    "docs/icon/icon-128.png": 128,
    "common/src/main/resources/assets/buildtools/icon.png": 128,
}


def texture(jar, name):
    return decode_png(jar.read(TEXTURES + name))[0]


def drawn_pixels(image):
    return {(x, y): image.get(x, y) for y in range(image.h) for x in range(image.w) if image.get(x, y)[3]}


def draw(jar):
    icon = Img(SIZE, SIZE)
    for (x, y), (r, g, b, a) in drawn_pixels(texture(jar, "block/stone_bricks.png")).items():
        icon.set(x, y, (*(int(c * BLOCK_BRIGHTNESS) for c in (r, g, b)), a))

    wand = drawn_pixels(texture(jar, "item/breeze_rod.png"))
    for x, y in wand:
        for neighbour in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            icon.set(*neighbour, WAND_OUTLINE)
    for (x, y), rgba in wand.items():
        icon.set(x, y, rgba)

    for i in range(SIZE):
        for x, y in ((i, 0), (i, LAST), (0, i), (LAST, i)):
            icon.set(x, y, BOX)
    for i in range(CORNER):
        icon.set(0, LAST - i, FIRST)
        icon.set(i, LAST, FIRST)
        icon.set(LAST - i, 0, SECOND)
        icon.set(LAST, i, SECOND)
    return icon


def main():
    if len(sys.argv) != 2:
        sys.exit("usage: render.py <minecraft 26.3 client jar>")
    with zipfile.ZipFile(sys.argv[1]) as jar:
        icon = draw(jar)
    for path, size in OUTPUTS.items():
        write_png(ROOT / path, scale(icon, size // SIZE))


if __name__ == "__main__":
    main()
