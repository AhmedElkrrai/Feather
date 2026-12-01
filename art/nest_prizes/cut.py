"""Run it from anywhere: python art/nest_prizes/cut.py [out_folder] (needs Pillow).

Cuts the nest prizes out of the two sheets (set a and set b, the two choices of each) and the string of fairy lights,
all drawn on white, and writes each as a transparent PNG into out_folder (art/nest_prizes/cut by default)."""
import os
import sys
from PIL import Image, ImageDraw, ImageFilter, ImageChops

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, 'cut')
os.makedirs(OUT, exist_ok=True)

# name -> box on the sheet (left, top, right, bottom)
BOXES = {
    'set_a.png': {'lantern': (305, 0, 450, 245), 'basket': (800, 68, 1032, 305), 'mushrooms': (252, 303, 505, 520),
                  'books': (755, 382, 1042, 770), 'chime': (280, 578, 472, 822)},
    'set_b.webp': {'lantern': (285, 0, 500, 385), 'basket': (742, 40, 1148, 352), 'mushrooms': (32, 386, 355, 697),
                   'books': (452, 543, 842, 782), 'chime': (920, 352, 1180, 748)},
    'fairy_lights.png': {'lights': (0, 130, 1536, 560)},
}


def cut(piece):
    """White to transparent: the white the border reaches, and large white patches shut in by outlines."""
    piece = piece.convert('RGB')
    w, h = piece.size
    darkest = ImageChops.darker(ImageChops.darker(piece.getchannel(0), piece.getchannel(1)), piece.getchannel(2))
    white = darkest.point(lambda p: 255 if p > 236 else 0)
    edge = [(x, y) for x in range(0, w, 6) for y in (0, h - 1)] + [(x, y) for y in range(0, h, 6) for x in (0, w - 1)]
    for point in edge:
        if white.getpixel(point) == 255:
            ImageDraw.floodfill(white, point, 128, thresh=0)
    data = bytearray(white.tobytes())
    at = data.find(bytes([255]))
    tries = 0
    while at >= 0 and tries < 160:
        ImageDraw.floodfill(white, (at % w, at // w), 64, thresh=0)
        size = white.histogram()[64]
        ImageDraw.floodfill(white, (at % w, at // w), 128 if size > 150 else 200, thresh=0)
        data = bytearray(white.tobytes())
        at = data.find(bytes([255]), at)
        tries += 1
    solid = white.point(lambda p: 0 if p == 128 else 255)
    solid = solid.filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(0.6))
    out = piece.convert('RGBA')
    out.putalpha(solid)
    return out.crop(solid.point(lambda p: 255 if p > 40 else 0).getbbox())


for sheet_name, boxes in BOXES.items():
    sheet = Image.open(os.path.join(HERE, sheet_name)).convert('RGB')
    suffix = {'set_a.png': '_a', 'set_b.webp': '_b'}.get(sheet_name, '')
    for name, box in boxes.items():
        piece = cut(sheet.crop(box))
        piece.save(os.path.join(OUT, name + suffix + '.png'))
        print(name + suffix, piece.size)
