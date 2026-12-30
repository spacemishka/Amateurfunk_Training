# -*- coding: utf-8 -*-
"""
Fragengrafiken neu rendern — randgenau ueber eine Rasteranalyse des Bandes.

Warum Raster statt PDF-Geometrie: `page.get_drawings()` liefert nicht alle Grafikelemente
(EB309: die linkeste Dipol-Haelfte der Yagi fehlt in der Liste). Deshalb wird das ganze Band
zwischen Fragetext und Antwort A gerendert, die Tinten-Bounding-Box aus den Pixeln bestimmt
und erst daraus der endgueltige Clip gesetzt.

Band (PDF-Punkte):
  oben  = Unterkante der letzten Fragetextzeile (Folgezeilen sind um die ID-Breite eingerueckt)
  unten = Oberkante der Antwortzeile "A ..." minus 1.5
  quer  = Spaltengrenzen gegen die NACHBARSPALTE bzw. den Seitenrand

Fragen, deren Antworten selbst Grafiken sind (Antwortzeile besteht nur aus "A"), werden
uebersprungen — dort umfasst die Grafik absichtlich die Antwortfelder.

Aufruf:
    python scripts/refit_question_images.py                        # Bericht (dry run)
    python scripts/refit_question_images.py --apply                # PNGs neu rendern
    python scripts/refit_question_images.py --apply --only NC403,NB505
"""
import json
import re
import sys

import fitz
import numpy as np

ROOT = 'F:/Android/AmateurfunkTraining'
PDF = f'{ROOT}/Documentation/Pruefungsfragen.pdf'
QUESTIONS = f'{ROOT}/app/src/main/assets/questions_klasse_e.json'
IMG_DIR = f'{ROOT}/app/src/main/assets/question_images'

APPLY = '--apply' in sys.argv
PAD = 7               # Weissrand in PDF-Punkten (bei 200 dpi ~ 19 px)
DPI = 200
SCAN_DPI = 120        # Aufloesung der Rasteranalyse
COL_SPLIT = 300       # x-Trennlinie der beiden Spalten
WHITE = 250           # Grauwert >= 250 gilt als weiss

# Fragen, deren ANTWORTEN Grafiken sind (2x2-Raster bzw. 1x4 senkrecht) -> nicht anfassen.
SKIP = {
    'EC110', 'EC111', 'EC605', 'EC612', 'EC613', 'EC614', 'EC615',
    'ED210', 'ED213', 'ED304', 'EG214', 'EJ117', 'EJ206',
    'EF307', 'EE101', 'EE406', 'EE407', 'EF216', 'EI102', 'EJ207', 'EJ208',
    'EC201', 'EC301', 'EC509', 'EC510', 'EC511', 'EC512', 'EC520',
}
# Gemeinsame Diagramme (mehrere Fragen zeigen auf dasselbe PNG) -> nicht ueberschreiben.
SHARED = {'diagramm_kabeldaempfung'}

ONLY = None
if '--only' in sys.argv:
    ONLY = set(sys.argv[sys.argv.index('--only') + 1].split(','))

qpat = re.compile(r'^[VBNE][A-Z]\d{3}$')


def page_lines(page):
    """Liste (bbox, text) aller Textzeilen der Seite."""
    out = []
    for b in page.get_text('dict')['blocks']:
        for line in b.get('lines', []):
            txt = ''.join(s['text'] for s in line['spans']).strip()
            if txt:
                out.append((fitz.Rect(line['bbox']), txt))
    return out


def column_bounds(page, left):
    """Spaltengrenzen — gegen die Nachbarspalte und den Seitenrand, nicht gegen die eigene
    Textbreite (Grafiken duerfen ueber den Text hinausragen: NG203 bis x=524, NF403 bis 522)."""
    words = page.get_text('words')
    left_words = [w for w in words if w[0] < COL_SPLIT]
    right_words = [w for w in words if w[0] >= COL_SPLIT]
    if left:
        x0 = max(28.0, min([w[0] for w in left_words], default=45) - PAD)
        x1 = (min(w[0] for w in right_words) - 3) if right_words else page.rect.x1 - 20
        return x0, x1
    x0 = (max(w[2] for w in left_words) + 3) if left_words else COL_SPLIT
    return x0, page.rect.x1 - 18


def question_text_bottom(lines, q_bbox, left, limit_y):
    """Unterkante des Fragetexts.

    Mehrzeilige Fragen: Folgezeilen sind um die Breite der Frage-ID eingerueckt (NC403:
    x0 102.8 statt 70.9, EB309: 344 statt 311.8). Beschriftungen mitten in der Spalte liegen
    deutlich weiter rechts (NB505 „0,3 A" bei x=427) und gehoeren zur Grafik.
    """
    cand = [(bb, t) for bb, t in lines
            if (bb.x0 < COL_SPLIT) == left and bb.y0 >= q_bbox.y0 - 1 and bb.y1 <= limit_y]
    # Fragezeilen: eingerueckt wie die ID-Zeile, normale Zeilenhoehe (keine gedrehte
    # Beschriftung wie „Leistung" bei NE208) und entweder breit oder mit Satzzeichen endend
    # (schliesst kurze Zahlenlabels wie „0,3" aus).
    def ist_fragezeile(bb, t):
        if bb.x0 > q_bbox.x0 + 35 or bb.height > 16:
            return False
        return bb.width >= 40 or t.rstrip().endswith(('?', '.', ':', '!'))

    bottoms = [bb.y1 for bb, t in cand if ist_fragezeile(bb, t)]
    return max(bottoms) if bottoms else q_bbox.y1


def find_question(doc, qid):
    for pno in range(len(doc)):
        page = doc[pno]
        for bb, txt in page_lines(page):
            if txt.startswith(qid):
                return page, bb
    return None, None


def compute_band(page, q_bbox):
    """Band zwischen Fragetext und Antwort A (None, wenn die Antworten Grafiken sind)."""
    lines = page_lines(page)
    left = q_bbox.x0 < COL_SPLIT
    same = [(bb, t) for bb, t in lines if (bb.x0 < COL_SPLIT) == left and bb.y0 > q_bbox.y1]
    a_y, a_text = None, ''
    for bb, t in sorted(same, key=lambda x: x[0].y0):
        if re.match(r'^A(\s|$)', t):
            a_y, a_text = bb.y0, t
            break
    if a_y is None:
        return None
    # Achtung: bei Fragen mit Grafik-Antworten besteht die Antwortzeile nur aus "A".
    # Das Band ist dann leer (die Grafiken stehen UNTER dem Label) und wird in main()
    # ueber ink_bbox erkannt und uebersprungen; bei NE208 dagegen steht das Spektrum
    # OBERHALB des Labels und wird korrekt gerendert.
    for bb, t in sorted(same, key=lambda x: x[0].y0):
        if qpat.match(t) and bb.y0 < a_y:
            a_y = min(a_y, bb.y0 - 1)
    cx0, cx1 = column_bounds(page, left)
    top = question_text_bottom(lines, q_bbox, left, a_y - 1)
    bottom = a_y - 1.5
    if bottom - top < 8 or cx1 - cx0 < 20:
        return None
    return fitz.Rect(cx0, top, cx1, bottom)


def ink_bbox(page, band):
    """Bounding-Box der Tinte im Band (PDF-Koordinaten) oder None."""
    pix = page.get_pixmap(clip=band, dpi=SCAN_DPI)
    a = np.frombuffer(pix.samples, dtype=np.uint8).reshape(pix.height, pix.width, pix.n)
    g = a[:, :, :3].mean(axis=2)
    mask = g < WHITE
    if not mask.any():
        return None
    ys, xs = np.where(mask)
    sx, sy = band.width / pix.width, band.height / pix.height
    return fitz.Rect(band.x0 + xs.min() * sx, band.y0 + ys.min() * sy,
                     band.x0 + (xs.max() + 1) * sx, band.y0 + (ys.max() + 1) * sy)


def main():
    data = json.load(open(QUESTIONS, encoding='utf-8'))
    doc = fitz.open(PDF)
    changed = skipped = failed = 0
    for q in data:
        bild = q.get('bild_svg')
        if not bild:
            continue
        qid = q['id']
        name = bild.split('/')[-1].replace('.png', '')
        if qid in SKIP or name in SHARED or (ONLY and qid not in ONLY):
            skipped += 1
            continue
        page, q_bbox = find_question(doc, qid)
        if page is None:
            print(f'{qid}: im PDF nicht gefunden')
            failed += 1
            continue
        band = compute_band(page, q_bbox)
        if band is None:
            print(f'{qid}: kein Band (Grafik-Antworten oder Layout)')
            failed += 1
            continue
        ink = ink_bbox(page, band)
        if ink is None:
            print(f'{qid}: Band ohne Inhalt')
            failed += 1
            continue
        clip = fitz.Rect(max(band.x0, ink.x0 - PAD), max(band.y0, ink.y0 - PAD),
                         min(band.x1, ink.x1 + PAD), min(band.y1, ink.y1 + PAD))
        pix = page.get_pixmap(clip=clip, dpi=DPI)
        path = f'{IMG_DIR}/{qid}.png'
        alt = None
        try:
            from PIL import Image
            alt = Image.open(path).size
        except Exception:
            pass
        print(f'{qid:6} {str(alt):14} -> {pix.width}x{pix.height}  '
              f'clip=({clip.x0:.0f},{clip.y0:.0f},{clip.x1:.0f},{clip.y1:.0f})')
        changed += 1
        if APPLY:
            pix.save(path)
    print(f'\n{changed} neu gerendert, {skipped} uebersprungen, {failed} fehlgeschlagen'
          + ('' if APPLY else '  (dry run, nichts geschrieben)'))


if __name__ == '__main__':
    main()
