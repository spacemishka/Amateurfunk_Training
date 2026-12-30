"""Korrigiert Themenzuordnungen, bei denen die "Kurz erklaert"-Karte nicht zur
Frage passt, und entfernt Infinity-Artefakte aus Fragetexten.

Hintergrund:
    scripts/generate_topics_catalogue.py ordnet Fragen nach den ersten drei
    Zeichen der ID zu (qid[:3] -> top_<kategorie>_<prefix>). Fuer Fragengruppen,
    fuer die es keine passende Themenkarte gab, wurden diese Fragen spaeter einer
    nahe liegenden Karte zugewiesen - die "Kurz erklaert"-Karte passt dann nicht
    zur Frage. Zwei belegte Faelle:

    * NF101 - NF118 (Transceiver-Display, Bedienung, Schnittstellen) haengen
      unter "Senderaufbau & Senderstufen" (top_technik_ef3).
      Beispiel NF106: Wasserfalldiagramm.  -> neue Karte top_technik_nf1
    * NK307 - NK310 (Einbau mobiler Anlagen, Antennenplatz im Kfz) haengen unter
      "Anlagensicherheit, Erdung & Blitzschutz" (top_technik_ek2).
      Beispiel NK310: Antennenplatz am PKW. -> neue Karte top_technik_nk3
      NK301 - NK304 (Koerperdurchstroemung, Folgen, Ersthilfe) gehören fachlich
      zum Personenschutz (top_technik_ek1), nicht zur Anlagensicherheit.

Das Skript ist idempotent: Mehrfachausfuehrung aendert nichts weiter.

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

# Themenkarten kommen aus dem Katalog-Skript (eine Quelle der Wahrheit).
sys.path.insert(0, str(Path(__file__).resolve().parent))
from generate_topics_catalogue import TOPICS as CATALOGUE  # noqa: E402

# Karten, die dieses Skript im Themenkatalog verwaltet: fehlende werden
# eingefuegt, vorhandene aus dem Katalog-Generator nachgezogen (Textaenderungen).
MANAGED_TOPIC_IDS = ["top_technik_nf1", "top_technik_nk3", "top_technik_ek2",
                     "top_technik_ec5"]
NEW_TOPICS = [t for t in CATALOGUE if t["topic_id"] in MANAGED_TOPIC_IDS]

# Zielzuordnung pro Gruppe.
REMAP_GROUPS = {
    # Transceiver-Display, Bedienung und Schnittstellen.
    # NF401 - NF404 (Blockschaltbild, Senderstufen, Ausgangsfilter) bleiben bei
    # top_technik_ef3 "Senderaufbau & Senderstufen" - das passt fachlich.
    "top_technik_nf1": [f"NF1{i:02d}" for i in range(1, 19)],
    # Mobile Anlagen und Fahrzeugeinbau.
    "top_technik_nk3": ["NK307", "NK308", "NK309", "NK310"],
    # Personenschutz: Koerperdurchstroemung, Folgen, Ersthilfe.
    "top_technik_ek1": ["NK301", "NK302", "NK303", "NK304"],
    # Erdung/Anlagensicherheit: Schutzkontakt (PE) in der Hausinstallation.
    "top_technik_ek2": ["ND109"],
}
REMAP = {qid: tid for tid, qids in REMAP_GROUPS.items() for qid in qids}

# PDF-Extraktionsartefakt: ein einsames Unendlichkeitszeichen am Ende des
# Fragetexts (z. B. "... wie erfolgt die Darstellung? \u221e").
INFINITY = re.compile(r"\s*\u221e\s*$")


def insert_missing_topics(topics: list) -> list:
    """Fehlende neue Karten nach der letzten Technik-Karte einsortieren."""
    existing = {t["topic_id"] for t in topics}
    added = []
    for topic in NEW_TOPICS:
        if topic["topic_id"] in existing:
            # Vorhandene Karte aus dem Katalog aktualisieren (Textaenderungen),
            # Position bleibt erhalten.
            for i, t in enumerate(topics):
                if t["topic_id"] == topic["topic_id"] and t != topic:
                    topics[i] = topic
                    print(f'Themenkarte {topic["topic_id"]} aus dem Katalog '
                          f'aktualisiert ("{topic["titel"]}").')
            continue
        # Nach der letzten Technik-Karte einsortieren, damit die Reihenfolge
        # wie im Themenlexikon bleibt.
        last_technik = max(
            i for i, t in enumerate(topics)
            if t.get("kategorie") == "Technik" and t["topic_id"].startswith("top_technik_")
        )
        topics.insert(last_technik + 1, topic)
        added.append(topic["topic_id"])
        print(f'Themenkarte {topic["topic_id"]} wird eingefuegt ("{topic["titel"]}").')
    if added:
        print(f"-> {len(topics)} Themenkarten.")
    else:
        print("Alle neuen Themenkarten sind bereits vorhanden.")
    return added


def main() -> int:
    apply = "--apply" in sys.argv

    topics = json.loads(TOPICS.read_text(encoding="utf-8"))
    questions = json.loads(QUESTIONS.read_text(encoding="utf-8"))

    added = insert_missing_topics(topics)

    known = {t["topic_id"] for t in topics}
    missing = sorted({tid for tid in REMAP.values() if tid not in known})
    if missing:
        raise ValueError(f"Ziel-Themenkarte fehlt im Katalog: {missing}")

    by_target: dict = {}
    for q in questions:
        qid = q.get("id", "")
        target = REMAP.get(qid)
        if target and q.get("topic_id") != target:
            by_target.setdefault(target, []).append((qid, q.get("topic_id")))
            q["topic_id"] = target

    for target, changes in sorted(by_target.items()):
        print(f"Umgeordnet auf {target}: {len(changes)} Fragen "
              f"({', '.join(q for q, _ in changes)})")
    if not by_target:
        print("Keine Umordnung noetig.")

    stripped = []
    for q in questions:
        text = q.get("frage_text") or ""
        cleaned = INFINITY.sub("", text)
        if cleaned != text:
            q["frage_text"] = cleaned
            stripped.append(q.get("id", "?"))

    print(f"Unendlichkeits-Artefakt entfernt: {len(stripped)} Fragen "
          f"({', '.join(stripped) or '-'})")

    if not apply:
        print("\nTrockenlauf - mit --apply schreiben.")
        return 0

    # Format wie bisher: indent=2, kein abschliessender Newline.
    TOPICS.write_text(json.dumps(topics, ensure_ascii=False, indent=2),
                      encoding="utf-8")
    QUESTIONS.write_text(json.dumps(questions, ensure_ascii=False, indent=2),
                         encoding="utf-8")
    print("\nGespeichert:", TOPICS.name, "+", QUESTIONS.name,
          "(neu: %s)" % (", ".join(added) or "-"))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())