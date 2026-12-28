"""SVG-Pfade ausschreiben: jeder Befehl und jede Zahl getrennt.

Die verkürzte Schreibweise (vor allem bei Bogen: "01.94") liest Compose sonst falsch.
"""
import re

_BEFEHL = re.compile(r"[\s,]*([MmZzLlHhVvCcSsQqTtAa])")
_ZAHL = re.compile(r"[\s,]*([+-]?(?:\d*\.\d+|\d+\.?)(?:[eE][+-]?\d+)?)")
_FLAGGE = re.compile(r"[\s,]*([01])")


def ausschreiben(pfad: str) -> str:
    ergebnis, stelle, befehl, anzahl = [], 0, "", 0
    pfad = pfad.strip()
    while stelle < len(pfad):
        treffer = _BEFEHL.match(pfad, stelle)
        if treffer:
            befehl, anzahl = treffer.group(1), 0
        else:
            flagge = befehl in "Aa" and anzahl % 7 in (3, 4)
            treffer = (_FLAGGE if flagge else _ZAHL).match(pfad, stelle)
            assert treffer and befehl, f"Unlesbar ab Zeichen {stelle}: {pfad[stelle:stelle + 30]!r}"
            anzahl += 1
        ergebnis.append(treffer.group(1))
        stelle = treffer.end()
    return " ".join(ergebnis)


assert ausschreiben("M1-2.5.5a1.2 1.2-42 01.9.1z") == "M 1 -2.5 .5 a 1.2 1.2 -42 0 1 .9 .1 z"
