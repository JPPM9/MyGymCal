"""Legt die Übungszeichnungen in app/src/main/assets/uebungsbilder/ ab.

Quelle: assets/art aus https://github.com/InlitX/GymMane (Stand 782a996). Die Zeichnungen stehen unter
CC BY-SA 4.0 (Workout Guide von Bryl Lim, Everkinetic, Open Exercise Art) — Nennung in
app/src/main/assets/licenses/uebungsbilder-HINWEIS.txt.
Jede Datei enthält je Zeile den SVG-Pfad eines Einzelbilds (Fläche 512 × 512, Füllregel evenodd).

Aufruf (aus diesem Ordner):  python build_bilder.py <Pfad zu GymMane/assets/art>
"""
import json
import re
import sys
from pathlib import Path

from pfad import ausschreiben

HIER = Path(__file__).resolve().parent
APP = HIER.parent.parent / "app" / "src" / "main"
ZIEL = APP / "assets" / "uebungsbilder"


def teile(name: str) -> frozenset:
    worte = re.findall(r"[a-z0-9]+", name.lower())
    return frozenset(w[:-1] if len(w) > 3 and w.endswith("s") and not w.endswith("ss") else w for w in worte)


def main(quelle: str) -> None:
    zeichnungen = {p.stem: p for p in Path(quelle).glob("*.txt")}
    katalog = json.loads((APP / "assets" / "katalog.json").read_text(encoding="utf-8"))
    seed = (APP / "kotlin/com/trainingsapp/app/data/local/SeedData.kt").read_text(encoding="utf-8")
    bekannt = {e["id"] for e in katalog} | set(re.findall(r'ExerciseEntity\(name = "([^"]+)"', seed))

    nach_name = {teile(z): z for z in zeichnungen}
    zuordnung = {e["id"]: nach_name[teile(e["name"])] for e in katalog if teile(e["name"]) in nach_name}
    for zeile in (HIER / "zuordnung.txt").read_text(encoding="utf-8").splitlines():
        if not zeile.strip() or zeile.startswith("#"):
            continue
        schluessel, bild = (t.strip() for t in zeile.split("="))
        assert schluessel in bekannt, f"Unbekannte Übung: {schluessel}"
        if bild == "-":
            zuordnung.pop(schluessel, None)
            continue
        assert bild in zeichnungen, f"Unbekannte Zeichnung: {bild}"
        zuordnung[schluessel] = bild

    ZIEL.mkdir(parents=True, exist_ok=True)
    for alt in ZIEL.glob("*.txt"):
        alt.unlink()
    for bild in sorted(set(zuordnung.values())):
        bilder = [ausschreiben(z) for z in zeichnungen[bild].read_text(encoding="utf-8").splitlines() if z.strip()]
        (ZIEL / f"{bild}.txt").write_text("\n".join(bilder), encoding="utf-8", newline="\n")
    (ZIEL / "zuordnung.json").write_text(
        json.dumps(dict(sorted(zuordnung.items())), ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8", newline="\n",
    )
    print(f"{len(zuordnung)} Übungen mit Bild, {len(set(zuordnung.values()))} Zeichnungen")


if __name__ == "__main__":
    main(sys.argv[1])
