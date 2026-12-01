"""Run it from anywhere: python art/squirrel_family/make_faces.py (needs Pillow).

Cuts the faces for the squirrel button out of the story sheets, white round them gone, and writes them to
res/drawable-nodpi as face_<name>.webp. The circle they sit in is drawn by the app."""
import os
from PIL import Image, ImageFilter

import make_story

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
RES = os.path.join(ROOT, 'app', 'src', 'main', 'res', 'drawable-nodpi')
SIZE = 192

# name -> (sheet, middle of the head on it, side of the square round it)
FACES = {
    'him_acorn': (2, (1096, 552), 238),
    'him_surprised': (2, (720, 148), 226),
    'him_cheer': (2, (668, 552), 218),
    'him_stick': (3, (198, 140), 196),
    'him_leaf': (3, (1022, 128), 208),
    'him_tongue': (3, (668, 566), 200),
    'him_laugh': (3, (1062, 568), 204),
    'her_smile': (5, (577, 116), 158),
    'her_surprised': (5, (142, 645), 156),
    'her_happy': (5, (548, 645), 156),
    'boy': (12, (270, 382), 134),
    'girl': (12, (394, 382), 134),
    'boy_jump': (12, (1496, 280), 140),
    'girl_laugh': (12, (336, 915), 134),
}


def face(name):
    week, (cx, cy), side = FACES[name]
    sheet = Image.open(os.path.join(make_story.SRC, f'week_{week:02d}.webp')).convert('RGB')
    crop = sheet.crop((cx - side // 2, cy - side // 2, cx + side // 2, cy + side // 2))
    w, h = crop.size
    darkest = make_story.darkest_of(crop).tobytes()
    white = bytes(1 if v > 238 else 0 for v in darkest)
    solid = bytearray([255]) * (w * h)
    for patch in make_story.regions(white, w, h, corners=False):
        if any(i < w or i >= w * (h - 1) or i % w in (0, w - 1) for i in patch):
            for i in patch:
                solid[i] = 0
    # white shut in by outlines too, and the thin white fringe round the drawing
    for patch in make_story.shut_in_white(list(crop.getdata()), darkest, solid, w, h):
        for i in patch:
            solid[i] = 0
    out = crop.convert('RGBA')
    out.putalpha(Image.frombytes('L', (w, h), bytes(solid)).filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(0.5)))
    return out.resize((SIZE, SIZE), Image.LANCZOS)


def main():
    for name in FACES:
        face(name).save(os.path.join(RES, f'face_{name}.webp'), 'WEBP', quality=88, method=6)
        print(name)


if __name__ == '__main__':
    main()
