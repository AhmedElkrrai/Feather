"""Run it from anywhere: python art/nest_prizes/make_garlands.py (needs Pillow).

Cuts the garlands (see cut_garlands.py) and writes the app's pictures into res/drawable-nodpi: nest_bunting_<1..3>.webp and
nest_lights_<1..3>.webp (choice 0 of each is the original: the flags the app draws itself, and nest_fairy_lights.webp),
and the 160 x 160 choice squares dress_thumb_bunting_<0..3>.webp and dress_thumb_lights_<0..3>.webp."""
import os
import sys
import tempfile
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
ROOT = os.path.dirname(os.path.dirname(HERE))
RES = os.path.join(ROOT, 'app', 'src', 'main', 'res', 'drawable-nodpi')

# the choice -> (sheet, row) it is cut from
BUNTING = [('b', 1), ('b', 2), ('b', 3)]
LIGHTS = [('a', 4), ('b', 5), ('b', 6)]


def thumb(im, name):
    square = Image.new('RGBA', (160, 160), (0, 0, 0, 0))
    small = im.copy()
    small.thumbnail((148, 148), Image.LANCZOS)
    square.paste(small, ((160 - small.width) // 2, (160 - small.height) // 2))
    square.save(os.path.join(RES, name + '.webp'), 'WEBP', quality=90, method=6)


def original_bunting():
    """The flags the app draws itself, drawn the same way: a sagging string with eight flags in three colors."""
    scale = 8
    w, h = 160 * scale, 50 * scale
    im = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    start, end, sag = (0, 4 * scale), (w, 2 * scale), 20 * scale
    control = ((start[0] + end[0]) / 2, (start[1] + end[1]) / 2 + 2 * sag)
    colors = [(232, 130, 111, 255), (255, 199, 107, 255), (169, 212, 245, 255)]
    point = lambda t: ((1 - t) ** 2 * start[0] + 2 * (1 - t) * t * control[0] + t * t * end[0],
                       (1 - t) ** 2 * start[1] + 2 * (1 - t) * t * control[1] + t * t * end[1])
    d.line([point(i / 80) for i in range(81)], fill=(140, 106, 79, 255), width=round(1.2 * scale))
    for i in range(8):
        x, y = point((i + 0.5) / 8)
        d.polygon([(x - 6 * scale, y), (x + 6 * scale, y), (x, y + 14 * scale)], fill=colors[i % 3])
    return im.crop(im.getbbox())


if __name__ == '__main__':
    import cut_garlands
    with tempfile.TemporaryDirectory() as out:
        sys.argv = ['cut_garlands.py', out]
        cut_garlands.OUT = out
        runpy_main = cut_garlands
        # cut every row of both sheets, then keep the chosen ones
        for name, centres in cut_garlands.ROWS.items():
            sheet = Image.open(os.path.join(HERE, f'garlands_{name}.png')).convert('RGB')
            luma, mask = cut_garlands.shapes(sheet)
            rows = [Image.new('L', sheet.size, 0) for _ in centres]
            from PIL import ImageChops
            for mine, middle, area in cut_garlands.pieces(mask):
                row = min(range(len(centres)), key=lambda n: abs(centres[n] - middle))
                rows[row] = ImageChops.lighter(rows[row], mine)
            for n, region in enumerate(rows):
                cut_garlands.finish(sheet, luma, region).save(os.path.join(out, f'{name}_{n + 1}.png'))

        thumb(original_bunting(), 'dress_thumb_bunting_0')
        thumb(Image.open(os.path.join(RES, 'nest_fairy_lights.webp')).convert('RGBA'), 'dress_thumb_lights_0')
        for thing, picks in (('bunting', BUNTING), ('lights', LIGHTS)):
            for choice, (sheet_name, row) in enumerate(picks, start=1):
                im = Image.open(os.path.join(out, f'{sheet_name}_{row}.png')).convert('RGBA')
                im.save(os.path.join(RES, f'nest_{thing}_{choice}.webp'), 'WEBP', quality=90, method=6)
                thumb(im, f'dress_thumb_{thing}_{choice}')
                print(f'nest_{thing}_{choice}', im.size, 'height per width', round(im.height / im.width, 4))
