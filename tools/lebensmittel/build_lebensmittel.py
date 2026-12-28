"""Erzeugt app/src/main/assets/lebensmittel.json aus dem Bundeslebensmittelschlüssel (BLS) 4.0.

Quelle: Max Rubner-Institut (2025): Bundeslebensmittelschlüssel (BLS), Version 4.0. Karlsruhe.
        https://www.blsdb.de/ — DOI 10.25826/Data20251217-134202-0
Nutzung: laut Dokumentation (Abschn. 9.3) kostenfrei und ohne Lizenzbarrieren, ausdrücklich auch für App-Entwicklung;
         bei Veröffentlichungen soll die Quelle angegeben werden (geschieht in „Quellen & Lizenzen“).

Übernommen werden nur Name und die Werte je 100 g für Energie, Protein, Fett, Kohlenhydrate (verfügbar),
Ballaststoffe und Zucker. Einträge ohne Energie, Protein, Fett oder Kohlenhydrate werden ausgelassen.

Zusätzlich (nicht aus dem BLS, sondern von Hand gepflegt, siehe PORTIONEN): übliche Portionsgrößen für gängige
Lebensmittel — Richtwerte für „1 Stück“, „1 Scheibe“ usw. — und die Kennzeichnung flüssiger Lebensmittel („ml“).

Aufruf:  python build_lebensmittel.py <BLS_4_0_Daten_2025_DE.xlsx> <lebensmittel.json>
"""
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import xlsx_leser  # noqa: E402

SPALTEN = {
    'kcal': 'ENERCC',
    'protein': 'PROT625',
    'fett': 'FAT',
    'kh': 'CHO',
    'ballast': 'FIBT',
    'zucker': 'SUGAR',
}
PFLICHT = ('kcal', 'protein', 'fett', 'kh')

# BLS-Name (exakt) -> (Bezeichnung, Gramm). Der BLS gibt Werte je 100 g essbarem Anteil an, die Gramm sind deshalb
# ohne Schale/Kerngehäuse gemeint. Ungefähre Alltagswerte — der Nutzer kann sie beim Eintragen überschreiben.
PORTIONEN = {
    # Eier und Brot
    'Hühnerei roh': ('Stück', 55),
    'Hühnerei gekocht': ('Stück', 55),
    'Hühnerei gebraten ohne Fett (Pfanne)': ('Stück', 55),
    'Vollkornbrot': ('Scheibe', 45),
    'Roggenmischbrot': ('Scheibe', 45),
    'Weizenmischbrot': ('Scheibe', 45),
    'Weizenbrot/Weißbrot': ('Scheibe', 30),
    'Weizentoastbrot/Buttertoastbrot': ('Scheibe', 25),
    'Weizenbrötchen': ('Stück', 50),
    'Roggenbrötchen': ('Stück', 50),
    'Croissant (Hefeblätterteig/Plunderteig)': ('Stück', 60),
    # Obst und Gemüse
    'Banane roh': ('Stück', 120),
    'Apfel roh': ('Stück', 150),
    'Birne roh': ('Stück', 150),
    'Orange roh': ('Stück', 130),
    'Mandarine roh': ('Stück', 60),
    'Kiwi roh': ('Stück', 70),
    'Avocado roh': ('Stück', 150),
    # Fette, Aufstriche, Süßes
    'Butter gesalzen': ('Portion', 10),
    'Butter mild gesäuert': ('Portion', 10),
    'Olivenöl': ('Esslöffel', 10),
    'Sonnenblumenöl': ('Esslöffel', 10),
    'Rapsöl/Rüböl': ('Esslöffel', 10),
    'Honig': ('Esslöffel', 20),
    'Zucker weiß (Raffinadezucker/Weißzucker)': ('Teelöffel', 5),
    'Konfitüre extra': ('Teelöffel', 10),
    'Erdnussbutter/Erdnusscreme': ('Esslöffel', 15),
    # Käse, Wurst, Milchprodukte
    'Gouda 48 % Fett i. Tr.': ('Scheibe', 30),
    'Gouda mind. 40 % Fett i. Tr.': ('Scheibe', 30),
    'Emmentaler mind. 45 % Fett i. Tr.': ('Scheibe', 30),
    'Salami': ('Scheibe', 15),
    'Joghurt aus entrahmter Milch, max. 0,5 % Fett': ('Becher', 150),
    'Joghurt fettarm, mind. 1,5 % bis max. 1,8 % Fett': ('Becher', 150),
    # Getreide und Beilagen
    'Hafer Flocken': ('Portion', 40),
    'Müsli Basismischung (ohne Trockenfrüchte) ungesüßt': ('Portion', 50),
    'Reis gekocht': ('Portion', 150),
    'Teigwaren eifrei, gekocht': ('Portion', 200),
    # Nüsse
    'Mandel süß': ('Handvoll', 30),
    'Walnuss': ('Handvoll', 30),
    'Haselnuss': ('Handvoll', 30),
    # Getränke (Gramm ≈ Milliliter)
    'Vollmilch frisch, 3,5 % Fett, pasteurisiert': ('Glas', 200),
    'Milch fettarm, frisch, 1,5 % Fett, pasteurisiert': ('Glas', 200),
    'Trinkwasser': ('Glas', 250),
    'Kaffee (Getränk)': ('Tasse', 150),
    'Colagetränk koffeinhaltig': ('Dose', 330),
}

# Öle und Milch stehen im BLS nicht bei den Getränken, werden aber in Milliliter abgemessen.
FLUESSIG_NAMEN = re.compile(r'^(Vollmilch|Milch|Buttermilch|Trinkmilch|Olivenöl|Sonnenblumenöl|Rapsöl)\b')


def ist_fluessig(code, name):
    return code[0] in 'NP' or bool(FLUESSIG_NAMEN.match(name))


def zahl(wert):
    if wert is None:
        return None
    try:
        return float(str(wert).replace(',', '.'))
    except ValueError:
        return None  # '-', 'x', 'n.b.' …


def main(quelle, ziel):
    zeilen = xlsx_leser.lese(quelle, 1)
    kopf = zeilen[0]
    index = {}
    for schluessel, code in SPALTEN.items():
        # Wertspalte heißt „<CODE> <Name> [<Einheit>/100g]“; die Herkunfts-/Referenzspalten enden anders.
        treffer = [i for i, name in kopf.items() if re.match(rf'^{code} .*\[.*/100g\]$', name or '')]
        if len(treffer) != 1:
            raise SystemExit(f'Spalte für {code} nicht eindeutig: {treffer}')
        index[schluessel] = treffer[0]

    ergebnis = []
    gefunden = set()
    for zeile in zeilen[1:]:
        code, name = zeile.get(0), (zeile.get(1) or '').strip()
        if not code or not name:
            continue
        werte = {k: zahl(zeile.get(i)) for k, i in index.items()}
        if any(werte[k] is None for k in PFLICHT):
            continue
        eintrag = {'id': code, 'name': name}
        for k, w in werte.items():
            if w is not None:
                eintrag[k] = round(w, 2)
        if name in PORTIONEN:
            eintrag['portionName'], eintrag['portionGramm'] = PORTIONEN[name]
            gefunden.add(name)
        if ist_fluessig(code, name):
            eintrag['fluessig'] = True
        ergebnis.append(eintrag)
    fehlend = sorted(set(PORTIONEN) - gefunden)
    if fehlend:
        raise SystemExit('Portionen ohne Treffer im BLS (Name prüfen): ' + '; '.join(fehlend))
    ergebnis.sort(key=lambda e: e['name'].lower())
    with open(ziel, 'w', encoding='utf-8') as f:
        json.dump(ergebnis, f, ensure_ascii=False, separators=(',', ':'))
    print(f'{len(ergebnis)} von {len(zeilen) - 1} Lebensmitteln geschrieben, {len(gefunden)} mit Portion')


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
