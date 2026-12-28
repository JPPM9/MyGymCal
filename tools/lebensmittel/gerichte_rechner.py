"""Rechnet Gerichte aus Zutaten und schreibt app/src/main/assets/lebensmittel_gerichte.json.

Aufruf (vom Projektordner): python tools/lebensmittel/gerichte_rechner.py [--zutaten]   (--zutaten zeigt nur die Zuordnung)

Je Gericht: Zutaten mit Gramm (Rohgewicht, Beilagen gekocht), Anzahl Portionen. Nährwerte je 100 g und Portionsgröße
ergeben sich aus der Summe; Kochverluste an Wasser werden nicht abgebildet — die kcal je Portion stimmen trotzdem,
weil die Portion immer einen gleichen Anteil des ganzen Rezepts meint.
"""
import io
import json
import sys
from pathlib import Path

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
sys.path.insert(0, str(Path(__file__).parent))
from gerichte_zutaten import ZUTATEN  # noqa: E402

WURZEL = Path(__file__).resolve().parents[2]
BLS = json.loads((WURZEL / "app/src/main/assets/lebensmittel.json").read_text(encoding="utf-8"))


def finde(spez: str):
    if spez.startswith("#"):
        return next((e for e in BLS if e["id"] == spez[1:]), None)
    if spez.startswith("="):
        return next((e for e in BLS if e["name"].lower() == spez[1:].lower()), None)
    ja = [w for w in spez.lower().split("+") if not w.startswith("-")]
    nein = [w[1:] for w in spez.lower().split("+") if w.startswith("-")]
    treffer = [e for e in BLS if all(w in e["name"].lower() for w in ja) and not any(w in e["name"].lower() for w in nein)]
    return min(treffer, key=lambda e: len(e["name"])) if treffer else None


def zutaten_aufloesen():
    aufgeloest, fehlt = {}, []
    for kurz, spez in ZUTATEN.items():
        e = finde(spez)
        if e is None:
            fehlt.append((kurz, spez))
        else:
            aufgeloest[kurz] = e
    return aufgeloest, fehlt


def rechne(name, zutaten, portionen, aufgeloest, einheit="Portion", fluessig=False):
    summe = dict(kcal=0.0, protein=0.0, fett=0.0, kh=0.0, ballast=0.0, zucker=0.0)
    gramm = 0.0
    for kurz, g in zutaten:
        e = aufgeloest[kurz]
        gramm += g
        for k in summe:
            summe[k] += (e.get(k) or 0.0) * g / 100.0
    je100 = {k: round(v / gramm * 100.0, 1) for k, v in summe.items()}
    return {
        "id": "GER:" + name.lower().replace(" ", "-"),
        "name": name,
        "quelle": "GERICHT",
        **je100,
        "portionName": einheit,
        "portionGramm": round(gramm / portionen, 0),
        **({"fluessig": True} if fluessig else {}),
    }


def main():
    aufgeloest, fehlt = zutaten_aufloesen()
    if "--zutaten" in sys.argv or fehlt:
        for kurz, e in aufgeloest.items():
            print(f"{kurz:20} -> {e['name']} | {e['kcal']:.0f} kcal P{e['protein']} F{e['fett']} KH{e['kh']}")
        for kurz, spez in fehlt:
            print(f"FEHLT {kurz}: {spez}")
        if "--zutaten" in sys.argv or fehlt:
            return
    from gerichte_rezepte import REZEPTE  # noqa: E402

    ergebnis, namen = [], set()
    for r in REZEPTE:
        name, portionen, zeilen = r[0], r[1], r[2]
        if name in namen:
            raise SystemExit(f"Doppelter Name: {name}")
        namen.add(name)
        zut = []
        for teil in zeilen.split(";"):
            kurz, g = teil.split()
            if kurz not in aufgeloest:
                raise SystemExit(f"Unbekannte Zutat '{kurz}' in {name}")
            zut.append((kurz, float(g)))
        ergebnis.append(rechne(name, zut, portionen, aufgeloest))
    ergebnis.sort(key=lambda e: e["name"].lower())
    ziel = WURZEL / "app/src/main/assets/lebensmittel_gerichte.json"
    ziel.write_text(json.dumps(ergebnis, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print(len(ergebnis), "Gerichte ->", ziel)


if __name__ == "__main__":
    main()
