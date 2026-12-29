"""Korrigiert die Themenzuordnung fuer Transceiver-Bedienungsfragen (NF1xx) und
entfernt Infinity-Artefakte aus Frage-texten.

Hintergrund:
    scripts/generate_topics_catalogue.py ordnet Fragen nach den ersten drei
    Zeichen der ID zu (qid[:3] -> top_<kategorie>_<prefix>). Fur die Gruppe
    NF1xx (Transceiver-Display, Bedienung, Schnittstellen) gab es bisher keine
    eigene Themenkarte, deshalb haengen diese Fragen unter
    "Senderaufbau & Senderstufen" (top_technik_ef3) - die "Kurz erklaert"-Karte
    passt dann nicht zur Frage (Beispiel NF106: Wasserfalldiagramm).

Das Skript ist idempotent: Mehrfachausfuehrung aendert nichts further.

Aufruf:
    python scripts/remap_transceiver_topics.py            # Trockenlauf
    python scripts/remap_transceiver_topics.py --apply    # Schreiben
"""

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TOPICS = ROOT / "app/src/main/assets/topics_klasse_e.json"
QUESTIONS = ROOT / "app/src/main/assets/questions_klasse_e.json"

# Themenkarte kommt aus dem Katalog-Skript (eine Quelle der Wahrheit).
sys.path.insert(0, str(Path(__file__).resolve().parent))
from generate_topics_catalogue import TOPICS as CATALOGUE  # noqa: E402

NEW_TOPIC = next(t for t in CATALOGUE if t["topic_id"] == "top_technik_nf1")

# NF101 - NF118: Transceiver-Display, Bedienung und Schnittstellen.
# NF401 - NF404 (Blockschaltbild, Senderstufen, Ausgangsfilter) bleiben bei
# top_technik_ef3 "Senderaufbau & Senderstufen" - das passt fachlich.
REMAPPED = [f"NF1{i:02d}" for i in range(1, 19)]

# PDF-Extraktionsartefakt: ein einsames Unendlichkeitszeichen am Ende des
# Fragetexts (z. B. "... wie erfolgt die Darstellung? \u221e").
INFINITY = re.compile(r"\s*\u221e\s*$")


def main() -> int:
    apply = "--apply" in sys.argv

    topics = json.loads(TOPICS.read_text(encoding="utf-8"))
    questions = json.loads(QUESTIONS.read_text(encoding="utf-8"))

    topic_ids = {t["topic_id"] for t in topics}
    if NEW_TOPIC["topic_id"] in topic_ids:
        print(f"Themenkarte {NEW_TOPIC['topic_id']} existiert bereits.")
        added = False
    else:
        # Nach der letzten Technik-Karte einsortieren, damit die Reihenfolge
        # wie im Themenlexikon bleibt.
        last_technik = max(
            i for i, t in enumerate(topics)
            if t.get("kategorie") == "Technik" and t["topic_id"].startswith("top_technik_")
        )
        topics.insert(last_technik + 1, NEW_TOPIC)
        print(f"Themenkarte {NEW_TOPIC['topic_id']} wird eingefuegt "
              f'("{NEW_TOPIC["titel"]}") -> {len(topics)} Themenkarten.')
        added = True

    changed = []
    for q in questions:
        qid = q.get("id", "")
        if qid in REMAPPED and q.get("topic_id") != NEW_TOPIC["topic_id"]:
            alt = q.get("topic_id")
            q["topic_id"] = NEW_TOPIC["topic_id"]
            changed.append((qid, alt))

    stripped = []
    for q in questions:
        text = q.get("frage_text") or ""
        cleaned = INFINITY.sub("", text)
        if cleaned != text:
            q["frage_text"] = cleaned
            stripped.append(q.get("id", "?"))

    print(f"Umgeordnet: {len(changed)} Fragen "
          f"({', '.join(q for q, _ in changed[:5])}{' ...' if len(changed) > 5 else ''})")
    print(f"Unendlichkeits-Artefakt entfernt: {len(stripped)} Fragen "
          f"({', '.join(stripped)})")

    if not apply:
        print("\nTrockenlauf - mit --apply schreiben.")
        return 0

    # Format wie bisher: indent=2, kein abschliessender Newline.
    TOPICS.write_text(json.dumps(topics, ensure_ascii=False, indent=2),
                      encoding="utf-8")
    QUESTIONS.write_text(json.dumps(questions, ensure_ascii=False, indent=2),
                         encoding="utf-8")
    print("\nGespeichert:", TOPICS.name, "+", QUESTIONS.name, "(added=%s)" % added)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())