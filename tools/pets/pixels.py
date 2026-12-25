"""
A tiny pixel-art kit: shapes are sets of (x, y) cells; a Sheet paints groups of them as one
silhouette with a one-cell outline around it and a soft shade along its underside.
"""
import math

W, H = 47, 38        # sprite size
MID = 23             # the column feet / grips are centred on
FLOOR = 36           # last row a paw fills; its outline sits on row 37

def ell(cx, cy, rx, ry, n=2.0):
    return {(x, y) for x in range(math.floor(cx - rx), math.ceil(cx + rx) + 1) for y in range(math.floor(cy - ry), math.ceil(cy + ry) + 1)
            if (abs(x - cx) / rx) ** n + (abs(y - cy) / ry) ** n <= 1.0}

def cap(x0, y0, x1, y1, r0, r1=None):
    """A limb: a line that is r0 thick at one end and r1 at the other."""
    r1 = r0 if r1 is None else r1
    R = max(r0, r1); L = (x1 - x0) ** 2 + (y1 - y0) ** 2 or 1e-6
    out = set()
    for x in range(math.floor(min(x0, x1) - R), math.ceil(max(x0, x1) + R) + 1):
        for y in range(math.floor(min(y0, y1) - R), math.ceil(max(y0, y1) + R) + 1):
            t = max(0, min(1, ((x - x0) * (x1 - x0) + (y - y0) * (y1 - y0)) / L))
            if math.hypot(x - x0 - t * (x1 - x0), y - y0 - t * (y1 - y0)) <= r0 + t * (r1 - r0): out.add((x, y))
    return out

def path(pts, r0, r1=None):
    r1 = r0 if r1 is None else r1
    n = len(pts) - 1; out = set()
    for i in range(n):
        a = r0 + (r1 - r0) * i / n; b = r0 + (r1 - r0) * (i + 1) / n
        out |= cap(*pts[i], *pts[i + 1], a, b)
    return out

def poly(*pts):
    xs = [p[0] for p in pts]; ys = [p[1] for p in pts]; out = set()
    for x in range(math.floor(min(xs)), math.ceil(max(xs)) + 1):
        for y in range(math.floor(min(ys)), math.ceil(max(ys)) + 1):
            sgn = []
            for i in range(len(pts)):
                (ax, ay), (bx, by) = pts[i], pts[(i + 1) % len(pts)]
                sgn.append((bx - ax) * (y - ay) - (by - ay) * (x - ax))
            if all(s >= -0.35 for s in sgn) or all(s <= 0.35 for s in sgn): out.add((x, y))
    return out

def fluff(cx, cy, rx, ry, tufts=11, amp=0.13, phase=0.0):
    """An ellipse with a shaggy edge."""
    out = set()
    for x in range(math.floor(cx - rx * 1.3), math.ceil(cx + rx * 1.3) + 1):
        for y in range(math.floor(cy - ry * 1.3), math.ceil(cy + ry * 1.3) + 1):
            u, v = (x - cx) / rx, (y - cy) / ry
            saw = (math.atan2(v, u) / (2 * math.pi) * tufts + phase) % 1.0
            if math.hypot(u, v) <= 1 - amp + 2 * amp * saw: out.add((x, y))
    return out

class Sheet:
    def __init__(self):
        self.g = [['.'] * W for _ in range(H)]
        self.head = self.neck = None    # where accessories go

    def put(self, x, y, ch):
        x, y = round(x), round(y)
        if 0 <= x < W and 0 <= y < H: self.g[y][x] = ch

    def paint(self, shapes, shade=None, outline='K', deep=2):
        """shapes: (cells, colour) back to front; colour is a letter or f(x, y) -> letter (None: leave)."""
        cells = {}
        for mask, col in shapes:
            for c in mask:
                v = col(*c) if callable(col) else col
                if v or c not in cells: cells[c] = v or 'W'
        if outline:
            for (x, y) in cells:
                for q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                    if q not in cells: self.put(*q, outline)
        for (x, y), v in cells.items():
            if shade and ((x, y + deep) not in cells or (x - 1, y + 1) not in cells): v = shade.get(v, v)
            self.put(x, y, v)

    def stamp(self, x, y, rows):
        assert len({len(r) for r in rows}) == 1, rows
        for j, r in enumerate(rows):
            for i, ch in enumerate(r):
                if ch not in '. ': self.put(x + i, y + j, ch)

    def rows(self): return [''.join(r) for r in self.g]
