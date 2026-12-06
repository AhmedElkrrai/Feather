"""Run it from anywhere: python art/nest_prizes/cut_garlands.py [out_folder] (needs Pillow).

Cuts the buntings and the strings of fairy lights out of garlands_a.png and garlands_b.png (six on each, one to a row,
drawn on white) and writes each as a transparent PNG, <sheet>_<row>.png, into out_folder (art/nest_prizes/cut by default).
A piece is whatever its dark outline shuts in, so the white of the sheet goes, and so does any soft glow."""
import os
import sys
from PIL import Image, ImageDraw, ImageFilter, ImageChops

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, 'cut')

# where the middle of each row is, down the sheet
ROWS = {'a': [165, 395, 650, 905, 1130, 1385], 'b': [130, 380, 635, 890, 1110, 1365]}


def shapes(sheet):
    """The mask of everything the outlines shut in, and its pieces (each a list of points to flood from)."""
    luma = sheet.convert('L')
    w, h = sheet.size
    ink = luma.point(lambda p: 255 if p < 105 else 0)
    shut = ink.filter(ImageFilter.MaxFilter(5))
    for point in [(x, y) for x in range(0, w, 4) for y in (0, h - 1)] + [(x, y) for y in range(0, h, 4) for x in (0, w - 1)]:
        if shut.getpixel(point) == 0:
            ImageDraw.floodfill(shut, point, 128, thresh=0)
    return luma, shut.point(lambda p: 0 if p == 128 else 255)


def pieces(mask):
    """Every connected shape larger than a speck, as (mask of it alone, its middle's height)."""
    w, h = mask.size
    work = mask.copy()
    found = []
    data = bytearray(work.tobytes())
    at = data.find(bytes([255]))
    while at >= 0:
        seed = (at % w, at // w)
        ImageDraw.floodfill(work, seed, 100, thresh=0)
        mine = work.point(lambda p: 255 if p == 100 else 0)
        box = mine.getbbox()
        area = work.histogram()[100]
        ImageDraw.floodfill(work, seed, 0, thresh=0)
        if area >= 500:
            found.append((mine, (box[1] + box[3]) / 2, area))
        data = bytearray(work.tobytes())
        at = data.find(bytes([255]), at)
    return found


def finish(sheet, luma, region):
    # back to the outline's own width, then the pale rim the white left on its edge goes
    region = region.filter(ImageFilter.MinFilter(5))
    core = region.filter(ImageFilter.MinFilter(5))
    pale = luma.point(lambda p: 255 if p > 150 else 0)
    region = ImageChops.subtract(region, ImageChops.subtract(pale, core)).filter(ImageFilter.GaussianBlur(0.7))
    out = sheet.convert('RGBA')
    out.putalpha(region)
    return out.crop(region.point(lambda p: 255 if p > 40 else 0).getbbox())


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    for name, centres in ROWS.items():
        sheet = Image.open(os.path.join(HERE, f'garlands_{name}.png')).convert('RGB')
        luma, mask = shapes(sheet)
        rows = [Image.new('L', sheet.size, 0) for _ in centres]
        for mine, middle, area in pieces(mask):
            row = min(range(len(centres)), key=lambda n: abs(centres[n] - middle))
            rows[row] = ImageChops.lighter(rows[row], mine)
        for n, region in enumerate(rows):
            piece = finish(sheet, luma, region)
            piece.save(os.path.join(OUT, f'{name}_{n + 1}.png'))
            print(f'{name}_{n + 1}', piece.size, 'height per width', round(piece.height / piece.width, 3))
