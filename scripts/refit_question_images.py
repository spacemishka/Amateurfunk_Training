# -*- coding: utf-8 -*-
"""
Fragengrafiken neu rendern, ohne Beschriftungen abzuschneiden.

Problem: Die Extraktion (extract_all_question_diagrams.py fuer Klasse E,
extract_klasse_n_questions.py fuer Klasse N) klemmt den Clip-Rahmen an die
Bounding-Box der Zeichnungen. Beschriftungen, die ausserhalb dieser Box liegen
(z. B. die Anschlussnummern 1/2 bei NC403, die Achsenwerte 0,3/2,7 bei NE208,
der Strompfeil 0,3 A bei NB505), werden dadurch abgeschnitten.

Loesung: Clip = Vereinigung aus Zeichnungen UND Textwoertern im Band zwischen
Fragetext und Antwort A, mit Rand (PAD), begrenzt auf die eigene Spalte und
die Nachbargrenzen (Fragetext oben, Antwort A unten).

Aufruf:
    python scripts/refit_question_images.py            # Bericht (dry run)
    python scripts/refit_question_images.py --apply    # PNGs neu rendern
    python scripts/refit_question_images.py --apply --only NC403,NE208
"""
import json
import re
import sys

import fitz

ROOT = 'F:/Android/AmateurfunkTraining'
PDF = f'{ROOT}/Documentation/Pruefungsfragen.pdf'
QUESTIONS = f'{ROOT}/app/src/main/assets/questions_klasse_e.json'
IMG_DIR = f'{ROOT}/app/src/main/assets/question_images'

APPLY = '--apply' in sys.argv
PAD = 7               # Rand in PDF-Punkten (bei 200 dpi ~ 19 px)
DPI = 200
COL_SPLIT = 300       # x-Trennlinie der beiden Spalten

# Fragen, deren ANTWORTEN Grafiken sind (2x2-Raster bzw. 1x4 senkrecht):
# dort umfasst die Grafik absichtlich auch die Antwortfelder -> nicht anfassen.
SKIP = {
    'EC110', 'EC111', 'EC605', 'EC612', 'EC613', 'EC614', 'EC615',
    'ED210', 'ED213', 'ED304', 'EG214', 'EJ117', 'EJ206',
    'EF307', 'EE101', 'EE406', 'EE407', 'EF216', 'EI102', 'EJ207', 'EJ208',
    'EC201', 'EC301', 'EC509', 'EC510', 'EC511', 'EC512', 'EC520',
}

ONLY = None
for a in sys.argv:
    if a.startswith('--only'):
        ONLY = set(a.split('=', 1)[1].split(',')) if '=' in a else None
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
    """Waagerechte Grenzen der eigenen Spalte.

    Begrenzt wird gegen die NACHBARSPALTE (deren Textanfang bzw. -ende) und den
    Seitenrand — nicht gegen die eigene Textbreite: Grafiken duerfen ueber den Text
    hinausragen (NG203: Zeichnung bis x=524, Text nur bis 515).
    """
    words = page.get_text('words')
    left_words = [w for w in words if w[0] < COL_SPLIT]
    right_words = [w for w in words if w[0] >= COL_SPLIT]
    if left:
        x0 = max(28.0, min([w[0] for w in left_words], default=45) - PAD)
        x1 = (min(w[0] for w in right_words) - 3) if right_words else page.rect.x1 - 20
        return x0, x1
    x0 = (max(w[2] for w in left_words) + 3) if left_words else COL_SPLIT
    # rechte Spalte: bis zum Seitenrand, nicht bis zum Textende — Zeichnungen duerfen
    # weiter nach rechts reichen als der Text (NF403: Linie bis x=522, Text nur bis 490)
    x1 = page.rect.x1 - 18
    return x0, x1


def find_question(doc, qid):
    for pno in range(len(doc)):
        page = doc[pno]
        for bb, txt in page_lines(page):
            if txt.startswith(qid):
                return pno, page, bb
    return None, None, None


def compute_clip(page, q_bbox, qid):
    lines = page_lines(page)
    left = q_bbox.x0 < COL_SPLIT
    same = [(bb, t) for bb, t in lines if (bb.x0 < COL_SPLIT) == left and bb.y0 > q_bbox.y1]
    # Antwort A = erste Zeile, die mit "A" beginnt und in derselben Spalte liegt
    a_y = None
    for bb, t in sorted(same, key=lambda x: x[0].y0):
        if re.match(r'^A(\s|$)', t):
            a_y = bb.y0
            break
    if a_y is None:
        return None
    # Naechste Frage-ID in derselben Spalte begrenzt zusaetzlich
    for bb, t in sorted(same, key=lambda x: x[0].y0):
        if qpat.match(t) and bb.y0 < a_y:
            a_y = min(a_y, bb.y0 - 1)

    cx0, cx1 = column_bounds(page, left)
    bottom = a_y - 1.5

    drawings = [fitz.Rect(d['rect']) for d in page.get_drawings()
                if max(d['rect'].width, d['rect'].height) > 4]
    band_draw = [d for d in drawings
                 if d.x0 >= cx0 - 2 and d.x1 <= cx1 + 2
                 and d.y0 >= q_bbox.y1 - 2 and d.y1 <= bottom + 2]

    # Der Fragetext kann mehrzeilig sein: der Clip darf erst unterhalb der LETZTEN
    # Fragetextzeile beginnen (sonst wandert Text mit ins Bild).
    if band_draw:
        d_top = min(d.y0 for d in band_draw)
        # Ende des Fragetextes bestimmen. Die Frage kann mehrzeilig sein; Folgezeilen sind
        # gegenueber der ID-Zeile um die Breite der ID eingerueckt (NC403: x0 102.8 statt 70.9,
        # EB309: 344 statt 311.8). Beschriftungen mitten in der Spalte liegen deutlich weiter
        # rechts (NB505 "0,3 A" bei x=427) und gehoeren zur Grafik.
        cand = [(bb2, t2) for bb2, t2 in lines
                if (bb2.x0 < COL_SPLIT) == left and bb2.y0 >= q_bbox.y0 - 1
                and bb2.y1 <= d_top + 0.5]
        eingerueckt = [bb2 for bb2, t2 in cand if bb2.x0 <= q_bbox.x0 + 35]
        punct = [bb2 for bb2, t2 in cand
                 if t2.rstrip().endswith(('?', '.', ':', '!')) and bb2.x0 <= q_bbox.x0 + 35]
        if eingerueckt:
            q_bottom = max(bb2.y1 for bb2 in eingerueckt)
            if punct:
                q_bottom = max(q_bottom, max(bb2.y1 for bb2 in punct))
        elif punct:
            q_bottom = max(bb2.y1 for bb2 in punct)
        else:
            q_bottom = q_bbox.y1
    else:
        q_bottom = q_bbox.y1
    top = q_bottom + 1.5
    words = page.get_text('words')
    # Beschriftungen duerfen unmittelbar unter der Fragezeile beginnen und dabei ein
    # wenig in deren Zeilenbox hineinragen (EB103: „Metallbeläge" beginnt auf der
    # Grundlinie der letzten Fragezeile).
    band_words = [fitz.Rect(w[:4]) for w in words
                  if w[0] >= cx0 - 2 and w[2] <= cx1 + 2
                  and w[1] >= q_bottom - 3 and w[3] <= bottom + 1]
    if not band_draw:
        return None
    els = band_draw + band_words
    x0 = max(cx0, min(e.x0 for e in els) - PAD)
    # Oberkante: Rand uber dem obersten Element, aber nie oberhalb des Fragetext-Endes
    # (sonst wandert die letzte Fragezeile mit ins Bild; EB103-Label beginnt exakt dort)
    y0 = max(q_bottom, min(e.y0 for e in els) - PAD)
    x1 = min(cx1, max(e.x1 for e in els) + PAD)
    y1 = min(bottom, max(e.y1 for e in els) + PAD)
    return fitz.Rect(x0, y0, x1, y1)


def main():
    data = json.load(open(QUESTIONS, encoding='utf-8'))
    mit_bild = [q for q in data if q.get('bild_svg')]
    doc = fitz.open(PDF)
    changed = skipped = failed = 0
    for q in mit_bild:
        qid = q['id']
        if qid in SKIP or (ONLY and qid not in ONLY):
            skipped += 1
            continue
        pno, page, bb = find_question(doc, qid)
        if page is None:
            print(f'{qid}: im PDF nicht gefunden')
            failed += 1
            continue
        clip = compute_clip(page, bb, qid)
        if clip is None or clip.width < 12 or clip.height < 12:
            print(f'{qid}: kein Band berechnet')
            failed += 1
            continue
        pix = page.get_pixmap(clip=clip, dpi=DPI)
        path = f"{IMG_DIR}/{qid}.png"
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
