"""
Pixel-art source for the app's pets (a cat, and dogs of eight breeds).

Run:  python tools/pets/sprites.py          -> preview PNGs here + ui/pets/PetArtData.kt
      python tools/pets/sprites.py preview  -> the PNGs only

pixels.py is the drawing kit, rig.py the animals and their poses, props.py the things they use.
Every frame is a W x H grid of palette letters ('.' = empty) facing RIGHT; the app flips it for
facing left. Standing frames have their feet on the bottom row, centred on column MID; hanging
and held ones have their grip on the top row, on the same column.
"""
import base64, os, struct, sys, zlib
sys.dont_write_bytecode = True
from pixels import *
from rig import *
from props import *
import outfits

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.normpath(os.path.join(HERE, '..', '..', 'app/src/main/java/com/student/amizoneplus/ui/pets/PetArtData.kt'))

CAT_PAL = {'K': 0xFF2B2433, 'W': 0xFFFFFFFF, 'G': 0xFFD9D4E6, 'P': 0xFFF7A8B8, 'N': 0xFFF07C8E, 'E': 0xFF2B2433, 'H': 0xFFFFFFFF, 'O': 0xFFF4B26A}
DOG_PAL = {'K': 0xFF2B2433, 'T': 0xFFE6B27E, 'B': 0xFFA8693F, 'W': 0xFFFFF8F0, 'N': 0xFF2B2433, 'P': 0xFFF27C8E, 'E': 0xFF2B2433,
           'H': 0xFFFFFFFF, 'R': 0xFFE2483D, 'Y': 0xFFF7C54A, 'G': 0xFFC9925F}

def desk(k, prop, alt=False, eyes='open'):
    a, b = (0, 1) if alt else (1, 0)
    def front(s):
        s.stamp(MID - 10, FLOOR - 8, prop)
        for d, up in ((-1, a), (1, b)): s.paint([(ell(MID + d * 6, FLOOR - 8.6 - up * 1.6, 2.6, 1.7), lambda p, q: k.leg(1))], k.shade)
    return sit(k, 'sit2' if alt else 'sit', eyes=eyes, arms=[(0, 1), (0, 1)], low=-1.2, collar=False, after=front)

def box(k, rise):
    s = Sheet(); hy = FLOOR + 4 - rise
    if rise > 14 and k.collar: k.collar(s, MID, hy + k.HY + 1.2)
    k.head(s, MID, hy, 'up' if rise < 16 else 'open', 'idle' if rise < 20 else ('meow' if k.cat else 'tongue'), 0)
    s.stamp(MID - 14, FLOOR - 12, BOX)
    if rise >= 16:
        for d in (-1, 1): s.paint([(ell(MID + d * 8.6, FLOOR - 12, 2.6, 1.9), lambda a, b: k.leg(1))], k.shade)
    return s

def with_prop(s, x, y, prop): s.stamp(x, y, prop); return s

def common(k):
    """Poses both animals have."""
    A, B, C, D = [walk(p) for p in (0, .25, .5, .75)]
    T = ['up', 'l', 'r'] if not k.cat else ['up', 'mid', 'sway']
    stretch_run = [(6.5, 1.2), (9, 2.6), (-7, 0.6), (-4.5, 2.4)]
    gather = [(-4.5, 1), (-2, 2.2), (6, 0.4), (8, 1.6)]
    face = 'open'
    run_mouth = 'idle' if k.cat else 'tongue'
    happy = 'smile'
    f = {
        'walk0': side(k, T[1], A), 'walk1': side(k, T[0], B, bob=-0.8), 'walk2': side(k, T[2], C), 'walk3': side(k, T[0], D, bob=-0.8),
        'run0': side(k, T[2] if k.cat else T[1], stretch_run, bob=-1.4, mouth=run_mouth), 'run1': side(k, T[1] if k.cat else T[2], gather, bob=0.2, mouth=run_mouth),
        'idle0': side(k, T[0]), 'idle1': side(k, T[1]), 'idle_blink': side(k, T[0], eyes='blink'), 'idle_up': side(k, T[0], eyes='up'),
        'sit0': sit(k), 'sit1': sit(k, 'sit2'), 'sit_blink': sit(k, eyes='blink'), 'sit_up': sit(k, eyes='up'), 'sit_happy': sit(k, 'sit2', 'happy', happy),
        'wave0': sit(k, 'sit', 'happy', happy, arms=[None, (7, -3)]), 'wave1': sit(k, 'sit2', 'happy', happy, arms=[None, (8.6, -7)]),
        'dance0': upright(k, [(6, -5), (6, 3)], [(0, 5.6), (1.6, 4.4)], 'happy', happy, lean=-1.4, tail='sit'),
        'dance1': upright(k, [(6.5, -6), (6.5, -6)], [(-1.2, 4.6), (-1.2, 4.6)], 'happy', happy, hop=1.4, tail='sit2'),
        'dance2': upright(k, [(6, 3), (6, -5)], [(1.6, 4.4), (0, 5.6)], 'happy', happy, lean=1.4, tail='sit'),
        'dance3': upright(k, [(6.5, -6), (6.5, -6)], [(2.4, 4.6), (2.4, 4.6)], 'open', 'meow' if k.cat else 'bark', hop=1.4, tail='sit2'),
        'box0': box(k, 11), 'box1': box(k, 17), 'box2': box(k, 22),
        'eat0': with_prop(side(k, T[1], eyes='blink', head=(-0.5, 7), look=1), 27, FLOOR - 7, BOWL), 'eat1': with_prop(side(k, T[2], eyes='blink', head=(-0.5, 8.4), look=1), 27, FLOOR - 7, BOWL),
        'study0': desk(k, LAPTOP), 'study1': desk(k, LAPTOP, True), 'read0': desk(k, BOOK, eyes='left'), 'read1': desk(k, BOOK, True),
        'belly0': belly(k, [(-1, 4), (1, 5), (-1, 5), (1.6, 4)]), 'belly1': belly(k, [(1.4, 5), (-1, 4), (1.6, 4), (-0.6, 5)]),
        'curl0': curl(k), 'curl1': curl(k, 1),
        'jump': side(k, T[2], [(6, 6), (9, 7.5), (-6, 0), (-3, 1.4)], bob=-2.4, tilt=2.6, eyes='up'),
    }
    return f

def cat_frames():
    k = Cat(); f = common(k)
    phone = lambda p: (lambda s, when: s.stamp(41, FLOOR - 7, p) if when == 'front' else None)
    f.update({
        'idle2': side(k, 'sway'), 'idle_happy': side(k, 'mid', eyes='happy'),
        'yarn0': with_prop(sit(k, x=14, arms=[None, (8, 6)]), 30, FLOOR - 9, YARN_A), 'yarn1': with_prop(sit(k, 'sit2', 'happy', x=14, arms=[None, (12.5, 7)], head=(1, 1)), 34, FLOOR - 9, YARN_B),
        'phone0': lie(k, 'open', tuck=True, x=-2, after=phone(PHONE_A)), 'phone1': lie(k, 'happy', tuck=True, x=-2, after=phone(PHONE_B)),
        'sneeze0': sit(k, eyes='shut', mouth='yawn', head=(0, -1.4)), 'sneeze1': sit(k, eyes='shut', head=(2, 3)),
        'yawn': sit(k, eyes='shut', mouth='yawn'), 'meow': sit(k, mouth='meow'),
        'groom0': sit(k, eyes='blink', mouth='tongue', head=(1, 1), arms=[None, (1.6, -4)]), 'groom1': sit(k, eyes='blink', head=(2, 2), arms=[None, (3, -7.6)]),
        'loaf0': lie(k, tuck=True), 'loaf1': lie(k, tuck=True, breathe=1), 'loaf_awake': lie(k, 'open', tuck=True),
        'knead0': lie(k, 'happy', tuck=True, paws=(0, 1.4)), 'knead1': lie(k, 'happy', tuck=True, paws=(1.4, 0)),
        'crouch0': side(k, 'sway', [(2, 0), (3, 0), (-1, 0), (0, 0)], crouch=3.4, drop=1.6, head=(0.5, 3), eyes='wide'), 'crouch1': side(k, 'mid', [(2, 0), (3, 0), (0.4, 0), (1.4, 0)], crouch=3.4, drop=1.6, bob=-0.6, head=(0.5, 3.6), eyes='wide'),
        'stretch': side(k, 'up', front=[(8, 9), (10.5, 9)], drop=5, bob=-0.6, head=(0, 3), eyes='shut', mouth='yawn'),
        'fall': side(k, 'up', [(3, 1), (5.4, 2), (-3, 4), (-1, 5)], bob=-2.4, tilt=-1.6, eyes='wide'),
        'hang0': upright(k, [(-0.6, -21), (-0.6, -21)], [(0, 5), (0, 5)], 'up', y=15.4, arms_behind=True, tail='hang'), 'hang1': upright(k, [(-0.6, -21), (-0.6, -21)], [(2, 4), (-1.6, 5)], 'up', y=15.4, arms_behind=True, tail='hang2'),
        'hang_happy': upright(k, [(-0.6, -21), (-0.6, -21)], [(0, 5), (0, 5)], 'happy', 'smile', y=15.4, arms_behind=True, tail='hang'),
        'held0': upright(k, [(1, 4.6), (1, 4.6)], [(0.4, 5), (0.4, 5)], 'wide', y=12, tail='hang'), 'held1': upright(k, [(2, 3.6), (0, 5)], [(2, 4.4), (-1.4, 5)], 'wide', y=12, tail='hang2'),
    })
    return f

def dog_frames(k):
    f = common(k)
    phone = lambda p: (lambda s, when: s.stamp(41, FLOOR - 7, p) if when == 'front' else None)
    bone = lambda y: (lambda s, when: s.stamp(33, FLOOR - 6, BONE) if when == 'front' else None)
    def scratch(alt):
        def leg(s):
            up = 1.5 if alt else 0
            s.paint([(cap(MID + 9, FLOOR - 5, MID + 12.6, FLOOR - 12 - up, 2.4, k.LIMB) | ell(MID + 11.6, FLOOR - 13 - up, 2.4, 1.9), lambda a, b: k.leg(1 if b < FLOOR - 9 else 0.2))], k.shade)
        return sit(k, eyes='happy', mouth='smile', head=(-1, 0.6), after=leg)
    def ball(s): s.stamp(round(s.head[0]) - 1, round(s.head[1]) + 6, BALL); return s
    up = 12.4 + (3 if k.__class__ in (Husky, Corgi, Poodle) else 1 if isinstance(k, Pomeranian) else 0) - (1.6 if isinstance(k, (Beagle, Golden, Pug, Schnauzer)) else 0)
    f.update({
        'beg0': upright(k, [(0.4, 5), (0.4, 4)], [(0, 5.6), (0, 5.6)], mouth='tongue', tail='sit'), 'beg1': upright(k, [(0.4, 3.6), (0.4, 5)], [(0, 5.6), (0, 5.6)], mouth='tongue', tail='sit2'),
        'phone0': lie(k, 'open', x=-2, after=phone(PHONE_A), head=(0, -1)), 'phone1': lie(k, 'happy', 'smile', x=-2, after=phone(PHONE_B), head=(0, -1)),
        'howl0': sit(k, eyes='up'), 'howl1': sit(k, eyes='blink', mouth='bark', head=(0, -2.4)),
        'shake0': side(k, 'l', eyes='shut', head=(-2.4, 0), look=-1), 'shake1': side(k, 'r', eyes='shut', head=(1, 1), look=2),
        'chew0': lie(k, 'open', x=-2, after=bone(0), head=(0, -1.6), tail='r'), 'chew1': lie(k, 'happy', x=-2, after=bone(0), tail='down'),
        'dead0': belly(k, [(0, 6), (0, 6), (0, 6), (0, 6)], 'dead', 'dead'),
        'sneeze0': sit(k, eyes='shut', mouth='bark', head=(0, -1.4)), 'sneeze1': sit(k, eyes='shut', head=(2, 3)),
        'fetch0': ball(side(k, 'l', [(6.5, 1.2), (9, 2.6), (-7, 0.6), (-4.5, 2.4)], bob=-1.4, collar=False)), 'fetch1': ball(side(k, 'r', [(-4.5, 1), (-2, 2.2), (6, 0.4), (8, 1.6)], collar=False)),
        'idle_tongue': side(k, 'r', mouth='tongue'), 'wag0': side(k, 'l', mouth='tongue'), 'wag1': side(k, 'r', mouth='tongue'),
        'sit_tongue': sit(k, mouth='tongue'), 'bark0': sit(k, mouth='bark'), 'bark1': side(k, 'up', mouth='bark'),
        'scratch0': scratch(False), 'scratch1': scratch(True),
        'lie0': lie(k), 'lie1': lie(k, breathe=1), 'lie_awake': lie(k, 'open', head=(0, -1.6)),
        'dig0': side(k, 'up', front=[(6, 9), (1, 6)], drop=2, nose=True, head=(-1.4, 9.4)), 'dig1': side(k, 'l', front=[(1, 6), (7, 9)], drop=2, nose=True, head=(-1.4, 9.4)),
        'sniff0': side(k, 'r', drop=1, nose=True, head=(-1.6, 11)), 'sniff1': side(k, 'l', drop=1, nose=True, head=(-0.4, 11)),
        'bow0': side(k, 'r', front=[(7, 9), (9.6, 9)], drop=4.6, bob=-0.4, head=(0, 1.4), mouth='tongue'), 'bow1': side(k, 'l', front=[(7, 9), (9.6, 9)], drop=4.6, bob=-0.4, head=(0, 1.4), mouth='tongue'),
        'held0': upright(k, [(1, 4.6), (1, 4.6)], [(0.4, 5), (0.4, 5)], 'up', y=up, tail='out'), 'held1': upright(k, [(2, 3.6), (0, 5)], [(2, 4.4), (-1.4, 5)], 'blink', y=up, tail='out2'),
    })
    f['fall'] = side(k, 'up', [(3, 1), (5.4, 2), (-3, 4), (-1, 5)], bob=-2.4, tilt=-1.6, eyes='up')
    # sniffing and digging heads must stay above the floor
    return f

BREEDS = [Beagle, Golden, Husky, Poodle, Pug, Schnauzer, Corgi, Pomeranian]

# ───────────────────────── preview ─────────────────────────

def dim(c, k=0.85): return 0xFF000000 | int((c >> 16 & 255) * k) << 16 | int((c >> 8 & 255) * k) << 8 | int((c & 255) * k)

def full(pal):
    """Fills in the derived letters, exactly as PetStyle.kt does."""
    p = dict(PROPS); p.update(pal)
    if 'T' in p: p.update(C=dim(p['B']), V=dim(p['W'], 0.88), U=dim(p['R']))
    else:
        p['Q'] = dim(p['O']); p.setdefault('i', p.get('I', p['O'])); p.setdefault('j', p.get('J', p['O'])); p.setdefault('I', p['W']); p.setdefault('J', p['W'])
    return p

def write_png(path, px, w, h):
    raw = b''.join(b'\x00' + bytes(px[y * w * 3:(y + 1) * w * 3]) for y in range(h))
    ch = lambda t, d: struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d) & 0xFFFFFFFF)
    open(path, 'wb').write(b'\x89PNG\r\n\x1a\n' + ch(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 2, 0, 0, 0)) + ch(b'IDAT', zlib.compress(raw, 9)) + ch(b'IEND', b''))

def preview(cells, path, cols, scale=4, bg=0x6F73F4, pad=2):
    """cells: [(sheet, palette)]"""
    cw, chh = W + pad, H + pad
    rows = -(-len(cells) // cols); w, h = cols * cw * scale, rows * chh * scale
    line = [bg] * (cols * cw * rows * chh)
    for n, (s, pal) in enumerate(cells):
        ox, oy = n % cols * cw + 1, n // cols * chh + 1
        for y, r in enumerate(s.rows()):
            for x, c in enumerate(r):
                if c != '.': line[(oy + y) * cols * cw + ox + x] = pal[c] & 0xFFFFFF
    out = bytearray()
    for y in range(rows * chh):
        row = b''.join(bytes((v >> 16, v >> 8 & 255, v & 255)) * scale for v in line[y * cols * cw:(y + 1) * cols * cw])
        out += row * scale
    write_png(path, out, w, h)

def pack(frames):
    """name, head x, y, side-on?, how far the face is turned, neck x, y (or -1 -1), then the grid; deflated."""
    out = []
    for name, s in frames.items():
        x, y, side, t = s.head; n = s.neck or (-1, -1)
        out.append(' '.join(map(str, (name, round(x), round(y), side, round(t), round(n[0]), round(n[1])))) + '\n' + '\n'.join(s.rows()) + '\n')
    return base64.b64encode(zlib.compress(''.join(out).encode(), 9)).decode()

def export(cat, dogs):
    piece = lambda p: 'Piece(' + ', '.join(['"' + '\\n'.join(p[0]) + '"', str(p[1]), str(p[2])]) + ')'
    pieces = lambda d: 'mapOf(\n' + ''.join(f'        "{k}" to {piece(v)},\n' for k, v in d.items()) + '    )'
    pal = lambda d: 'mapOf(' + ', '.join(f"'{k}' to 0x{v:08X}.toInt()" for k, v in d.items()) + ')'
    names = [n for n, _ in dogs]
    src = f"""package com.student.amizoneplus.ui.pets

// GENERATED by tools/pets/sprites.py — edit the Python, not this file.

/** Frame size, and the columns feet stand on and grips hang from. Frames face right. */
object PetSprites {{
    const val W = {W}
    const val H = {H}
    const val FOOT_X = {MID}
    const val GRIP_X = {MID}
    /** Multiply a cell size from the older, coarser art by this to keep a pet the size it was. */
    const val FINE = 0.55f

    val PROPS: Map<Char, Int> = {pal(PROPS)}
    val CAT_PALETTE: Map<Char, Int> = {pal(CAT_PAL)}
    val DOG_PALETTE: Map<Char, Int> = {pal(DOG_PAL)}
}}

/** An accessory: its pixels, and where its top-left goes from the middle of the head (or neck). */
class Piece(private val art: String, val dx: Int, val dy: Int) {{ val rows by lazy {{ art.split('\\n') }} }}

object Outfits {{
    val PALETTE: Map<Char, Int> = {pal(outfits.ACC)}
    val HATS = {pieces(outfits.HATS)}
    val CAT_PHONES = {piece(outfits.CAT_PHONES)}
    val DOG_PHONES = {piece(outfits.DOG_PHONES)}
    val FACES = {pieces(outfits.FACES)}
    val NECKS = {pieces(outfits.NECKS)}
}}

/** Who's drawn: the cat, or a dog's breed. [hat]: rows its hair lifts a hat. */
enum class Kind(val hat: Int) {{ Cat(0), {', '.join(f'{b.__name__}({b.HAT})' for b in BREEDS)};
    /** Its frames, packed. */
    internal val packed: String get() = when (this) {{
        Cat -> CAT
{''.join(f'        {n} -> {n.upper()}' + chr(10) for n in names)}    }}
}}

private const val CAT = "{pack(cat)}"
{''.join(f'private const val {n.upper()} = "{pack(f)}"' + chr(10) for n, f in dogs)}"""
    assert all(len(l) < 60000 for l in src.splitlines())
    open(OUT, 'w', encoding='utf-8', newline='\n').write(src); print('wrote', OUT, len(src) // 1024, 'KB')

if __name__ == '__main__':
    cat = cat_frames(); dogs = [(b.__name__, dog_frames(b())) for b in BREEDS]
    preview([(s, full(CAT_PAL)) for s in cat.values()], os.path.join(HERE, 'preview_cat.png'), 10, 3)
    preview([(s, full(DOG_PAL)) for s in dogs[0][1].values()], os.path.join(HERE, 'preview_dog.png'), 10, 3)
    poses = ('idle0', 'walk0', 'run0', 'sit0', 'lie0', 'curl0', 'dance1', 'sniff0', 'held0')
    preview([(f[p], full(DOG_PAL)) for _, f in dogs for p in poses], os.path.join(HERE, 'preview_breeds.png'), len(poses), 3)
    if 'preview' not in sys.argv: export(cat, dogs)
