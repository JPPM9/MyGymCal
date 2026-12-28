"""Alle Gerichte (Teile 1 bis 4) als (Name, Portionen, Zutaten).

Kuchen, Quiches und Gebäck sind in den Teilen als ganze Menge notiert und werden hier auf ein Stück bzw. eine übliche
Portion verkleinert (SKALA: Namensteil -> Faktor, der erste Treffer gilt).
"""
from rezepte_1 import REZEPTE_1
from rezepte_2 import REZEPTE_2
from rezepte_3 import REZEPTE_3
from rezepte_4 import REZEPTE_4

SKALA = [
    ("Brownies", 0.35), ("Haferkekse", 0.4), ("Zwiebelkuchen", 0.55), ("Quiche", 0.5), ("kuchen", 0.55),
    ("Apfelstrudel", 0.8), ("Waffeln", 0.7), ("Tiramisu", 0.7), ("Windbeutel", 0.7), ("Mousse", 0.6),
    ("Dampfnudeln", 0.8), ("Bananenbrot", 0.6),
]


def _skaliert(name: str, zutaten: str) -> str:
    faktor = next((f for teil, f in SKALA if teil.lower() in name.lower()), 1.0)
    if faktor == 1.0:
        return zutaten
    return "; ".join(f"{z.split()[0]} {float(z.split()[1]) * faktor:.1f}" for z in zutaten.split(";"))


REZEPTE = [(name, 1, _skaliert(name, zutaten)) for name, zutaten in REZEPTE_1 + REZEPTE_2 + REZEPTE_3 + REZEPTE_4]
