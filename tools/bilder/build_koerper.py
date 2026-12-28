"""Erzeugt app/src/main/assets/koerper.txt (Umrisse für die Körperkarte).

Quelle: https://github.com/melihcolpan/MuscleMap (MIT, Stand d53ddf4), männliche Vorder- und Rückansicht.
Je Zeile: Ansicht (v = vorne, h = hinten) | Muskelgruppe der App oder "-" | SVG-Pfad.
Fläche je Ansicht 727 × 1280; vorne ab (0, 95), hinten ab (718, 95).

Aufruf:  python build_koerper.py <Pfad zu MuscleMap/Sources/MuscleMap/Data>
"""
import re
import sys
from pathlib import Path

from pfad import ausschreiben

ZIEL = Path(__file__).resolve().parents[2] / "app/src/main/assets/koerper.txt"
# Nicht aufgeführte Formen (Teilflächen wie upperChest) liegen über den Hauptflächen und entfallen.
GRUPPEN = {
    "chest": "BRUST",
    "upperBack": "RUECKEN", "lowerBack": "RUECKEN",
    "deltoids": "SCHULTERN", "trapezius": "SCHULTERN", "neck": "SCHULTERN",
    "biceps": "ARME", "triceps": "ARME", "forearm": "ARME",
    "abs": "BAUCH", "obliques": "BAUCH",
    "quadriceps": "BEINE", "hamstring": "BEINE", "gluteal": "BEINE", "adductors": "BEINE",
    "calves": "BEINE", "tibialis": "BEINE",
    "head": "-", "hair": "-", "hands": "-", "feet": "-", "knees": "-", "ankles": "-",
}


def main(quelle: str) -> None:
    zeilen = []
    for ansicht, datei in (("v", "MaleFrontPaths.swift"), ("h", "MaleBackPaths.swift")):
        text = (Path(quelle) / datei).read_text(encoding="utf-8")
        for block in text.split("BodyPartPathData(")[1:]:
            form = re.search(r"slug: \.(\w+)", block).group(1)
            if form in GRUPPEN:
                zeilen += [f"{ansicht}|{GRUPPEN[form]}|{ausschreiben(p)}" for p in re.findall(r'"([^"]+)"', block)]
    assert {z.split("|")[1] for z in zeilen} == set(GRUPPEN.values()), "Eine Gruppe fehlt"
    ZIEL.write_text("\n".join(zeilen) + "\n", encoding="utf-8", newline="\n")
    print(f"{len(zeilen)} Flächen")


if __name__ == "__main__":
    main(sys.argv[1])
