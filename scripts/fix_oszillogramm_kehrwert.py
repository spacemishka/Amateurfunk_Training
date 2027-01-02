"""
Zeigt in den Oszillogramm-Erklaerungen den Einheiten-Schritt beim Kehrwert.

Alt stand dort:
    T = 4 · 3 µs = 12 µs. Damit f = 1/T = 1 / 12 µs ≈ 83,3 kHz.
Wer 1/12 = 0,083 rechnet, sieht den Sprung auf 83,3 kHz nicht — es fehlt
die Umrechnung: 1 / (12·10⁻⁶ s) = 0,0833·10⁶ 1/s = 0,0833 MHz = 83,3 kHz,
denn 1/µs ist dasselbe wie 1 MHz (und 1/ms dasselbe wie 1 kHz).

Betroffen: EB409, EB410, EB411, EI302 (alle mit 1/T ohne Zwischenschritt).
Vorbild ist EB408, das den Schritt schon zeigt.
"""
import json

QUESTIONS = "app/src/main/assets/questions_klasse_e.json"

FIXES = {
    "EB409": (
        "Damit f = 1/T = 1 / 12 µs ≈ 83,3 kHz.",
        "Damit f = 1/T = 1 / (12·10⁻⁶ s) = 0,0833·10⁶ 1/s = 0,0833 MHz = 83,3 kHz. "
        "Der Kehrwert von 12 µs ist 0,0833 · 1/µs, und 1/µs ist dasselbe wie 1 MHz — "
        "deshalb 0,0833 MHz, also 83,3 kHz.",
    ),
    "EB410": (
        "Damit f = 1/T = 1 / 20 ms = 50 Hz.",
        "Damit f = 1/T = 1 / (20·10⁻³ s) = 0,05·10³ 1/s = 0,05 kHz = 50 Hz. "
        "Der Kehrwert von 20 ms ist 0,05 · 1/ms, und 1/ms ist dasselbe wie 1 kHz — "
        "deshalb 0,05 kHz, also 50 Hz.",
    ),
    "EB411": (
        "Damit f = 1/T = 1 / 0,12 µs ≈ 8,33 MHz.",
        "Damit f = 1/T = 1 / (0,12·10⁻⁶ s) = 8,33·10⁶ 1/s = 8,33 MHz. "
        "Der Kehrwert von 0,12 µs ist 8,33 · 1/µs, und 1/µs ist dasselbe wie 1 MHz — "
        "deshalb 8,33 MHz.",
    ),
    "EI302": (
        "Damit f = 1/T = 1 / 4 ms = 250 Hz.",
        "Damit f = 1/T = 1 / (4·10⁻³ s) = 0,25·10³ 1/s = 0,25 kHz = 250 Hz. "
        "Der Kehrwert von 4 ms ist 0,25 · 1/ms, und 1/ms ist dasselbe wie 1 kHz — "
        "deshalb 0,25 kHz, also 250 Hz.",
    ),
}


def main() -> None:
    with open(QUESTIONS, encoding="utf-8") as f:
        questions = json.load(f)
    by_id = {q["id"]: q for q in questions}

    for qid, (old, new) in FIXES.items():
        q = by_id[qid]
        erk = q["erklaerung"]
        if new in erk:
            print(f"{qid}: schon ergaenzt")
            continue
        assert erk.count(old) == 1, f"{qid}: Anker nicht eindeutig: {old!r}"
        q["erklaerung"] = erk.replace(old, new)
        print(f"{qid}: Einheiten-Schritt ergaenzt")

    with open(QUESTIONS, "w", encoding="utf-8") as f:
        json.dump(questions, f, ensure_ascii=False, indent=2)

    for qid in FIXES:
        q = by_id[qid]
        print(f"\n{qid} (richtig: {q['antworten'][q['richtige_antwort']]})")
        print(q["erklaerung"].split("\n\n")[0])


if __name__ == "__main__":
    main()
