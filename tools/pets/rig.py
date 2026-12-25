"""
The pets themselves. A Kind (the cat, or a dog breed) says how a head, a tail and a coat look and
how long its bones are; the poses at the bottom place those parts, so every kind can do everything.

Palette letters   K outline  E eye  H shine  N nose  P pink
  cat   W fur  G its shade  O patches  Q their shade  I stripes  J points (Siamese)  i / j stripes / points on a patch
  dog   T coat G its shade  B markings C their shade  W white  V its shade  R collar U its shade  Y tag
"""
import math
from pixels import *

class Kind:
    cat = False
    L, R, LEG, LIMB = 10.5, 5.6, 7, 1.7     # half body length, body radius, leg length, leg thickness
    HX, HY = 9.0, 7.6                       # head half size
    NECK = 4.2
    HAT = 0                                 # rows hats sit higher
    shade = {'T': 'G', 'B': 'C', 'W': 'V', 'R': 'U'}
    far = 'G'; paw = 'W'; toe = 3           # far legs' colour, paws' colour and how far up it goes
    lines = 'K'

    # ---- colours: f(u, v) with u along the body (0 tail … 1 chest) and v down it (0 back … 1 belly)
    def body(self, u, v): return 'T'
    def chest(self, x, y): return 'W'       # sitting up or standing: x, y from the middle of the chest (-1 … 1)
    def leg(self, v): return self.paw if v > 1 - self.toe / 7 else 'T'
    def trunk(self, cx, cy, rx, ry): return ell(cx, cy, rx, ry, 2.5)
    def torso(self, x, y0, y1, r0, r1): return cap(x, y0, x, y1, r0, r1)
    def limb(self, x0, y0, x1, y1, r=None):
        r = r or self.LIMB
        return cap(x0, y0, x1, y1, r + 0.25, r) | ell(x1 + 0.6, y1 - 0.2, r + 0.75, 1.35)

    # ---- head
    def face(self, s, x, y, eyes, mouth, t):
        raise NotImplementedError

    def eyes(self, s, x, y, how, t, gap=4.4, lift=0):
        for sx in (-1, 1):
            ex = round(x + t + sx * gap - 1.5); ey = round(y - 1 + lift)
            if how == 'open': rows = [".KK.", "KHKK", "KEEK", ".EE."]
            elif how == 'blink': rows = ["....", "....", "KKKK", "...."]
            elif how == 'shut': rows = [["K...", ".KK.", ".KK.", "K..."], ["...K", ".KK.", ".KK.", "...K"]][sx > 0]
            elif how == 'happy': rows = ["....", ".KK.", "K..K", "...."]
            elif how == 'up': rows = ["KHHK", "KKKK", ".EE.", "...."]
            elif how == 'left': rows = [".KK.", "HKKK", "EEKK", ".EE."]
            elif how == 'wide': rows = [".KK.", "KHHK", "KHKK", "KEEK", ".EE."]
            elif how == 'dead': rows = ["K..K", ".KK.", ".KK.", "K..K"]
            s.stamp(ex, ey, rows)

class Cat(Kind):
    cat = True
    L, R, LEG, LIMB = 10, 5.0, 7, 1.5
    HX, HY = 9.6, 7.3
    NECK = 3.6
    shade = {'W': 'G', 'O': 'Q', 'i': 'Q'}
    far = 'G'

    def coat(self, patch, stripe):
        if patch: return 'i' if stripe else 'O'
        return 'I' if stripe else 'W'
    def body(self, u, v):
        return self.coat((u - 0.24) ** 2 / 0.045 + (v - 0.12) ** 2 / 0.3 < 1, v < 0.42 and int(u * 21) % 4 == 1)
    def chest(self, x, y): return self.coat(x < -0.45 and y > 0.1, abs(x) > 0.55 and int(y * 9 + 20) % 3 == 0)
    def leg(self, v): return 'J' if v > 0.45 else 'I' if 0.22 < v < 0.36 else 'W'

    def headshape(self, x, y, t):
        ear = lambda k: poly((x + k * 9.6, y - 1), (x + k * 9.3, y - 11.6), (x + k * 7.6, y - 11.6), (x + k * 1.6, y - 5.5))
        inner = lambda k: poly((x + k * 8.0, y - 5), (x + k * 7.9, y - 9.2), (x + k * 4.4, y - 5.6))
        return ear, inner
    def head(self, s, x, y, eyes='open', mouth='idle', t=0):
        ear, inner = self.headshape(x, y, t)
        def col(px, py):
            u, v = px - x, py - y
            if (u - t) ** 2 / 26 + (v - 3) ** 2 / 17 < 1: return 'J'
            return self.coat((u + 6) ** 2 / 26 + (v + 5) ** 2 / 24 < 1, v < -3.4 and abs(round(u - t * 0.6)) in (0, 3) or (abs(u) > 7 and v in (1, 3)))
        ears = lambda px, py: 'j' if px < x else 'J'
        s.paint([(ell(x, y, self.HX, self.HY, 2.5), col), (ear(-1), ears), (ear(1), ears), (ell(x, y, self.HX, self.HY, 2.5), col)], self.shade)
        for k in (-1, 1):
            for c in inner(k): s.put(*c, 'P')
        self.eyes(s, x, y, eyes, t)
        for k in (-1, 1): s.stamp(round(x + t + k * 7.4 - 0.5), round(y + 3), ["PP"])
        m = round(x + t); n = round(y + 2)
        s.stamp(m - 1, n, ["NNN", ".N."])
        if mouth in ('idle', 'tongue'): s.stamp(m - 2, n + 2, ["K.K.K", ".K.K."])
        elif mouth == 'smile': s.stamp(m - 2, n + 2, ["KKKKK", ".PPP.", "..P.."])
        elif mouth == 'meow': s.stamp(m - 1, n + 2, ["KKK", "KPK", "KKK"])
        elif mouth == 'yawn': s.stamp(m - 2, n + 1, ["KKKKK", "KKKKK", "KPPPK", ".KKK."])
        s.head = (x, y, 0, t)

    def tail(self, s, x, y, how):
        """(x, y): where it leaves the body."""
        P = {
            'up': [(0, 0), (-3, -4), (-4, -9), (-3, -14), (-1, -16)],
            'mid': [(0, 0), (-4, -3), (-6, -8), (-6, -12), (-3.5, -14)],
            'sway': [(0, 0), (-3, -5), (-5, -10), (-7, -14), (-8, -16)],
            'back': [(0, 0), (-4, -2), (-8, -4), (-11, -7)],
            'flat': [(0, 0), (-3, 0.6), (-5.4, 0), (-6.6, -1.6)],
            'sit': [(0, 0), (-5, 1), (-9, 0), (-12, -3), (-12, -6)],
            'sit2': [(0, 0), (-5, 1), (-10, 1), (-14, -1)],
            'hang': [(0, 0), (3.5, 2), (6, 4.4), (9.5, 4.6)], 'hang2': [(0, 0), (4, 0.6), (8, 1), (11, -1)],
        }[how]
        pts = [(x + a, y + b) for a, b in P]; ex, ey = pts[-1]
        far = max(math.hypot(ex - x, ey - y), 1)
        def col(px, py):
            d = math.hypot(px - x, py - y) / far
            return 'j' if d > 0.68 else 'J' if d > 0.4 else 'I' if int(d * 14) % 3 == 0 else 'W'
        s.paint([(path(pts, 1.5, 1.35), col)], self.shade)
    collar = None

# ───────────────────────── dogs ─────────────────────────

NOSE = ["NNN", "NNN", ".N."]

class Dog(Kind):
    EYES = 4.6                              # from the middle of the face
    muz = (5.4, 4.0, 3.6)                   # muzzle: half width, half height, how far below the middle
    mask = 'W'
    ear_front = True
    def body(self, u, v):
        if v > 0.74 or u > 0.93: return 'W'
        return 'B' if (u - 0.45) ** 2 / 0.09 + (v - 0.1) ** 2 / 0.22 < 1 else 'T'
    def chest(self, x, y): return 'W' if x * x / 0.32 + (y + 0.1) ** 2 / 0.75 < 1 else 'T'
    def skull(self, x, y): return ell(x, y, self.HX, self.HY, 2.4)
    def headcol(self, u, v, t): return 'T'
    def ears(self, s, x, y, t): pass
    def extra(self, s, x, y, t): pass
    def head(self, s, x, y, eyes='open', mouth='idle', t=0):
        if not self.ear_front: self.ears(s, x, y, t)
        mw, mh, my = self.muz
        muz = ell(x + t * 1.2, y + my, mw, mh, 2.2)
        s.paint([(self.skull(x, y), lambda a, b: self.headcol(a - x, b - y, t)), (muz, lambda a, b: self.muzcol(a - x, b - y, t))], self.shade)
        if self.ear_front: self.ears(s, x, y, t)
        self.eyes(s, x, y, eyes, t * (0.4 if self.EYES < 4 else 1), self.EYES, -1.4)
        self.extra(s, x, y, t)
        m = round(x + t * 1.4); n = round(y + my - 2.4)
        s.stamp(m - 1, n, NOSE)
        if mouth == 'idle': s.stamp(m - 2, n + 3, ["K.K.K", ".K.K."])
        elif mouth == 'tongue': s.stamp(m - 2, n + 3, ["K.K.K", ".KPK.", ".KPK.", "..K.."])
        elif mouth == 'smile': s.stamp(m - 2, n + 3, ["KKKKK", "KPPPK", ".KPK.", "..K.."])
        elif mouth == 'bark': s.stamp(m - 2, n + 3, ["KKKKK", "KKKKK", "KPPPK", ".KKK."])
        elif mouth == 'dead': s.stamp(m - 2, n + 3, ["KKKKKK.", "..KPPPK", "..KPPPK", "...KKK."])
        s.head = (x, y, 0, t)
    def muzcol(self, u, v, t): return self.mask

    def side(self, s, x, y):
        """Nose to the ground, seen from the side."""
        skull = ell(x, y, 7.4, 6.4, 2.3); snout = cap(x + 4, y + 1.6, x + 10.5, y + 3.2, 3.6, 2.7)
        s.paint([(skull, lambda a, b: self.sidecol(a - x, b - y)), (snout, lambda a, b: self.sidecol(a - x, b - y))], self.shade)
        s.stamp(round(x + 11), round(y + 0.6), ["NNN", "NNN", ".N."])
        s.stamp(round(x + 2), round(y - 3), ["KKK", "HKE", "KEE"])
        s.stamp(round(x + 7), round(y + 5), ["KKKKK"])
        self.sideear(s, x, y)
        s.head = (x, y, 1, 0)
    def sidecol(self, u, v): return 'W' if v > 2 and u > 2 else self.headcol(-6, v, 0)
    def sideear(self, s, x, y): s.paint([(cap(x - 4, y - 3, x - 5.5, y + 3.5, 2.2, 2.8), 'B')], self.shade)

    TAIL = {
        'up': [(0, 0), (-3, -4), (-5, -9)], 'l': [(0, 0), (-3.5, -3), (-7, -7)], 'r': [(0, 0), (-1.5, -5), (-2, -10)],
        'down': [(0, 0), (-3, 0.2), (-6, -0.6)], 'sit': [(0, 0), (-5, -1), (-9, -4)], 'sit2': [(0, 0), (-4.5, -3), (-6.5, -8)],
        'out': [(0, 0), (4, -1), (8, -5)], 'out2': [(0, 0), (4, -3), (6, -8)],
    }
    tr = (1.6, 1.1)
    def tail(self, s, x, y, how):
        pts = [(x + a, y + b) for a, b in self.TAIL[how]]; ex, ey = pts[-1]
        far = max(math.hypot(ex - x, ey - y), 1)
        s.paint([(path(pts, *self.tr), lambda a, b: self.tailcol(math.hypot(a - x, b - y) / far))], self.shade)
    def tailcol(self, d): return 'W' if d > 0.72 else 'T'
    def collar(self, s, x, y):
        s.paint([(ell(x, y, 5.2, 1.7, 2.6), 'R')], self.shade)
        s.stamp(round(x), round(y + 1), ["YY", "YY"])

class Beagle(Dog):
    EYES = 3.6
    def headcol(self, u, v, t): return 'W' if abs(u - t) < 1.2 or (v > 1 and abs(u - t) < 4.6) else 'T'
    def ears(self, s, x, y, t):
        for k in (-1, 1): s.paint([(cap(x + k * 9.3, y - 4, x + k * 10, y + 4.5, 2.2, 2.9), 'B')], self.shade)

class Golden(Dog):
    EYES = 3.6
    L, R, LIMB = 11, 6.0, 1.9
    HX, HY = 9.2, 7.6
    paw = 'T'; toe = 0
    def body(self, u, v): return 'W' if v > 0.8 and int(u * 24) % 3 else 'B' if (int(u * 22) + int(v * 9) * 2) % 7 == 0 and 0.25 < v < 0.85 else 'T'
    def chest(self, x, y): return 'W' if abs(x) < 0.45 - 0.2 * y and int(x * 9 + y * 7 + 40) % 4 else 'T'
    def leg(self, v): return 'T'
    def trunk(self, cx, cy, rx, ry):
        fringe = set()
        for i in range(-3, 4): fringe |= poly((cx + i * 3 - 1.5, cy + 3), (cx + i * 3 + 1.6, cy + 3), (cx + i * 3 - 0.6, cy + ry + 2.4 - abs(i) * 0.25))
        return ell(cx, cy, rx, ry, 2.5) | fringe
    def torso(self, x, y0, y1, r0, r1): return cap(x, y0, x, y1, r0, r1) | fluff(x, y0 + 3, r0 + 1.6, 5.5, 9, 0.12)
    def headcol(self, u, v, t): return 'T'
    def muzcol(self, u, v, t): return 'W' if v > 2 else 'T'
    def ears(self, s, x, y, t):
        for k in (-1, 1): s.paint([(cap(x + k * 9.0, y - 4.2, x + k * 9.5, y + 2.5, 2.5, 2.8) | poly((x + k * 7, y + 3), (x + k * 12, y + 3), (x + k * 9, y + 7.6)), lambda a, b: 'C' if (a + b) % 5 == 0 else 'B')], self.shade)
    TAIL = dict(Dog.TAIL, down=[(0, 0), (-1, -0.4), (-2.4, -1.4)])
    tr = (1.8, 1.8)
    def tail(self, s, x, y, how):
        pts = [(x + a, y + b) for a, b in self.TAIL[how]]; m = pts[0]; far = math.hypot(pts[-1][0] - x, pts[-1][1] - y)
        mask = path(pts, 1.6, 1.4)
        for i, (a, b) in enumerate(pts[1:]): mask |= fluff((a + m[0]) / 2, (b + m[1]) / 2 + 1.2, 3.4 + i * 0.5, 2.8 + i * 0.4, 6, 0.2, 0.3 * i); m = (a, b)
        s.paint([(mask, lambda a, b: 'B' if (a * 2 + b) % 5 == 0 else 'T')], self.shade)

class Husky(Dog):
    R = 5.9; HY = 7.4
    ear_front = False
    far = 'V'; toe = 7
    def body(self, u, v): return 'W' if v > 0.66 or u > 0.92 else 'T' if v > 0.52 else 'B'
    def chest(self, x, y): return 'W' if abs(x) < 0.62 - 0.12 * y else 'B'
    def leg(self, v): return 'W' if v > 0.12 else 'T'
    def headcol(self, u, v, t):
        u -= t * 0.7
        if v < -1.5 - (1.8 if 2.5 < abs(u) < 6 else 0) and abs(u) > 0.9 or abs(u) > 7.6: return 'B'
        if abs(u) <= 0.9 and v < -3: return 'T'
        return 'W'
    def ears(self, s, x, y, t):
        for k in (-1, 1):
            s.paint([(poly((x + k * 9, y - 2), (x + k * 8.4, y - 12.6), (x + k * 7, y - 12.6), (x + k * 2, y - 5)), 'B')], self.shade)
            for c in poly((x + k * 7.6, y - 5), (x + k * 7.4, y - 10), (x + k * 4.4, y - 5.6)): s.put(*c, 'P')
    def sidecol(self, u, v): return 'W' if v > 0.5 else 'B'
    def sideear(self, s, x, y):
        s.paint([(poly((x - 6, y - 3), (x - 4.5, y - 10), (x - 0.5, y - 5)), 'B')], self.shade)
        for c in poly((x - 4.6, y - 5), (x - 4, y - 8), (x - 2.4, y - 5.4)): s.put(*c, 'P')
    TAIL = dict(Dog.TAIL, up=[(0, 0), (-4, -3), (-5, -7), (-2, -10), (2, -8.5)], l=[(0, 0), (-5, -3), (-7, -7), (-4, -10), (0, -9.5)], r=[(0, 0), (-3, -4), (-3.5, -8), (-0.5, -11), (3.5, -9)],
                sit=[(0, 0), (-6, 0), (-9, -4), (-7, -7.5)], sit2=[(0, 0), (-5, -2), (-7, -6), (-4.5, -9)], out=[(0, 0), (5, 0), (8, -4), (6, -7)], out2=[(0, 0), (4, -2), (6, -6), (4, -9)])
    tr = (2.3, 1.9)
    def tail(self, s, x, y, how):
        pts = [(x + a, y + b) for a, b in self.TAIL[how]]; n = len(pts)
        def col(a, b):
            i = min(range(n), key=lambda k: math.hypot(a - pts[k][0], b - pts[k][1]))
            return 'W' if i >= n - 1 else 'T' if i == n - 2 else 'B'
        s.paint([(path(pts, *self.tr), col)], self.shade)

class Poodle(Dog):
    EYES = 4.1
    L, R, LEG, LIMB = 10.5, 5.6, 8, 1.4
    HX, HY = 7.6, 7.4; NECK = 3.8; HAT = 4
    muz = (4.2, 3.6, 3.8); paw = 'T'; toe = 0
    def curl(self, a, b): return 'B' if (a % 3 == 0 and b % 4 == 0) or (a % 3 == 1 and b % 4 == 1) or (a % 3 == 2 and b % 4 == 3) else 'T'
    def body(self, u, v): return None
    def chest(self, x, y): return None
    def leg(self, v): return 'T'
    far = 'G'
    def pom(self, *c):
        out = set()
        for (x, y, r) in c: out |= fluff(x, y, r, r, 7, 0.1)
        return out
    def trunk(self, cx, cy, rx, ry): return ell(cx - 1, cy + 0.2, rx - 1, ry - 1.4, 2.4) | self.pom((cx + rx * 0.58, cy, ry + 1.4), (cx - rx * 0.75, cy - 0.2, ry - 0.4))
    def torso(self, x, y0, y1, r0, r1): return cap(x, y0, x, y1, r0, r1 - 0.8) | self.pom((x, y0 + 2.5, r0 + 2.4))
    def limb(self, x0, y0, x1, y1, r=None):
        m = Dog.limb(self, x0, y0, x1, y1, 1.2)
        d = math.hypot(x1 - x0, y1 - y0) or 1
        k = max(0, (d - 2.2) / d)
        return m | ell(x0 + (x1 - x0) * k, y0 + (y1 - y0) * k, 2.7, 2.1)
    def headcol(self, u, v, t): return 'T'
    def muzcol(self, u, v, t): return 'W'
    def ears(self, s, x, y, t):
        for k in (-1, 1): s.paint([(self.pom((x + k * 9, y + 0.5, 3.8), (x + k * 9.6, y + 4.6, 3.6)), self.curl)], self.shade)
        s.paint([(self.pom((x - 4.2, y - 6.4, 4), (x + 4.2, y - 6.4, 4), (x, y - 8, 5)), self.curl)], self.shade)
    def side(self, s, x, y):
        Dog.side(self, s, x, y)
        s.paint([(self.pom((x - 1.5, y - 6, 4.8)), self.curl)], self.shade)
    def sidecol(self, u, v): return 'W' if v > 2.4 and u > 4 else 'T'
    def sideear(self, s, x, y): s.paint([(self.pom((x - 5, y - 0.5, 3.4), (x - 5.6, y + 3, 3.4)), self.curl)], self.shade)
    TAIL = dict(Dog.TAIL, down=[(0, 0), (-1.4, -0.6), (-3, -1.6)])
    def tail(self, s, x, y, how):
        pts = [(x + a, y + b) for a, b in self.TAIL[how]]
        s.paint([(path(pts, 1, 0.9), 'T'), (self.pom((*pts[-1], 3.3)), self.curl)], self.shade)

class Pug(Dog):
    L, R, LEG, LIMB = 10.5, 6.8, 4.5, 1.8
    HX, HY = 9.6, 7.8; NECK = 5
    muz = (5.6, 4.0, 3.4); mask = 'B'; paw = 'B'; toe = 2
    far = 'G'
    def body(self, u, v): return 'W' if v > 0.8 and u > 0.3 else 'T'
    def chest(self, x, y): return 'W' if x * x / 0.3 + y * y / 0.6 < 1 else 'T'
    def headcol(self, u, v, t):
        if v in (-6, -4) and abs(u - t) in (1, 2, 3) and not (v == -6 and abs(u - t) == 3): return 'G'
        return 'B' if 2.6 < abs(u - t) < 6.6 and -2 <= v <= 2 and not abs(u - t) > 6 else 'T'
    def eyes(self, s, x, y, how, t, gap=4.4, lift=0): Dog.eyes(self, s, x, y, how, t, gap + 0.4, lift)
    def ears(self, s, x, y, t):
        for k in (-1, 1): s.paint([(poly((x + k * 5, y - 7.6), (x + k * 10.8, y - 6.2), (x + k * 11.6, y - 0.6), (x + k * 9.2, y - 0.4)), 'B')], self.shade)
    def extra(self, s, x, y, t):
        for k in (-1, 1): s.stamp(round(x + t + k * 6.8), round(y + 3), ["G", "G", "G"])
    def side(self, s, x, y):
        skull = ell(x, y, 7.6, 6.6, 2.3); snout = ell(x + 6, y + 2, 3.8, 3.8, 2.4)
        s.paint([(skull, 'T'), (snout, 'B')], self.shade)
        s.stamp(round(x + 8), round(y - 1), ["NNN", "NN."])
        s.stamp(round(x + 2), round(y - 3), ["KKK", "HKE", "KEE"])
        s.paint([(poly((x - 6, y - 5.6), (x - 1, y - 6), (x - 4, y + 0.6)), 'B')], self.shade)
        s.head = (x, y, 1, 0)
    curlat = {'up': (-2.6, -3), 'l': (-3.2, -2), 'r': (-1.6, -3.6), 'down': (-3, -1), 'sit': (-3, -2.6), 'sit2': (-2.6, -3.6), 'out': (3, -2.6), 'out2': (2.6, -3.6)}
    def tail(self, s, x, y, how):
        a, b = self.curlat[how]
        s.paint([(ell(x + a, y + b, 3.1, 3.0) | cap(x, y, x + a, y + b, 1.6), 'T')], self.shade)
        s.stamp(round(x + a - 1), round(y + b - 1), ["KK.", "..K", ".K."])

class Schnauzer(Dog):
    L, R, LEG = 10, 5.4, 8
    HX, HY = 8.2, 7.4
    muz = (6.6, 4.6, 4.6); far = 'V'; toe = 7
    def body(self, u, v): return 'W' if v > 0.8 or u > 0.95 else 'T' if v > 0.62 else 'B'
    def chest(self, x, y): return 'W' if abs(x) < 0.3 else 'T' if abs(x) < 0.5 else 'B'
    def leg(self, v): return 'W' if v > 0.2 else 'T'
    def limb(self, x0, y0, x1, y1, r=None): return cap(x0, y0, x1, y1, 1.6, 2.1) | ell(x1 + 0.4, y1 - 0.4, 2.6, 1.5)
    def headcol(self, u, v, t): return 'T' if abs(u) < 5.4 else 'B'
    def head(self, s, x, y, eyes='open', mouth='idle', t=0):
        beard = set()
        for i in (-2, -1, 0, 1, 2): beard |= poly((x + t + i * 2.7 - 2.2, y + 5), (x + t + i * 2.7 + 2.2, y + 5), (x + t + i * 2.7 - 0.4, y + 11.4 - abs(i) * 1.2))
        s.paint([(beard, 'W')], self.shade)
        Dog.head(self, s, x, y, eyes, mouth, t)
    def ears(self, s, x, y, t):
        for k in (-1, 1): s.paint([(poly((x + k * 3.4, y - 8), (x + k * 9.6, y - 8.4), (x + k * 11, y - 2.4), (x + k * 7.4, y - 3.6)), 'B')], self.shade)
    def extra(self, s, x, y, t):
        for k in (-1, 1): s.stamp(round(x + t + k * 4.6 - 1.6), round(y - 4), [".WWW", "WWWW"] if k > 0 else ["WWW.", "WWWW"])
    def side(self, s, x, y):
        Dog.side(self, s, x, y)
        b = set()
        for i in range(3): b |= poly((x + 3 + i * 3, y + 3), (x + 7 + i * 3, y + 3), (x + 4.6 + i * 3, y + 7.4))
        s.paint([(b, 'W')], self.shade); s.stamp(round(x + 1), round(y - 4), ["WWWWW"])
    TAIL = {k: [(0, 0), (a[1][0] * 0.8, a[1][1] * 0.9)] for k, a in Dog.TAIL.items()}
    TAIL.update(up=[(0, 0), (-2.4, -5)], l=[(0, 0), (-3.6, -4)], r=[(0, 0), (-1, -5.4)], down=[(0, 0), (-4, -1)])
    tr = (1.7, 1.6)
    def tailcol(self, d): return 'B'

class Corgi(Dog):
    L, R, LEG, LIMB = 11.5, 6.0, 4.4, 1.7
    HX, HY = 9.0, 7.2
    muz = (5.2, 3.8, 3.6); ear_front = False; toe = 5; far = 'V'
    def body(self, u, v): return 'W' if v > 0.72 or u > 0.86 else 'B' if v < 0.32 and 0.15 < u < 0.7 else 'T'
    def chest(self, x, y): return 'W' if abs(x) < 0.66 - 0.2 * y else 'T'
    def headcol(self, u, v, t): return 'W' if abs(u - t) < 1.3 or v > 2.2 else 'T'
    def ears(self, s, x, y, t):
        for k in (-1, 1):
            s.paint([(poly((x + k * 8.8, y - 1), (x + k * 11.4, y - 11), (x + k * 9.6, y - 13), (x + k * 6.6, y - 12), (x + k * 2, y - 5)), 'B')], self.shade)
            for c in poly((x + k * 8.2, y - 4.6), (x + k * 9.6, y - 10), (x + k * 7.6, y - 10.4), (x + k * 4.6, y - 5.6)): s.put(*c, 'P')
    def sidecol(self, u, v): return 'W' if v > 1.6 else 'T'
    def sideear(self, s, x, y):
        s.paint([(poly((x - 6.4, y - 3), (x - 6.4, y - 10.4), (x - 3.6, y - 11), (x - 0.4, y - 5)), 'B')], self.shade)
        for c in poly((x - 5, y - 5), (x - 5, y - 9), (x - 2.4, y - 5.4)): s.put(*c, 'P')
    TAIL = dict(Dog.TAIL, up=[(0, 0), (-3, -3)], l=[(0, 0), (-3.6, -2)], r=[(0, 0), (-2, -4)], down=[(0, 0), (-3, 0)], sit=[(0, 0), (-4, -1.6)], sit2=[(0, 0), (-3.6, -3)], out=[(0, 0), (4, -1.6)], out2=[(0, 0), (3.6, -3)])
    tr = (2.2, 1.7)

class Pomeranian(Dog):
    L, R, LEG, LIMB = 9.5, 7.0, 5, 1.5
    HX, HY = 9.4, 7.6; NECK = 6
    muz = (4.0, 3.0, 3.6); ear_front = False; toe = 7; far = 'V'
    def body(self, u, v): return 'W' if v > 0.72 or u > 0.84 else 'B' if (int(u * 20) * 2 + int(v * 10) * 3) % 11 == 0 else 'T'
    def chest(self, x, y): return 'W' if x * x / 0.4 + (y + 0.2) ** 2 / 0.8 < 1 else 'T'
    def leg(self, v): return 'W' if v > 0.4 else 'T'
    def trunk(self, cx, cy, rx, ry): return fluff(cx - 0.5, cy, rx + 1, ry + 0.8, 14, 0.09)
    def torso(self, x, y0, y1, r0, r1): return cap(x, y0, x, y1, r0, r1) | fluff(x, y0 + 4, r0 + 3.4, 7.4, 12, 0.1)
    def skull(self, x, y): return fluff(x, y + 0.4, self.HX + 1.8, self.HY + 1.6, 16, 0.08) | ell(x, y, self.HX, self.HY, 2.4)
    def headcol(self, u, v, t): return 'W' if (u - t) ** 2 / 34 + (v - 3) ** 2 / 15 < 1 else 'B' if abs(u) > 8.6 else 'T'
    def ears(self, s, x, y, t):
        for k in (-1, 1):
            s.paint([(poly((x + k * 8.6, y - 4), (x + k * 8.2, y - 11.4), (x + k * 6.4, y - 11.6), (x + k * 2.6, y - 6)), 'B')], self.shade)
            for c in poly((x + k * 7.2, y - 7), (x + k * 7, y - 9.6), (x + k * 5, y - 7)): s.put(*c, 'P')
    def side(self, s, x, y):
        s.paint([(fluff(x - 2, y + 0.5, 8.6, 7.6, 12, 0.1), 'T')], self.shade)
        Dog.side(self, s, x, y)
    def sidecol(self, u, v): return 'W' if v > 1.2 and u > 0 else 'T'
    def sideear(self, s, x, y):
        s.paint([(poly((x - 5, y - 4), (x - 4, y - 9), (x - 0.6, y - 5.4)), 'B')], self.shade)
    PL = {'up': (-3, -7), 'l': (-5, -6), 'r': (-1, -8), 'down': (-2, -3), 'sit': (-7, -4), 'sit2': (-6, -7), 'out': (6, -4), 'out2': (5, -7)}
    def tail(self, s, x, y, how):
        a, b = self.PL[how]
        s.paint([(cap(x, y, x + a, y + b, 2) | fluff(x + a, y + b, 5, 5, 10, 0.12), lambda p, q: 'W' if math.hypot(p - x - a - 0.5, q - y - b + 0.5) < 2.8 else 'T')], self.shade)

# ───────────────────────── poses ─────────────────────────

FN, FF, HN, HF = 0, 1, 2, 3   # front near / far, hind near / far

def walk(p, reach=3.4, lift=2.2):
    """Four beats: each leg swings forward in the air, then pushes back on the ground."""
    out = []
    for off in (0.0, 0.5, 0.75, 0.25):
        a = 2 * math.pi * (p + off)
        out.append((reach * math.cos(a), max(0, math.sin(a)) * lift))
    return out
STAND = [(0, 0)] * 4

def side(k, tail='up', legs=STAND, bob=0, drop=0, tilt=0, head=(0, 0), eyes='open', mouth='idle', nose=False, collar=True, look=1.4, crouch=0, front=None, hind=None):
    """On all fours, facing right. drop: the chest is this much lower than the hips. tilt: the reverse, in the air."""
    s = Sheet()
    top = FLOOR - 0.6
    cx = 20 - (k.L - 10.5) * 0.4
    leg = k.LEG - crouch
    cy = FLOOR - leg - k.R + 1 + bob
    hx, sx = cx - k.L + 3, cx + k.L - 4.4
    hy, sy = cy - (tilt and -tilt), cy + drop - tilt
    k.tail(s, cx - k.L + 1.2, hy - k.R * 0.35, tail)
    def limb(i):
        fr = i in (FN, FF); far = i in (FF, HF)
        x0 = (sx if fr else hx) + (5 if far else 0); y0 = (sy if fr else hy) + k.R * 0.45
        dx, up = legs[i]
        pose = front if fr else hind
        if pose: x1, y1 = pose[1 if far else 0]; x1 += x0; y1 = min(y1 + y0, FLOOR - 1)
        else: x1, y1 = x0 + dx - 0.3, FLOOR - 1 - up
        return x0, y0, x1, y1
    def legcol(x0, y0, x1, y1):
        d = math.hypot(x1 - x0, y1 - y0) or 1; d0 = k.R * 0.5
        return lambda a, b: k.leg(max(0, min(1, (((a - x0) * (x1 - x0) + (b - y0) * (y1 - y0)) / d - d0) / max(1, d - d0 + 1))))
    for i in (HF, FF): s.paint([(k.limb(*limb(i)), k.far)], None)
    hxx, hyy = cx + k.L + 2.6 + head[0], cy - k.R - 3.2 + drop + head[1] - tilt
    fur = k.shade
    def bodycol(a, b):
        u = (a - cx + k.L) / (2 * k.L); mid = hy + (sy - hy) * u
        v = (b - mid + k.R) / (2 * k.R)
        c = k.body(max(0, min(1, u)), max(0, min(1, v)))
        return c if c else k.curl(a, b)
    if hy == sy: trunk = k.trunk(cx, cy, k.L, k.R)
    else:
        trunk = set()
        for i in range(9):
            q = i / 8; trunk |= ell(cx - k.L + k.R + q * 2 * (k.L - k.R), hy + (sy - hy) * q, k.R, k.R, 2.2)
        if isinstance(k, Pomeranian): trunk |= fluff(cx + 2, (hy + sy) / 2, k.L, k.R + 1, 13, 0.1)
    neck = cap(sx + 0.5, sy - 1, hxx - 2.5, min(hyy + 4, sy + 1), k.NECK + 0.6, k.NECK)
    if isinstance(k, Poodle): neck |= k.pom((sx + 1.5, sy - 1, 5.4))
    near = []
    for i in (HN, FN):
        l = limb(i); near.append((k.limb(*l), legcol(*l)))
        if i == HN: near.append((ell(l[0] - 0.2, l[1] - 1.4, 3.6, 3.8), bodycol))
    s.paint(near + [(neck, bodycol), (trunk, bodycol)] if not front else [(neck, bodycol), (trunk, bodycol)] + near, fur)
    if nose: k.side(s, hxx, hyy)
    else:
        if collar and k.collar: k.collar(s, hxx - 1.4, hyy + k.HY + 1.2)
        k.head(s, hxx, hyy, eyes, mouth, look)
        if collar: s.neck = (hxx - 1.4, hyy + k.HY + 1.6)
    return s

def sit(k, tail='sit', eyes='open', mouth='idle', head=(0, 0), x=MID, arms=None, collar=True, low=0, after=None):
    """Sitting up, facing you. arms: where the front paws go, (dx, dy) from the shoulders, or None to stand on them."""
    s = Sheet()
    hy = 15.2 + low
    y0, y1 = hy + 8, FLOOR - 6.2
    k.tail(s, x - 6.5, FLOOR - 2.6, tail)
    r1 = 7.2 + (k.R - 5.6) * 0.5
    # hind legs: folded at either side, with their paws poking out
    hind = [(ell(x + d * (r1 - 0.6), FLOOR - 3.4, 3.8, 3.8), lambda a, b: chest(a, b)) for d in (-1, 1)]
    feet = [(ell(x + d * (r1 + 0.6), FLOOR - 0.9, 3.0, 1.5), lambda a, b: k.leg(1)) for d in (-1, 1)]
    def chest(a, b):
        c = k.chest((a - x) / (r1 + 2), (b - (y0 + y1) / 2) / 8)
        return c if c else k.curl(a, b)
    s.paint(hind + [(k.torso(x, y0, y1, 4.6, r1), chest)] + feet, k.shade)
    sh = y0 + 2.6
    for i, d in enumerate((-1, 1)):
        a = arms[i] if arms else None
        if a is None: s.paint([(cap(x + d * 2.9, sh + 2, x + d * 2.9, FLOOR - 1.2, k.LIMB, k.LIMB) | ell(x + d * 3.0, FLOOR - 1, k.LIMB + 0.7, 1.4), lambda p, q: k.leg((q - sh) / (FLOOR - sh)))], k.shade)
    if collar and k.collar: k.collar(s, x + head[0] * 0.5, hy + head[1] + k.HY + 1.2)
    k.head(s, x + head[0], hy + head[1], eyes, mouth, 0)
    s.neck = (x + head[0] * 0.5, hy + head[1] + k.HY + 1.6)
    if after: after(s)
    for i, d in enumerate((-1, 1)):
        if arms and arms[i]:
            ax, ay = x + d * 4.8, sh; bx, by = ax + d * arms[i][0], ay + arms[i][1]
            q = lambda a, b, ax=ax, ay=ay, bx=bx, by=by: k.leg(min(1, math.hypot(a - ax, b - ay) / (math.hypot(bx - ax, by - ay) or 1)))
            s.paint([(cap(ax, ay, bx, by, k.LIMB, k.LIMB + 0.4), q)], k.shade)
    return s

def upright(k, arms, legs, eyes='open', mouth='idle', head=(0, 0), hop=0, tail='sit', lean=0, y=14.6, arms_behind=False, collar=True):
    """On its hind legs, or dangling. arms / legs: paw positions from the shoulders / hips."""
    s = Sheet(); x = MID; hy = y - hop
    y0, y1 = hy + 8.4, hy + 13.6
    r = 5.2 + (k.R - 5.6) * 0.5
    k.tail(s, x + (5 if tail.startswith(('out', 'hang')) else -5), y1 + 1, tail)
    def chest(a, b):
        c = k.chest((a - x) / 8, (b - (y0 + y1) / 2) / 7)
        return c if c else k.curl(a, b)
    def limb(ax, ay, d, to):
        bx, by = ax + d * to[0], ay + to[1]
        q = lambda a, b: k.leg(min(1, math.hypot(a - ax, b - ay) / (math.hypot(bx - ax, by - ay) or 1)))
        return (k.limb(ax, ay, bx, by) if to[1] > 0 else cap(ax, ay, bx, by, k.LIMB, k.LIMB + 0.4), q)
    L = [limb(x + d * 4, y1 + 0.6, d, legs[i]) for i, d in enumerate((-1, 1))]
    A = [limb(x + d * (r - 0.4), y0 + 1.4, d, arms[i]) for i, d in enumerate((-1, 1))]
    if arms_behind:
        for a in A: s.paint([a], k.shade)
    s.paint(L + [(k.torso(x, y0, y1, 4.4, r), chest)], k.shade)
    if collar and k.collar: k.collar(s, x + lean * 0.5, hy + k.HY + 1.2)
    if not arms_behind:
        for a in A: s.paint([a], k.shade)
    k.head(s, x + lean + head[0], hy + head[1], eyes, mouth, 0)
    s.neck = (x + lean * 0.5, hy + k.HY + 1.6)
    return s

def lie(k, eyes='blink', mouth='idle', breathe=0, x=0, head=(0, 0), tail='down', paws=(0, 0), tuck=False, after=None, look=1.2):
    """Flat out (dogs) or tucked into a loaf (cats)."""
    s = Sheet(); f = FLOOR
    R = (6.2 if tuck else 4.6) + breathe * 0.7 + (k.R - 5.6) * 0.35
    cx = 19.5 + x; cy = f - R + 0.4
    L = 12.6 if tuck else 13
    k.tail(s, cx - L + 2, f - 1.8, 'flat' if k.cat else tail)
    def col(a, b):
        c = k.body(max(0, min(1, (a - cx + L) / (2 * L))), max(0, min(0.78, (b - cy + R) / (2 * R))))
        return c if c else k.curl(a, b)
    if not tuck: s.paint([(cap(cx + 9, f - 1.6, cx + 21.6 + paws[1], f - 1.2, 1.6, 1.7), lambda a, b: k.far if a < cx + 18 else k.leg(1))], None)
    s.paint([(k.trunk(cx, cy, L, R), col)], k.shade)
    # the folded hind leg, and its paw
    s.paint([(ell(cx - 7, f - 3.4, 5, 3.7), col)], k.shade, 'G' if k.cat else 'K')
    s.paint([(ell(cx - 2.6, f - 0.9, 3.2, 1.5), lambda a, b: k.leg(1))], k.shade)
    if tuck:
        for i, px in enumerate((cx + 7.5, cx + 13)): s.paint([(ell(px + paws[i], f - 1.0 - (paws[i] and 1.2), 2.7, 1.6), lambda a, b: k.leg(1))], k.shade)
    else: s.paint([(cap(cx + 7, f - 1.4, cx + 18.6 + paws[0], f - 1.1, 1.8, 1.8), lambda a, b: k.leg(max(0, min(1, (a - cx - 9) / 10))))], k.shade)
    hx, hy = cx + 13 + head[0], f - (13.4 if tuck else 10) + head[1]
    if after: after(s, 'behind')
    k.head(s, hx, hy, eyes, mouth, look)
    if tuck: s.neck = (hx - 1, hy + k.HY + 1.4)
    if after: after(s, 'front')
    return s

def belly(k, legs, eyes='happy', mouth='smile'):
    """Rolled over: tummy and all four paws in the air."""
    s = Sheet(); f = FLOOR; cx, cy = 19, f - 4.2
    k.tail(s, cx - 11, f - 1.6, 'flat' if k.cat else 'down')
    base = [(6.5, 0), (10, 1), (20.5, 2), (24.5, 3)]
    for (px, i) in base:
        dx, h = legs[i]; far = i in (1, 3)
        s.paint([(cap(px, cy - 1, px + dx, cy - 2 - h, k.LIMB + 0.2, k.LIMB + 0.5), (lambda a, b: k.far) if far else (lambda a, b, h=h: k.leg(min(1, (cy - 2 - b) / h))))], None if far else k.shade)
    def col(a, b): return 'W' if b < cy + 0.5 else (k.body(0.6, 0.55) or k.curl(a, b))
    s.paint([(k.trunk(cx, cy, 13, 4.6), col)], k.shade)
    k.head(s, 34.4, f - 7.6, eyes, mouth, 1)
    return s

def curl(k, breathe=0):
    s = Sheet(); f = FLOOR; cx, cy = 18, f - 7.4 - breathe * 0.5
    R = 7.6 + breathe * 0.5
    def col(a, b):
        c = k.body(max(0, min(1, (a - cx + 13) / 26)), max(0, min(0.7, (b - cy + R) / (2 * R))))
        return c if c else k.curl(a, b)
    s.paint([(k.trunk(cx, cy, 13.4, R), col)], k.shade)
    s.paint([(ell(cx - 5, f - 5, 6, 4.8), col)], k.shade)
    k.head(s, cx + 12, f - 7.8, 'blink', 'idle', 0)
    if k.cat:  # the tail comes round to the chin
        s.paint([(path([(cx - 10, f - 2.5), (cx - 4, f - 1.2), (cx + 6, f - 1.2)], 1.7, 1.6), lambda a, b: 'j' if a > cx else 'I' if a % 4 == 0 else 'W')], k.shade)
    else:
        for px in (cx + 1, cx + 6): s.paint([(ell(px, f - 1, 3, 1.5), lambda a, b: k.leg(1))], k.shade)
    return s
