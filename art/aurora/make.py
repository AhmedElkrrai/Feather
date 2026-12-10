"""Makes the app's aurora from curtain_bright.png: python art/aurora/make.py (needs Pillow).

The Recraft curtain stands on black with hard sides. It is cut to its own box, stretched wide, blurred a
little, faded away at the sides, the top and the lower edge, and its black turned into transparency.
"""
from pathlib import Path

from PIL import Image, ImageChops, ImageFilter

HERE = Path(__file__).resolve().parent
OUT = HERE.parents[1] / 'app/src/main/res/drawable-nodpi/aurora.webp'
WIDTH, HEIGHT = 750, 410


def smooth(t):
    t = max(0.0, min(1.0, t))
    return t * t * (3 - 2 * t)


art = Image.open(HERE / 'curtain_bright.png').convert('RGB')
box = art.convert('L').point(lambda v: 255 if v > 24 else 0).getbbox()
art = art.crop(box).resize((WIDTH, HEIGHT), Image.LANCZOS).filter(ImageFilter.GaussianBlur(3.5))

across = Image.new('L', (WIDTH, 1))
across.putdata([int(255 * smooth(min(x, WIDTH - 1 - x) / (WIDTH * 0.36))) for x in range(WIDTH)])
down = Image.new('L', (1, HEIGHT))
down.putdata([int(255 * smooth(y / (HEIGHT * 0.25)) * smooth((HEIGHT - 1 - y) / (HEIGHT * 0.40))) for y in range(HEIGHT)])
mask = ImageChops.multiply(across.resize((WIDTH, HEIGHT)), down.resize((WIDTH, HEIGHT)))
art = ImageChops.multiply(art, Image.merge('RGB', (mask, mask, mask)))

# light on black becomes color on transparency: the brightest channel is how solid a point is
pixels = []
for r, g, b in art.getdata():
    a = max(r, g, b)
    pixels.append((0, 0, 0, 0) if a < 3 else (r * 255 // a, g * 255 // a, b * 255 // a, a))
out = Image.new('RGBA', art.size)
out.putdata(pixels)
out.save(OUT, 'WEBP', quality=88, method=6)
print(OUT.name, out.size, OUT.stat().st_size, 'bytes')
