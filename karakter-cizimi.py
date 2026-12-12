"""Ekran Dostu yerleşik karakterleri: Shimeji adlandırmasıyla (shimeN.png) 128x128 kareler.
Karakter sola bakar; uygulama sağa giderken aynalar."""
import math, os, sys
import cairocffi as cairo

S = 128
OUT = sys.argv[1] if len(sys.argv) > 1 else "out"

PALETS = {
    "pamuk":  dict(fur=(0.98, 0.97, 0.95), belly=(1, 1, 1), line=(0.30, 0.22, 0.20), ear=(0.98, 0.70, 0.75), collar=(0.25, 0.55, 0.95), cheek=(1, 0.62, 0.68)),
    "tarcin": dict(fur=(0.98, 0.62, 0.25), belly=(1, 0.90, 0.75), line=(0.35, 0.18, 0.08), ear=(1, 0.75, 0.65), collar=(0.20, 0.70, 0.40), cheek=(1, 0.50, 0.45)),
    "karabas": dict(kind="dog", fur=(0.93, 0.85, 0.72), belly=(1, 0.97, 0.90), line=(0.30, 0.20, 0.12), ear=(0.45, 0.30, 0.20), collar=(0.90, 0.25, 0.25), cheek=(1, 0.55, 0.55), spot=(0.55, 0.38, 0.25)),
    "ponpon": dict(kind="rabbit", fur=(1.0, 0.94, 0.96), belly=(1, 1, 1), line=(0.35, 0.22, 0.28), ear=(1, 0.70, 0.80), collar=(0.60, 0.40, 0.90), cheek=(1, 0.55, 0.68)),
    "boncuk": dict(kind="bear", fur=(0.72, 0.50, 0.32), belly=(0.95, 0.82, 0.65), line=(0.28, 0.16, 0.08), ear=(0.95, 0.80, 0.65), collar=(0.95, 0.70, 0.20), cheek=(1, 0.50, 0.45)),
    "pofuduk": dict(kind="panda", fur=(1, 1, 1), belly=(1, 1, 1), line=(0.15, 0.15, 0.18), ear=(0.15, 0.15, 0.18), collar=(0.35, 0.75, 0.45), cheek=(1, 0.60, 0.68), limb=(0.18, 0.18, 0.22)),
    "kizil": dict(kind="fox", fur=(0.95, 0.48, 0.18), belly=(1, 0.97, 0.92), line=(0.32, 0.14, 0.05), ear=(0.25, 0.15, 0.10), collar=(0.25, 0.55, 0.95), cheek=(1, 0.50, 0.45)),
    "duman":  dict(fur=(0.62, 0.66, 0.72), belly=(0.88, 0.90, 0.93), line=(0.18, 0.20, 0.26), ear=(0.95, 0.70, 0.78), collar=(0.92, 0.25, 0.30), cheek=(1, 0.60, 0.68)),
}


def limb(c, p, a, b, w):
    c.set_line_cap(cairo.LINE_CAP_ROUND)
    c.move_to(*a); c.line_to(*b)
    c.set_source_rgb(*p["line"]); c.set_line_width(w + 5); c.stroke()
    c.move_to(*a); c.line_to(*b)
    c.set_source_rgb(*p.get("limb", p["fur"])); c.set_line_width(w); c.stroke()


def ellipse(c, cx, cy, rx, ry, rot=0.0):
    c.save(); c.translate(cx, cy); c.rotate(rot); c.scale(rx, ry)
    c.arc(0, 0, 1, 0, 2 * math.pi); c.restore()


def fill_stroke(c, p, fill, lw=2.6):
    c.set_source_rgb(*fill); c.fill_preserve()
    c.set_source_rgb(*p["line"]); c.set_line_width(lw); c.stroke()


def head(c, p, hx, hy, eyes="open", mouth="smile", tilt=0.0):
    c.save(); c.translate(hx, hy); c.rotate(tilt)
    kind = p.get("kind", "cat")
    if kind in ("cat", "fox"):
        for sx, lean in ((-1, -0.15), (1, 0.1)):
            bx = sx * 17
            h = 40 if kind == "fox" else 36
            c.move_to(bx - 11, -14); c.line_to(bx + sx * 4 + lean * 20, -h); c.line_to(bx + 11, -16); c.close_path()
            fill_stroke(c, p, p["fur"])
            c.move_to(bx - 5, -17); c.line_to(bx + sx * 3 + lean * 15, -h + 7); c.line_to(bx + 6, -18); c.close_path()
            c.set_source_rgb(*p["ear"]); c.fill()
    elif kind in ("bear", "panda"):
        for sx in (-1, 1):
            ellipse(c, sx * 21, -19, 9, 9); fill_stroke(c, p, p["ear"] if kind == "panda" else p["fur"])
            if kind == "bear":
                ellipse(c, sx * 21, -19, 4.5, 4.5); c.set_source_rgb(*p["ear"]); c.fill()
    elif kind == "rabbit":
        for sx, rot in ((-1, -0.18), (1, 0.12)):
            ellipse(c, sx * 11, -34, 8, 22, rot); fill_stroke(c, p, p["fur"])
            ellipse(c, sx * 11, -32, 3.8, 15, rot); c.set_source_rgb(*p["ear"]); c.fill()
    ellipse(c, 0, 0, 31, 25)
    fill_stroke(c, p, p["fur"])
    if kind == "dog":
        ellipse(c, 10, -6, 10, 9); c.set_source_rgb(*p["spot"]); c.fill()
        for sx, rot in ((-1, 0.35), (1, -0.35)):
            ellipse(c, sx * 28, -2, 8, 15, rot); fill_stroke(c, p, p["ear"])
    if kind == "panda":
        for ex in (-16, 6):
            ellipse(c, ex, 2, 7, 8.5, 0.35 if ex < 0 else -0.35); c.set_source_rgb(*p["ear"]); c.fill()
    if kind == "fox":
        c.move_to(-31, 2); c.curve_to(-20, 22, 10, 22, 22, 6); c.curve_to(10, 14, -18, 14, -31, 2); c.close_path()
        c.set_source_rgb(*p["belly"]); c.fill()
    if kind in ("bear", "dog"):
        ellipse(c, -5, 10, 9, 6.5); c.set_source_rgb(*p["belly"]); c.fill()
    # yüz sola dönük: göz ve ağız sola kayık
    ex1, ex2, ey = -16, 6, 1
    c.set_source_rgb(*p["line"])
    if eyes == "open":
        for ex in (ex1, ex2):
            if kind == "panda":
                ellipse(c, ex, ey, 4.4, 5.8); c.set_source_rgb(1, 1, 1); c.fill()
                ellipse(c, ex, ey, 3.0, 4.2); c.set_source_rgb(0.05, 0.05, 0.08); c.fill()
            else:
                ellipse(c, ex, ey, 4.2, 5.6); c.set_source_rgb(*p["line"]); c.fill()
            ellipse(c, ex - 1.3, ey - 2.2, 1.6, 1.8); c.set_source_rgb(1, 1, 1); c.fill()
    elif eyes == "wide":
        for ex in (ex1, ex2):
            ellipse(c, ex, ey, 5.2, 6.2); c.set_source_rgb(1, 1, 1); c.fill_preserve()
            c.set_source_rgb(*p["line"]); c.set_line_width(2); c.stroke()
            ellipse(c, ex - 0.5, ey + 0.5, 2.4, 2.8); c.fill()
    elif eyes == "happy":
        c.set_line_width(2.6); c.set_line_cap(cairo.LINE_CAP_ROUND)
        for ex in (ex1, ex2):
            c.move_to(ex - 4.5, ey + 1.5); c.curve_to(ex - 2, ey - 4, ex + 2, ey - 4, ex + 4.5, ey + 1.5); c.stroke()
    elif eyes == "closed":
        c.set_line_width(2.6); c.set_line_cap(cairo.LINE_CAP_ROUND)
        for ex in (ex1, ex2):
            c.move_to(ex - 4.5, ey); c.curve_to(ex - 2, ey + 4, ex + 2, ey + 4, ex + 4.5, ey); c.stroke()
    elif eyes == "x":
        c.set_line_width(2.4); c.set_line_cap(cairo.LINE_CAP_ROUND)
        for ex in (ex1, ex2):
            c.move_to(ex - 4, ey - 2); c.line_to(ex + 3, ey + 1); c.line_to(ex - 4, ey + 4); c.stroke()
    # yanaklar
    for cx in (ex1 - 5, ex2 + 7):
        ellipse(c, cx, ey + 9, 4.5, 2.6); c.set_source_rgba(*p["cheek"], 0.55); c.fill()
    # burun ve ağız
    mx, my = -5, 9
    c.move_to(mx - 2.2, my - 1.5); c.line_to(mx + 2.2, my - 1.5); c.line_to(mx, my + 0.8); c.close_path()
    c.set_source_rgb(*p["ear"]); c.fill_preserve(); c.set_source_rgb(*p["line"]); c.set_line_width(1.2); c.stroke()
    c.set_source_rgb(*p["line"]); c.set_line_width(1.8); c.set_line_cap(cairo.LINE_CAP_ROUND)
    if mouth == "smile":
        c.move_to(mx - 5, my + 3); c.curve_to(mx - 3, my + 6, mx - 0.5, my + 5, mx, my + 2.5)
        c.curve_to(mx + 0.5, my + 5, mx + 3, my + 6, mx + 5, my + 3); c.stroke()
    elif mouth == "o":
        ellipse(c, mx, my + 6, 2.6, 3.2); c.fill()
    elif mouth == "open":
        c.move_to(mx - 4.5, my + 3); c.curve_to(mx - 3, my + 10, mx + 3, my + 10, mx + 4.5, my + 3); c.close_path()
        c.set_source_rgb(0.85, 0.35, 0.40); c.fill_preserve(); c.set_source_rgb(*p["line"]); c.stroke()
    else:
        c.move_to(mx - 3, my + 4); c.line_to(mx + 3, my + 4); c.stroke()
    # bıyıklar
    if kind in ("bear", "panda", "dog"):
        c.restore(); return
    c.set_line_width(1.1); c.set_source_rgba(*p["line"], 0.6)
    for dy in (-1, 2):
        c.move_to(-26, my + dy); c.line_to(-36, my + dy * 1.6); c.stroke()
        c.move_to(22, my + dy); c.line_to(33, my + dy * 1.6); c.stroke()
    c.restore()


def tail(c, p, pts):
    kind = p.get("kind", "cat")
    if kind in ("bear", "panda", "rabbit"):
        x, y = pts[0]
        r = 8 if kind == "rabbit" else 6
        ellipse(c, x + 4, y - 4, r, r); fill_stroke(c, p, p["belly"] if kind == "rabbit" else p.get("limb", p["fur"]))
        return
    if kind == "fox":
        c.save()
        c.move_to(*pts[0]); c.curve_to(*pts[1], *pts[2], *pts[3])
        c.set_line_cap(cairo.LINE_CAP_ROUND)
        c.set_source_rgb(*p["line"]); c.set_line_width(19); c.stroke_preserve()
        c.set_source_rgb(*p["fur"]); c.set_line_width(14); c.stroke()
        ellipse(c, pts[3][0], pts[3][1], 7, 7); c.set_source_rgb(*p["belly"]); c.fill()
        c.restore()
        return
    c.set_line_cap(cairo.LINE_CAP_ROUND)
    for w, col in ((11, p["line"]), (6.5, p["fur"])):
        c.move_to(*pts[0]); c.curve_to(*pts[1], *pts[2], *pts[3])
        c.set_source_rgb(*col); c.set_line_width(w); c.stroke()


def body(c, p, bx, by, rx=17, ry=16, rot=0.0):
    ellipse(c, bx, by, rx, ry, rot); fill_stroke(c, p, p["fur"])
    ellipse(c, bx - 3, by + 3, rx * 0.55, ry * 0.6, rot); c.set_source_rgb(*p["belly"]); c.fill()


def collar(c, p, hx, hy, tilt=0.0):
    c.save(); c.translate(hx, hy); c.rotate(tilt)
    c.move_to(-17, 21); c.curve_to(-8, 27, 8, 27, 17, 21)
    c.set_source_rgb(*p["collar"]); c.set_line_width(5); c.set_line_cap(cairo.LINE_CAP_ROUND); c.stroke()
    ellipse(c, -4, 27, 3.6, 3.6); c.set_source_rgb(1, 0.85, 0.25); c.fill_preserve()
    c.set_source_rgb(*p["line"]); c.set_line_width(1.3); c.stroke()
    c.restore()


def standard(c, p, *, hx=64, hy=58, bx=64, by=96, armF=((52, 90), (44, 102)), armB=((76, 90), (84, 102)),
             legF=((57, 106), (55, 121)), legB=((71, 106), (73, 121)), eyes="open", mouth="smile",
             tilt=0.0, tailpts=None, brx=17, bry=16):
    if tailpts is None:
        tailpts = ((78, 102), (100, 104), (104, 84), (96, 74))
    limb(c, p, *armB, 7.5)
    limb(c, p, *legB, 9)
    tail(c, p, tailpts)
    body(c, p, bx, by, brx, bry)
    limb(c, p, *legF, 9)
    head(c, p, hx, hy, eyes, mouth, tilt)
    collar(c, p, hx, hy, tilt)
    limb(c, p, *armF, 7.5)


def pose(n):
    """shimeN için çizim fonksiyonu döndürür (Shimeji-ee numaralandırması)."""
    def walk(stepF):
        return lambda c, p: standard(c, p, hy=57 if stepF else 58,
            legF=((57, 106), (49 if stepF > 0 else 63, 121)), legB=((71, 106), (79 if stepF > 0 else 65, 121)),
            armF=((52, 90), (46 if stepF < 0 else 58, 102)), armB=((76, 90), (82 if stepF < 0 else 72, 102)),
            tailpts=((78, 102), (100, 104), (106, 86), (100 + 3 * stepF, 74)))

    def drag(angle, eyes="wide", mouth="o"):
        def f(c, p):
            c.translate(64, 22); c.rotate(angle); c.translate(-64, -22)
            standard(c, p, hy=50, by=86, bx=64, eyes=eyes, mouth=mouth,
                     armF=((52, 80), (50, 96)), armB=((76, 80), (78, 96)),
                     legF=((58, 96), (56 - angle * 20, 114)), legB=((70, 96), (72 - angle * 20, 114)),
                     tailpts=((76, 94), (90, 104), (92, 112), (84 - angle * 25, 118)))
        return f

    def climb(phase):
        # sol duvara tutunmuş
        fa = {0: (8, 62), 1: (8, 48), 2: (8, 72)}[phase]
        ba = {0: (10, 44), 1: (10, 56), 2: (10, 34)}[phase]
        lf = {0: (10, 108), 1: (10, 116), 2: (10, 100)}[phase]
        lb = {0: (12, 120), 1: (12, 106), 2: (12, 122)}[phase]
        def f(c, p):
            limb(c, p, (40, 76), ba, 7.5)
            limb(c, p, (48, 102), lb, 9)
            tail(c, p, ((58, 98), (78, 108), (86, 96), (84, 84)))
            body(c, p, 46, 90, 16, 16)
            limb(c, p, (40, 102), lf, 9)
            head(c, p, 44, 56, "open", "flat", 0.05)
            collar(c, p, 44, 56, 0.05)
            limb(c, p, (34, 82), fa, 7.5)
        return f

    def ceiling(phase):
        a = {0: (48, 4), 1: (44, 8), 2: (52, 4)}[phase]
        b = {0: (80, 4), 1: (76, 4), 2: (84, 8)}[phase]
        def f(c, p):
            limb(c, p, (54, 46), a, 7.5)
            limb(c, p, (74, 46), b, 7.5)
            limb(c, p, (70, 98), (72 - phase * 2, 116), 9)
            tail(c, p, ((76, 94), (92, 104), (98, 96), (96, 86)))
            body(c, p, 64, 88, 17, 16)
            limb(c, p, (58, 98), (56 + phase * 2, 116), 9)
            head(c, p, 64, 52, "open", "smile")
            collar(c, p, 64, 52)
        return f

    def lying(creep):
        def f(c, p):
            tail(c, p, ((88, 110), (108, 108), (114, 92), (110, 84)))
            limb(c, p, (84, 112), (106, 120), 9)
            ellipse(c, 74, 110, 26, 12); fill_stroke(c, p, p["fur"])
            limb(c, p, (78, 114), (100, 122), 9)
            limb(c, p, (56, 112), (22 if creep else 30, 120 if creep else 122), 7.5)
            head(c, p, 44, 92, "happy" if not creep else "open", "smile", -0.12)
        return f

    def squash(sx, sy, eyes, mouth="smile"):
        def f(c, p):
            c.translate(64, 124); c.scale(sx, sy); c.translate(-64, -124)
            standard(c, p, eyes=eyes, mouth=mouth)
        return f

    table = {
        1: lambda c, p: standard(c, p),
        2: walk(1), 3: walk(-1),
        4: lambda c, p: standard(c, p, eyes="wide", mouth="o", armF=((52, 88), (36, 70)), armB=((76, 88), (92, 70)),
                                 legF=((57, 106), (46, 118)), legB=((71, 106), (82, 118)),
                                 tailpts=((78, 102), (98, 110), (110, 100), (112, 88))),
        5: drag(0.0), 6: drag(-0.12), 7: drag(0.12), 8: drag(-0.25, "x", "open"), 9: drag(0.25, "x", "open"),
        10: drag(0.0, "x", "open"),
        11: lambda c, p: standard(c, p, hy=68, by=104, brx=18, bry=15, eyes="happy",
                                  legF=((56, 112), (40, 121)), legB=((68, 114), (52, 122)),
                                  armF=((52, 98), (44, 110)), armB=((76, 98), (80, 112)),
                                  tailpts=((80, 114), (104, 122), (112, 110), (106, 100))),
        12: climb(2), 13: climb(0), 14: climb(1),
        18: squash(1.16, 0.80, "closed", "flat"), 19: squash(0.94, 1.06, "open"),
        20: lying(True), 21: lying(False),
        22: lambda c, p: standard(c, p, eyes="happy", mouth="open", hy=54, by=92,
                                  armF=((52, 86), (38, 66)), armB=((76, 86), (90, 66)),
                                  legF=((57, 102), (52, 116)), legB=((71, 102), (78, 116))),
        23: ceiling(0), 24: ceiling(1), 25: ceiling(2),
    }
    return table[n]


def render(name, n, path):
    surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, S, S)
    c = cairo.Context(surf)
    pose(n)(c, PALETS[name])
    surf.write_to_png(path)


if __name__ == "__main__":
    nums = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 18, 19, 20, 21, 22, 23, 24, 25]
    for name in PALETS:
        d = os.path.join(OUT, name); os.makedirs(d, exist_ok=True)
        for n in nums:
            render(name, n, os.path.join(d, f"shime{n}.png"))
    # önizleme sayfası
    sheet = cairo.ImageSurface(cairo.FORMAT_ARGB32, S * len(nums), S * len(PALETS))
    c = cairo.Context(sheet); c.set_source_rgb(0.85, 0.9, 0.95); c.paint()
    for r, name in enumerate(PALETS):
        for i, n in enumerate(nums):
            img = cairo.ImageSurface.create_from_png(os.path.join(OUT, name, f"shime{n}.png"))
            c.set_source_surface(img, i * S, r * S); c.paint()
    sheet.write_to_png(os.path.join(OUT, "onizleme.png"))
