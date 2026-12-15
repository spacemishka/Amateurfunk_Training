"""
Extrahiert den fehlenden Block "Technische Kenntnisse der Klasse N" (195 Fragen, PDF S. 51-72)
aus dem BNetzA-Fragenkatalog und haengt ihn an questions_klasse_e.json an.

Warum ein eigenes Skript?
  * scripts/extract_bnetza_questions.py ueberspringt die N-Sektion (die SECTIONS-Liste deckt
    nur V, B und Technik E ab) und sein ID-Regex ([VBE][A-Z]\\d{3}) kann N-IDs nicht matchen.
  * Sein Antwort-Regex ist zeilenbasiert; die N-Sektion setzt aber zwei Antworten pro Zeile
    ("A 13,33 m und 6,67 m B 12,22 m und 7,78 m"). Deshalb wird hier an den Markern A/B/C/D
    getrennt.
  * Die bestehenden 839 Eintraege bleiben unangetastet: das Skript entfernt beim erneuten Lauf
    nur bereits vorhandene N-IDs und haengt die neu extrahierten hinten an (idempotent).

Kategorie: die N-Fragen gehen in die bestehende Kategorie "Technik" (658 Fragen gesamt).
Topics: jeder N-Abschnitt (3.x.y) wird dem E-Abschnitt (4.x.y) mit gleichem Titel zugeordnet;
  seine Fragen erben damit ein vorhandenes Topic - es werden keine Lexikon-Texte erfunden.
  Acht N-Abschnitte ohne Titel-Pendant sind in TOPIC_OVERRIDES fest zugeordnet.

Aufruf:
    python scripts/extract_klasse_n_questions.py            # schreiben
    python scripts/extract_klasse_n_questions.py --dry-run  # nur pruefen, nichts schreiben
"""
from __future__ import annotations

import argparse
import json
import random
import re
import sys
from pathlib import Path

import fitz  # PyMuPDF

ROOT = Path(__file__).resolve().parent.parent
PDF = ROOT / "Documentation" / "Pruefungsfragen.pdf"
QUESTIONS_JSON = ROOT / "app" / "src" / "main" / "assets" / "questions_klasse_e.json"
TOPICS_JSON = ROOT / "app" / "src" / "main" / "assets" / "topics_klasse_e.json"
IMAGE_DIR = ROOT / "app" / "src" / "main" / "assets" / "question_images"

N_FIRST_PAGE, N_LAST_PAGE = 51, 72      # 1-basiert, inklusiv
E_FIRST_PAGE, E_LAST_PAGE = 73, 127

# N-Abschnitte ohne Titel-Pendant im E-Teil (inhaltlich zugeordnet).
TOPIC_OVERRIDES = {
    "NA1": "top_technik_ea1",   # 3.1.1 Allgemeine mathematische Grundkenntnisse -> Groessen/Einheiten
    "NB1": "top_technik_ec1",   # 3.2.1 Leiter, Halbleiter, Isolator -> Bauteile/Widerstand
    "NB2": "top_technik_ed3",   # 3.2.2 Strom- und Spannungsquellen -> Strom-/Spannungsversorgung
    "NB5": "top_technik_eb5",   # 3.2.5 Ohmsches Gesetz -> Leistung & Ohmsches Gesetz
    "NB7": "top_technik_ed1",   # 3.2.7 Der Stromkreis -> Reihen-/Parallelschaltung
    "NF1": "top_technik_ef3",   # 3.6.1 Transceiver -> Sender und Senderstufen
    "NI4": "top_technik_ei3",   # 3.9.4 Sonstige Messgeraete -> Oszilloskop
    "NK1": "top_technik_ej1",   # 3.11.1 Stoerfestigkeit -> Stoerungen elektronischer Geraete
}

HEADING_MIN_SIZE = 10.5      # Abschnittsueberschriften 11,0/14,9 pt, Fliesstext 9,0 pt
COLUMN_SPLIT_X = 300         # linke Katalogspalte < 300 < rechte Spalte


def norm_title(s: str) -> str:
    s = s.lower().replace("&", "und")
    s = re.sub(r"[^a-zäöüß ]", " ", s)
    return " ".join(sorted(w for w in s.split() if len(w) > 2))


def page_lines(page) -> list[tuple[fitz.Rect, str, float]]:
    """(bbox, Text, Schriftgroesse) aller Textzeilen einer Seite."""
    out = []
    for b in page.get_text("dict")["blocks"]:
        for line in b.get("lines", []):
            spans = line.get("spans") or []
            if not spans:
                continue
            txt = "".join(s["text"] for s in spans).rstrip()
            if txt.strip():
                out.append((fitz.Rect(line["bbox"]), txt, max(s.get("size", 0) for s in spans)))
    return out


def section_text(doc, first: int, last: int, mode: str = "body",
                 drop: list[fitz.Rect] | None = None) -> str:
    """Text der Seiten in Lesereihenfolge (erst linke, dann rechte Spalte, je nach y).

    mode="body"     -> Fliesstext ohne Abschnittsueberschriften (fuer den Fragenparser)
    mode="headings" -> nur die Abschnittsueberschriften (fuer die Topic-Zuordnung)
    drop            -> Bildbereiche; deren kurze Beschriftungszeilen ("12 V", "A") entfallen
    """
    drop = drop or []
    parts = []
    for p in range(first - 1, last):
        page = doc[p]
        blocks = []
        for bb, txt, size in page_lines(page):
            is_heading = size >= HEADING_MIN_SIZE
            if is_heading != (mode == "headings"):
                continue
            centre = fitz.Point((bb.x0 + bb.x1) / 2, (bb.y0 + bb.y1) / 2)
            # Nur echte Bildbeschriftungen ("A", "V", "12 V", "0,3") entfernen - niemals eine
            # Frage-ID und niemals eine Antwortzeile wie "A Sender".
            s = txt.strip()
            is_label = (len(s) <= 8
                        and re.fullmatch(r"[A-Za-z0-9,.µΩ\s\-+/]{1,8}", s) is not None
                        and re.match(r"^[A-D]\s", s) is None            # nie eine Antwortzeile
                        and not re.search(r"\b[VBNE][A-Z]\d{3}\b", s))  # nie eine Frage-ID
            if is_label and any(r.contains(centre) for r in drop):
                continue
            blocks.append(((0 if bb.x0 < COLUMN_SPLIT_X else 1), bb.y0, bb.x0, txt))
        blocks.sort(key=lambda r: (r[0], r[1], r[2]))
        txt_page = "\n".join(r[3] for r in blocks)
        txt_page = re.sub(r"^\s*\d{1,3}\s*$", "", txt_page, flags=re.M)   # Seitenzahlen
        parts.append(txt_page)
    return "\n".join(parts)


def subsection_headings(text: str, major: int) -> list[tuple[str, str, int]]:
    """[(Abschnittsnummer, Titel, Textposition)] in Dokumentreihenfolge."""
    out = []
    pat = re.compile(rf"\n({major}\.\d+\.\d+)\s+([A-ZÄÖÜ][^\n]{{2,80}})")
    for m in pat.finditer(text):
        out.append((m.group(1), re.sub(r"\s+", " ", m.group(2)).strip(), m.start()))
    return out


def topic_map(doc) -> dict[str, str]:
    """N-Praefix (z. B. "NB5") -> vorhandene Topic-ID aus dem E-Teil."""
    n_text = section_text(doc, N_FIRST_PAGE, N_LAST_PAGE, mode="headings")
    e_text = section_text(doc, E_FIRST_PAGE, E_LAST_PAGE, mode="headings")
    n_heads = subsection_headings(n_text, 3)
    e_heads = subsection_headings(e_text, 4)

    by_title = {norm_title(t): num for num, t, _ in e_heads}     # Titel -> E-Abschnitt (4.x.y)
    mapping, unresolved = {}, []
    for num, title, _ in n_heads:
        # 3.2.5 -> Praefix "NB5"  (Buchstabe A..K = Hauptabschnitt, Ziffer = Unterabschnitt)
        major, sub = int(num.split(".")[1]), int(num.split(".")[2])
        prefix = f"N{chr(ord('A') + major - 1)}{sub}"
        e_num = by_title.get(norm_title(title))
        if e_num:
            letter = chr(ord("A") + int(e_num.split(".")[1]) - 1)
            mapping[prefix] = f"top_technik_e{letter.lower()}{int(e_num.split('.')[2])}"
        else:
            unresolved.append((prefix, num, title))

    for prefix, topic in TOPIC_OVERRIDES.items():
        mapping[prefix] = topic
    still = [u for u in unresolved if u[0] not in TOPIC_OVERRIDES]
    if still:
        print("WARNUNG: ohne Zuordnung:", still, file=sys.stderr)
    return mapping


def clean(s: str) -> str:
    s = re.sub(r"-\s*\n\s*", "", s)          # Silbentrennung am Zeilenende
    return re.sub(r"\s+", " ", s).strip()


def split_trailing(raw_answer: str) -> tuple[str, str]:
    """Trennt eine Antwort vom Text, der bereits zur NAECHSTEN Frage gehoert.

    Im Katalog steht die Frage-ID in der Randspalte, waehrend der Frage-Stamm darueber
    weiterlaeuft ("Aus welchen Stufen besteht ein einfacher" / NF402 / "Sender?"). Dieser
    Vortext landet beim Parsen am Ende der letzten Antwort. Antwort-Fortsetzungen erkennt
    man daran, dass sie nach einem Bindestrich folgen oder klein beginnen.
    """
    lines = raw_answer.split("\n")
    keep = [lines[0]]
    for j in range(1, len(lines)):
        s = lines[j].strip()
        continues = lines[j - 1].rstrip().endswith("-") or (s[:1].islower() if s else False)
        if continues:
            keep.append(lines[j])
        else:
            return "\n".join(keep), "\n".join(lines[j:])
    return "\n".join(keep), ""


def parse_questions(text: str) -> tuple[list[dict], list[str]]:
    """Marker-basierter Parser. Liefert (Fragen, IDs ohne Textantworten = Bildfragen)."""
    ids = list(re.finditer(r"\b(N[A-Z]\d{3})\s", text))
    questions, image_only = [], []
    pending = ""          # Vortext, der zur naechsten Frage gehoert
    for i, m in enumerate(ids):
        qid = m.group(1)
        end = ids[i + 1].start() if i + 1 < len(ids) else len(text)
        block = text[m.start():end]

        # Abschnittsueberschriften ("3.2.6 Leistung") stehen im Satz zwischen den Fragen und
        # gehoeren zu keiner Frage - vor dem Parsen entfernen.
        block = "\n".join(
            ln for ln in block.split("\n")
            if not re.match(r"^\s*\d+\.\d+(\.\d+)?\s+[A-ZÄÖÜ]", ln)
        )

        rest = block[len(qid):]
        ans = re.search(r"\bA\s+(.+?)\s+B\s+(.+?)\s+C\s+(.+?)\s+D\s+(.+?)\s*\Z", rest, re.DOTALL)
        if not ans:
            image_only.append(qid)
            questions.append({"id": qid,
                              "frage_text": clean(pending + " " + re.sub(r"\bA\s*$", "", rest)),
                              "antworten": None})
            pending = ""
            continue
        last_answer, trailing = split_trailing(ans.group(4))
        q_text = clean(pending + " " + rest[:ans.start()])
        answers = [clean(ans.group(1)), clean(ans.group(2)), clean(ans.group(3)), clean(last_answer)]
        pending = trailing
        if not q_text or not all(answers):
            image_only.append(qid)
            questions.append({"id": qid, "frage_text": clean(pending + " " + rest), "antworten": None})
            continue
        questions.append({"id": qid, "frage_text": q_text, "antworten": answers})
    return questions, image_only


def placeholder_answers(q_text: str) -> list[str]:
    """Bildfragen: Antwortoptionen sind Grafiken - gleiche Konvention wie im E-Teil."""
    if "Stromkreis" in q_text:
        return ["Stromkreis A", "Stromkreis B", "Stromkreis C", "Stromkreis D"]
    if "Schaltung" in q_text:
        return ["Schaltung A", "Schaltung B", "Schaltung C", "Schaltung D"]
    if "Schaltzeichen" in q_text or "Symbol" in q_text or "Bauteil" in q_text:
        return ["Schaltzeichen A", "Schaltzeichen B", "Schaltzeichen C", "Schaltzeichen D"]
    if any(k in q_text for k in ("Diagramm", "Kennlinie", "Kurve", "Frequenzgang")):
        return ["Diagramm A", "Diagramm B", "Diagramm C", "Diagramm D"]
    return ["Option A", "Option B", "Option C", "Option D"]


def render_image(doc, qid: str) -> str | None:
    """Rendert den Antwortbereich einer reinen Bildfrage als PNG (Konvention: question_images/).

    Das Katalog-Layout ist zweispaltig: End-Marker (naechste Frage-ID oder Abschnitts-
    ueberschrift) duerfen nur aus derselben Spalte und nur unterhalb der Frage stammen –
    sonst beendet die Ueberschrift der Nachbarspalte den Bereich vor dem Anfang.
    """
    for page_no in range(N_FIRST_PAGE, N_LAST_PAGE + 1):
        page = doc[page_no - 1]
        if qid not in page.get_text():
            continue
        lines = []
        for b in page.get_text("dict")["blocks"]:
            for line in b.get("lines", []):
                txt = "".join(s["text"] for s in line["spans"]).strip()
                if txt:
                    lines.append((line["bbox"], txt))
        start = next((bb for bb, t in lines if t.startswith(qid)), None)
        if start is None:
            continue

        left_col = start[0] < 300
        col_x0, col_x1 = (55, 288) if left_col else (300, 545)

        # erste Zeile unterhalb der Frage, die zur selben Spalte gehoert und den Block beendet
        end_y = page.rect.y1 - 40
        for bbox, txt in lines:
            if bbox[1] <= start[3] + 1:
                continue
            same_col = (bbox[0] < 300) == left_col
            if same_col and (re.match(r"^[VBNE][A-Z]\d{3}\b", txt)
                             or re.match(r"^\d+\.\d+(\.\d+)?\s+\S", txt)):
                end_y = min(end_y, bbox[1] - 2)

        top = start[3] + 2
        if end_y - top < 40:
            print(f"WARNUNG: Bereich fuer {qid} zu klein ({top:.0f}..{end_y:.0f})", file=sys.stderr)
            continue
        pix = page.get_pixmap(clip=fitz.Rect(col_x0, top, col_x1, end_y), dpi=200)
        IMAGE_DIR.mkdir(parents=True, exist_ok=True)
        pix.save(IMAGE_DIR / f"{qid}.png")
        return f"question_images/{qid}.png"
    return None


def figure_bands(doc) -> dict[str, tuple[int, fitz.Rect]]:
    """Fragen-ID -> (Seitenindex, Rechteck der Zeichnung zwischen Fragetext und Antwort A).

    75 der 195 N-Fragen zeigen ein Schaltbild/Symbol, das im Textfluss nur als lose
    Beschriftung auftaucht. Es wird als eigenes PNG gerendert und die Beschriftungen
    werden aus dem Text entfernt (drop-Rechtecke in section_text).
    """
    out: dict[str, tuple[int, fitz.Rect]] = {}
    for p in range(N_FIRST_PAGE - 1, N_LAST_PAGE):
        page = doc[p]
        lines = page_lines(page)
        drawings = [fitz.Rect(d["rect"]) for d in page.get_drawings()]
        for bb, txt, size in lines:
            m = re.match(r"^(N[A-Z]\d{3})\b", txt)
            if not m or size >= HEADING_MIN_SIZE:
                continue
            qid = m.group(1)
            left = bb.x0 < COLUMN_SPLIT_X
            a_y = next((bb2.y0 for bb2, t2, _ in lines
                        if bb2.y0 > bb.y1 and (bb2.x0 < COLUMN_SPLIT_X) == left
                        and re.match(r"^A(\s|$)", t2)), None)
            if a_y is None:
                continue
            band = [d for d in drawings
                    if d.y0 >= bb.y1 - 2 and d.y1 <= a_y + 2
                    and ((d.x0 >= 50 and d.x1 <= 292) if left else (d.x0 >= 296 and d.x1 <= 549))]
            if not band:
                continue
            rect = fitz.Rect(min(d.x0 for d in band), min(d.y0 for d in band),
                             max(d.x1 for d in band), max(d.y1 for d in band))
            if rect.width >= 8 and rect.height >= 8 and rect.height <= 200:
                out[qid] = (p, rect)
    return out


def render_figure(doc, page_index: int, rect: fitz.Rect, qid: str) -> str | None:
    """Rendert das Schaltbild einer Frage als PNG."""
    page = doc[page_index]
    clip = fitz.Rect(rect.x0 - 4, rect.y0 - 4, rect.x1 + 4, rect.y1 + 4) & page.rect
    pix = page.get_pixmap(clip=clip, dpi=200)
    if pix.width < 20 or pix.height < 20:
        return None
    IMAGE_DIR.mkdir(parents=True, exist_ok=True)
    pix.save(IMAGE_DIR / f"{qid}.png")
    return f"question_images/{qid}.png"


def strip_figure_labels(q_text: str, answers: list[str]) -> tuple[str, list[str]]:
    """Entfernt einzelne Bild-Beschriftungen ("V", "A"), die im Textfluss an Antwort oder
    Fragestamm kleben - z. B. "Was wird durch dieses Schaltzeichen symbolisiert? V"."""
    q_text = re.sub(r"\s+[AV]$", "", q_text)
    answers = [re.sub(r"^[AV]\s+(?=[A-ZÄÖÜ0-9])", "", a) for a in answers]
    return q_text, answers


def build_entries(doc, dry_run: bool) -> list[dict]:
    bands = figure_bands(doc)
    text = section_text(doc, N_FIRST_PAGE, N_LAST_PAGE, drop=[r for _, r in bands.values()])
    parsed, image_only = parse_questions(text)
    tmap = topic_map(doc)

    rng = random.Random(42)     # eigener Zufallsstrom: die 839 Eintraege bleiben unberuehrt
    entries = []
    for q in parsed:
        qid = q["id"]
        prefix = qid[:3]
        topic = tmap.get(prefix)
        if topic is None:
            raise SystemExit(f"kein Topic fuer Praefix {prefix} ({qid})")
        answers = q["antworten"] or placeholder_answers(q["frage_text"])
        q_text, answers = strip_figure_labels(q["frage_text"], list(answers))
        options, idx = list(answers), [0, 1, 2, 3]
        rng.shuffle(idx)
        correct = idx.index(0)          # im Katalog ist A immer die richtige Antwort
        entry = {
            "id": qid,
            "kategorie": "Technik",
            "topic_id": topic,
            "frage_text": q_text,
            "antworten": [options[i] for i in idx],
            "richtige_antwort": correct,
            "erklaerung": (f"Offizielle BNetzA-Prüfungsfrage ({qid}). Die als fachlich korrekt "
                           f"festgelegte Musterlösung lautet: „{options[0]}“."),
            "bild_svg": None,
        }
        if qid in bands:                                   # Schaltbild im Fragetext
            if dry_run:
                entry["bild_svg"] = f"question_images/{qid}.png"
            else:
                page_index, rect = bands[qid]
                entry["bild_svg"] = render_figure(doc, page_index, rect, qid)
                if entry["bild_svg"] is None:
                    print(f"WARNUNG: Figur fuer {qid} nicht gerendert", file=sys.stderr)
        elif q["antworten"] is None:                       # die Optionen selbst sind Grafiken
            if dry_run:
                entry["bild_svg"] = f"question_images/{qid}.png"
            else:
                entry["bild_svg"] = render_image(doc, qid)
                if entry["bild_svg"] is None:
                    print(f"WARNUNG: kein Bild fuer {qid} gerendert", file=sys.stderr)
        entries.append(entry)
    return entries


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--dry-run", action="store_true")
    args = ap.parse_args()

    doc = fitz.open(PDF)
    n_entries = build_entries(doc, args.dry_run)
    doc.close()

    existing = json.loads(QUESTIONS_JSON.read_text(encoding="utf-8"))
    kept = [q for q in existing if not q["id"].startswith("N")]
    merged = kept + n_entries

    topic_ids = {t["topic_id"] for t in json.loads(TOPICS_JSON.read_text(encoding="utf-8"))}
    dangling = sorted({q["topic_id"] for q in merged} - topic_ids)
    ids = [q["id"] for q in merged]
    dups = sorted({i for i in ids if ids.count(i) > 1})

    print(f"bestehend behalten : {len(kept)}")
    print(f"Klasse N ergaenzt  : {len(n_entries)}")
    print(f"gesamt             : {len(merged)}")
    from collections import Counter
    print("pro Kategorie      :", dict(Counter(q["kategorie"] for q in merged)))
    print("doppelte IDs       :", dups or "keine")
    print("Topic-IDs ohne Eintrag im Lexikon:", dangling or "keine")
    bad = [q["id"] for q in merged
           if len(q["antworten"]) != 4 or not all(a.strip() for a in q["antworten"])
           or not 0 <= q["richtige_antwort"] <= 3]
    print("formal fehlerhaft  :", bad or "keine")

    # Plausibilitaet: kein Ueberschriften-/ID-Leck, keine zusammengeklebten Optionen
    leak, long_ans, short_q = [], [], []
    for q in n_entries:
        blob = q["frage_text"] + " " + " ".join(q["antworten"])
        if re.search(r"\b[VBNE][A-Z]\d{3}\b", blob) or re.search(r"\b3\.\d+\.\d+\s+[A-ZÄÖÜ]", blob):
            leak.append(q["id"])
        if any(len(a) > 150 for a in q["antworten"]):
            long_ans.append(q["id"])
        if len(q["frage_text"]) < 15:
            short_q.append(q["id"])
    print("Ueberschriften-/ID-Leck:", leak or "keine")
    print("ueberlange Antworten   :", long_ans or "keine")
    print("zu kurzer Fragetext    :", short_q or "keine")

    if args.dry_run:
        print("\n--dry-run: nichts geschrieben")
        return
    QUESTIONS_JSON.write_text(json.dumps(merged, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"\ngeschrieben: {QUESTIONS_JSON.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
