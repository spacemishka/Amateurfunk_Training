"""
Ergaenzt fehlende Bauteilwerte im Fragetext und rendert die Schaltbilder neu.

Bei ED121 und ED123 steht im PDF „Gegeben: C1 = ... ; C2 = ... ; C3 = ...“,
das im Fragetext verloren ging; ein Restfetzen („C3 = 5 nF“ bzw. „4 nF“)
landete stattdessen oben im Bild. Fix:
  1. „Gegeben: ...“ an den Fragetext anhaengen (Werte aus Documentation/Pruefungsfragen.pdf)
  2. Bild neu rendern, Ausschnitt erst unter der Gegeben-Zeile -> kein Textfetzen mehr
  3. ED123: Rechnung mit den konkreten Werten (die alte Erklaerung verwies aufs Bild)

Quelle: Documentation/Pruefungsfragen.pdf, Seite 93 (Index 92)
"""
import json
import os

import pymupdf

JSON_PATH = "app/src/main/assets/questions_klasse_e.json"
PDF_PATH = "Documentation/Pruefungsfragen.pdf"
IMG_DIR = "app/src/main/assets/question_images"

QUESTION_FIXES = {
    "ED121": "Welche Gesamtkapazität hat die folgende Schaltung? "
             "Gegeben: C1 = 10 nF; C2 = 10 nF; C3 = 5 nF",
    "ED123": "Welche Gesamtkapazität hat die folgende Schaltung? "
             "Gegeben: C1 = 8 nF; C2 = 4 nF; C3 = 4 nF",
}

OLD_ED123_RECHNUNG = (
    "Rechnung: C2 parallel C3: C23 = C2 + C3; diese Parallelschaltung in Serie mit C1: "
    "1/Cges = 1/C1 + 1/C23. Mit den im Bild gegebenen Werten ergibt sich Cges = 4 nF."
)
NEW_ED123_RECHNUNG = (
    "Rechnung: C2 und C3 liegen parallel: C23 = C2 + C3 = 4 nF + 4 nF = 8 nF. "
    "Diese Parallelschaltung liegt in Serie mit C1 = 8 nF: "
    "1/Cges = 1/C1 + 1/C23 = 1/8 + 1/8 = 1/4 → Cges = 4 nF."
)

# Bildausschnitte: oberhalb beginnt die Gegeben-Zeile, unterhalb die Antwort A.
# Rechteck = (Seitenindex, x0, y0, x1, y1) in PDF-Punkten.
IMAGE_CLIPS = {
    # y0 liegt zwischen der Gegeben-Zeile (endet bei 476.0) und den Labels (ab 479.5)
    "ED121": (92, 64, 478, 290, 588),   # linke Spalte
    # Gegeben-Zeile endet bei 294.7, Labels ab 297.9
    "ED123": (92, 305, 296, 530, 396),  # rechte Spalte
}
ZOOM = 3


def main() -> None:
    with open(JSON_PATH, encoding="utf-8") as f:
        questions = json.load(f)
    by_id = {q["id"]: q for q in questions}

    for qid, text in QUESTION_FIXES.items():
        q = by_id[qid]
        old = q["frage_text"]
        if old == text:
            print(f"{qid}: Fragetext schon aktuell")
        else:
            assert "Gegeben" not in old, f"{qid}: Fragetext enthaelt bereits Werte: {old!r}"
            q["frage_text"] = text
            print(f"{qid}: Fragetext ergaenzt")

    q123 = by_id["ED123"]
    if OLD_ED123_RECHNUNG in q123["erklaerung"]:
        q123["erklaerung"] = q123["erklaerung"].replace(OLD_ED123_RECHNUNG, NEW_ED123_RECHNUNG)
        print("ED123: Rechnung mit konkreten Werten")
    else:
        print("ED123: Rechnung schon angepasst")

    with open(JSON_PATH, "w", encoding="utf-8") as f:
        json.dump(questions, f, ensure_ascii=False, indent=2)

    doc = pymupdf.open(PDF_PATH)
    for qid, (pno, x0, y0, x1, y1) in IMAGE_CLIPS.items():
        page = doc[pno]
        rect = pymupdf.Rect(x0, y0, x1, y1)
        pix = page.get_pixmap(matrix=pymupdf.Matrix(ZOOM, ZOOM), clip=rect)
        out = f"{IMG_DIR}/{qid}.png"
        # mupdf loescht die Zieldatei vor dem Schreiben; ist sie von einem
        # anderen Prozess (Bildbetrachter, Tests, offene PIL-Handles) belegt,
        # schlaegt das mit "Permission denied" fehl. Deshalb erst in eine
        # temporaere Datei rendern und die Bytes selbst schreiben.
        tmp = f"{out}.tmp.png"
        pix.save(tmp)
        with open(tmp, "rb") as src, open(out, "wb") as dst:
            dst.write(src.read())
        os.remove(tmp)
        print(f"{qid}: Bild neu gerendert {pix.width}x{pix.height} -> {out}")

    for qid in sorted(QUESTION_FIXES):
        q = by_id[qid]
        print(f"\n{qid}: {q['frage_text']}")
        print(f"  Erklaerung: {q['erklaerung'].splitlines()[0]}")


if __name__ == "__main__":
    main()
