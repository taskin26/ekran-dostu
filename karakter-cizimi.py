"""Ekran Dostu yerleşik karakterleri: Shimeji adlandırmasıyla (shimeN.png) 128x128 kareler.
Karakter sola bakar; uygulama sağa giderken aynalar."""
import math, os, sys
import cairocffi as cairo

S = 128
OUT = sys.argv[1] if len(sys.argv) > 1 else "out"

BASE = {k: v for k, v in {}.items()}
PALETS = {
    "pamuk":  dict(fur=(0.98, 0.97, 0.95), belly=(1, 1, 1), line=(0.30, 0.22, 0.20), ear=(0.98, 0.70, 0.75), collar=(0.25, 0.55, 0.95), cheek=(1, 0.62, 0.68)),
    "tarcin": dict(fur=(0.98, 0.62, 0.25), belly=(1, 0.90, 0.75), line=(0.35, 0.18, 0.08), ear=(1, 0.75, 0.65), collar=(0.20, 0.70, 0.40), cheek=(1, 0.50, 0.45)),
    "karabas": dict(kind="dog", fur=(0.93, 0.85, 0.72), belly=(1, 0.97, 0.90), line=(0.30, 0.20, 0.12), ear=(0.45, 0.30, 0.20), collar=(0.90, 0.25, 0.25), cheek=(1, 0.55, 0.55), spot=(0.55, 0.38, 0.25)),
    "ponpon": dict(kind="rabbit", fur=(1.0, 0.94, 0.96), belly=(1, 1, 1), line=(0.35, 0.22, 0.28), ear=(1, 0.70, 0.80), collar=(0.60, 0.40, 0.90), cheek=(1, 0.55, 0.68)),
    "boncuk": dict(kind="bear", fur=(0.72, 0.50, 0.32), belly=(0.95, 0.82, 0.65), line=(0.28, 0.16, 0.08), ear=(0.95, 0.80, 0.65), collar=(0.95, 0.70, 0.20), cheek=(1, 0.50, 0.45)),
    "pofuduk": dict(kind="panda", fur=(1, 1, 1), belly=(1, 1, 1), line=(0.15, 0.15, 0.18), ear=(0.15, 0.15, 0.18), collar=(0.35, 0.75, 0.45), cheek=(1, 0.60, 0.68), limb=(0.18, 0.18, 0.22)),
    "kizil": dict(kind="fox", fur=(0.95, 0.48, 0.18), belly=(1, 0.97, 0.92), line=(0.32, 0.14, 0.05), ear=(0.25, 0.15, 0.10), collar=(0.25, 0.55, 0.95), cheek=(1, 0.50, 0.45)),
    "fare":   dict(kind="mouse", fur=(0.74, 0.74, 0.80), belly=(0.96, 0.94, 0.96), line=(0.22, 0.20, 0.28), ear=(1, 0.72, 0.78), collar=(0.95, 0.40, 0.35), cheek=(1, 0.55, 0.65)),
    "aslan":  dict(kind="lion", fur=(0.99, 0.82, 0.48), belly=(1, 0.95, 0.82), line=(0.35, 0.20, 0.08), ear=(0.95, 0.70, 0.45), mane=(0.86, 0.46, 0.16), collar=(0.25, 0.55, 0.95), cheek=(1, 0.5, 0.45)),
    "koala":  dict(kind="koala", fur=(0.66, 0.68, 0.73), belly=(0.92, 0.92, 0.94), line=(0.20, 0.20, 0.25), ear=(0.96, 0.92, 0.94), collar=(0.95, 0.55, 0.25), cheek=(1, 0.6, 0.7)),
    "kaplan": dict(kind="tiger", fur=(0.98, 0.60, 0.20), belly=(1, 0.95, 0.88), line=(0.30, 0.15, 0.05), ear=(1, 0.80, 0.70), stripe=(0.25, 0.12, 0.06), collar=(0.2, 0.7, 0.4), cheek=(1, 0.5, 0.45)),
    "duman":  dict(fur=(0.62, 0.66, 0.72), belly=(0.88, 0.90, 0.93), line=(0.18, 0.20, 0.26), ear=(0.95, 0.70, 0.78), collar=(0.92, 0.25, 0.30), cheek=(1, 0.60, 0.68)),
}


def _v(base, **kw):
    d = dict(PALETS[base]); d.update(kw); d["bigeyes"] = True; d.setdefault("eye", (0.35, 0.25, 0.15)); return d


def kostumler():
    """Gölgeli, büyük gözlü, kıyafetli yeni karakterler."""
    pink = (1.0, 0.55, 0.72); purple = (0.55, 0.38, 0.85); navy = (0.20, 0.28, 0.55); red = (0.90, 0.25, 0.28)
    mint = (0.45, 0.82, 0.68); yellow = (1.0, 0.82, 0.30); sky = (0.45, 0.70, 0.98); black = (0.18, 0.16, 0.22)
    return {
        "minnos":   _v("pamuk", eye=(0.25, 0.55, 0.95), outfit=("hoodie", pink), sleeve=pink, hat=("bow", (1, 0.4, 0.6))),
        "cadi":     _v("duman", fur=(0.24, 0.22, 0.28), belly=(0.4, 0.38, 0.45), line=(0.08, 0.06, 0.12), eye=(0.95, 0.75, 0.15), outfit=("dress", purple), sleeve=purple, hat=("witch", purple)),
        "kral":     _v("tarcin", eye=(0.30, 0.65, 0.30), outfit=("tshirt", red), sleeve=red, hat=("crown", yellow)),
        "kaptan":   _v("karabas", eye=(0.40, 0.25, 0.12), outfit=("overall", navy), sleeve=(1, 1, 1), pants=navy, shoe=red, hat=("cap", red)),
        "bahar":    _v("ponpon", eye=(0.85, 0.35, 0.55), outfit=("dress", mint), sleeve=mint, hat=("flower", (1, 0.6, 0.75))),
        "kis":      _v("boncuk", eye=(0.35, 0.22, 0.10), outfit=("hoodie", sky), sleeve=sky, pants=navy, shoe=(0.9, 0.9, 0.95), hat=("beanie", red), scarf=red),
        "profesor": _v("pofuduk", eye=(0.30, 0.30, 0.35), outfit=("tshirt", mint), sleeve=mint, glasses=(0.55, 0.30, 0.15)),
        "ninja":    _v("kizil", eye=(0.85, 0.55, 0.10), outfit=("hoodie", black), sleeve=black, pants=black, shoe=black, scarf=red),
        "seker":    _v("pamuk", fur=(1, 0.80, 0.86), belly=(1, 0.95, 0.97), ear=(1, 0.55, 0.70), eye=(0.55, 0.35, 0.85), outfit=("dress", sky), sleeve=sky, hat=("bow", sky)),
        "gece":     _v("duman", fur=(0.20, 0.22, 0.32), belly=(0.35, 0.38, 0.5), line=(0.06, 0.07, 0.12), ear=(0.9, 0.6, 0.75), eye=(0.30, 0.85, 0.90), outfit=("hoodie", purple), sleeve=purple, hat=("beanie", yellow)),
        "gunes":    _v("karabas", fur=(1.0, 0.85, 0.55), spot=(0.95, 0.65, 0.30), ear=(0.92, 0.62, 0.30), eye=(0.25, 0.55, 0.85), outfit=("tshirt", sky), sleeve=sky, pants=(0.3, 0.45, 0.75), shoe=(1, 1, 1), hat=("cap", yellow)),
        "lokum":    _v("ponpon", fur=(0.96, 0.92, 0.86), ear=(1, 0.75, 0.70), eye=(0.45, 0.30, 0.20), outfit=("overall", (0.95, 0.55, 0.45)), sleeve=(1, 1, 0.92), glasses=(0.9, 0.35, 0.5)),
    }


def taskin():
    return dict(kind="human", bigeyes=True, fur=(0.98, 0.84, 0.74), belly=(0.98, 0.84, 0.74), line=(0.28, 0.20, 0.18),
                ear=(0.95, 0.72, 0.65), cheek=(1, 0.6, 0.6), collar=(0.3, 0.3, 0.3), eye=(0.42, 0.45, 0.30),
                hair=(0.88, 0.88, 0.90), brow=(0.30, 0.29, 0.30), mustache=(0.66, 0.65, 0.66), stubble=(0.55, 0.55, 0.58),
                rectglasses=(0.12, 0.12, 0.14), outfit=("tee", (0.33, 0.34, 0.37)), shortsleeve=(0.33, 0.34, 0.37),
                pants=(0.28, 0.40, 0.62), shoe=(0.22, 0.20, 0.20), strap=(0.12, 0.12, 0.13))


def kostumler2():
    W = (0.93, 0.94, 0.97); G = (0.6, 0.62, 0.68); R = (0.90, 0.22, 0.25); B = (0.22, 0.42, 0.90); Y = (1.0, 0.80, 0.25)
    P = (1.0, 0.55, 0.72); V = (0.55, 0.36, 0.85); K = (0.16, 0.15, 0.20); GR = (0.30, 0.72, 0.42); O = (1.0, 0.55, 0.20)
    SKY = (0.45, 0.70, 0.98); BR = (0.55, 0.36, 0.22); NEON = (0.20, 0.95, 0.75); GOLD = (1.0, 0.78, 0.22)
    return {
        "superpati":  ("Süper Pati", _v("tarcin", eye=(0.25, 0.5, 0.95), outfit=("tshirt", B), sleeve=B, cape=R, mask=R)),
        "astroponpon": ("Astronot Ponpon", _v("ponpon", eye=(0.85, 0.35, 0.55), outfit=("hoodie", W), sleeve=W, pants=W, shoe=G, hat=("helmet", SKY))),
        "korsankarabas": ("Korsan Karabaş", _v("karabas", eye=(0.4, 0.25, 0.12), outfit=("tshirt", (0.2, 0.3, 0.6)), sleeve=W, pants=BR, shoe=K, hat=("pirate", K), eyepatch=True)),
        "buyucufare": ("Büyücü Fındık", _v("fare", eye=(0.3, 0.5, 0.95), outfit=("dress", (0.2, 0.25, 0.6)), sleeve=(0.2, 0.25, 0.6), hat=("wizard", (0.2, 0.25, 0.6)))),
        "ascoboncuk": ("Aşçı Boncuk", _v("boncuk", eye=(0.35, 0.22, 0.1), outfit=("tshirt", W), sleeve=W, pants=(0.3, 0.3, 0.35), shoe=K, hat=("chef", W))),
        "djkizil":    ("DJ Kızıl", _v("kizil", eye=(0.2, 0.8, 0.6), outfit=("hoodie", K), sleeve=K, pants=(0.25, 0.3, 0.45), shoe=W, phones=NEON)),
        "prensespamuk": ("Prenses Pamuk", _v("pamuk", eye=(0.55, 0.35, 0.85), outfit=("dress", P), sleeve=P, hat=("tiara", GOLD))),
        "partipanda": ("Parti Panda", _v("pofuduk", eye=(0.3, 0.3, 0.35), outfit=("tshirt", Y), sleeve=Y, hat=("party", (0.95, 0.35, 0.6)))),
        "aslankral": ("Aslan Kral", _v("aslan", eye=(0.75, 0.5, 0.1), outfit=("tshirt", GOLD), sleeve=GOLD, cape=R, hat=("crown", GOLD))),
        "aslan":      ("Aslan", _v("aslan", eye=(0.75, 0.5, 0.1))),
        "kaplan":     ("Kaplan", _v("kaplan", eye=(0.3, 0.65, 0.3))),
        "koala":      ("Koala", _v("koala", eye=(0.35, 0.25, 0.2))),
        "findik":     ("Fındık", _v("fare", eye=(0.35, 0.25, 0.2))),
        "superfare":  ("Süper Fındık", _v("fare", eye=(0.25, 0.5, 0.95), outfit=("tshirt", R), sleeve=R, cape=Y, mask=B)),
        "astrokedi":  ("Astronot Duman", _v("duman", eye=(0.95, 0.75, 0.15), outfit=("hoodie", W), sleeve=W, pants=W, shoe=(0.95, 0.45, 0.2), hat=("helmet", O))),
        "korsankaplan": ("Korsan Kaplan", _v("kaplan", eye=(0.3, 0.65, 0.3), outfit=("tshirt", W), sleeve=R, pants=K, shoe=BR, hat=("pirate", (0.35, 0.2, 0.1)), eyepatch=True)),
        "ninjapanda": ("Ninja Panda", _v("pofuduk", eye=(0.3, 0.3, 0.35), outfit=("hoodie", (0.2, 0.3, 0.6)), sleeve=(0.2, 0.3, 0.6), pants=K, shoe=K, mask=B)),
        "rockaslan":  ("Rock Aslan", _v("aslan", eye=(0.75, 0.5, 0.1), outfit=("hoodie", K), sleeve=K, pants=(0.3, 0.4, 0.65), shoe=R, phones=R)),
        "kartavsan":  ("Kar Tavşanı", _v("ponpon", fur=(0.97, 0.98, 1.0), ear=(0.75, 0.85, 1.0), eye=(0.3, 0.55, 0.95), outfit=("hoodie", SKY), sleeve=SKY, hat=("beanie", B), scarf=W)),
        "cicekkoala": ("Çiçek Koala", _v("koala", eye=(0.35, 0.25, 0.2), outfit=("dress", P), sleeve=P, hat=("flower", (1, 0.85, 0.35)))),
        "sporkopek":  ("Sporcu Paşa", _v("karabas", fur=(0.98, 0.92, 0.85), spot=(0.3, 0.25, 0.25), ear=(0.3, 0.25, 0.25), eye=(0.35, 0.25, 0.15), outfit=("tshirt", GR), sleeve=GR, pants=W, shoe=K, hat=("cap", GR))),
        "sihirbaztilki": ("Sihirbaz Tilki", _v("kizil", eye=(0.55, 0.35, 0.85), outfit=("dress", V), sleeve=V, cape=(0.35, 0.2, 0.55), hat=("wizard", V))),
        "prenskaplan": ("Prens Kaplan", _v("kaplan", eye=(0.3, 0.65, 0.3), outfit=("tshirt", B), sleeve=B, pants=W, shoe=BR, cape=B, hat=("crown", GOLD))),
        "dogumgunu":  ("Doğum Günü", _v("pamuk", fur=(1.0, 0.93, 0.80), ear=(1, 0.7, 0.6), eye=(0.25, 0.6, 0.45), outfit=("dress", (0.45, 0.82, 0.68)), sleeve=(0.45, 0.82, 0.68), hat=("party", B))),
        "dedektif":   ("Dedektif Karabaş", _v("karabas", eye=(0.4, 0.25, 0.12), outfit=("hoodie", BR), sleeve=BR, pants=(0.35, 0.3, 0.3), shoe=K, hat=("cap", (0.45, 0.3, 0.2)), glasses=K, scarf=(0.75, 0.6, 0.4))),
        "kispanda":   ("Kış Panda", _v("pofuduk", eye=(0.3, 0.3, 0.35), outfit=("hoodie", SKY), sleeve=SKY, hat=("beanie", R), scarf=R)),
        "ascifare":   ("Aşçı Fındık", _v("fare", eye=(0.35, 0.25, 0.2), outfit=("tshirt", W), sleeve=W, hat=("chef", W), scarf=R)),
        "kahramanpanda": ("Kahraman Panda", _v("pofuduk", eye=(0.3, 0.3, 0.35), outfit=("tshirt", GR), sleeve=GR, pants=K, shoe=GR, cape=GR, mask=GR)),
        "cici":       ("Cici Aslan", _v("aslan", fur=(1, 0.92, 0.70), mane=(1, 0.55, 0.70), eye=(0.55, 0.35, 0.85), outfit=("dress", (0.75, 0.6, 1.0)), sleeve=(0.75, 0.6, 1.0), hat=("bow", P))),
        "beyazkaplan": ("Beyaz Kaplan", _v("kaplan", fur=(0.97, 0.97, 0.99), belly=(1, 1, 1), stripe=(0.25, 0.25, 0.3), line=(0.2, 0.2, 0.26), ear=(0.95, 0.75, 0.8), eye=(0.3, 0.6, 0.98))),
        "djkoala":    ("DJ Koala", _v("koala", eye=(0.35, 0.25, 0.2), outfit=("hoodie", V), sleeve=V, pants=K, shoe=NEON, phones=Y)),
        "kralicetavsan": ("Kraliçe Ponpon", _v("ponpon", eye=(0.55, 0.35, 0.85), outfit=("dress", (0.8, 0.65, 1.0)), sleeve=(0.8, 0.65, 1.0), cape=V, hat=("tiara", GOLD))),
        "uzaykopek":  ("Uzay Köpeği", _v("karabas", eye=(0.4, 0.25, 0.12), outfit=("hoodie", W), sleeve=W, pants=W, shoe=B, hat=("helmet", B))),
        "korsantilki": ("Korsan Kızıl", _v("kizil", eye=(0.85, 0.55, 0.1), outfit=("tshirt", W), sleeve=(0.2, 0.3, 0.6), pants=(0.2, 0.3, 0.6), shoe=K, hat=("pirate", K), eyepatch=True)),
    }


def mix(a, b, t):
    return tuple(a[i] * (1 - t) + b[i] * t for i in range(3))


def shaded(c, p, col, cx, cy, r, lw=2.6):
    """Sol üstten ışık alan yumuşak gölgeli dolgu + çizgi."""
    g = cairo.RadialGradient(cx - r * 0.35, cy - r * 0.45, r * 0.1, cx, cy, r * 1.15)
    g.add_color_stop_rgb(0, *mix(col, (1, 1, 1), 0.35))
    g.add_color_stop_rgb(0.55, *col)
    g.add_color_stop_rgb(1, *mix(col, (0.1, 0.05, 0.15), 0.28))
    c.set_source(g); c.fill_preserve()
    c.set_source_rgb(*p["line"]); c.set_line_width(lw); c.stroke()


def limb(c, p, a, b, w):
    c.set_line_cap(cairo.LINE_CAP_ROUND)
    c.move_to(*a); c.line_to(*b)
    c.set_source_rgb(*p["line"]); c.set_line_width(w + 5); c.stroke()
    c.move_to(*a); c.line_to(*b)
    c.set_source_rgb(*p.get("limb", p["fur"])); c.set_line_width(w); c.stroke()
    # gölge çizgisi
    c.move_to(a[0] + 1.2, a[1] + 1.2); c.line_to(b[0] + 1.2, b[1] + 1.2)
    c.set_source_rgba(0.1, 0.05, 0.15, 0.13); c.set_line_width(w * 0.45); c.stroke()


def arm(c, p, a, b, w):
    if p.get("shortsleeve"):
        limb(c, p, a, b, w)
        ellipse(c, b[0], b[1], w * 0.6, w * 0.6); fill_stroke(c, p, p["fur"], 2.0)
        m = (a[0] + (b[0] - a[0]) * 0.45, a[1] + (b[1] - a[1]) * 0.45)
        c.set_line_cap(cairo.LINE_CAP_ROUND)
        c.move_to(*a); c.line_to(*m); c.set_source_rgb(*p["line"]); c.set_line_width(w + 7); c.stroke()
        c.move_to(*a); c.line_to(*m); c.set_source_rgb(*p["shortsleeve"]); c.set_line_width(w + 2.5); c.stroke()
        return
    sl = p.get("sleeve")
    if not sl:
        limb(c, p, a, b, w); return
    c.set_line_cap(cairo.LINE_CAP_ROUND)
    c.move_to(*a); c.line_to(*b)
    c.set_source_rgb(*p["line"]); c.set_line_width(w + 6); c.stroke()
    c.move_to(*a); c.line_to(*b)
    c.set_source_rgb(*sl); c.set_line_width(w + 1.5); c.stroke()
    ellipse(c, b[0], b[1], w * 0.62, w * 0.62); fill_stroke(c, p, p.get("limb", p["fur"]), 2.2)


def leg(c, p, a, b, w):
    pt = p.get("pants")
    if not pt:
        limb(c, p, a, b, w); return
    c.set_line_cap(cairo.LINE_CAP_ROUND)
    c.move_to(*a); c.line_to(*b)
    c.set_source_rgb(*p["line"]); c.set_line_width(w + 5); c.stroke()
    c.move_to(*a); c.line_to(*b)
    c.set_source_rgb(*pt); c.set_line_width(w); c.stroke()
    sh = p.get("shoe", p.get("limb", p["fur"]))
    ellipse(c, b[0] - 1.5, b[1] + 0.5, w * 0.7, w * 0.5); fill_stroke(c, p, sh, 2.2)


def ellipse(c, cx, cy, rx, ry, rot=0.0):
    c.save(); c.translate(cx, cy); c.rotate(rot); c.scale(rx, ry)
    c.arc(0, 0, 1, 0, 2 * math.pi); c.restore()


def fill_stroke(c, p, fill, lw=2.6):
    c.set_source_rgb(*fill); c.fill_preserve()
    c.set_source_rgb(*p["line"]); c.set_line_width(lw); c.stroke()


def head(c, p, hx, hy, eyes="open", mouth="smile", tilt=0.0):
    c.save(); c.translate(hx, hy); c.rotate(tilt)
    kind = p.get("kind", "cat")
    if kind in ("cat", "fox", "tiger"):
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
    elif kind == "mouse":
        for sx in (-1, 1):
            ellipse(c, sx * 24, -18, 15, 15); shaded(c, p, p["fur"], sx * 24, -18, 15)
            ellipse(c, sx * 24, -17, 9, 9); c.set_source_rgb(*p["ear"]); c.fill()
    elif kind == "koala":
        for sx in (-1, 1):
            ellipse(c, sx * 27, -10, 14, 13); shaded(c, p, p["fur"], sx * 27, -10, 14)
            ellipse(c, sx * 27, -9, 8, 7); c.set_source_rgb(*p["ear"]); c.fill()
    elif kind == "lion":
        for i in range(14):
            a = i * 2 * math.pi / 14
            ellipse(c, 37 * math.cos(a) * 0.95, 31 * math.sin(a) * 0.95 + 1, 11, 11)
            c.set_source_rgb(*p["mane"]); c.fill()
        ellipse(c, 0, 1, 41, 35); c.set_source_rgb(*p["mane"]); c.fill_preserve()
        c.set_source_rgb(*p["line"]); c.set_line_width(2.4); c.stroke()
        for sx in (-1, 1):
            ellipse(c, sx * 21, -20, 8, 8); fill_stroke(c, p, p["fur"])
    elif kind == "human":
        for sx in (-1, 1):
            ellipse(c, sx * 28, 4, 5.5, 7.5); shaded(c, p, p["fur"], sx * 28, 4, 7, 2.2)
    elif kind == "rabbit":
        for sx, rot in ((-1, -0.18), (1, 0.12)):
            ellipse(c, sx * 11, -34, 8, 22, rot); fill_stroke(c, p, p["fur"])
            ellipse(c, sx * 11, -32, 3.8, 15, rot); c.set_source_rgb(*p["ear"]); c.fill()
    if kind == "human":
        c.move_to(-28, -6); c.curve_to(-29, -30, 28, -30, 28, -6); c.curve_to(29, 14, 18, 26, 0, 26)
        c.curve_to(-18, 26, -29, 14, -28, -6); c.close_path()
    else:
        ellipse(c, 0, 0, 31, 25)
    shaded(c, p, p["fur"], 0, 0, 31)
    if kind == "human":
        human_face(c, p, eyes, mouth)
        extras(c, p, -13, 9, 1)
        c.restore(); return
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
    if kind in ("bear", "dog", "lion", "koala", "mouse"):
        ellipse(c, -5, 10, 9, 6.5); c.set_source_rgb(*p["belly"]); c.fill()
    if kind == "koala":
        ellipse(c, -5, 7, 5, 6.5); c.set_source_rgb(*mix(p["line"], (0.4, 0.4, 0.45), 0.4)); c.fill()
    if kind == "tiger":
        c.set_source_rgb(*p["stripe"]); c.set_line_width(3); c.set_line_cap(cairo.LINE_CAP_ROUND)
        for x in (-8, 0, 8):
            c.move_to(x, -24); c.line_to(x * 0.8, -15); c.stroke()
        for sx in (-1, 1):
            c.move_to(sx * 30, -4); c.line_to(sx * 23, -2); c.stroke()
            c.move_to(sx * 30, 4); c.line_to(sx * 24, 4); c.stroke()
    # yüz sola dönük: göz ve ağız sola kayık
    ex1, ex2, ey = -16, 6, 1
    c.set_source_rgb(*p["line"])
    if eyes == "open" and p.get("bigeyes"):
        for ex in (ex1, ex2):
            if kind == "panda":
                ellipse(c, ex, ey + 1, 7.5, 9, 0.35 if ex < 0 else -0.35); c.set_source_rgb(*p["ear"]); c.fill()
            ellipse(c, ex, ey, 5.6, 7.2); c.set_source_rgb(*p["line"]); c.fill()
            g = cairo.LinearGradient(0, ey - 6, 0, ey + 6)
            g.add_color_stop_rgb(0, *mix(p["eye"], (0, 0, 0), 0.45)); g.add_color_stop_rgb(1, *mix(p["eye"], (1, 1, 1), 0.35))
            ellipse(c, ex, ey + 0.6, 4.5, 6.0); c.set_source(g); c.fill()
            ellipse(c, ex, ey + 0.8, 2.2, 3.0); c.set_source_rgb(0.06, 0.04, 0.10); c.fill()
            ellipse(c, ex - 1.6, ey - 2.6, 1.9, 2.3); c.set_source_rgb(1, 1, 1); c.fill()
            ellipse(c, ex + 1.8, ey + 3.0, 0.9, 0.9); c.set_source_rgb(1, 1, 1); c.fill()
            c.move_to(ex - 5.8, ey - 5); c.curve_to(ex - 3, ey - 8.8, ex + 3, ey - 8.8, ex + 6, ey - 5.5)
            c.set_source_rgb(*p["line"]); c.set_line_width(2.2); c.stroke()
    elif eyes == "open":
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
    if kind in ("bear", "panda", "dog", "koala", "lion"):
        extras(c, p, ex1, ex2, ey); c.restore(); return
    c.set_line_width(1.1); c.set_source_rgba(*p["line"], 0.6)
    for dy in (-1, 2):
        c.move_to(-26, my + dy); c.line_to(-36, my + dy * 1.6); c.stroke()
        c.move_to(22, my + dy); c.line_to(33, my + dy * 1.6); c.stroke()
    extras(c, p, ex1, ex2, ey)
    c.restore()


def extras(c, p, ex1, ex2, ey):
    if p.get("rectglasses"):
        col = p["rectglasses"]
        for ex in (ex1, ex2):
            x, y, w, h = ex - 8.5, ey - 5.5, 17, 11.5
            c.new_sub_path(); r = 2.5
            c.arc(x + w - r, y + r, r, -math.pi / 2, 0); c.arc(x + w - r, y + h - r, r, 0, math.pi / 2)
            c.arc(x + r, y + h - r, r, math.pi / 2, math.pi); c.arc(x + r, y + r, r, math.pi, 1.5 * math.pi); c.close_path()
            c.set_source_rgba(0.8, 0.9, 1, 0.18); c.fill_preserve()
            c.set_source_rgb(*col); c.set_line_width(2.6); c.stroke()
        c.move_to(ex1 + 8.5, ey - 2); c.curve_to(ex1 + 10, ey - 4, ex2 - 10, ey - 4, ex2 - 8.5, ey - 2); c.stroke()
        c.move_to(ex2 + 8.5, ey - 3); c.line_to(27, ey - 5); c.stroke()
        c.move_to(ex1 - 8.5, ey - 3); c.line_to(-27, ey - 5); c.stroke()
    if p.get("glasses"):
        c.set_source_rgb(*p["glasses"]); c.set_line_width(2.2)
        for ex in (ex1, ex2):
            c.arc(ex, ey, 8, 0, 2 * math.pi); c.stroke()
        c.move_to(ex1 + 8, ey); c.line_to(ex2 - 8, ey); c.stroke()
    if p.get("eyepatch"):
        ellipse(c, ex2, ey, 7.5, 7); c.set_source_rgb(0.1, 0.08, 0.1); c.fill()
        c.move_to(-30, -10); c.line_to(30, 6); c.set_line_width(2); c.stroke()
    if p.get("mask"):
        c.move_to(-30, -4); c.curve_to(-20, -9, 15, -9, 25, -4); c.line_to(25, 6); c.curve_to(15, 10, -20, 10, -30, 6); c.close_path()
        shaded(c, p, p["mask"], 0, 0, 25, 2)
        for ex in (ex1, ex2):
            ellipse(c, ex, ey, 4.5, 3.8); c.set_source_rgb(1, 1, 1); c.fill()
            ellipse(c, ex - 0.6, ey, 2.0, 2.2); c.set_source_rgb(0.08, 0.06, 0.1); c.fill()
    if p.get("phones"):
        col = p["phones"]
        c.arc(0, -4, 33, math.pi * 1.08, math.pi * 1.92); c.set_source_rgb(*p["line"]); c.set_line_width(6); c.stroke()
        c.arc(0, -4, 33, math.pi * 1.08, math.pi * 1.92); c.set_source_rgb(*col); c.set_line_width(3.2); c.stroke()
        for sx in (-1, 1):
            ellipse(c, sx * 31, 2, 6.5, 9); shaded(c, p, col, sx * 31, 2, 8, 2.2)
    hat = p.get("hat")
    if not hat:
        return
    kind, col = hat
    if kind == "helmet":
        ellipse(c, 0, 0, 40, 36)
        g = cairo.RadialGradient(-14, -16, 2, 0, 0, 40)
        g.add_color_stop_rgba(0, 1, 1, 1, 0.55); g.add_color_stop_rgba(0.5, 0.75, 0.9, 1, 0.18); g.add_color_stop_rgba(1, 0.6, 0.8, 1, 0.35)
        c.set_source(g); c.fill_preserve(); c.set_source_rgb(*p["line"]); c.set_line_width(2.4); c.stroke()
        ellipse(c, 0, 0, 40, 36); c.set_source_rgb(*col); c.set_line_width(1.5); c.stroke()
        ellipse(c, -18, -18, 6, 3.5, -0.7); c.set_source_rgba(1, 1, 1, 0.85); c.fill()
        ellipse(c, 0, -38, 3.5, 3.5); fill_stroke(c, p, (1, 0.3, 0.3), 1.8)
        c.move_to(0, -35); c.line_to(0, -36); c.stroke()
        return
    if kind == "pirate":
        c.move_to(-34, -12); c.curve_to(-20, -46, 20, -46, 34, -12); c.curve_to(14, -20, -14, -20, -34, -12); c.close_path()
        shaded(c, p, col, 0, -26, 30)
        c.move_to(-30, -14); c.curve_to(-14, -22, 14, -22, 30, -14); c.set_source_rgb(1, 0.82, 0.25); c.set_line_width(2.4); c.stroke()
        ellipse(c, 0, -28, 5, 4.5); c.set_source_rgb(1, 1, 1); c.fill()
        c.set_source_rgb(0.1, 0.08, 0.1); ellipse(c, -1.8, -28.5, 1.2, 1.2); c.fill(); ellipse(c, 1.8, -28.5, 1.2, 1.2); c.fill()
        return
    if kind == "chef":
        c.rectangle(-17, -30, 34, 13); fill_stroke(c, p, (1, 1, 1), 2.2)
        for x, y, r in ((-12, -38, 10), (0, -44, 12), (12, -38, 10)):
            ellipse(c, x, y, r, r); shaded(c, p, (1, 1, 1), x, y, r, 2.2)
        c.rectangle(-16, -31, 32, 6); c.set_source_rgb(1, 1, 1); c.fill()
        return
    if kind == "party":
        c.move_to(-12, -20); c.line_to(6, -58); c.line_to(18, -18); c.close_path(); shaded(c, p, col, 4, -32, 22, 2.2)
        c.set_source_rgb(1, 1, 1)
        for y in (-30, -42):
            ellipse(c, 4 + (y + 30) * -0.05, y, 2.6, 2.6); c.fill()
        ellipse(c, 6, -58, 4.5, 4.5); fill_stroke(c, p, (1, 0.85, 0.3), 1.8)
        return
    if kind == "wizard":
        ellipse(c, 0, -16, 36, 7); fill_stroke(c, p, mix(col, (0, 0, 0), 0.15), 2.2)
        c.move_to(-20, -18); c.curve_to(-14, -38, 0, -56, -6, -66); c.curve_to(12, -50, 18, -32, 20, -18); c.close_path()
        shaded(c, p, col, 0, -32, 26)
        for x, y in ((-6, -30), (6, -42), (4, -24)):
            c.save(); c.translate(x, y); c.move_to(0, -3.5)
            for i in range(1, 10):
                a = -math.pi / 2 + i * math.pi / 5; r = 3.5 if i % 2 == 0 else 1.5
                c.line_to(r * math.cos(a), r * math.sin(a))
            c.close_path(); c.set_source_rgb(1, 0.88, 0.35); c.fill(); c.restore()
        return
    if kind == "tiara":
        c.move_to(-14, -21); c.curve_to(-8, -30, 8, -30, 14, -21); c.set_source_rgb(*p["line"]); c.set_line_width(4.5); c.stroke()
        c.move_to(-14, -21); c.curve_to(-8, -30, 8, -30, 14, -21); c.set_source_rgb(*col); c.set_line_width(2.6); c.stroke()
        c.move_to(0, -38); c.line_to(5, -28); c.line_to(-5, -28); c.close_path(); fill_stroke(c, p, col, 1.8)
        ellipse(c, 0, -31, 2.4, 2.4); c.set_source_rgb(0.4, 0.75, 1); c.fill()
        return
    if kind == "beanie":
        c.move_to(-29, -8); c.curve_to(-30, -40, 30, -40, 29, -8); c.close_path(); shaded(c, p, col, -4, -22, 28)
        c.rectangle(-31, -12, 62, 9); fill_stroke(c, p, mix(col, (1, 1, 1), 0.25), 2.2)
        ellipse(c, 0, -36, 7, 7); shaded(c, p, (1, 1, 1), 0, -36, 7, 2.2)
    elif kind == "cap":
        c.move_to(-27, -9); c.curve_to(-27, -34, 25, -34, 26, -9); c.close_path(); shaded(c, p, col, -4, -20, 26)
        c.move_to(-26, -10); c.curve_to(-40, -10, -50, -6, -50, -2); c.curve_to(-40, -4, -30, -5, -24, -6); c.close_path()
        fill_stroke(c, p, mix(col, (0, 0, 0), 0.15), 2.2)
        ellipse(c, -1, -31, 3, 2); c.set_source_rgb(*p["line"]); c.fill()
    elif kind == "witch":
        ellipse(c, 0, -16, 38, 7); fill_stroke(c, p, mix(col, (0, 0, 0), 0.15), 2.2)
        c.move_to(-20, -18); c.curve_to(-14, -38, 4, -56, 22, -62); c.curve_to(14, -46, 18, -30, 20, -18); c.close_path()
        shaded(c, p, col, 0, -32, 26)
        c.move_to(-19, -22); c.curve_to(-6, -18, 8, -18, 20, -22); c.line_to(20, -27); c.curve_to(8, -23, -6, -23, -18, -27); c.close_path()
        c.set_source_rgb(1, 0.82, 0.25); c.fill()
    elif kind == "crown":
        c.move_to(-16, -20); c.line_to(-19, -40); c.line_to(-8, -30); c.line_to(0, -44); c.line_to(8, -30); c.line_to(19, -40); c.line_to(16, -20); c.close_path()
        shaded(c, p, col, 0, -30, 18, 2.2)
        for x, y in ((-19, -40), (0, -44), (19, -40)):
            ellipse(c, x, y, 2.6, 2.6); c.set_source_rgb(0.9, 0.2, 0.4); c.fill()
    elif kind == "bow":
        for sx in (-1, 1):
            c.move_to(14, -20); c.curve_to(14 + sx * 14, -38, 14 + sx * 18, -14, 14, -20); c.close_path()
            shaded(c, p, col, 14 + sx * 9, -24, 10, 2.2)
        ellipse(c, 14, -21, 3.6, 3.6); fill_stroke(c, p, mix(col, (0, 0, 0), 0.2), 2)
    elif kind == "flower":
        for i in range(5):
            a = i * 2 * math.pi / 5
            ellipse(c, 16 + 5.5 * math.cos(a), -18 + 5.5 * math.sin(a), 4.2, 4.2); fill_stroke(c, p, col, 1.6)
        ellipse(c, 16, -18, 3, 3); c.set_source_rgb(1, 0.85, 0.3); c.fill()


def tail(c, p, pts):
    kind = p.get("kind", "cat")
    if kind == "human":
        return
    if kind == "mouse":
        c.set_line_cap(cairo.LINE_CAP_ROUND)
        c.move_to(*pts[0]); c.curve_to(*pts[1], *pts[2], *pts[3])
        c.set_source_rgb(*p["line"]); c.set_line_width(5); c.stroke_preserve()
        c.set_source_rgb(*p["ear"]); c.set_line_width(2.4); c.stroke()
        return
    if kind == "lion":
        c.set_line_cap(cairo.LINE_CAP_ROUND)
        for w, col in ((8, p["line"]), (4, p["fur"])):
            c.move_to(*pts[0]); c.curve_to(*pts[1], *pts[2], *pts[3]); c.set_source_rgb(*col); c.set_line_width(w); c.stroke()
        ellipse(c, pts[3][0], pts[3][1], 6, 6); fill_stroke(c, p, p["mane"], 2)
        return
    if kind in ("bear", "panda", "rabbit", "koala"):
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
    if kind == "tiger":
        c.move_to(*pts[0]); c.curve_to(*pts[1], *pts[2], *pts[3])
        c.set_dash([3, 6]); c.set_source_rgb(*p["stripe"]); c.set_line_width(6.5); c.stroke(); c.set_dash([])


def body(c, p, bx, by, rx=17, ry=16, rot=0.0):
    out = p.get("outfit")
    if not out:
        ellipse(c, bx, by, rx, ry, rot); shaded(c, p, p["fur"], bx, by, rx)
        ellipse(c, bx - 3, by + 3, rx * 0.55, ry * 0.6, rot); c.set_source_rgba(*p["belly"], 0.9); c.fill()
        return
    kind, col = out
    if kind == "dress":
        c.save(); c.translate(bx, by); c.rotate(rot)
        c.move_to(-rx * 0.8, -ry * 0.7); c.curve_to(-rx * 0.9, 0, -rx * 1.5, ry * 0.7, -rx * 1.5, ry * 1.05)
        c.curve_to(-rx * 0.5, ry * 1.3, rx * 0.5, ry * 1.3, rx * 1.5, ry * 1.05)
        c.curve_to(rx * 1.5, ry * 0.7, rx * 0.9, 0, rx * 0.8, -ry * 0.7); c.close_path()
        c.restore(); shaded(c, p, col, bx, by, rx * 1.3)
        c.save(); c.translate(bx, by); c.rotate(rot)
        c.move_to(-rx * 1.45, ry * 0.95); c.curve_to(-rx * 0.5, ry * 1.2, rx * 0.5, ry * 1.2, rx * 1.45, ry * 0.95)
        c.set_source_rgb(1, 1, 1); c.set_line_width(2.4); c.stroke()
        c.restore()
        return
    ellipse(c, bx, by, rx, ry, rot); shaded(c, p, col, bx, by, rx)
    c.save(); c.translate(bx, by); c.rotate(rot)
    c.set_source_rgba(*p["line"], 0.75); c.set_line_width(1.6)
    if kind == "hoodie":
        c.move_to(-rx * 0.6, ry * 0.25); c.curve_to(-rx * 0.6, ry * 0.75, rx * 0.4, ry * 0.75, rx * 0.4, ry * 0.25)
        c.close_path(); c.set_source_rgba(*mix(col, (0, 0, 0), 0.15), 1); c.fill_preserve()
        c.set_source_rgba(*p["line"], 0.6); c.stroke()
        for x in (-5, 2):
            c.move_to(x, -ry * 0.7); c.line_to(x - 1, -ry * 0.1); c.set_source_rgb(1, 1, 1); c.set_line_width(1.6); c.stroke()
    elif kind == "tshirt":
        c.move_to(-3, -3); 
        for i in range(10):
            a = -math.pi / 2 + i * math.pi / 5
            r = 6 if i % 2 == 0 else 2.6
            c.line_to(-3 + r * math.cos(a), 1 + r * math.sin(a))
        c.close_path(); c.set_source_rgb(1, 0.88, 0.3); c.fill()
    elif kind == "tee":
        c.move_to(-7, -ry * 0.92); c.curve_to(-4, -ry * 0.6, 4, -ry * 0.6, 7, -ry * 0.92)
        c.set_source_rgba(*p["line"], 0.5); c.set_line_width(1.4); c.stroke()
    elif kind == "overall":
        c.rectangle(-rx * 0.55, -ry * 0.2, rx * 1.1, ry * 0.7); c.set_source_rgb(*mix(col, (1, 1, 1), 0.2)); c.fill()
        for x in (-rx * 0.45, rx * 0.45):
            ellipse(c, x, -ry * 0.15, 1.8, 1.8); c.set_source_rgb(1, 0.85, 0.3); c.fill()
    c.restore()
    strap(c, p, bx, by, rx, ry)


def strap(c, p, bx, by, rx, ry):
    if not p.get("strap"):
        return
    c.move_to(bx + rx * 0.55, by - ry * 0.95); c.line_to(bx - rx * 0.75, by + ry * 0.8)
    c.set_line_cap(cairo.LINE_CAP_BUTT)
    c.set_source_rgb(*p["line"]); c.set_line_width(5.5); c.stroke()
    c.move_to(bx + rx * 0.55, by - ry * 0.95); c.line_to(bx - rx * 0.75, by + ry * 0.8)
    c.set_source_rgb(*p["strap"]); c.set_line_width(3.2); c.stroke()


def human_face(c, p, eyes, mouth):
    hair = p["hair"]; brow = p["brow"]
    ex1, ex2, ey = -13, 9, 1
    # gözler
    if eyes in ("open", "wide"):
        big = 1.25 if eyes == "wide" else 1.0
        for ex in (ex1, ex2):
            ellipse(c, ex, ey, 4.6 * big, 3.6 * big); c.set_source_rgb(1, 1, 1); c.fill_preserve()
            c.set_source_rgb(*p["line"]); c.set_line_width(1.3); c.stroke()
            ellipse(c, ex - 0.8, ey + 0.2, 2.7, 3.0); c.set_source_rgb(*p["eye"]); c.fill()
            ellipse(c, ex - 0.8, ey + 0.2, 1.4, 1.6); c.set_source_rgb(0.08, 0.06, 0.06); c.fill()
            ellipse(c, ex - 1.8, ey - 0.9, 0.9, 0.9); c.set_source_rgb(1, 1, 1); c.fill()
            c.move_to(ex - 4.8, ey - 1.6); c.curve_to(ex - 2, ey - 4.4, ex + 2, ey - 4.4, ex + 4.8, ey - 1.6)
            c.set_source_rgb(*p["line"]); c.set_line_width(1.8); c.stroke()
    else:
        c.set_source_rgb(*p["line"]); c.set_line_width(2.2); c.set_line_cap(cairo.LINE_CAP_ROUND)
        for ex in (ex1, ex2):
            if eyes == "happy":
                c.move_to(ex - 4, ey + 1.5); c.curve_to(ex - 2, ey - 2.5, ex + 2, ey - 2.5, ex + 4, ey + 1.5)
            elif eyes == "x":
                c.move_to(ex - 3.5, ey - 2); c.line_to(ex + 3, ey + 0.5); c.line_to(ex - 3.5, ey + 3)
            else:
                c.move_to(ex - 4, ey); c.curve_to(ex - 2, ey + 3, ex + 2, ey + 3, ex + 4, ey)
            c.stroke()
    # kalın kaşlar
    c.set_line_cap(cairo.LINE_CAP_ROUND)
    for ex, d in ((ex1, -1), (ex2, 1)):
        c.move_to(ex - 6, ey - 8 + (1 if d < 0 else 0)); c.curve_to(ex - 2, ey - 10.5, ex + 3, ey - 10.5, ex + 6.5, ey - 8)
        c.set_source_rgb(*brow); c.set_line_width(3.6); c.stroke()
    # burun
    c.move_to(-3, 2); c.curve_to(-6, 8, -6, 10, -2, 10.5)
    c.set_source_rgba(*p["line"], 0.7); c.set_line_width(1.6); c.stroke()
    # hafif sakal gölgesi
    c.save()
    c.move_to(-17, 17); c.curve_to(-14, 26, 10, 26, 14, 17); c.curve_to(8, 22, -10, 22, -17, 17); c.close_path()
    c.set_source_rgba(*p.get("stubble", (0.6, 0.6, 0.6)), 0.14); c.fill()
    c.restore()
    # ağız
    my = 18
    c.set_source_rgb(*p["line"]); c.set_line_width(1.6)
    if mouth == "o":
        ellipse(c, -3, my + 1, 2.2, 2.6); c.set_source_rgb(0.45, 0.15, 0.15); c.fill()
    elif mouth == "open":
        c.move_to(-7, my - 1); c.curve_to(-6, my + 5, 1, my + 5, 2, my - 1); c.close_path()
        c.set_source_rgb(0.65, 0.25, 0.28); c.fill_preserve(); c.set_source_rgb(*p["line"]); c.stroke()
    elif mouth == "smile":
        c.move_to(-7, my - 0.5); c.curve_to(-4, my + 2.5, 0, my + 2.5, 2, my - 0.5); c.stroke()
    else:
        c.move_to(-6, my); c.line_to(1, my); c.stroke()
    # bıyık
    mc = p["mustache"]
    c.move_to(-3, 11)
    c.curve_to(-8, 10, -14, 11, -15, 15); c.curve_to(-16, 18, -15, 21, -13.5, 22)
    c.curve_to(-12, 18, -9, 15.5, -3, 15.5); c.curve_to(2, 15.5, 6, 17, 8, 21)
    c.curve_to(9.5, 18, 9, 13, 6, 11.5); c.curve_to(3, 10.5, 0, 10.5, -3, 11); c.close_path()
    shaded(c, p, mc, -3, 14, 12, 1.6)
    c.set_source_rgba(*mix(mc, (0, 0, 0), 0.25), 0.7); c.set_line_width(0.8)
    for x in (-10, -6, -2, 2, 5):
        c.move_to(x, 12.5); c.line_to(x + (0.6 if x > -3 else -0.6), 15.5); c.stroke()
    # saç: alnı açık, kabarık, yukarı taranmış beyaz-gri
    pts = [(-29, 6), (-31, -9), (-28, -21), (-19, -30), (-8, -35), (3, -37), (13, -34), (22, -28), (28, -17), (30, -4), (29, 6)]
    c.move_to(*pts[0])
    for i in range(len(pts) - 1):
        p0 = pts[max(i - 1, 0)]; p1 = pts[i]; p2 = pts[i + 1]; p3 = pts[min(i + 2, len(pts) - 1)]
        c1 = (p1[0] + (p2[0] - p0[0]) / 6, p1[1] + (p2[1] - p0[1]) / 6)
        c2 = (p2[0] - (p3[0] - p1[0]) / 6, p2[1] - (p3[1] - p1[1]) / 6)
        # hafif dalga: ara noktaları dışarı it
        c.curve_to(c1[0] * 1.04, c1[1] * 1.04 - 1, c2[0] * 1.04, c2[1] * 1.04 - 1, *p2)
    c.curve_to(27, -2, 25, -10, 20, -16)
    c.curve_to(13, -21, 4, -22, -5, -21); c.curve_to(-15, -20, -22, -15, -25, -8)
    c.curve_to(-26, -3, -27, 2, -29, 6); c.close_path()
    g = cairo.LinearGradient(-20, -38, 15, -5)
    g.add_color_stop_rgb(0, 1, 1, 1); g.add_color_stop_rgb(0.5, *hair); g.add_color_stop_rgb(1, *mix(hair, (0.35, 0.35, 0.4), 0.4))
    c.set_source(g); c.fill_preserve(); c.set_source_rgb(*p["line"]); c.set_line_width(2.4); c.stroke()
    c.set_source_rgba(*mix(hair, (0.25, 0.25, 0.3), 0.5), 0.75); c.set_line_width(1.1)
    for x0 in (-20, -11, -2, 7, 16):
        c.move_to(x0, -19); c.curve_to(x0 - 1, -26, x0 + 2, -32, x0 + 6, -35); c.stroke()
    # kabarık uç tutamları
    c.set_line_cap(cairo.LINE_CAP_ROUND)
    for (x, y, dx, dy) in ((-4, -36, -3, -5), (5, -37, 3, -5)):
        c.move_to(x, y); c.curve_to(x + dx * 0.3, y + dy * 0.6, x + dx, y + dy * 0.8, x + dx * 1.2, y + dy)
        c.set_source_rgb(*p["line"]); c.set_line_width(3.2); c.stroke_preserve() if False else c.stroke()
        c.move_to(x, y); c.curve_to(x + dx * 0.3, y + dy * 0.6, x + dx, y + dy * 0.8, x + dx * 1.2, y + dy)
        c.set_source_rgb(0.97, 0.97, 0.98); c.set_line_width(1.6); c.stroke()


def collar(c, p, hx, hy, tilt=0.0):
    if p.get("kind") == "human" and not p.get("scarf"):
        return
    if p.get("scarf"):
        c.save(); c.translate(hx, hy); c.rotate(tilt)
        c.move_to(-19, 19); c.curve_to(-8, 29, 8, 29, 19, 19); c.line_to(19, 25); c.curve_to(8, 34, -8, 34, -19, 25); c.close_path()
        shaded(c, p, p["scarf"], 0, 24, 18, 2.2)
        c.move_to(8, 27); c.line_to(14, 44); c.line_to(20, 42); c.line_to(15, 26); c.close_path(); shaded(c, p, p["scarf"], 14, 34, 9, 2.2)
        c.restore(); return
    if p.get("outfit") and not p.get("collar"):
        return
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
    if p.get("cape"):
        c.move_to(hx - 14, hy + 20); c.curve_to(hx - 22, hy + 40, bx - 30, by + 18, bx - 26, by + 26)
        c.curve_to(bx - 8, by + 30, bx + 14, by + 30, bx + 30, by + 24)
        c.curve_to(bx + 28, by + 10, hx + 22, hy + 36, hx + 14, hy + 20); c.close_path()
        shaded(c, p, p["cape"], bx, by, 30)
    arm(c, p, *armB, 7.5)
    leg(c, p, *legB, 9)
    tail(c, p, tailpts)
    body(c, p, bx, by, brx, bry)
    leg(c, p, *legF, 9)
    head(c, p, hx, hy, eyes, mouth, tilt)
    collar(c, p, hx, hy, tilt)
    arm(c, p, *armF, 7.5)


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
            arm(c, p, (40, 76), ba, 7.5)
            leg(c, p, (48, 102), lb, 9)
            tail(c, p, ((58, 98), (78, 108), (86, 96), (84, 84)))
            body(c, p, 46, 90, 16, 16)
            leg(c, p, (40, 102), lf, 9)
            head(c, p, 44, 56, "open", "flat", 0.05)
            collar(c, p, 44, 56, 0.05)
            arm(c, p, (34, 82), fa, 7.5)
        return f

    def ceiling(phase):
        a = {0: (48, 4), 1: (44, 8), 2: (52, 4)}[phase]
        b = {0: (80, 4), 1: (76, 4), 2: (84, 8)}[phase]
        def f(c, p):
            arm(c, p, (54, 46), a, 7.5)
            arm(c, p, (74, 46), b, 7.5)
            leg(c, p, (70, 98), (72 - phase * 2, 116), 9)
            tail(c, p, ((76, 94), (92, 104), (98, 96), (96, 86)))
            body(c, p, 64, 88, 17, 16)
            leg(c, p, (58, 98), (56 + phase * 2, 116), 9)
            head(c, p, 64, 52, "open", "smile")
            collar(c, p, 64, 52)
        return f

    def lying(creep):
        def f(c, p):
            tail(c, p, ((88, 110), (108, 108), (114, 92), (110, 84)))
            leg(c, p, (84, 112), (106, 120), 9)
            ellipse(c, 74, 110, 26, 12)
            shaded(c, p, p["outfit"][1] if p.get("outfit") else p["fur"], 74, 110, 26)
            leg(c, p, (78, 114), (100, 122), 9)
            arm(c, p, (56, 112), (22 if creep else 30, 120 if creep else 122), 7.5)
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
    if n in (1, 2, 3, 11, 18, 19, 20, 21):
        ellipse(c, 66, 124, 24, 3.5); c.set_source_rgba(0.2, 0.1, 0.25, 0.13); c.fill()
    pose(n)(c, PALETS[name])
    surf.write_to_png(path)


if __name__ == "__main__":
    if len(sys.argv) > 2 and sys.argv[2] == "hepsi":
        eyes = dict(pamuk=(0.25, 0.55, 0.95), tarcin=(0.30, 0.65, 0.30), duman=(0.95, 0.75, 0.15), karabas=(0.40, 0.25, 0.12),
                    ponpon=(0.85, 0.35, 0.55), boncuk=(0.35, 0.22, 0.10), pofuduk=(0.30, 0.30, 0.35), kizil=(0.85, 0.55, 0.10))
        k = kostumler()
        k2 = {key: v for key, (_, v) in kostumler2().items()}
        for n in list(PALETS):
            PALETS[n] = dict(PALETS[n], bigeyes=True, eye=eyes.get(n, (0.35, 0.25, 0.15)))
        for n in ("fare", "aslan", "koala", "kaplan"):
            del PALETS[n]
        PALETS.update(k)
        PALETS.update(k2)
    elif len(sys.argv) > 2 and sys.argv[2] == "taskin":
        PALETS.clear(); PALETS["taskin"] = taskin()
    elif len(sys.argv) > 2 and sys.argv[2] == "kostum":
        PALETS.update(kostumler())
        for k in [k for k in list(PALETS) if k not in kostumler()]:
            del PALETS[k]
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
