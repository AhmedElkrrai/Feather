"""Run it from anywhere: python art/owl_preen/make_preen.py (needs Pillow).

Cuts the six frames of the wing preen out of sheet.webp (3 columns, 2 rows, on white) and writes them as 512 x 512 layers,
res/drawable-nodpi/owl_wing_preen_0..5.webp, laid out like the owl's own layers: the same size owl with its feet in the
same place, so a frame can replace the resting owl."""
import os
from PIL import Image, ImageDraw, ImageFilter, ImageChops

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
RES = os.path.join(ROOT, 'app', 'src', 'main', 'res', 'drawable-nodpi')
SIZE = 512
# The sheet does not draw the owl the same size in every picture, which made it flicker. Each picture's size and shift that
# lay its feet (and its head) over the first one's, measured about the middle of the feet: (size, right, down)
FIT = {1: (0.9675, 0, 1), 2: (0.9625, 0, 1), 3: (0.9575, 12, 1), 4: (0.954, 12, 1), 5: (0.9725, 0, 1)}
FEET_MIDDLE = (252.5, 460)
IDLE = ('owl_body_back', 'owl_body', 'owl_wing', 'owl_chest', 'owl_head', 'owl_eyes_open')


def cut(cell):
    """White to transparent: only the white the border can reach, so light parts inside the outline stay."""
    cell = cell.convert('RGB')
    w, h = cell.size
    darkest = ImageChops.darker(ImageChops.darker(cell.getchannel(0), cell.getchannel(1)), cell.getchannel(2))
    white = darkest.point(lambda p: 255 if p > 232 else 0)
    for x in range(0, w, 8):
        for y in (0, h - 1):
            if white.getpixel((x, y)) == 255:
                ImageDraw.floodfill(white, (x, y), 128, thresh=0)
    for y in range(0, h, 8):
        for x in (0, w - 1):
            if white.getpixel((x, y)) == 255:
                ImageDraw.floodfill(white, (x, y), 128, thresh=0)
    # background shut in by the outline (between the legs): any large white patch left. Small ones are highlights and stay.
    label = 0
    while label < 100:
        found = white.point(lambda p: 255 if p == 255 else 0).getbbox()
        if found is None:
            break
        x0, y0, x1, _ = found
        x = next(x for x in range(x0, x1) if white.getpixel((x, y0)) == 255)
        ImageDraw.floodfill(white, (x, y0), 64, thresh=0)
        if white.histogram()[64] > 120:
            ImageDraw.floodfill(white, (x, y0), 128, thresh=0)
        else:
            ImageDraw.floodfill(white, (x, y0), 200, thresh=0)
        label += 1
    solid = white.point(lambda p: 0 if p == 128 else 255)
    solid = solid.filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(0.6))
    out = cell.convert('RGBA')
    out.putalpha(solid)
    return out


def opaque(im):
    return im.getchannel('A').point(lambda p: 255 if p > 128 else 0)


def bbox(im):
    return opaque(im).getbbox()


def feet(im):
    """The middle (x) and the bottom (y) of the feet: the lowest rows of the left two thirds, where neither the fanned wing
    nor the fallen feather reaches."""
    x0, y0, x1, y1 = bbox(im)
    region = opaque(im).crop((x0, y0, x0 + int((x1 - x0) * 0.66), y1))
    low = region.getbbox()[3]
    band = region.crop((0, low - max(6, (y1 - y0) // 16), region.width, low))
    b = band.getbbox()
    px = band.load()
    sx = n = 0
    for y in range(band.height):
        for x in range(b[0], b[2]):
            if px[x, y]:
                sx += x
                n += 1
    return x0 + sx / n, y0 + low


idle = Image.new('RGBA', (SIZE, SIZE), (0, 0, 0, 0))
for name in IDLE:
    idle.alpha_composite(Image.open(os.path.join(RES, name + '.png')).convert('RGBA').resize((SIZE, SIZE), Image.LANCZOS))
ix0, iy0, ix1, iy1 = bbox(idle)
idle_feet = feet(idle)

sheet = Image.open(os.path.join(HERE, 'sheet.webp')).convert('RGB')
cw, ch = sheet.width // 3, sheet.height // 2
frames = [cut(sheet.crop((c * cw, r * ch, (c + 1) * cw, (r + 1) * ch))) for r in range(2) for c in range(3)]

# one scale for all, so the owl does not change size: the first (resting) frame as tall as the resting owl
first = bbox(frames[0])
scale = (iy1 - iy0) / (first[3] - first[1])
print('scale', round(scale, 3), 'resting owl', (ix0, iy0, ix1, iy1), 'feet', [round(v) for v in idle_feet])

for n, frame in enumerate(frames):
    fx, fy = feet(frame.resize((round(frame.width * scale), round(frame.height * scale)), Image.LANCZOS))
    size, right, down = FIT.get(n, (1.0, 0, 0))
    frame = frame.resize((round(frame.width * scale * size), round(frame.height * scale * size)), Image.LANCZOS)
    layer = Image.new('RGBA', (SIZE, SIZE), (0, 0, 0, 0))
    cx, cy = FEET_MIDDLE
    dx = round(cx + size * (round(idle_feet[0] - fx) - cx) + right)
    dy = round(cy + size * (round(idle_feet[1] - fy) - cy) + down)
    layer.paste(frame, (dx, dy))
    kept = bbox(layer)
    lost = sum(opaque(frame).histogram()[255:]) - sum(opaque(layer).histogram()[255:])
    layer.save(os.path.join(RES, f'owl_wing_preen_{n}.webp'), 'WEBP', quality=90, method=6)
    print(n, 'moved', (dx, dy), 'covers', kept, 'cut off', lost)
