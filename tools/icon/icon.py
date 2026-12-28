"""Erzeugt das App-Symbol (Hantel im Leuchtring) aus quelle.jpg.

quelle.jpg wurde mit Googles Bildgenerator (Gemini) erstellt. Aufruf aus dem Projektordner:
python tools/icon/icon.py
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

HIER = Path(__file__).parent
RES = HIER.parents[1] / "app/src/main/res"
GRUND = (26, 21, 18)  # Randfarbe des Bildes, auch in drawable/ic_launcher_background.xml
EBENE = 432  # 108 dp bei xxxhdpi
BILD = 336  # 84 dp: der Ring wird damit 54 dp groß und bleibt in der sicheren Zone (66 dp)
SICHTBAR = 288  # 72 dp, der Ausschnitt, den ein Startbildschirm zeigt
DICHTEN = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}


def vordergrund():
    bild = Image.open(HIER / "quelle.jpg").convert("RGB").resize((BILD, BILD), Image.LANCZOS)
    weich = Image.new("L", (BILD, BILD), 0)
    ImageDraw.Draw(weich).rectangle([16, 16, BILD - 17, BILD - 17], fill=255)
    ebene = Image.new("RGB", (EBENE, EBENE), GRUND)
    ebene.paste(bild, ((EBENE - BILD) // 2,) * 2, weich.filter(ImageFilter.GaussianBlur(8)))
    return ebene.convert("RGBA")


def einfarbig():
    """Ring und Hantel als Fläche für einfarbige Startbildschirme, Maße wie in quelle.jpg (1024 px)."""
    f = 4  # groß zeichnen, verkleinert werden die Kanten glatt
    m = Image.new("L", (1024 * f, 1024 * f), 0)
    d = ImageDraw.Draw(m)

    def kasten(x0, y0, x1, y1, r):
        d.rounded_rectangle([x0 * f, y0 * f, x1 * f, y1 * f], r * f, fill=255)

    d.arc([182 * f, 182 * f, 842 * f, 842 * f], 0, 270, fill=255, width=52 * f)
    for x, y in ((816, 512), (512, 208)):  # runde Ringenden
        kasten(x - 26, y - 26, x + 26, y + 26, 26)
    kasten(440, 488, 584, 536, 4)  # Griff
    for x0, y0, x1, y1, r in ((286, 486, 306, 538, 8), (318, 428, 362, 596, 18), (374, 398, 440, 626, 24)):
        kasten(x0, y0, x1, y1, r)
        kasten(1024 - x1, y0, 1024 - x0, y1, r)

    bild = m.resize((BILD, BILD), Image.LANCZOS)
    alpha = Image.new("L", (EBENE, EBENE), 0)
    alpha.paste(bild, ((EBENE - BILD) // 2,) * 2)
    weiss = Image.new("RGBA", (EBENE, EBENE), (255, 255, 255, 0))
    weiss.putalpha(alpha)
    return weiss


def maskiert(bild, radius):
    """Altes quadratisches bzw. rundes Symbol (radius als Anteil der Kantenlänge)."""
    rand = (EBENE - SICHTBAR) // 2
    ausschnitt = bild.crop((rand, rand, EBENE - rand, EBENE - rand))
    g = SICHTBAR * 4
    m = Image.new("L", (g, g), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, g - 1, g - 1], radius * g, fill=255)
    ausschnitt.putalpha(m.resize((SICHTBAR, SICHTBAR), Image.LANCZOS))
    return ausschnitt


def main():
    vorn, mono = vordergrund(), einfarbig()
    teile = {
        "ic_launcher_foreground": (vorn, 108),
        "ic_launcher_monochrome": (mono, 108),
        "ic_launcher": (maskiert(vorn, 0.22), 48),
        "ic_launcher_round": (maskiert(vorn, 0.5), 48),
    }
    for dichte, faktor in DICHTEN.items():
        for name, (bild, dp) in teile.items():
            px = round(dp * faktor)
            bild.resize((px, px), Image.LANCZOS).save(RES / f"mipmap-{dichte}/{name}.png", optimize=True)


if __name__ == "__main__":
    main()
