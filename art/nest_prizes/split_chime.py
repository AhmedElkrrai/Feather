"""Run it from anywhere, after make_nest.py: python art/nest_prizes/split_chime.py (needs Pillow).

Takes each wind chime picture apart so the app can swing its strings in the wind: the branch, and one picture for each
strand hanging from it, all the same size, as nest_chime_<choice>_branch.webp and nest_chime_<choice>_<n>.webp.
The whole picture is then removed."""
import os
from PIL import Image, ImageDraw

RES = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), 'app', 'src', 'main', 'res', 'drawable-nodpi')

BAND = 10
SOLID = 90

# for each choice: the underside of the branch, and each strand from where it is tied to where it ends (picture pixels)
CHIMES = {
    0: ([(0, 16), (44, 29), (86, 39), (136, 47), (165, 49), (191, 47), (215, 40), (248, 28)],
        [((45, 29), (45, 195)), ((86, 39), (88, 245)), ((136, 47), (136, 318)), ((191, 47), (195, 250))]),
    1: ([(0, 30), (20, 34), (52, 46), (63, 49), (97, 51), (127, 48), (145, 43), (161, 40), (205, 20)],
        [((47, 45), (33, 85)), ((63, 49), (40, 250)), ((97, 51), (92, 318)), ((127, 48), (133, 200)), ((161, 40), (150, 262))]),
}


def distance(x, y, a, b):
    (ax, ay), (bx, by) = a, b
    t = max(0.0, min(1.0, ((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / ((bx - ax) ** 2 + (by - ay) ** 2)))
    return (x - ax - t * (bx - ax)) ** 2 + (y - ay - t * (by - ay)) ** 2


def split(choice):
    """The branch picture and the strand pictures of one choice."""
    under, strands = CHIMES[choice]
    whole = Image.open(os.path.join(RES, f'nest_chime_{choice}.webp')).convert('RGBA')
    w, h = whole.size
    above = Image.new('L', (w, h), 0)
    ImageDraw.Draw(above).polygon([(0, 0)] + under + [(w - 1, 0)], fill=255)
    above = above.load()
    pixels = whole.load()
    under_it = {(x, y) for y in range(h) for x in range(w) if pixels[x, y][3] > 0 and not above[x, y]}
    # solid drawing only, or the soft edges of two feathers side by side would tie them together
    low = {(x, y) for x, y in under_it if pixels[x, y][3] > SOLID}
    faint = under_it - low
    # the band just under the branch: only what is close to a string belongs to it, the rest stays with the branch
    band = {(x, y) for x, y in under_it if above[x, max(0, y - BAND)]}
    low -= band
    faint -= band
    kept = set()
    masks = [Image.new('L', (w, h), 0) for _ in strands]
    # each patch of drawing under the branch goes to the strand nearest the middle of it
    while low:
        stack = [low.pop()]
        patch = []
        while stack:
            x, y = stack.pop()
            patch.append((x, y))
            for near in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1), (x - 1, y - 1), (x + 1, y + 1), (x - 1, y + 1), (x + 1, y - 1)):
                if near in low:
                    low.remove(near)
                    stack.append(near)
        score = [sum(distance(x, y, a, b) for x, y in patch) for a, b in strands]
        mine = masks[score.index(min(score))].load()
        for x, y in patch:
            mine[x, y] = 255
    # the soft edges go with the solid pixel they lie against
    for x, y in faint:
        near = [m for m in masks if any(0 <= x + dx < w and 0 <= y + dy < h and m.getpixel((x + dx, y + dy)) for dx in (-2, -1, 0, 1, 2) for dy in (-2, -1, 0, 1, 2))]
        score = [distance(x, y, a, b) for a, b in strands]
        (near[0] if len(near) == 1 else masks[score.index(min(score))]).putpixel((x, y), 255)
    for x, y in band:
        score = [distance(x, y, a, b) for a, b in strands]
        if min(score) <= 36:
            masks[score.index(min(score))].putpixel((x, y), 255)
        else:
            kept.add((x, y))
    clear = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    hung = []
    for mask, ((px, py), _) in zip(masks, strands):
        # a little of the string above the cut, so no gap opens at the knot as it swings
        draw = mask.load()
        for y in range(max(0, py - 3), py + 1):
            for x in range(px - 3, px + 4):
                if pixels[x, y][3] > 0:
                    draw[x, y] = 255
        hung.append(Image.composite(whole, clear, mask))
    branch = whole.copy()
    draw = branch.load()
    for y in range(h):
        for x in range(w):
            if not above[x, y] and (x, y) not in kept:
                draw[x, y] = (0, 0, 0, 0)
    return branch, hung


def main():
    for choice, (_, strands) in CHIMES.items():
        branch, hung = split(choice)
        branch.save(os.path.join(RES, f'nest_chime_{choice}_branch.webp'), 'WEBP', quality=90, method=6)
        for n, strand in enumerate(hung):
            strand.save(os.path.join(RES, f'nest_chime_{choice}_{n}.webp'), 'WEBP', quality=90, method=6)
        os.remove(os.path.join(RES, f'nest_chime_{choice}.webp'))
        print(choice, branch.size, [((px, py)) for (px, py), _ in strands])


if __name__ == '__main__':
    main()
