"""Geometry for the M3U Glow mark (# + glowing play), 256-unit canvas."""
import math

BAR = 34                      # bar thickness
LO, HI = 24, 232              # bar extent
V1, V2 = 62, 160              # left edges of vertical bars  -> cell 96..160
H1, H2 = 62, 160              # top edges of horizontal bars
CELL = (V1 + BAR, V2)         # 96..160 (64 wide)

END_RADIUS = 7                # softened bar ends (Charm), junctions stay square

def rounded_rect(x, y, w, h, r=END_RADIUS):
    return (f"M{x+r} {y}H{x+w-r}A{r} {r} 0 0 1 {x+w} {y+r}V{y+h-r}A{r} {r} 0 0 1 {x+w-r} {y+h}"
            f"H{x+r}A{r} {r} 0 0 1 {x} {y+h-r}V{y+r}A{r} {r} 0 0 1 {x+r} {y}Z")

def hash_path():
    return " ".join([
        rounded_rect(V1, LO, BAR, HI-LO), rounded_rect(V2, LO, BAR, HI-LO),
        rounded_rect(LO, H1, HI-LO, BAR), rounded_rect(LO, H2, HI-LO, BAR),
    ])

def rounded_polygon(pts, r):
    out = []
    n = len(pts)
    for i in range(n):
        p0, p1, p2 = pts[i-1], pts[i], pts[(i+1) % n]
        v1 = (p0[0]-p1[0], p0[1]-p1[1]); v2 = (p2[0]-p1[0], p2[1]-p1[1])
        l1, l2 = math.hypot(*v1), math.hypot(*v2)
        u1 = (v1[0]/l1, v1[1]/l1); u2 = (v2[0]/l2, v2[1]/l2)
        ang = math.acos(max(-1, min(1, u1[0]*u2[0]+u1[1]*u2[1])))
        t = r / math.tan(ang/2)
        a = (p1[0]+u1[0]*t, p1[1]+u1[1]*t); b = (p1[0]+u2[0]*t, p1[1]+u2[1]*t)
        out.append((a, b))
    d = f"M{out[0][1][0]:.2f} {out[0][1][1]:.2f} "
    for i in range(1, n+1):
        a, b = out[i % n]
        d += f"L{a[0]:.2f} {a[1]:.2f} A{r} {r} 0 0 1 {b[0]:.2f} {b[1]:.2f} "
    return d + "Z"

def play_path(scale=1.0):
    # optically centred in the cell: centroid sits ~3 units right of the cell centre
    cx, cy, h = 130, 128, 46 * scale
    w = h * math.sqrt(3) / 2   # edges at exactly 30°
    pts = [(cx - w/3, cy - h/2), (cx + 2*w/3, cy), (cx - w/3, cy + h/2)]
    return rounded_polygon(pts, 5 * scale)

def cell_path():
    a, b = CELL
    return f"M{a+8} {a+8}H{b-8}V{b-8}H{a+8}Z"
