"""Run it from anywhere: python art/squirrel_family/make_story.py [out_folder] (needs Pillow).

The squirrel family story, weeks 2 to 13 of a habit's tree, from the generated sheets in art/squirrel_family/source. Each week is
six (week 8 and 10: five) pictures cut out of its sheet; the boxes below only say which shapes belong to which picture. It writes into out_folder (art/squirrel_family/preview by default):
story.gif (all the weeks one after another, with their lines) and story_sheet.png (every picture used, one row a week)."""
import os
import re
import sys
from PIL import Image, ImageDraw, ImageFilter, ImageChops, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, 'source')
OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, 'preview')


def grid(xs, ys):
    """Boxes for rows of pictures: [xs] the (left, right) of each column, [ys] the (top, bottom) of each row."""
    return [(x0, y0, x1, y1) for y0, y1 in ys for x0, x1 in xs]


THIRDS = [(0, 421), (421, 842), (842, 1264)]
HALVES = [(0, 424), (424, 848)]

# week -> (line, how a picture is held still, how big an adult squirrel is on the sheet in pixels, boxes in story order)
WEEKS = {
    2: ('Someone new.', 'center', 270, grid(THIRDS, HALVES)),
    3: ('Building.', 'right', 270, grid(THIRDS, HALVES)),
    4: ('Company?', 'right', 200, [(260, 30, 600, 290), (20, 320, 620, 570), (690, 30, 1262, 290), (660, 320, 1262, 570),
                                    (440, 590, 850, 835), (855, 590, 1262, 835)]),
    5: ('For you.', 'right', 200, [(225, 40, 455, 275), (652, 40, 838, 275), (842, 40, 1250, 275), (18, 580, 430, 840),
                                    (450, 580, 836, 840), (858, 555, 1252, 840)]),
    6: ('Home.', 'right', 200, [(15, 120, 421, 400), (425, 120, 848, 400), (852, 120, 1262, 400), (15, 450, 428, 815),
                                 (432, 450, 880, 815), (884, 450, 1262, 815)]),
    7: ('For later.', 'right', 290, grid([(0, 668), (690, 1340), (1380, 2000)], [(230, 590), (760, 1160)])),
    8: ('Waiting.', 'center', 330, [(0, 50, 660, 650), (1370, 60, 1980, 640), (0, 720, 650, 1290), (710, 720, 1330, 1300),
                                    (1380, 720, 1970, 1290)]),
    9: ('Two more.', 'right', 250, [(40, 85, 652, 442), (692, 85, 1308, 442), (1348, 85, 1962, 442), (40, 902, 653, 1282),
                                    (692, 902, 1308, 1282), (1348, 902, 1962, 1282)]),
    10: ('Careful.', 'right', 260, [(6, 6, 658, 662), (670, 6, 1328, 662), (1340, 6, 1994, 662), (6, 678, 658, 1336),
                                    (1340, 678, 1994, 1336)]),
    11: ('Like this.', 'right', 260, grid([(0, 668), (672, 1334), (1338, 2000)], [(60, 540), (760, 1270)])),
    12: ('Look at them.', 'right', 235, grid([(20, 668), (680, 1360), (1372, 2000)], [(40, 535), (590, 1075)])),
    13: ('It grew.', 'center', 250, [(0, 80, 760, 430), (752, 80, 1394, 430), (1396, 80, 2000, 430), (0, 580, 762, 950),
                                    (850, 580, 1150, 950), (1220, 580, 2000, 950)]),
}

# white the rule would take for background but is drawn: teeth, muzzles, a glint, a tail stripe; places on the sheet
KEEP_WHITE = {
    2: [(386, 201)],
    4: [(1076, 130)],
    5: [(364, 176), (1010, 696)],
    6: [(161, 253), (1033, 652), (1050, 664)],
    7: [(1036, 420), (1747, 1009)],
    10: [(306, 339), (484, 418), (971, 343), (1628, 342)],
    11: [(1801, 417), (1808, 418), (1822, 422), (1117, 1081)],
    13: [(260, 820)],
}

ADULT = 150          # how tall an adult squirrel is in the preview, in pixels


def regions(mask, w, h, corners):
    """The connected patches of the set bytes of [mask], each a list of indices; [corners]: diagonals join too."""
    seen = bytearray(len(mask))
    at = mask.find(1)
    while at >= 0:
        if not seen[at]:
            seen[at] = 1
            patch, stack = [], [at]
            while stack:
                i = stack.pop()
                patch.append(i)
                x = i % w
                near = [i - w, i + w]
                if x > 0:
                    near += [i - 1, i - w - 1, i + w - 1] if corners else [i - 1]
                if x < w - 1:
                    near += [i + 1, i - w + 1, i + w + 1] if corners else [i + 1]
                for j in near:
                    if 0 <= j < w * h and mask[j] and not seen[j]:
                        seen[j] = 1
                        stack.append(j)
            yield patch
        at = mask.find(1, at + 1)


def darkest_of(image):
    r, g, b = image.split()
    return ImageChops.darker(ImageChops.darker(r, g), b)


def erase_frames(sheet):
    """Some sheets rule their pictures with black lines: long straight dark runs are painted white."""
    r, g, b = sheet.split()
    dark = ImageChops.lighter(ImageChops.lighter(r, g), b).point(lambda p: 1 if p < 90 else 0)
    draw = ImageDraw.Draw(sheet)
    for turned, mask in ((False, dark), (True, dark.transpose(Image.TRANSPOSE))):
        w, h = mask.size
        data = mask.tobytes()
        long_run = re.compile(b'\\x01{%d,}' % (w // 5))
        for y in range(h):
            for run in long_run.finditer(data, y * w, (y + 1) * w):
                x0, x1 = run.start() - y * w, run.end() - y * w - 1
                box = (x0 - 4, y - 4, x1 + 4, y + 4)
                draw.rectangle((box[1], box[0], box[3], box[2]) if turned else box, fill=(255, 255, 255))


def shut_in_white(rgb, darkest, solid, w, h):
    """The white pockets the border cannot reach (between a tail and a body): bright, and walled by the brown of an outline.
    A glint in an eye or on a raindrop is walled by black or blue and stays."""
    pure = bytes(1 if solid[i] and darkest[i] > 243 else 0 for i in range(w * h))
    for patch in regions(pure, w, h, corners=False):
        if len(patch) < 4 or sum(darkest[i] for i in patch) / len(patch) < 247:
            continue
        inside = set(patch)
        ring = set()
        for i in patch:
            for dy in (-3, 0, 3):
                for dx in (-3, 0, 3):
                    j = i + dy * w + dx
                    if 0 <= j < w * h and j not in inside and darkest[j] <= 243:
                        ring.add(j)
        if not ring:
            continue
        colours = [rgb[j] for j in ring]
        blue = sum(1 for r, g, b in colours if b > r + 20) / len(colours)
        black = sum(1 for r, g, b in colours if max(r, g, b) < 70 and r - b < 20) / len(colours)
        light = sum(1 for r, g, b in colours if r + g + b > 600) / len(colours)
        if blue < 0.12 and black < 0.3 and light < 0.45:
            yield patch


def pictures(week):
    """The week's pictures: each is the shapes of the sheet that lie in its box, whole even where they cross its sides."""
    _, _, adult, boxes = WEEKS[week]
    sheet = Image.open(os.path.join(SRC, f'week_{week:02d}.webp')).convert('RGB')
    erase_frames(sheet)
    f = ADULT / adult
    # sized before it is cut: much quicker, and the edge is as soft as it will be on screen
    sheet = sheet.resize((round(sheet.width * f), round(sheet.height * f)), Image.LANCZOS)
    w, h = sheet.size
    darkest = darkest_of(sheet).tobytes()

    # the background is the white the border of the sheet reaches; everything else is drawing
    white = bytearray(1 if v > 238 else 0 for v in darkest)
    solid = bytearray([1]) * (w * h)
    for patch in regions(bytes(white), w, h, corners=False):
        if any(i < w or i >= w * (h - 1) or i % w == 0 or i % w == w - 1 for i in patch):
            for i in patch:
                solid[i] = 0

    scaled = [tuple(v * f for v in box) for box in boxes]
    reach = 30 * f
    mine = [[] for _ in boxes]
    for shape in regions(bytes(solid), w, h, corners=True):
        if len(shape) < 6:
            continue
        points = [(i % w, i // w) for i in shape]
        inside = [sum(1 for x, y in points if x0 <= x < x1 and y0 <= y < y1) for x0, y0, x1, y1 in scaled]
        best = max(range(len(boxes)), key=lambda n: inside[n])
        x0, y0, x1, y1 = scaled[best]
        near = sum(1 for x, y in points if x0 - reach <= x < x1 + reach and y0 - reach <= y < y1 + reach)
        if inside[best] and near > len(points) * 0.7:
            mine[best] += shape

    rgb = list(sheet.getdata())
    result = []
    for shapes in mine:
        keep = bytearray(w * h)
        for i in shapes:
            keep[i] = 255
        for patch in shut_in_white(rgb, darkest, keep, w, h):
            x = sum(i % w for i in patch) / len(patch) / f
            y = sum(i // w for i in patch) / len(patch) / f
            if any(abs(x - kx) < 5 and abs(y - ky) < 5 for kx, ky in KEEP_WHITE.get(week, ())):
                continue
            for i in patch:
                keep[i] = 0
        alpha = Image.frombytes('L', (w, h), bytes(keep))
        alpha = alpha.filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(0.5))
        box = alpha.point(lambda p: 255 if p > 40 else 0).getbbox()
        out = sheet.convert('RGBA')
        out.putalpha(alpha)
        result.append(out.crop(box))
    return result


W, H = 520, 300
GROUND = 268
BG = (14, 34, 46)


def font(size):
    for name in ('segoeui.ttf', 'arial.ttf'):
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            pass
    return ImageFont.load_default()


def stage(picture, hold, widest, week, line):
    canvas = Image.new('RGBA', (W, H), BG + (255,))
    draw = ImageDraw.Draw(canvas)
    draw.line((0, GROUND + 3, W, GROUND + 3), fill=(26, 56, 72, 255), width=2)
    p = picture
    limit = min(1.0, (W - 20) / widest)        # one size for the whole week
    if limit < 1.0:
        p = p.resize((round(p.width * limit), round(p.height * limit)), Image.LANCZOS)
    if hold == 'right':
        x = int(W / 2 + widest * limit / 2 - p.width)
    else:
        x = (W - p.width) // 2
    canvas.alpha_composite(p, (x, GROUND - p.height))
    draw.text((16, 10), f'Week {week}', font=font(18), fill=(185, 195, 196, 255))
    draw.text((16, 32), line, font=font(22), fill=(246, 236, 216, 255))
    return canvas


def main():
    os.makedirs(OUT, exist_ok=True)
    frames, durations, rows = [], [], []
    for week, (line, hold, _, _) in WEEKS.items():
        shots = pictures(week)
        rows.append(shots)
        widest = max(s.width for s in shots)
        stills = [stage(s, hold, widest, week, line) for s in shots]
        for i, still in enumerate(stills):
            frames.append(still.convert('RGB'))
            durations.append(1500 if i == len(stills) - 1 else 750)
            if i < len(stills) - 1:
                # a short blend into the next picture
                frames.append(Image.blend(still, stills[i + 1], 0.5).convert('RGB'))
                durations.append(80)
        print('week', week, 'done', flush=True)

    frames[0].save(os.path.join(OUT, 'story.gif'), save_all=True, append_images=frames[1:], duration=durations, loop=0, optimize=True)

    cell_w, cell_h = 230, 170
    sheet = Image.new('RGB', (cell_w * 6 + 90, cell_h * len(rows)), BG)
    draw = ImageDraw.Draw(sheet)
    for r, shots in enumerate(rows):
        week = list(WEEKS)[r]
        draw.text((10, r * cell_h + 70), f'wk {week}', font=font(20), fill=(255, 220, 120))
        for c, shot in enumerate(shots):
            thumb = shot.copy()
            thumb.thumbnail((cell_w - 8, cell_h - 8), Image.LANCZOS)
            sheet.paste(thumb, (90 + c * cell_w + (cell_w - thumb.width) // 2, r * cell_h + cell_h - 4 - thumb.height), thumb)
        draw.line((0, (r + 1) * cell_h - 1, sheet.width, (r + 1) * cell_h - 1), fill=(40, 70, 86))
    sheet.save(os.path.join(OUT, 'story_sheet.png'))
    print('seconds', sum(durations) / 1000)


if __name__ == '__main__':
    main()
