"""Builds the app icon and the opening screen's picture from the PixelLab art in design/pictures/icon.

Run it from anywhere with: python3 tools/icon.py (needs numpy and pillow)
Android takes an icon as separate layers, so it can crop them to any shape and slide them around.
"""
import os
import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ART = os.path.join(ROOT, 'design/pictures/icon')
RES = os.path.join(ROOT, 'app/src/main/res/drawable-xxxhdpi')

ICON = 108              # Android's size for an icon layer. Only the middle 66 is sure to show
ICON_SCALE = 4          # xxxhdpi, the sharpest phones. Android shrinks it for the rest
OPENING = 192           # the middle two thirds show, as a circle just big enough for the hearth
OPENING_SCALE = 6       # Android wants 288dp, which is 1152 pixels at xxxhdpi

# The app's own greens, from a soft light behind the door out to dusk
GREENS = np.array([[0x2E, 0x51, 0x42], [0x1C, 0x3A, 0x2D], [0x12, 0x29, 0x1F], [0x0C, 0x1D, 0x16]], 'uint8')
GLOW_RADIUS = 52
# The same dither pattern as tools/backgrounds.py
BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16 + 1/32


def centered(name, size):
    """The art in the middle of an empty square, going by what's drawn and not by its canvas."""
    art = Image.open(os.path.join(ART, name)).convert('RGBA')
    art = art.crop(art.getbbox())
    out = Image.new('RGBA', (size, size))
    out.alpha_composite(art, ((size - art.width) // 2, (size - art.height) // 2))
    return out


def dusk():
    y, x = np.mgrid[0:ICON, 0:ICON]
    middle = (ICON - 1) / 2
    distance = np.clip(np.hypot(x - middle, y - middle) / GLOW_RADIUS, 0, 1)
    steps = len(GREENS) - 1
    dither = np.tile(BAYER, (ICON // 4, ICON // 4))
    return Image.fromarray(GREENS[np.clip(np.floor(distance * steps + dither), 0, steps).astype(int)])


def one_color(door):
    """For themed icons. Android swaps in its own color and only keeps how see-through each pixel is."""
    art = np.array(door)
    light = art[..., :3] @ [.3, .59, .11]
    alpha = np.select([light > 140, light > 85, light > 40], [255, 170, 80], 0)
    out = np.full(art.shape, 255, 'uint8')
    out[..., 3] = np.where(art[..., 3] > 0, alpha, 0)
    return Image.fromarray(out)


def save(art, name, scale):
    size = (art.width * scale, art.height * scale)
    art.resize(size, Image.Resampling.NEAREST).save(os.path.join(RES, name), optimize=True)


if __name__ == '__main__':
    os.makedirs(RES, exist_ok=True)
    door = centered('door.png', ICON)
    save(dusk(), 'ic_launcher_background.png', ICON_SCALE)
    save(door, 'ic_launcher_foreground.png', ICON_SCALE)
    save(one_color(door), 'ic_launcher_monochrome.png', ICON_SCALE)
    save(centered('opening.png', OPENING), 'opening_hearth.png', OPENING_SCALE)
