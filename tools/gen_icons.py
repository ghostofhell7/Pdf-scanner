from PIL import Image, ImageDraw, ImageFilter, ImageChops, ImageFont
import numpy as np, math, os

OUT = '/home/claude/PDFScanner/app/src/main/res/drawable-nodpi'
os.makedirs(OUT, exist_ok=True)
S = 4
W = 512
N = W * S
FONT_B = '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'

def font(size): return ImageFont.truetype(FONT_B, int(size * S))
def hexc(h):
    if not isinstance(h, str): return h
    h = h.lstrip('#'); return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))

# ---- helper gambar (koordinat dalam ruang 512) ----
def R(d, b, r, fill=255): d.rounded_rectangle([v * S for v in b], radius=r * S, fill=fill)
def Ec(d, cx, cy, r, fill=255): d.ellipse([(cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S], fill=fill)
def PG(d, pts, fill=255): d.polygon([(x * S, y * S) for x, y in pts], fill=fill)
def LN(d, p1, p2, w, fill=255):
    d.line([p1[0] * S, p1[1] * S, p2[0] * S, p2[1] * S], fill=fill, width=int(w * S))
    for p in (p1, p2): Ec(d, p[0], p[1], w / 2, fill)
def bracket(d, x0, y0, sx, sy, length, r, w):
    LN(d, (x0 + sx * length, y0), (x0 + sx * r, y0), w)
    LN(d, (x0, y0 + sy * length), (x0, y0 + sy * r), w)
    cx, cy = x0 + sx * r, y0 + sy * r
    box = [(cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S]
    start = {(1, 1): 180, (-1, 1): 270, (1, -1): 90, (-1, -1): 0}[(sx, sy)]
    d.arc(box, start, start + 90, fill=255, width=int(w * S))
def TX(d, xy, text, size, fill=255):
    d.text((xy[0] * S, xy[1] * S), text, font=font(size), anchor='mm', fill=fill)

class Cv:
    def __init__(self): self.img = Image.new('RGBA', (N, N), (0, 0, 0, 0))
    def mask(self, fn):
        m = Image.new('L', (N, N), 0); fn(ImageDraw.Draw(m)); return m
    def shadow(self, m, dy=8, blur=10, alpha=0.28, color=(20, 40, 100)):
        sh = m.filter(ImageFilter.GaussianBlur(blur * S))
        sh = ImageChops.offset(sh, 0, int(dy * S))
        layer = Image.new('RGBA', (N, N), color + (0,))
        layer.putalpha(sh.point(lambda v: int(v * alpha)))
        self.img.alpha_composite(layer)
    def fill(self, m, c1, c2, alpha=1.0, angle=90):
        bb = m.getbbox()
        if not bb: return
        x0, y0, x1, y1 = bb; w, h = x1 - x0, y1 - y0
        ys, xs = np.mgrid[0:h, 0:w]
        a = math.radians(angle); dx, dy = math.cos(a), math.sin(a)
        t = ((xs / max(w - 1, 1) - 0.5) * dx + (ys / max(h - 1, 1) - 0.5) * dy) / (abs(dx) + abs(dy)) + 0.5
        t = np.clip(t, 0, 1)[..., None]
        rgb = np.array(hexc(c1), float) * (1 - t) + np.array(hexc(c2), float) * t
        arr = np.zeros((h, w, 4), np.uint8); arr[..., :3] = rgb.astype(np.uint8); arr[..., 3] = 255
        full = Image.new('RGBA', (N, N), (0, 0, 0, 0)); full.paste(Image.fromarray(arr, 'RGBA'), (x0, y0))
        mm = m if alpha >= 1 else m.point(lambda v: int(v * alpha))
        full.putalpha(mm); self.img.alpha_composite(full)
    def gloss(self, m, strength=0.30):
        bb = m.getbbox()
        if not bb: return
        x0, y0, x1, y1 = bb; h = y1 - y0
        ys = np.arange(N)[:, None]
        g = np.clip(1 - (ys - y0) / (h * 0.55), 0, 1) * strength
        a = (np.array(m, float) * g).astype(np.uint8)
        layer = Image.new('RGBA', (N, N), (255, 255, 255, 0)); layer.putalpha(Image.fromarray(a, 'L'))
        self.img.alpha_composite(layer)
    def shape(self, fn, c1, c2, shadow=True, alpha=1.0, angle=90, clip=None, rot=None, gloss=0.0):
        m = self.mask(fn)
        if clip is not None: m = ImageChops.multiply(m, clip)
        if rot: m = m.rotate(rot[0], center=(rot[1] * S, rot[2] * S), resample=Image.BICUBIC)
        if shadow:
            sd = shadow if isinstance(shadow, tuple) else (8, 10, 0.28)
            self.shadow(m, *sd)
        self.fill(m, c1, c2, alpha, angle)
        if gloss: self.gloss(m, gloss)
        return m
    def save(self, name, size=512):
        self.img.resize((size, size), Image.LANCZOS).save(f'{OUT}/{name}.png', optimize=True)

SH_SOFT = (8, 10, 0.28)
SH_GLYPH = (5, 6, 0.30)

# ============================================================ IKON UBIN UTAMA
def ic_camera():
    c = Cv()
    def brs(d):
        for (x0, y0, sx, sy) in [(52, 52, 1, 1), (460, 52, -1, 1), (52, 460, 1, -1), (460, 460, -1, -1)]:
            bracket(d, x0, y0, sx, sy, 120, 60, 36)
    c.shape(brs, '#7CC8FF', '#2F7BFF', shadow=False)
    c.shape(lambda d: Ec(d, 256, 262, 168), '#FFFFFF', '#DCE8FA')
    c.shape(lambda d: Ec(d, 256, 262, 146), '#2A3D70', '#081230', shadow=False, gloss=0.18)
    c.shape(lambda d: Ec(d, 256, 262, 112), '#00E1FF', '#0A3BFF', shadow=False, gloss=0.25)
    c.shape(lambda d: Ec(d, 214, 214, 30), '#FFFFFF', '#FFFFFF', shadow=False, alpha=0.6)
    c.shape(lambda d: Ec(d, 300, 318, 14), '#FFFFFF', '#FFFFFF', shadow=False, alpha=0.35)
    c.save('ic_t_camera')

def ic_id():
    c = Cv()
    m = c.shape(lambda d: R(d, [46, 112, 466, 400], 44), '#4DB0FF', '#1558DC', gloss=0.35)
    c.shape(lambda d: R(d, [46, 112, 466, 170], 44), '#7FCBFF', '#4DB0FF', shadow=False, alpha=0.0)
    def person(d):
        Ec(d, 150, 232, 40)
        d.pieslice([105 * S, 262 * S, 195 * S, 352 * S], 180, 360, fill=255)
    c.shape(person, '#FFFFFF', '#E3EEFF', shadow=(4, 5, 0.25))
    def lines(d):
        R(d, [236, 206, 418, 230], 12); R(d, [236, 248, 384, 270], 11); R(d, [236, 288, 340, 308], 10)
    c.shape(lines, '#FFFFFF', '#FFFFFF', shadow=False, alpha=0.9)
    c.save('ic_t_id')

def ic_photo():
    c = Cv()
    c.shape(lambda d: R(d, [58, 78, 454, 434], 46), '#FFFFFF', '#D9E5F7', rot=(-5, 256, 256))
    inner = c.mask(lambda d: R(d, [92, 112, 420, 398], 26))
    inner = inner.rotate(-5, center=(256 * S, 256 * S), resample=Image.BICUBIC)
    sky = Image.new('L', (N, N), 0)
    c.fill(inner, '#6CC8FF', '#2E7BEF')
    def mount(d):
        PG(d, [(60, 420), (190, 250), (258, 330), (330, 222), (460, 420)])
    mm = c.mask(mount).rotate(-5, center=(256 * S, 256 * S), resample=Image.BICUBIC)
    mm = ImageChops.multiply(mm, inner)
    c.fill(mm, '#5ED36F', '#2A9D4D')
    sun = c.mask(lambda d: Ec(d, 176, 200, 32)).rotate(-5, center=(256 * S, 256 * S), resample=Image.BICUBIC)
    c.fill(sun, '#FFFFFF', '#FFF6D8')
    c.save('ic_t_photo')

def ic_office():
    c = Cv()
    def sq(box, c1, c2, ch, cx, cy):
        c.shape(lambda d: R(d, box, 42), c1, c2, gloss=0.28)
        c.shape(lambda d: TX(d, (cx, cy), ch, 140), '#FFFFFF', '#E6EEFF', shadow=(3, 4, 0.25))
    sq([20, 126, 220, 326], '#4C9BFF', '#1B4FD8', 'W', 98, 232)
    sq([166, 176, 356, 366], '#3DDC97', '#12924F', 'X', 261, 276)
    sq([300, 214, 490, 404], '#FFA45C', '#E8570F', 'P', 395, 314)
    c.save('ic_t_office')

def ring_mask(c, ang, cx, cy, length=130, half=62, thick=40):
    def f(d):
        R(d, [256 - length, 256 - half, 256 + length, 256 + half], half)
        R(d, [256 - length + thick, 256 - half + thick, 256 + length - thick, 256 + half - thick], half - thick, fill=0)
    m = c.mask(f)
    m = m.rotate(ang, center=(256 * S, 256 * S), resample=Image.BICUBIC)
    return ImageChops.offset(m, int((cx - 256) * S), int((cy - 256) * S))

def ic_merge():
    c = Cv()
    a = ring_mask(c, 45, 188, 324, length=150, half=74, thick=54)
    b = ring_mask(c, 45, 324, 188, length=150, half=74, thick=54)
    c.shadow(a); c.fill(a, '#4DB0FF', '#1558DC'); c.gloss(a, 0.25)
    c.shadow(b); c.fill(b, '#8AD0FF', '#3B8CF5'); c.gloss(b, 0.25)
    half = c.mask(lambda d: PG(d, [(0, 0), (512, 0), (0, 512)]))
    over = ImageChops.multiply(ImageChops.multiply(a, half), c.mask(lambda d: Ec(d, 256, 256, 120)))
    c.fill(over, '#4DB0FF', '#1558DC')
    c.save('ic_t_merge')

def ic_ocr():
    c = Cv()
    def brs(d):
        for (x0, y0, sx, sy) in [(56, 104, 1, 1), (456, 104, -1, 1), (56, 408, 1, -1), (456, 408, -1, -1)]:
            bracket(d, x0, y0, sx, sy, 110, 52, 34)
    c.shape(brs, '#3F95FF', '#1747D6', shadow=SH_SOFT)
    c.shape(lambda d: TX(d, (256, 262), 'OCR', 146), '#3F95FF', '#1747D6', shadow=(6, 6, 0.2))
    c.save('ic_t_ocr')

def ic_pdf():
    c = Cv()
    def doc(d):
        R(d, [96, 40, 416, 472], 42)
        PG(d, [(300, 40), (416, 40), (416, 156)], fill=0)
    c.shape(doc, '#FF5A47', '#D3190F', gloss=0.25)
    c.shape(lambda d: PG(d, [(300, 40), (416, 156), (330, 156), (300, 126)]), '#FFFFFF', '#FFC9C2', shadow=False, alpha=0.9)
    c.shape(lambda d: TX(d, (256, 330), 'PDF', 112), '#FFFFFF', '#FFFFFF', shadow=(3, 4, 0.25, (120, 0, 0)))
    c.save('ic_t_pdf')

# ============================================================ IKON LENCANA (Tools)
def badge(name, c1, c2, glyph, text=None):
    c = Cv()
    c.shape(lambda d: R(d, [44, 44, 468, 468], 112), c1, c2, gloss=0.35)
    c.shape(glyph, '#FFFFFF', '#E8F0FF', shadow=SH_GLYPH)
    c.save(name)

def g_text(ch, size=270):
    return lambda d: TX(d, (256, 270), ch, size)

def g_search(d):
    Ec(d, 226, 226, 104); Ec(d, 226, 226, 66, 0)
    LN(d, (302, 302), (384, 384), 44)
def g_scissors(d):
    for cx in (158, 354):
        Ec(d, cx, 372, 50); Ec(d, cx, 372, 26, 0)
    LN(d, (186, 332), (336, 122), 32); LN(d, (326, 332), (176, 122), 32)
def g_compress(d):
    LN(d, (256, 96), (256, 190), 38); PG(d, [(196, 178), (316, 178), (256, 244)])
    LN(d, (256, 416), (256, 322), 38); PG(d, [(196, 334), (316, 334), (256, 268)])
    R(d, [112, 242, 400, 270], 14)
def g_lock(d):
    Ec(d, 256, 190, 92); Ec(d, 256, 190, 56, 0)
    R(d, [138, 220, 374, 420], 34)
    Ec(d, 256, 300, 28, 0); R(d, [244, 310, 268, 366], 8, 0)
def g_edit(d):
    PG(d, [(316, 92), (420, 196), (224, 392), (120, 288)])
    PG(d, [(120, 288), (224, 392), (92, 428)])
    LN(d, (336, 112), (400, 176), 6, 0)
def g_drop(d):
    Ec(d, 256, 308, 112)
    PG(d, [(256, 66), (148, 262), (364, 262)])
    Ec(d, 214, 322, 26, 0)
def star(d, cx, cy, ro, ri):
    pts = []
    for k in range(8):
        r = ro if k % 2 == 0 else ri
        a = math.radians(-90 + k * 45)
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    PG(d, pts)
def g_sparkle(d):
    star(d, 218, 276, 150, 36); star(d, 384, 140, 70, 18); star(d, 386, 388, 50, 13)
def g_folder(d):
    R(d, [86, 118, 240, 204], 26); R(d, [86, 158, 426, 400], 40)

# ============================================================ IKON NAVIGASI (hitam, diwarnai di Compose)
def nav(name, fn):
    c = Cv(); c.shape(fn, '#000000', '#000000', shadow=False); c.save(name, 192)

def n_home(d):
    LN(d, (66, 262), (256, 84), 52, 255)
    LN(d, (446, 262), (256, 84), 52, 255)
    PG(d, [(116, 250), (256, 124), (396, 250), (396, 410), (116, 410)])
    R(d, [112, 236, 400, 428], 34)
    R(d, [218, 314, 294, 428], 12, 0)
def n_folder(d):
    R(d, [56, 104, 232, 196], 30); R(d, [56, 148, 456, 412], 46)
def n_tools(d):
    R(d, [166, 84, 346, 196], 40); R(d, [206, 124, 306, 200], 16, 0)
    R(d, [48, 160, 464, 432], 52)
    R(d, [48, 266, 464, 288], 4, 0); R(d, [222, 244, 290, 312], 12)
def n_gear(d):
    Ec(d, 256, 256, 150)
    for k in range(8):
        a = math.radians(k * 45); ca, sa = math.cos(a), math.sin(a)
        pts = []
        for (rr, off) in [(120, -42), (214, -34), (214, 34), (120, 42)]:
            pts.append((256 + rr * ca - off * sa, 256 + rr * sa + off * ca))
        PG(d, pts)
    Ec(d, 256, 256, 64, 0)
def n_scan(d):
    for (x0, y0, sx, sy) in [(64, 64, 1, 1), (448, 64, -1, 1), (64, 448, 1, -1), (448, 448, -1, -1)]:
        bracket(d, x0, y0, sx, sy, 120, 56, 44)
    LN(d, (116, 256), (396, 256), 40)

# ============================================================ ILUSTRASI HERO
def hero():
    c = Cv()
    # cahaya
    ys, xs = np.mgrid[0:N, 0:N]
    r = np.sqrt((xs - 256 * S) ** 2 + (ys - 262 * S) ** 2) / (236 * S)
    a = np.clip(1 - r, 0, 1) ** 1.6 * 0.55
    glow = np.zeros((N, N, 4), np.uint8); glow[..., 0] = 120; glow[..., 1] = 200; glow[..., 2] = 255
    glow[..., 3] = (a * 255).astype(np.uint8)
    c.img.alpha_composite(Image.fromarray(glow, 'RGBA'))
    # cincin orbit
    def ring(d):
        d.ellipse([22 * S, 188 * S, 490 * S, 360 * S], outline=255, width=int(16 * S))
    ringm = c.mask(ring).rotate(-24, center=(256 * S, 274 * S), resample=Image.BICUBIC)
    glowm = ringm.filter(ImageFilter.GaussianBlur(10 * S))
    c.fill(glowm, '#7FE3FF', '#7FE3FF', alpha=0.55)
    c.fill(ringm, '#FFFFFF', '#7FD6FF', alpha=0.9, angle=0)
    rot = (-8, 262, 250)
    # dokumen
    c.shape(lambda d: R(d, [146, 70, 384, 424], 36), '#FFFFFF', '#D3E3FA', rot=rot, shadow=(12, 14, 0.30))
    def photo(d): R(d, [172, 104, 290, 206], 16)
    pm = c.mask(photo).rotate(rot[0], center=(rot[1] * S, rot[2] * S), resample=Image.BICUBIC)
    c.fill(pm, '#69C4FF', '#2F72F0')
    mm = c.mask(lambda d: PG(d, [(160, 220), (216, 150), (246, 188), (270, 160), (300, 220)])).rotate(rot[0], center=(rot[1] * S, rot[2] * S), resample=Image.BICUBIC)
    mm = ImageChops.multiply(mm, pm); c.fill(mm, '#FFFFFF', '#CFE6FF', alpha=0.9)
    sun = c.mask(lambda d: Ec(d, 258, 132, 12)).rotate(rot[0], center=(rot[1] * S, rot[2] * S), resample=Image.BICUBIC)
    c.fill(sun, '#FFFFFF', '#FFFFFF')
    def lines(d):
        for (x0, y0, x1, y1) in [(304, 112, 358, 124), (304, 136, 358, 148), (304, 160, 340, 172),
                                  (172, 232, 358, 246), (172, 258, 358, 272), (172, 284, 330, 298), (172, 310, 300, 324)]:
            R(d, [x0, y0, x1, y1], 6)
    c.shape(lines, '#B4C6E6', '#B4C6E6', shadow=False, rot=rot)
    # kurung pemindai
    def brs(d):
        for (x0, y0, sx, sy) in [(84, 44, 1, 1), (432, 44, -1, 1), (84, 452, 1, -1), (432, 452, -1, -1)]:
            bracket(d, x0, y0, sx, sy, 78, 34, 22)
    bm = c.mask(brs)
    c.fill(bm.filter(ImageFilter.GaussianBlur(8 * S)), '#5FD7FF', '#5FD7FF', alpha=0.6)
    c.fill(bm, '#7FE3FF', '#2F86FF', angle=45)
    # lencana PDF
    c.shape(lambda d: R(d, [296, 292, 462, 440], 32), '#FF6A55', '#D3190F', rot=(-8, 380, 366), gloss=0.3, shadow=(10, 12, 0.35, (90, 10, 10)))
    c.shape(lambda d: TX(d, (380, 368), 'PDF', 70), '#FFFFFF', '#FFFFFF', shadow=(3, 3, 0.25, (120, 0, 0)), rot=(-8, 380, 366))
    c.save('hero_scan', 640)

if __name__ == '__main__':
    ic_camera(); ic_id(); ic_photo(); ic_office(); ic_merge(); ic_ocr(); ic_pdf()
    badge('ic_t_word', '#4C9BFF', '#1B4FD8', g_text('W'))
    badge('ic_t_excel', '#3DDC97', '#12924F', g_text('X'))
    badge('ic_t_search', '#35C6E8', '#0A7FBF', g_search)
    badge('ic_t_split', '#FF7A6B', '#D8301F', g_scissors)
    badge('ic_t_compress', '#26C6B0', '#0E8C7B', g_compress)
    badge('ic_t_lock', '#FFC24D', '#E58A0B', g_lock)
    badge('ic_t_edit', '#5B8CFF', '#2D4FE0', g_edit)
    badge('ic_t_drop', '#8DA2C0', '#51627F', g_drop)
    badge('ic_t_sparkle', '#FF7EC0', '#D12C85', g_sparkle)
    badge('ic_t_folder', '#4CD3A0', '#17995F', g_folder)
    nav('ic_n_home', n_home); nav('ic_n_file', n_folder); nav('ic_n_tools', n_tools)
    nav('ic_n_gear', n_gear); nav('ic_n_scan', n_scan)
    hero()
    print('selesai')
