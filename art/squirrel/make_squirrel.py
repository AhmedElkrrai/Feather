"""Run it from anywhere: python art/squirrel/make_squirrel.py (needs Pillow).
Cuts the squirrel sprites out of the generated sheets in art/squirrel/source and writes (1) the sprites as WebP into the app's drawable-nodpi
and (2) the timeline of each animation as a Kotlin file. Layers are (sprite, x, y, alpha percent, scale per mille) on a
900 x 290 stage whose ground line is at y 266."""
import os, math
from PIL import Image, ImageDraw, ImageFilter, ImageChops

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
SRC = os.path.join(HERE, 'source') + os.sep
RES = os.path.join(ROOT, 'app', 'src', 'main', 'res', 'drawable-nodpi') + os.sep
KT = os.path.join(ROOT, 'app', 'src', 'main', 'java', 'com', 'elkrrai', 'feather', 'ui', 'brand', 'scenes', 'SquirrelTimelines.kt')
FF = bytes([255])


def cutout(cell):
    cell = cell.convert('RGB')
    w, h = cell.size
    mx = ImageChops.lighter(ImageChops.lighter(cell.getchannel(0), cell.getchannel(1)), cell.getchannel(2))
    content = mx.point(lambda p: 255 if p > 22 else 0)
    bg = content.point(lambda p: 255 - p)
    for pt in [(0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1)]:
        if bg.getpixel(pt) == 255:
            ImageDraw.floodfill(bg, pt, 128, thresh=0)
    solid = bg.point(lambda p: 0 if p == 128 else 255)
    solid = solid.filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(0.8))
    out = cell.convert('RGBA')
    out.putalpha(solid)
    return out


def bbox(im):
    return im.getchannel('A').point(lambda p: 255 if p > 40 else 0).getbbox()


def keep_large(im, min_area=500):
    a = im.getchannel('A').point(lambda p: 255 if p > 40 else 0)
    w, h = a.size
    lab = a.copy(); data = bytearray(lab.tobytes()); pos = 0; label = 0; drop = []
    while True:
        i = data.find(FF, pos)
        if i < 0 or label > 240:
            break
        label += 1
        ImageDraw.floodfill(lab, (i % w, i // w), label, thresh=0)
        data = bytearray(lab.tobytes()); pos = i
        if lab.histogram()[label] < min_area:
            drop.append(label)
    if drop:
        kill = lab.point(lambda p: 0 if p in drop else 255)
        alpha = ImageChops.multiply(im.getchannel('A'), kill.filter(ImageFilter.MaxFilter(5)))
        im = im.copy(); im.putalpha(alpha)
    return im


def scaled(im, f):
    return im.resize((max(1, round(im.width * f)), max(1, round(im.height * f))), Image.LANCZOS)


TARGET = 240.0
W, H, GROUND = 900, 290, 266
L = 230
RUN_GROUND = 267

sprites = {}      # name -> (image, (bx, by) the crop's offset inside the full cell)


def register(name, im):
    bb = bbox(im)
    sprites[name] = (im.crop(bb), (bb[0], bb[1]), im.size)
    return name


# ---- animation one: runs in, brakes, sits, sets the acorn down, digs, hides it, covers the hole
sheet = Image.open(SRC + 'run.webp').convert('RGB')
cw, ch = sheet.width // 3, sheet.height // 3
run = [register(f'sq_run_{i}', keep_large(cutout(sheet.crop((c * cw, r * ch, (c + 1) * cw, (r + 1) * ch)))))
       for i, (r, c) in enumerate((r, c) for r in range(3) for c in range(3))]
sheet = Image.open(SRC + 'brake_sit.webp').convert('RGB')
half = sheet.width // 2
Eraw, Draw = cutout(sheet.crop((0, 0, half, sheet.height))), cutout(sheet.crop((half, 0, sheet.width, sheet.height)))
f_d = TARGET / (lambda b: b[3] - b[1])(bbox(Draw))
E = register('sq_brake', scaled(Eraw, f_d)); D = register('sq_sit', scaled(Draw, f_d))
sheet = Image.open(SRC + 'dig.webp').convert('RGB')
dw, dh = sheet.width // 3, sheet.height // 2
digraw = [keep_large(cutout(sheet.crop((c * dw, r * dh, (c + 1) * dw, (r + 1) * dh))), 300) for r in range(2) for c in range(3)]
f_g = TARGET / (lambda b: b[3] - b[1])(bbox(digraw[3]))
dig = [register(f'sq_dig_{i}', scaled(f, f_g)) for i, f in enumerate(digraw)]

# ---- animation two: appears, looks around, buries the acorn
look = []
for i in range(3):
    look.append(cutout(Image.open(SRC + f'look_{i}.png')))
f_l = TARGET / (lambda b: b[3] - b[1])(bbox(look[0]))
look = [register(f'sq_look_{i}', scaled(f, f_l)) for i, f in enumerate(look)]
sheet = Image.open(SRC + 'bury.webp').convert('RGB')
cw7 = sheet.width // 3
buryraw = [cutout(sheet.crop((i * cw7, 0, (i + 1) * cw7, sheet.height))) for i in range(3)]
f_b = TARGET / (lambda b: b[3] - b[1])(bbox(buryraw[2]))
bury = [register(f'sq_bury_{i}', scaled(f, f_b)) for i, f in enumerate(buryraw)]

def body_feature(im):
    """How big the hind quarters are and where their middle is (the lower half, the left 60 percent of the picture)."""
    w, h = im.size
    a = im.getchannel('A').point(lambda p: 255 if p > 128 else 0)
    reg = a.crop((0, int(h * 0.5), int(w * 0.6), h))
    px = reg.load()
    rw, rh = reg.size
    sx = sy = c = 0
    for y in range(rh):
        for x in range(rw):
            if px[x, y]:
                sx += x; sy += y; c += 1
    return c, sx / c, sy / c + int(h * 0.5)


anchor = {}      # name -> (x, y) of the picture's top-left on the stage, relative to the left edge of the scene and the ground


def normalise(group):
    """The poses of a group are drawn a little differently by the generator (a few percent bigger, a few pixels off), which makes the
    body jump when one replaces another. Scale each to the body size of the first and put its hind quarters in the same place."""
    ref = group[0]
    ref_im = sprites[ref][0]
    area0, cx0, cy0 = body_feature(ref_im)
    anchor[ref] = (0, -ref_im.size[1])
    for name in group[1:]:
        im, off, full = sprites[name]
        f = math.sqrt(area0 / body_feature(im)[0])
        im = scaled(im, f)
        area, cx, cy = body_feature(im)
        sprites[name] = (im, off, full)
        anchor[name] = (round(cx0 - cx), round(-ref_im.size[1] + cy0 - cy))
        print(name, 'scaled', round(f, 3), 'moved', anchor[name])


normalise(look)
normalise(bury)


def stage_centroid(name):
    _, cx, cy = body_feature(sprites[name][0])
    return anchor[name][0] + cx, anchor[name][1] + cy


# the buried-acorn poses are a side view and the looking ones a front view: put the hind quarters of the two groups in the same place
lx, ly = stage_centroid(look[0])
bx_, by_ = stage_centroid(bury[0])
for name in bury:
    anchor[name] = (anchor[name][0] + round(lx - bx_), anchor[name][1] + round(ly - by_))

names = list(sprites)
index = {n: i for i, n in enumerate(names)}
print(len(names), 'sprites')
for n, (im, off, full) in sprites.items():
    im.save(RES + n + '.webp', 'WEBP', quality=88, method=6)
    print(n, im.size)


def tl_pos(name, left=None, right=None, ground_row=None, cell_left=None, cell_ground=None):
    """Top-left of the sprite's crop on the stage, for a sprite stood with its (crop) left edge at [left]."""
    im, (bx, by), full = sprites[name]
    bb_h = im.size[1]
    x = left if left is not None else 0
    y = GROUND - (ground_row if ground_row is not None else by + bb_h) + by
    return (round(x), round(y))


steps = {'one': [], 'two': []}


def layer(name, x, y, alpha=100, scale=1000):
    return (index[name], round(x), round(y), int(alpha), int(scale))


def add(which, ms, *layers):
    steps[which].append((ms, layers))


def at_left(name, left, ground_row=None, alpha=100, scale=1000):
    if name in anchor:
        return layer(name, left + anchor[name][0], GROUND + anchor[name][1], alpha, scale)
    im, (bx, by), full = sprites[name]
    bottom = by + im.size[1]
    gr = ground_row if ground_row is not None else bottom
    return layer(name, left, GROUND - gr + by, alpha, scale)


def run_at(name, left):
    im, (bx, by), full = sprites[name]
    return layer(name, left, GROUND - RUN_GROUND + by)


def fade(which, a, b, ms, steps_n):
    # a and b are lambdas (alpha) -> layer
    for i in range(1, steps_n + 1):
        t = i / (steps_n + 1)
        add(which, ms // steps_n, a(round((1 - t) * 100)), b(round(t * 100)))


# ---------------- one
x = -440.0
n = 0
SPEED = 12.0
x_stop = L - 70
while x < x_stop - 160:
    add('one', 50, run_at(run[n % 9], x)); x += SPEED; n += 1
slide = 70.0
for i in range(8):
    ex = x + (1 - (1 - i / 7) ** 2) * slide
    add('one', 70, at_left(E, ex))
bl = ex
fade('one', lambda a: at_left(E, bl, sprites[E][1][1] + sprites[E][0].size[1] - 6, a), lambda a: at_left(D, L, None, a), 120, 2)
add('one', 650, at_left(D, L))
fade('one', lambda a: at_left(D, L, None, a), lambda a: at_left(dig[0], L, None, a), 140, 2)
for k, ms in ((0, 480), (1, 400), (2, 520), (3, 460), (4, 400), (5, 1400)):
    add('one', ms, at_left(dig[k], L))

# ---------------- two
def hold(name, ms):
    add('two', ms, at_left(name, L))


for i in range(1, 6):
    t = i / 6
    add('two', 70, at_left(look[0], L, None, round(t * 100), round((0.9 + 0.1 * t) * 1000)))
hold(look[0], 700)
hold(look[1], 950)            # a head turn is a cut: the body stays put
hold(look[2], 950)
hold(look[0], 550)
fade('two', lambda a: at_left(look[0], L, None, a), lambda a: at_left(bury[0], L, None, a), 200, 3)
hold(bury[0], 900)
hold(bury[1], 900)
hold(bury[2], 1700)


def kotlin_array(which):
    flat = []
    total = 0
    for ms, layers in steps[which]:
        flat += [ms, len(layers)]
        for l in layers:
            flat += list(l)
        total += ms
    return flat, total


out = ['package com.elkrrai.feather.ui.brand.scenes', '', 'import com.elkrrai.feather.R', '',
       '// Generated by the squirrel scripts (art/squirrel): the sprites and the timeline of the two squirrel animations. Do not edit by hand.', '',
       '/** The stage both animations are laid out on, in sprite pixels; the ground line is at [SQUIRREL_GROUND]. */',
       f'const val SQUIRREL_STAGE_WIDTH = {W}', f'const val SQUIRREL_STAGE_HEIGHT = {H}', f'const val SQUIRREL_GROUND = {GROUND}', '',
       '/** The sprites: the picture of each, in the order the timelines number them. */',
       'val SQUIRREL_SPRITE_IDS: IntArray = intArrayOf(' + ', '.join(f'R.drawable.{n}' for n in names) + ')', '']
for which, label in (('one', 'ONE'), ('two', 'TWO')):
    flat, total = kotlin_array(which)
    out.append(f'/** Animation {which}: [{total}] ms. Each step is: how long, how many layers, then per layer: sprite, x, y, opacity in percent, size in per mille. */')
    out.append(f'const val SQUIRREL_{label}_MILLIS = {total}')
    rows = []
    for i in range(0, len(flat), 24):
        rows.append('    ' + ', '.join(str(v) for v in flat[i:i + 24]) + ',')
    out.append(f'val SQUIRREL_{label}_STEPS: IntArray = intArrayOf(')
    out += rows
    out.append(')')
    out.append('')
    print(which, 'steps', len(steps[which]), 'ms', total, 'ints', len(flat))
open(KT, 'w', encoding='utf-8', newline='\n').write('\n'.join(out))
print('written')
