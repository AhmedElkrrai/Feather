"""Run it from anywhere: python art/nest_prizes/make_nest.py (needs Pillow).

Cuts the nest prizes (see cut.py) and writes the app's pictures into res/drawable-nodpi: nest_<thing>_<choice>.webp,
the 160 x 160 choice squares dress_thumb_<thing>_<choice>.webp, and nest_fairy_lights.webp. Choice 0 is set_a, 1 is set_b."""
import os
import runpy
import sys
import tempfile
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
RES = os.path.join(ROOT, 'app', 'src', 'main', 'res', 'drawable-nodpi')

with tempfile.TemporaryDirectory() as out:
    sys.argv = ['cut.py', out]
    runpy.run_path(os.path.join(HERE, 'cut.py'), run_name='__main__')

    # thing -> (which side is set, to how many pixels)
    SIZES = {'lantern': ('h', 340), 'chime': ('h', 320), 'mushrooms': ('w', 180), 'basket': ('w', 180), 'books': ('w', 190)}
    for thing, (side, pixels) in SIZES.items():
        for choice, suffix in enumerate(('a', 'b')):
            im = Image.open(os.path.join(out, f'{thing}_{suffix}.png')).convert('RGBA')
            f = pixels / (im.height if side == 'h' else im.width)
            big = im.resize((round(im.width * f), round(im.height * f)), Image.LANCZOS)
            big.save(os.path.join(RES, f'nest_{thing}_{choice}.webp'), 'WEBP', quality=90, method=6)
            thumb = Image.new('RGBA', (160, 160), (0, 0, 0, 0))
            small = im.copy()
            small.thumbnail((148, 148), Image.LANCZOS)
            thumb.paste(small, ((160 - small.width) // 2, (160 - small.height) // 2))
            thumb.save(os.path.join(RES, f'dress_thumb_{thing}_{choice}.webp'), 'WEBP', quality=90, method=6)
            print(f'nest_{thing}_{choice}', big.size, 'height per width', round(big.height / big.width, 4))

    lights = Image.open(os.path.join(out, 'lights.png')).convert('RGBA')
    f = 1100 / lights.width
    lights = lights.resize((1100, round(lights.height * f)), Image.LANCZOS)
    lights.save(os.path.join(RES, 'nest_fairy_lights.webp'), 'WEBP', quality=90, method=6)
    print('nest_fairy_lights', lights.size, 'height per width', round(lights.height / lights.width, 4))

# the wind chimes are taken apart, so their strings can swing
runpy.run_path(os.path.join(HERE, 'split_chime.py'), run_name='__main__')
