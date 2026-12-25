"""
What pets can wear. Letters: a the accent colour, q lighter, d darker; k outline, w white,
v gold, g darker gold, r red, m green.
Each piece is (rows, dx, dy): its top-left from the middle of the head (hats, faces) or neck.
"""
from pixels import *

def _p(rows):
    w = max(map(len, rows)); assert all(len(r) == w for r in rows), [(i, len(r)) for i, r in enumerate(rows)]
    return rows

def _draw(w, h, *layers):
    """The same silhouette-and-outline painting as the pets, on a small sheet."""
    g = [['.'] * w for _ in range(h)]
    for shapes in layers:
        cells = {}
        for m, c in shapes:
            for q in m: cells[q] = c(*q) if callable(c) else c
        for (x, y) in cells:
            for q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if q not in cells and 0 <= q[0] < w and 0 <= q[1] < h: g[q[1]][q[0]] = 'k'
        for (x, y), c in cells.items():
            if 0 <= x < w and 0 <= y < h: g[y][x] = c
    return [''.join(r) for r in g]

PARTY = _p([
    "......k......",
    ".....kvk.....",
    "...kkvwvkk...",
    "...kvvvvvk...",
    "....kvvvk....",
    ".....kvk.....",
    "....kaaak....",
    "....kaaqk....",
    "...kaqqqak...",
    "...kqqqaak...",
    "..kqqaaaaqk..",
    "..kaaaaqqqk..",
    ".kaaaqqqqaak.",
    ".kaqqqqaaadk.",
    "kkwwwwwwwwwkk",
    ".kkkkkkkkkkk.",
])
CROWN = _p([
    "k......k......k",
    "vk....kvk....kv",
    "kvk..kvwvk..kvk",
    "kvvkkvvvvvkkvvk",
    "kvwvvvvvvvvvwvk",
    "kvvvvvvvvvvvvvk",
    "kvrvvvvavvvvrvk",
    "kvvvvvaaavvvvvk",
    "kgggggggggggggk",
    "kkkkkkkkkkkkkkk",
])
GRAD = _p([
    "...........k...........",
    "........kkkqkkk........",
    ".....kkkaaqqqaakkk.....",
    "..kkkaaaaaaqaaaaaakkk..",
    "kkaaaaaaaaakvvvvvvvvvkk",
    ".dkkkaaaaaaaaaaaaakkkv.",
    "....dkkkaaaaaaakkkd..v.",
    ".....kddkkkakkkddk...v.",
    ".....kdddddddddddk..vvv",
    ".....kaaaaaaaaaaak..vgv",
    ".....kkkkkkkkkkkkk..vgv",
])
BEANIE = _p([
    "........kkk........",
    ".......kwwwk.......",
    "......kwwwwwk......",
    "......kwwwwgk......",
    ".......kwggk.......",
    ".....kkkkkkkkk.....",
    "...kkaqaaqaaqakk...",
    "..kaaqaaaqaaaqadk..",
    ".kaaaqaaaqaaaqaadk.",
    ".kaaqaaaaqaaaaqadk.",
    "kkkkkkkkkkkkkkkkkkk",
    "kqdqqdqqdqqdqqdqqdk",
    "kqdqqdqqdqqdqqdqqdk",
    "kkkkkkkkkkkkkkkkkkk",
])
FLOWER = _draw(12, 11, [(cap(8, 8, 10, 9, 1.3), 'm'), (cap(3, 8, 1.6, 9, 1.0), 'm')],
               [(ell(5.5, 2.4, 1.9, 1.9), 'a'), (ell(2.6, 4.6, 1.9, 1.9), 'a'), (ell(8.4, 4.6, 1.9, 1.9), 'q'), (ell(3.8, 7.6, 1.9, 1.9), 'd'), (ell(7.4, 7.6, 1.9, 1.9), 'a'), (ell(5.5, 5.2, 1.6, 1.6), 'v')])
_ring = lambda: ell(9, 4, 8.2, 3.3, 2.2) - ell(9, 4, 6.2, 1.8, 2.2)
HALO = _draw(19, 9, [(_ring(), lambda x, y: 'w' if y <= 1 and x < 9 else 'g' if y >= 6 else 'v')])
HALO[4] = HALO[4][:4] + '.' * 11 + HALO[4][15:]

def phones(half):
    w = 2 * half + 9; c = w // 2
    band = {(x, y) for x in range(w) for y in range(13) if 1 >= ((x - c) / (half + 1.4)) ** 2 + ((y - 13) / 12.0) ** 2 and ((x - c) / (half - 0.6)) ** 2 + ((y - 13) / 10.0) ** 2 > 1}
    cups = [(ell(c + s * (half + 0.6), 14.5, 2.9, 4.4, 2.8), lambda x, y, s=s: 'q' if (x - c) * s > half + 1.4 else 'a') for s in (-1, 1)]
    pads = [(ell(c + s * (half - 1.6), 14.5, 1.4, 3.6), 'd') for s in (-1, 1)]
    return _draw(w, 21, [(band, lambda x, y: 'q' if y < 4 else 'a')], pads, cups)

SHADES = _p([
    "kkkkkkkkkkkkkkkkkkk",
    ".kqqakkkkkkqqakkkk.",
    ".kqakkkkk.kqakkkkk.",
    ".kakkkkkk.kakkkkkk.",
    "..kkkkkk...kkkkkk..",
    "...kkkk.....kkkk...",
])
SPECS = _p([
    "..kkkkkk...kkkkkk..",
    ".kaaaaaak.kaaaaaak.",
    "kaak..kaakaak..kaak",
    "ka......awa......ak",
    "ka......awa......ak",
    "kaak..kaakaak..kaak",
    ".kaaaaaak.kaaaaaak.",
    "..kkkkkk...kkkkkk..",
])
BOW = _p([
    ".kkk.........kkk.",
    "kaaakk.....kkaaak",
    "kqaaaakkkkkaaaaqk",
    "kaqaaakqqakaaaqak",
    "kaaadakqaakadaaak",
    "kadaaakaadkaaadak",
    "kaaaaakkkkkaaaaak",
    "kaaakk.....kkaaak",
    ".kkk.........kkk.",
])
SCARF = _p([
    ".kkkkkkkkkkkkkkkkk.",
    "kaaqqaaqqaaqqaaqqak",
    "kaaqqaaqqaaqqaaqqdk",
    "kddaaddaaddaaddaadk",
    ".kkkkkkkkkkkkkkkkk.",
    "...kaaqqak.........",
    "...kaaqqak.........",
    "...kqqqqqk.........",
    "...kaaaaak.........",
    "...kaaaadk.........",
    "...kkkkkkk.........",
    "...q.q.q.q.........",
])
HATS = {'party': (PARTY, -6, -22), 'crown': (CROWN, -7, -15), 'grad': (GRAD, -11, -15), 'beanie': (BEANIE, -9, -18),
        'flower': (FLOWER, 0, -13), 'halo': (HALO, -9, -20)}
CAT_PHONES = (phones(9), -13, -12); DOG_PHONES = (phones(10), -14, -12)
FACES = {'shades': (SHADES, -9, -1), 'specs': (SPECS, -9, -3)}
NECKS = {'bow': (BOW, -8, -3), 'scarf': (SCARF, -9, -2)}

ACC = {'k': 0xFF2B2433, 'w': 0xFFFFFFFF, 'v': 0xFFF7C54A, 'g': 0xFFD99A2B, 'r': 0xFFE2483D, 'm': 0xFF5FB880}

def dress(s, pal, cat, hat='none', face='none', neck='none', accent=0xF06A55, hat_up=0):
    """For previews: what PetStyle.kt does with these. Returns {(x, y): colour}."""
    out = {}
    mixc = lambda c, k: sum(int(max(0, min(255, (c >> sh & 255) + (255 - (c >> sh & 255)) * k if k > 0 else (c >> sh & 255) * (1 + k)))) << sh for sh in (16, 8, 0))
    P = dict(ACC, a=accent, q=mixc(accent, 0.45), d=mixc(accent, -0.22))
    def put(p, x, y):
        rows, dx, dy = p
        for j, r in enumerate(rows):
            for i, ch in enumerate(r):
                if ch != '.': out[(round(x) + dx + i, round(y) + dy + j)] = P[ch] & 0xFFFFFF
    if not s.head: return out
    x, y, side, t = s.head
    if s.neck and neck in NECKS: put(NECKS[neck], *s.neck)
    if not side and face in FACES: put(FACES[face], x + t, y - (0 if cat else 1))
    if hat == 'phones' and not side: put(CAT_PHONES if cat else DOG_PHONES, x, y)
    elif hat in HATS: put(HATS[hat], x + t * 0.5, y - hat_up)
    return out
