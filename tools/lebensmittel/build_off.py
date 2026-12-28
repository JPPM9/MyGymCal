"""Erzeugt app/src/main/assets/lebensmittel_off.json — einen Auszug aus Open Food Facts.

Quelle: Open Food Facts (https://world.openfoodfacts.org), Datendump
        https://static.openfoodfacts.org/data/en.openfoodfacts.org.products.csv.gz (CSV, Tab-getrennt, ~1,2 GB).
Lizenz: Open Database License (ODbL) 1.0; die einzelnen Inhalte stehen unter der Database Contents License.
        Pflichten: Quellenangabe und Weitergabe des Auszugs unter derselben Lizenz (Share-Alike). Dieser Auszug ist
        eine abgeleitete Datenbank und steht deshalb selbst unter der ODbL — Lizenztext und diese Beschreibung
        liegen dem Projekt bei (licenses/odbl-1.0.txt und licenses/open-food-facts-HINWEIS.txt).

Auswahl: Produkte, die in Deutschland verkauft werden, mit vollständigen und stimmigen Nährwerten (Energie, Protein,
Fett, Kohlenhydrate je 100 g/ml), sortiert nach Beliebtheit (Anzahl eindeutiger Scans), die ersten N. Gleiche Namen
bei gleicher Marke zählen einmal. Übernommen werden nur Name (mit Marke), Barcode als ID, Nährwerte, Portionsgröße
und die Kennzeichnung flüssiger Produkte — keine Bilder, keine Zutatenlisten.

Aufruf:  python build_off.py <en.openfoodfacts.org.products.csv.gz> <lebensmittel_off.json> [anzahl=10000]
"""
import gzip
import json
import re
import sys
import unicodedata

SPALTEN = {
    'code': 'code',
    'name': 'product_name',
    'menge': 'quantity',
    'marke': 'brands_en',
    'laender': 'countries_tags',
    'portion_text': 'serving_size',
    'portion': 'serving_quantity',
    'scans': 'unique_scans_n',
    'kcal': 'energy-kcal_100g',
    'fett': 'fat_100g',
    'kh': 'carbohydrates_100g',
    'zucker': 'sugars_100g',
    'ballast': 'fiber_100g',
    'protein': 'proteins_100g',
}
FLUESSIG = re.compile(r'(?<![a-z])(\d+([.,]\d+)?)\s*(ml|cl|dl|l)\b', re.I)


def zahl(text):
    try:
        return float(text.replace(',', '.'))
    except ValueError:
        return None


def normalisiere(text):
    n = unicodedata.normalize('NFD', text.lower())
    n = ''.join(c for c in n if not unicodedata.combining(c))
    return re.sub(r'[^a-z0-9]+', ' ', n).strip()


def stimmig(kcal, protein, fett, kh):
    """Energie und Hauptnährstoffe müssen zusammenpassen (Alkohol/Ballaststoffe erlauben etwas Abweichung)."""
    if not (0 <= kcal <= 900 and 0 <= protein <= 100 and 0 <= fett <= 100 and 0 <= kh <= 100):
        return False
    if protein + fett + kh > 105:
        return False
    errechnet = 4 * protein + 4 * kh + 9 * fett
    return abs(kcal - errechnet) <= max(40, 0.4 * kcal)


def main(quelle, ziel, anzahl):
    kandidaten = []
    gelesen = 0
    with gzip.open(quelle, 'rt', encoding='utf-8', errors='replace', newline='') as f:
        kopf = f.readline().rstrip('\n').split('\t')
        index = {k: kopf.index(v) for k, v in SPALTEN.items()}
        grenze = max(index.values())
        for zeile in f:
            gelesen += 1
            if 'en:germany' not in zeile:
                continue
            teile = zeile.rstrip('\n').split('\t')
            if len(teile) <= grenze or 'en:germany' not in teile[index['laender']].split(','):
                continue
            name = teile[index['name']].strip()
            code = teile[index['code']].strip()
            if not (2 <= len(name) <= 90) or not code.isdigit():
                continue
            kcal, protein, fett, kh = (zahl(teile[index[k]]) for k in ('kcal', 'protein', 'fett', 'kh'))
            if None in (kcal, protein, fett, kh) or not stimmig(kcal, protein, fett, kh):
                continue
            scans = zahl(teile[index['scans']]) or 0
            if scans <= 0:
                continue
            marke = teile[index['marke']].split(',')[0].strip()
            anzeige = name if (not marke or marke.lower() in name.lower()) else f'{name} ({marke})'
            eintrag = {'id': f'OFF:{code}', 'name': anzeige, 'quelle': 'OPEN_FOOD_FACTS',
                       'kcal': round(kcal, 1), 'protein': round(protein, 1), 'fett': round(fett, 1), 'kh': round(kh, 1)}
            for k in ('ballast', 'zucker'):
                w = zahl(teile[index[k]])
                if w is not None and 0 <= w <= 100:
                    eintrag[k] = round(w, 1)
            portion = zahl(teile[index['portion']])
            if portion is not None and 5 <= portion <= 1000:
                eintrag['portionName'] = 'Portion'
                eintrag['portionGramm'] = round(portion, 1)
            if FLUESSIG.search(teile[index['menge']]) or FLUESSIG.search(teile[index['portion_text']]):
                eintrag['fluessig'] = True
            kandidaten.append((scans, normalisiere(anzeige), eintrag))
    kandidaten.sort(key=lambda k: -k[0])
    gesehen, ergebnis = set(), []
    for _, norm, eintrag in kandidaten:
        if norm in gesehen:
            continue
        gesehen.add(norm)
        ergebnis.append(eintrag)
        if len(ergebnis) >= anzahl:
            break
    ergebnis.sort(key=lambda e: e['name'].lower())
    with open(ziel, 'w', encoding='utf-8') as f:
        json.dump(ergebnis, f, ensure_ascii=False, separators=(',', ':'))
    print(f'{gelesen} Zeilen gelesen, {len(kandidaten)} brauchbare deutsche Produkte, {len(ergebnis)} geschrieben')


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2], int(sys.argv[3]) if len(sys.argv) > 3 else 10000)
