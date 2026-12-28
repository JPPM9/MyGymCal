"""Erzeugt app/src/main/assets/lebensmittel_ch.json aus der Schweizer Nährwertdatenbank.

Quelle: Bundesamt für Lebensmittelsicherheit und Veterinärwesen BLV: Schweizer Nährwertdatenbank, Version 7.1,
        https://naehrwertdaten.ch/de/downloads/ (Datei Schweizer_Nahrwertdatenbank.xlsx)
Nutzung: laut Downloadseite kostenlos; die Daten dürfen unter Angabe eines Quellenvermerks auch kommerziell
         (ausdrücklich genannt: Ernährungstagebuch-App) und wissenschaftlich verwendet werden.

Übernommen werden Name, Energie, Protein, Fett, verfügbare Kohlenhydrate, Ballaststoffe und Zucker je 100 g
(Blätter „Generische Lebensmittel“ und „Markenprodukte“). Einträge ohne vollständige Hauptnährwerte fehlen.
Einträge, die es unter gleichem Namen schon im BLS gibt, werden ausgelassen — der BLS hat Vorrang.

Aufruf:  python build_schweiz.py <Schweizer_Nahrwertdatenbank.xlsx> <lebensmittel.json (BLS)> <lebensmittel_ch.json>
"""
import json
import os
import re
import sys
import unicodedata

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import xlsx_leser  # noqa: E402

# Spalten laut Kopfzeile (Index → Bedeutung); beim Lesen gegen die Überschriften geprüft.
SPALTEN = {
    'id': ('ID', 0),
    'name': ('Name', 3),
    'kategorie': ('Kategorie', 5),
    'kcal': ('Energie, Kilokalorien (kcal)', 11),
    'fett': ('Fett, total (g)', 14),
    'kh': ('Kohlenhydrate, verfügbar (g)', 41),
    'zucker': ('Zucker (g)', 44),
    'ballast': ('Nahrungsfasern (g)', 50),
    'protein': ('Protein (g)', 53),
}
PFLICHT = ('kcal', 'protein', 'fett', 'kh')
FLUESSIG_KATEGORIEN = ('Alkoholfreie Getränke', 'Alkoholhaltige Getränke')


def normalisiere(name):
    """Für den Namensvergleich: ohne Satzzeichen, Umlaute und Groß-/Kleinschreibung."""
    n = name.lower().replace('ä', 'ae').replace('ö', 'oe').replace('ü', 'ue').replace('ß', 'ss')
    n = unicodedata.normalize('NFD', n)
    n = ''.join(c for c in n if not unicodedata.combining(c))
    return re.sub(r'[^a-z0-9]+', ' ', n).strip()


def zahl(wert):
    if wert is None:
        return None
    try:
        return float(str(wert).replace(',', '.'))
    except ValueError:
        return None  # 'k.A.', '-', '<0.1' …


def lese_blatt(quelle, blatt):
    zeilen = xlsx_leser.lese(quelle, blatt)
    kopf = next(z for z in zeilen if z.get(0) == 'ID')
    for schluessel, (titel, index) in SPALTEN.items():
        if kopf.get(index) != titel:
            raise SystemExit(f'Blatt {blatt}: Spalte {index} heißt {kopf.get(index)!r}, erwartet {titel!r} ({schluessel})')
    return [z for z in zeilen if z is not kopf and z.get(3)]


def main(quelle, bls_pfad, ziel):
    with open(bls_pfad, encoding='utf-8') as f:
        bls_namen = {normalisiere(e['name']) for e in json.load(f)}
    ergebnis, doppelt, unvollstaendig = [], 0, 0
    gesehen = set()
    for blatt in (1, 2):
        for zeile in lese_blatt(quelle, blatt):
            name = zeile[3].strip()
            werte = {k: zahl(zeile.get(i)) for k, (_, i) in SPALTEN.items() if k not in ('id', 'name', 'kategorie')}
            if any(werte[k] is None for k in PFLICHT):
                unvollstaendig += 1
                continue
            n = normalisiere(name)
            if n in bls_namen or n in gesehen:
                doppelt += 1
                continue
            gesehen.add(n)
            eintrag = {'id': f'CH:{zeile[0]}', 'name': name, 'quelle': 'SCHWEIZ'}
            for k, w in werte.items():
                if w is not None:
                    eintrag[k] = round(w, 2)
            if (zeile.get(5) or '').startswith(FLUESSIG_KATEGORIEN):
                eintrag['fluessig'] = True
            ergebnis.append(eintrag)
    ergebnis.sort(key=lambda e: e['name'].lower())
    with open(ziel, 'w', encoding='utf-8') as f:
        json.dump(ergebnis, f, ensure_ascii=False, separators=(',', ':'))
    print(f'{len(ergebnis)} Einträge geschrieben ({doppelt} wie im BLS/doppelt ausgelassen, {unvollstaendig} unvollständig)')


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2], sys.argv[3])
