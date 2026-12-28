"""Minimaler xlsx-Leser (nur Standardbibliothek)."""
import re
import zipfile
import xml.etree.ElementTree as ET

NS = {'m': 'http://schemas.openxmlformats.org/spreadsheetml/2006/main'}


def spalte(ref):
    buchstaben = re.match(r'[A-Z]+', ref).group(0)
    n = 0
    for c in buchstaben:
        n = n * 26 + ord(c) - 64
    return n - 1


def lese(pfad, blatt=1, max_zeilen=None):
    z = zipfile.ZipFile(pfad)
    strings = []
    if 'xl/sharedStrings.xml' in z.namelist():
        for si in ET.fromstring(z.read('xl/sharedStrings.xml')).findall('m:si', NS):
            strings.append(''.join(t.text or '' for t in si.iter('{%s}t' % NS['m'])))
    zeilen = []
    with z.open(f'xl/worksheets/sheet{blatt}.xml') as f:
        for _, el in ET.iterparse(f):
            if el.tag != '{%s}row' % NS['m']:
                continue
            zeile = {}
            for c in el.findall('m:c', NS):
                v = c.find('m:v', NS)
                if v is None:
                    is_ = c.find('m:is', NS)
                    wert = ''.join(t.text or '' for t in is_.iter('{%s}t' % NS['m'])) if is_ is not None else None
                elif c.get('t') == 's':
                    wert = strings[int(v.text)]
                else:
                    wert = v.text
                zeile[spalte(c.get('r'))] = wert
            zeilen.append(zeile)
            el.clear()
            if max_zeilen and len(zeilen) >= max_zeilen:
                break
    return zeilen


def blaetter(pfad):
    z = zipfile.ZipFile(pfad)
    wb = ET.fromstring(z.read('xl/workbook.xml'))
    return [s.get('name') for s in wb.find('m:sheets', NS)]
