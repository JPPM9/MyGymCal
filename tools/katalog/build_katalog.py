"""Erzeugt app/src/main/assets/katalog.json aus der Übungsdatenbank free-exercise-db.

Quelle: https://github.com/yuhonas/free-exercise-db (Unlicense / gemeinfrei), Datei dist/exercises.json.
Übernommen wird nur Text (Name, Hauptmuskel, Gerät, Stufe, Anleitung) — keine Bilder.
Ausgelassen: Dehnübungen und Cardio (sie lassen sich nicht sinnvoll mit Gewicht × Wiederholungen loggen).

Aufruf:  python build_katalog.py <exercises.json> <katalog.json>
"""
import json
import sys

AUSGELASSEN = {"stretching", "cardio"}


def main(quelle: str, ziel: str) -> None:
    with open(quelle, encoding="utf-8") as f:
        roh = json.load(f)
    ergebnis = []
    for eintrag in roh:
        if eintrag.get("category") in AUSGELASSEN or not eintrag.get("primaryMuscles"):
            continue
        ergebnis.append({
            "id": eintrag["id"],
            "name": eintrag["name"].strip(),
            "muscle": eintrag["primaryMuscles"][0],
            "equipment": eintrag.get("equipment"),
            "level": eintrag.get("level"),
            "instructions": [s.strip() for s in eintrag.get("instructions", []) if s.strip()],
        })
    ergebnis.sort(key=lambda e: e["name"].lower())
    with open(ziel, "w", encoding="utf-8") as f:
        json.dump(ergebnis, f, ensure_ascii=False, separators=(",", ":"))
    print(f"{len(ergebnis)} Übungen von {len(roh)} geschrieben")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
