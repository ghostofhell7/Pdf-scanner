"""
Sistem ikon "Premium Minimalist Duotone" untuk PDF Scanner.
Satu sumber kebenaran: path SVG (grid 48x48) + peran warna (ink / accent / white).
  - Menghasilkan app/src/main/java/com/example/pdfscanner/DuoIcons.kt  (dirender Compose, vektor)
  - Menghasilkan pratinjau PNG untuk 6 tema.
Jalankan: python3 tools/icons_spec.py
"""
import math, re, os, sys

# ------------------------------------------------------------------ helper path
def f(v):
    s = f"{v:.2f}".rstrip('0').rstrip('.')
    return s if s not in ('-0', '') else '0'
def rr(x, y, w, h, r):
    return (f"M{f(x+r)} {f(y)} H{f(x+w-r)} A{f(r)} {f(r)} 0 0 1 {f(x+w)} {f(y+r)} V{f(y+h-r)} "
            f"A{f(r)} {f(r)} 0 0 1 {f(x+w-r)} {f(y+h)} H{f(x+r)} A{f(r)} {f(r)} 0 0 1 {f(x)} {f(y+h-r)} "
            f"V{f(y+r)} A{f(r)} {f(r)} 0 0 1 {f(x+r)} {f(y)} Z")
def circ(cx, cy, r):
    return f"M{f(cx-r)} {f(cy)} A{f(r)} {f(r)} 0 1 0 {f(cx+r)} {f(cy)} A{f(r)} {f(r)} 0 1 0 {f(cx-r)} {f(cy)} Z"
def line(*pts):
    return "M" + " L".join(f"{f(x)} {f(y)}" for x, y in pts)
def poly(pts):
    return "M" + " L".join(f"{f(x)} {f(y)}" for x, y in pts) + " Z"

P, A, W = 1, 2, 3     # peran warna: ink, accent, putih
def F(d, role, alpha=1.0, grad=False): return dict(d=d, role=role, stroke=False, sw=0, alpha=alpha, grad=grad)
def S(d, role, sw=2.2, alpha=1.0): return dict(d=d, role=role, stroke=True, sw=sw, alpha=alpha, grad=False)

DOC = "M13 5 H29 L39 15 V40 A3 3 0 0 1 36 43 H13 A3 3 0 0 1 10 40 V8 A3 3 0 0 1 13 5 Z"
FOLD = "M29 5 V13 A2 2 0 0 0 31 15 H39"

def star(cx, cy, ro, ri, n=4, rot=-90):
    pts = []
    for k in range(n * 2):
        r = ro if k % 2 == 0 else ri
        a = math.radians(rot + k * 180 / n)
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return poly(pts)

def gear(cx, cy, ro, ri, teeth=8):
    pts = []
    step = 360 / teeth
    for k in range(teeth):
        a0 = k * step
        for (da, r) in ((-step * 0.30, ri), (-step * 0.17, ro), (step * 0.17, ro), (step * 0.30, ri)):
            a = math.radians(a0 + da - 90)
            pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return poly(pts)

def pencil():
    T = (24.5, 41.5); E = (41.5, 24.5)
    dx, dy = (E[0] - T[0]), (E[1] - T[1]); L = math.hypot(dx, dy); dx /= L; dy /= L
    nx, ny = dy * -1, dx           # tegak lurus
    nx, ny = -dy, dx
    w = 3.7; b = 7.0
    B = (T[0] + dx * b, T[1] + dy * b)
    pts = [T, (B[0] + nx * w, B[1] + ny * w), (E[0] + nx * w, E[1] + ny * w),
           (E[0] - nx * w, E[1] - ny * w), (B[0] - nx * w, B[1] - ny * w)]
    return poly(pts), (B, (B[0] + dx * 0, B[1] + dy * 0), nx, ny, w, dx, dy, E)

pen_d, pen_info = pencil()

ICONS = {}
def icon(name, accent, layers): ICONS[name] = (accent, layers)

# 1 Kamera
body = rr(6, 15, 36, 25, 7)
icon('camera', '#4C8DFF', [
    F(body, A, .20, True), S(body, P), S("M17 15 L19.2 10.5 H28.8 L31 15", P),
    S(circ(24, 27.5, 8.2), P), F(circ(24, 27.5, 4.7), A, 1, True), F(circ(22.3, 25.8, 1.3), W, .85),
    F(circ(36, 20.5, 1.7), A)])
# 2 KTP / ID
card = rr(5, 10, 38, 28, 6)
icon('id', '#22C55E', [
    F(card, A, .20, True), S(card, P), F(circ(16.5, 21, 4), A), S("M9.5 32.5 A7 5.5 0 0 1 23.5 32.5", A, 2.4),
    S(line((27.5, 20), (37, 20)), P), S(line((27.5, 26), (37, 26)), P), S(line((27.5, 32), (33.5, 32)), P, 2.2, .6)])
# 3 Foto -> PDF
frame = rr(5, 8, 31, 26, 5)
icon('photoPdf', '#F59E0B', [
    F(frame, A, .20, True), S(frame, P), F(circ(14, 16.5, 2.8), A),
    S("M8.5 29.5 L16 21.5 L21.5 27 L26 22.5 L32.5 29.5", A, 2.4),
    F(circ(36, 34.5, 9.5), A, 1, True), S("M31.5 34.5 H40 M36.8 31 L40.3 34.5 L36.8 38", W, 2.2)])
icon('image', '#F97316', [
    F(rr(5, 8, 38, 32, 6), A, .20, True), S(rr(5, 8, 38, 32, 6), P), F(circ(15, 18, 3.2), A),
    S("M7.5 35 L17 25 L24 32 L30 26 L40.5 36", A, 2.6)])
# 4 Office -> PDF
icon('office', '#3B82F6', [
    F(DOC, A, .20, True), S(DOC, P), S(FOLD, P), S(line((15, 20), (26, 20)), P),
    S("M15 28 L16.8 35 L18.8 30.5 L20.8 35 L22.6 28", A, 2.0),
    S("M24.3 28 L30.3 35 M30.3 28 L24.3 35", A, 2.0),
    S("M32.5 35 V28 H34.8 A2.1 2.1 0 0 1 34.8 32.2 H32.5", A, 2.0)])
icon('word', '#2B7CD3', [
    F(DOC, A, .20, True), S(DOC, P), S(FOLD, P), S("M17 24 L20.5 37 L24.5 29 L28.5 37 L32 24", A, 3.0)])
icon('excel', '#1FA463', [
    F(DOC, A, .20, True), S(DOC, P), S(FOLD, P), S("M18 24 L31 37 M31 24 L18 37", A, 3.0)])
# 5 Gabung
back = rr(5, 7, 24, 30, 5); front = rr(17, 13, 24, 30, 5)
icon('merge', '#8B5CF6', [
    S(back, P, 2.2, .5), F(front, A, .20, True), S(front, P), S(line((23, 24), (35, 24)), P),
    S(line((23, 30), (31, 30)), P, 2.2, .6), F(circ(37, 38, 8), A, 1, True), S("M37 34 V42 M33 38 H41", W, 2.4)])
# 6 OCR
corners = "M6 15 V9 A3 3 0 0 1 9 6 H15 M33 6 H39 A3 3 0 0 1 42 9 V15 M42 33 V39 A3 3 0 0 1 39 42 H33 M15 42 H9 A3 3 0 0 1 6 39 V33"
icon('ocr', '#06B6D4', [
    S(corners, P, 2.4), S("M16 17 H32 M24 17 V31", A, 3.0), S(line((17, 37), (31, 37)), P, 2.2, .55)])
icon('search', '#0EA5E9', [
    F(DOC, A, .20, True), S(DOC, P), S(FOLD, P), S(line((15, 19), (24, 19)), P, 2.2, .6),
    S(circ(22.5, 28.5, 6), A, 2.6), S(line((27, 33), (32.5, 38.5)), A, 3.0)])
# 7 Folder
fbody = "M5 14 A3 3 0 0 1 8 11 H18 L22.5 15.5 H40 A3 3 0 0 1 43 18.5 V37 A3 3 0 0 1 40 40 H8 A3 3 0 0 1 5 37 Z"
fflap = "M5 22 A3 3 0 0 1 8 19 H40 A3 3 0 0 1 43 22 V37 A3 3 0 0 1 40 40 H8 A3 3 0 0 1 5 37 Z"
icon('folder', '#F5B93B', [
    F(fbody, A, .25), S(fbody, P), F(fflap, A, 1, True), S("M9 23.2 H39", W, 1.4, .35)])
# 8 Edit
icon('edit', '#6D7CFF', [
    F(DOC, A, .20, True), S(DOC, P), S(FOLD, P), S(line((15, 20), (24, 20)), P), S(line((15, 26), (21, 26)), P, 2.2, .6),
    F(pen_d, A), S(pen_d, A, 1.6)])
# 9 Compress
icon('compress', '#14B8A6', [
    F(DOC, A, .20, True), S(DOC, P), S(FOLD, P),
    S("M24.5 17 V24 M21 21 L24.5 24.5 L28 21", A, 2.4), S("M24.5 40 V33 M21 36 L24.5 32.5 L28 36", A, 2.4),
    S(line((19, 28.5), (30, 28.5)), P)])
# 10 Split
left = "M10 8 A3 3 0 0 1 13 5 H21.5 V43 H13 A3 3 0 0 1 10 40 Z"
right = "M27.5 5 H29 L39 15 V40 A3 3 0 0 1 36 43 H27.5 Z"
icon('split', '#F43F5E', [
    F(left, A, .20, True), S(left, P), F(right, A, .20, True), S(right, P), S(FOLD, P),
    S("M24.5 5 V9 M24.5 15 V19 M24.5 25 V29 M24.5 35 V39", A, 2.6)])
# 11 Protect
shield = "M24 5 L38 10 V22 C38 31 32 38 24 43 C16 38 10 31 10 22 V10 Z"
icon('protect', '#EAB308', [
    F(shield, A, .20, True), S(shield, P), F(rr(18.5, 22, 11, 9.5, 2.2), A, 1, True),
    S("M21 22 V19.5 A3 3 0 0 1 27 19.5 V22", A, 2.2), F(circ(24, 26.5, 1.4), W)])
# 12 Share
icon('share', '#38BDF8', [
    S("M16.5 21.5 L31.5 13.5 M16.5 26.5 L31.5 34.5", P, 2.4),
    F(circ(36, 11, 5.4), A, 1, True), F(circ(12, 24, 5.4), A, 1, True), F(circ(36, 37, 5.4), A, 1, True)])
# 13 Settings
icon('settings', '#94A3B8', [
    F(gear(24, 24, 19, 14.6), A, .22, True), S(gear(24, 24, 19, 14.6), P, 2.2), S(circ(24, 24, 6.2), A, 2.6)])
# 14 History
icon('history', '#A78BFA', [
    S("M9.6 17.5 A15.5 15.5 0 1 1 8.6 25", P, 2.5), S("M9 10.5 V18 H16.5", P, 2.5),
    S("M24 15 V24.5 L30.5 28.5", A, 2.6), F(circ(24, 24.5, 1.5), A)])
# 15 Print
icon('print', '#64A3FF', [
    S(rr(14, 6, 20, 13, 2.5), P), F(rr(6, 18, 36, 17, 5), A, .22, True), S(rr(6, 18, 36, 17, 5), P),
    F(rr(14, 28, 20, 14, 2.5), P, .16), S(rr(14, 28, 20, 14, 2.5), P),
    S(line((18, 33), (30, 33)), A, 2.2), S(line((18, 37.5), (26, 37.5)), A, 2.2), F(circ(37, 23, 1.7), A)])
# lainnya
icon('drop', '#60A5FA', [
    F("M24 6 C24 6 11 20.5 11 29 A13 13 0 0 0 37 29 C37 20.5 24 6 24 6 Z", A, .22, True),
    S("M24 6 C24 6 11 20.5 11 29 A13 13 0 0 0 37 29 C37 20.5 24 6 24 6 Z", P),
    S("M17.5 30 A7 7 0 0 0 22 36", A, 2.4)])
icon('sparkle', '#EC4899', [
    F(star(21, 27, 17, 4.4), A, 1, True), F(star(37, 11, 6.5, 1.8), P), F(star(38, 38, 4.5, 1.3), A)])
icon('pdf', '#EF4444', [
    F("M12 4 H28 L38 14 V41 A3 3 0 0 1 35 44 H12 A3 3 0 0 1 9 41 V7 A3 3 0 0 1 12 4 Z", A, 1, True),
    F("M28 4 L38 14 H31 A3 3 0 0 1 28 11 Z", W, .38),
    S("M14 37 V28.5 H17.4 A2.5 2.5 0 0 1 17.4 33.5 H14", W, 1.9), S("M22 28.5 H24 A4.2 4.2 0 0 1 24 37 H22 Z", W, 1.9),
    S("M30.5 37 V28.5 H35.5 M30.5 32.8 H34.5", W, 1.9)])
# navigasi
icon('home', '#3B82F6', [
    F("M10 20 V38 A3 3 0 0 0 13 41 H35 A3 3 0 0 0 38 38 V20 L24 9 Z", A, .22, True),
    S("M6 23 L24 8.5 L42 23", P, 2.6), S("M10 21 V38 A3 3 0 0 0 13 41 H35 A3 3 0 0 0 38 38 V21", P, 2.4),
    S("M20 41 V31 A1.5 1.5 0 0 1 21.5 29.5 H26.5 A1.5 1.5 0 0 1 28 31 V41", A, 2.4)])
icon('tools', '#3B82F6', [
    F(rr(5, 15, 38, 26, 5), A, .22, True), S(rr(5, 15, 38, 26, 5), P),
    S("M17 15 V12 A3 3 0 0 1 20 9 H28 A3 3 0 0 1 31 12 V15", P), S("M5 27.5 H43", P), F(rr(20.5, 24, 7, 7, 1.8), A)])
icon('scan', '#FFFFFF', [S(corners.replace("6 15", "6 15"), P, 2.8), S("M13 24 H35", A, 3.0)])
icon('eye', '#3B82F6', [
    S("M3.5 24 C9 14.5 16 10.5 24 10.5 C32 10.5 39 14.5 44.5 24 C39 33.5 32 37.5 24 37.5 C16 37.5 9 33.5 3.5 24 Z", P, 2.4),
    F(circ(24, 24, 6.3), A, 1, True), F(circ(22.2, 22.2, 1.5), W, .8)])
icon('more', '#3B82F6', [F(circ(24, 9, 3.3), P), F(circ(24, 24, 3.3), P), F(circ(24, 39, 3.3), P)])

# ------------------------------------------------------------------ tema (cermin dari Theme.kt)
def C(h): h = h.lstrip('#'); return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))
THEMES = [
    ('Dark Blue', 'Elegan',  True,  '#0F2A66 #070D20 #04060E', '#3B82FF', '#121B36', '#E6EEFF'),
    ('Dark Black', 'Modern', True,  '#1E1E24 #0D0D10 #000000', '#6AA2FF', '#1A1A20', '#F2F2F6'),
    ('Forest Green', 'Refresh', True, '#11503B #08241A #04120C', '#34D399', '#0F3427', '#E4FFF1'),
    ('Warm Brown', 'Hangat', True,  '#5A3822 #2D1B10 #160D07', '#F4A860', '#3A261A', '#FFEBD2'),
    ('Light Clean', 'Bersih', False, '#DCE8FF #F3F7FF #F7F9FF', '#1456F0', '#FFFFFF', '#14234A'),
    ('Graphite Grey', 'Netral', True, '#40434C #24262C #121316', '#93ABFF', '#2A2D35', '#EDEFF4'),
]
def lerp(c1, c2, t): return tuple(int(c1[i] * (1 - t) + c2[i] * t) for i in range(3))
def adapt(base, dark): return lerp(base, (255, 255, 255), .20) if dark else lerp(base, (0, 0, 0), .06)

# ------------------------------------------------------------------ renderer path (pratinjau)
TOK = re.compile(r'[MmLlHhVvCcQqAaZz]|-?\d*\.?\d+(?:e-?\d+)?')
def arc_pts(x1, y1, rx, ry, phi, fa, fs, x2, y2, n=28):
    if rx == 0 or ry == 0: return [(x2, y2)]
    phi = math.radians(phi); cp, sp = math.cos(phi), math.sin(phi)
    dx, dy = (x1 - x2) / 2, (y1 - y2) / 2
    x1p, y1p = cp * dx + sp * dy, -sp * dx + cp * dy
    rx, ry = abs(rx), abs(ry)
    lam = x1p ** 2 / rx ** 2 + y1p ** 2 / ry ** 2
    if lam > 1: s = math.sqrt(lam); rx *= s; ry *= s
    num = rx**2 * ry**2 - rx**2 * y1p**2 - ry**2 * x1p**2
    den = rx**2 * y1p**2 + ry**2 * x1p**2
    co = math.sqrt(max(0, num / den)) * (-1 if fa == fs else 1)
    cxp, cyp = co * rx * y1p / ry, -co * ry * x1p / rx
    cx = cp * cxp - sp * cyp + (x1 + x2) / 2; cy = sp * cxp + cp * cyp + (y1 + y2) / 2
    def ang(ux, uy, vx, vy):
        a = math.atan2(ux * vy - uy * vx, ux * vx + uy * vy); return a
    th1 = ang(1, 0, (x1p - cxp) / rx, (y1p - cyp) / ry)
    dth = ang((x1p - cxp) / rx, (y1p - cyp) / ry, (-x1p - cxp) / rx, (-y1p - cyp) / ry)
    if not fs and dth > 0: dth -= 2 * math.pi
    if fs and dth < 0: dth += 2 * math.pi
    out = []
    for k in range(1, n + 1):
        t = th1 + dth * k / n
        out.append((cp * rx * math.cos(t) - sp * ry * math.sin(t) + cx, sp * rx * math.cos(t) + cp * ry * math.sin(t) + cy))
    return out

def flatten(d):
    toks = TOK.findall(d); i = 0; cmd = None; x = y = sx = sy = 0.0; subs = []; cur = []
    def nxt():
        nonlocal i; v = float(toks[i]); i += 1; return v
    while i < len(toks):
        if re.match(r'[A-Za-z]', toks[i]): cmd = toks[i]; i += 1
        rel = cmd.islower(); c = cmd.upper()
        if c == 'Z':
            if cur: subs.append((cur, True))
            cur = []; x, y = sx, sy; continue
        if c == 'M':
            nx, ny = nxt(), nxt()
            if rel: nx += x; ny += y
            if cur: subs.append((cur, False))
            x, y = nx, ny; sx, sy = x, y; cur = [(x, y)]; cmd = 'l' if rel else 'L'
        elif c == 'L':
            nx, ny = nxt(), nxt()
            if rel: nx += x; ny += y
            x, y = nx, ny; cur.append((x, y))
        elif c == 'H':
            nx = nxt(); x = nx + x if rel else nx; cur.append((x, y))
        elif c == 'V':
            ny = nxt(); y = ny + y if rel else ny; cur.append((x, y))
        elif c == 'C':
            v = [nxt() for _ in range(6)]
            if rel: v = [v[0]+x, v[1]+y, v[2]+x, v[3]+y, v[4]+x, v[5]+y]
            for k in range(1, 21):
                t = k / 20; mt = 1 - t
                cur.append((mt**3*x + 3*mt*mt*t*v[0] + 3*mt*t*t*v[2] + t**3*v[4], mt**3*y + 3*mt*mt*t*v[1] + 3*mt*t*t*v[3] + t**3*v[5]))
            x, y = v[4], v[5]
        elif c == 'Q':
            v = [nxt() for _ in range(4)]
            if rel: v = [v[0]+x, v[1]+y, v[2]+x, v[3]+y]
            for k in range(1, 17):
                t = k / 16; mt = 1 - t
                cur.append((mt*mt*x + 2*mt*t*v[0] + t*t*v[2], mt*mt*y + 2*mt*t*v[1] + t*t*v[3]))
            x, y = v[2], v[3]
        elif c == 'A':
            rx, ry, ph, fa, fs, ex, ey = [nxt() for _ in range(7)]
            if rel: ex += x; ey += y
            cur.extend(arc_pts(x, y, rx, ry, ph, int(fa), int(fs), ex, ey)); x, y = ex, ey
    if cur: subs.append((cur, False))
    return subs

def render_icon(name, size, ink, accent_base, dark, bg=None):
    from PIL import Image, ImageDraw, ImageChops
    import numpy as np
    SS = 4; N = size * SS; k = N / 48.0
    acc = adapt(C(accent_base) if isinstance(accent_base, str) else accent_base, dark)
    out = Image.new('RGBA', (N, N), (0, 0, 0, 0))
    for L in ICONS[name][1]:
        subs = flatten(L['d'])
        mask = Image.new('L', (N, N), 0)
        if L['stroke']:
            dr = ImageDraw.Draw(mask); wpx = max(1, int(L['sw'] * k))
            for pts, closed in subs:
                p = [(a * k, b * k) for a, b in pts]
                if closed: p.append(p[0])
                dr.line(p, fill=255, width=wpx)
                for a, b in p: dr.ellipse([a - wpx / 2, b - wpx / 2, a + wpx / 2, b + wpx / 2], fill=255)
        else:
            for pts, closed in subs:
                m = Image.new('L', (N, N), 0)
                ImageDraw.Draw(m).polygon([(a * k, b * k) for a, b in pts], fill=255)
                mask = ImageChops.logical_xor(mask.convert('1'), m.convert('1')).convert('L')
        base = {P: ink, A: acc, W: (255, 255, 255)}[L['role']]
        if L['grad'] and L['role'] == A and not L['stroke']:
            top = lerp(acc, (255, 255, 255), .35)
            ys = np.linspace(0, 1, N)[:, None, None]
            arr = (np.array(top) * (1 - ys) + np.array(acc) * ys) * np.ones((1, N, 1))
            col = Image.fromarray(arr.astype('uint8'), 'RGB')
        else:
            col = Image.new('RGB', (N, N), base)
        layer = col.convert('RGBA')
        layer.putalpha(mask.point(lambda v: int(v * L['alpha'])))
        out.alpha_composite(layer)
    img = out.resize((size, size), Image.LANCZOS)
    return img

# ------------------------------------------------------------------ Kotlin
KT_HEAD = '''// DIHASILKAN OTOMATIS oleh tools/icons_spec.py. Jangan edit manual.
package com.example.pdfscanner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** role: 1 = ink (warna tema), 2 = accent (warna fitur), 3 = putih */
class IconLayer(val d: String, val role: Int, val stroke: Boolean, val sw: Float, val alpha: Float, val grad: Boolean)

class IconDef(val accent: Color, val layers: List<IconLayer>)

/** Komponen ikon duotone vektor: tajam di semua resolusi, warna mengikuti tema. */
@Composable
fun DuoIcon(def: IconDef, ink: Color, accent: Color, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val paths = remember(def) { def.layers.map { PathParser().parsePathString(it.d).toPath() } }
    Canvas(modifier.size(size)) {
        val sc = this.size.width / 48f
        scale(sc, sc, pivot = Offset.Zero) {
            def.layers.forEachIndexed { i, l ->
                val base = when (l.role) {
                    1 -> ink
                    2 -> accent
                    else -> Color.White
                }
                val col = base.copy(alpha = base.alpha * l.alpha)
                if (l.stroke) {
                    drawPath(paths[i], col, style = Stroke(width = l.sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
                } else if (l.grad && l.role == 2) {
                    val top = lerp(accent, Color.White, 0.35f).copy(alpha = l.alpha)
                    drawPath(paths[i], Brush.verticalGradient(listOf(top, accent.copy(alpha = l.alpha)), startY = 0f, endY = 48f))
                } else {
                    drawPath(paths[i], col)
                }
            }
        }
    }
}

object AppIcons {
'''
def kt_icons(path):
    out = [KT_HEAD]
    for name, (acc, layers) in ICONS.items():
        r, g, b = C(acc)
        out.append(f"    val {name} = IconDef(Color(0xFF{r:02X}{g:02X}{b:02X}), listOf(")
        rows = []
        for L in layers:
            rows.append(f'        IconLayer("{L["d"]}", {L["role"]}, {str(L["stroke"]).lower()}, {L["sw"]}f, {L["alpha"]}f, {str(L["grad"]).lower()})')
        out.append(",\n".join(rows)); out.append("    ))\n")
    out.append("}\n")
    open(path, 'w').write("\n".join(out))

if __name__ == '__main__':
    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    kt_icons(os.path.join(root, 'app/src/main/java/com/example/pdfscanner/DuoIcons.kt'))
    if '--preview' in sys.argv:
        from PIL import Image, ImageDraw
        feature = ['camera', 'id', 'photoPdf', 'office', 'merge', 'ocr', 'folder', 'edit', 'compress', 'split', 'protect', 'share', 'settings', 'history', 'print']
        cell = 120
        sheet = Image.new('RGB', (cell * 8 + 20, cell * 6 + 20), (20, 20, 24)); d = ImageDraw.Draw(sheet)
        for ti, (nm, sub, dark, bgs, prim, card, ink) in enumerate(THEMES):
            bg = C(bgs.split()[1]); cardc = C(card); inkc = C(ink)
            y0 = 10 + ti * cell
            d.rectangle([10, y0, cell * 8 + 10, y0 + cell - 6], fill=bg)
            for i, n in enumerate(feature[:8] if ti < 6 else feature):
                x0 = 10 + i * cell
                d.rounded_rectangle([x0 + 8, y0 + 6, x0 + cell - 8, y0 + cell - 12], radius=18, fill=cardc)
                im = render_icon(n, 72, inkc, ICONS[n][0], dark)
                sheet.paste(im, (x0 + 24, y0 + 16), im)
        sheet.save('/tmp/themes_sheet.png')
        # semua ikon pada Dark Blue & Light
        names = list(ICONS.keys()); cols = 10; rows = (len(names) + cols - 1) // cols
        sheet2 = Image.new('RGB', (cols * 100 + 10, rows * 200 + 10))
        for pi, (dark, bgc, cardc, inkc) in enumerate([(True, (7, 13, 32), (18, 27, 54), (230, 238, 255)), (False, (243, 247, 255), (255, 255, 255), (20, 35, 74))]):
            for i, n in enumerate(names):
                x0 = 5 + (i % cols) * 100; y0 = 5 + (i // cols) * 200 + pi * 100
                d2 = ImageDraw.Draw(sheet2)
                d2.rectangle([x0, y0, x0 + 98, y0 + 98], fill=bgc)
                d2.rounded_rectangle([x0 + 6, y0 + 6, x0 + 92, y0 + 92], radius=16, fill=cardc)
                im = render_icon(n, 64, inkc, ICONS[n][0], dark); sheet2.paste(im, (x0 + 18, y0 + 18), im)
        sheet2.save('/tmp/all_sheet.png')
    print('ok', len(ICONS), 'ikon')
