"""Run it from anywhere: python art/squirrel_family/make_story.py [out_folder] (needs Pillow).

The squirrel family story, weeks 2 to 13 of a habit's tree, from the generated sheets in art/squirrel_family/source. Each week is
six (week 8 and 10: five) pictures cut out of its sheet. It writes into out_folder (art/squirrel_family/preview by default):
story.gif (all the weeks one after another, with their lines) and story_sheet.png (every picture used, one row a week)."""
import os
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

ADULT = 150          # how tall an adult squirrel is in the preview, in pixels


def drop_slivers(alpha):
    """Takes out small separate bits touching the left or right side: slivers of the picture next door."""
    w, h = alpha.size
    left = alpha.point(lambda p: 255 if p > 40 else 0)
    for x in (1, w - 2, 0, w - 1):
        for y in range(h):
            if left.getpixel((x, y)) == 255:
                ImageDraw.floodfill(left, (x, y), 100, thresh=0)
                if left.histogram()[100] < ADULT * ADULT // 25:
                    mask = left.point(lambda p: 0 if p == 100 else 255).filter(ImageFilter.MinFilter(5))
                    alpha = ImageChops.multiply(alpha, mask)
                ImageDraw.floodfill(left, (x, y), 50, thresh=0)
    return alpha


def cut(piece):
    """White to transparent: the white the border reaches, and large pure-white patches shut in by outlines."""
    piece = piece.convert('RGB')
    w, h = piece.size
    darkest = ImageChops.darker(ImageChops.darker(piece.getchannel(0), piece.getchannel(1)), piece.getchannel(2))
    white = darkest.point(lambda p: 255 if p > 238 else 0)
    edge = [(x, y) for x in range(0, w, 5) for y in (0, h - 1)] + [(x, y) for y in range(0, h, 5) for x in (0, w - 1)]
    for point in edge:
        if white.getpixel(point) == 255:
            ImageDraw.floodfill(white, point, 128, thresh=0)
    # shut-in background (the open side of a home): only where it is really white, so pale fur stays
    pure = darkest.point(lambda p: 255 if p > 251 else 0)
    left = ImageChops.multiply(white.point(lambda p: 255 if p == 255 else 0), pure)
    data = bytearray(left.tobytes())
    at = data.find(bytes([255]))
    tries = 0
    while at >= 0 and tries < 40:
        seed = (at % w, at // w)
        ImageDraw.floodfill(left, seed, 64, thresh=0)
        if left.histogram()[64] > 120:
            if white.getpixel(seed) == 255:
                ImageDraw.floodfill(white, seed, 128, thresh=0)
        ImageDraw.floodfill(left, seed, 0, thresh=0)
        data = bytearray(left.tobytes())
        at = data.find(bytes([255]), at)
        tries += 1
    solid = white.point(lambda p: 0 if p == 128 else 255)
    solid = solid.filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(0.5))
    solid = drop_slivers(solid)
    out = piece.convert('RGBA')
    out.putalpha(solid)
    box = solid.point(lambda p: 255 if p > 40 else 0).getbbox()
    return out.crop(box)


def pictures(week):
    _, _, adult, boxes = WEEKS[week]
    sheet = Image.open(os.path.join(SRC, f'week_{week:02d}.webp')).convert('RGB')
    f = ADULT / adult
    result = []
    for box in boxes:
        crop = sheet.crop(box)
        # sized before it is cut: much quicker, and the edge is as soft as it will be on screen
        crop = crop.resize((round(crop.width * f), round(crop.height * f)), Image.LANCZOS)
        result.append(cut(crop))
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
