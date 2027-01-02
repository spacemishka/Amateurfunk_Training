"""
Repariert zerfallene Formel-Antworten in questions_klasse_e.json.

Beim PDF-Import (extract_bnetza_questions.py) gingen bei Formel-Antworten
Bruchstriche und Wurzelzeichen verloren, z. B.
    'I= P⋅R √ √ P R'   statt   'I = √(P / R); U = √(P · R)'

Quelle der korrekten Formeln: Documentation/Pruefungsfragen.pdf
(Seiten 80, 90, 54 des PDF, visuell geprueft).

Ausserdem werden die mathematischen Alphanumerik-Zeichen (𝑰, 𝑷, 𝑹, 𝝀 ...)
in normale Buchstaben umgeschrieben, weil sie sonst weder durchsuchbar noch
barrierefrei lesbar sind.
"""
import json
import re
import unicodedata

JSON_PATH = "app/src/main/assets/questions_klasse_e.json"

MATH = re.compile(r"[\U0001D400-\U0001D7FF]")

# Korrigierte Antworten in JSON-Reihenfolge (Index = Position in "antworten").
# Der Index mit der richtigen Antwort bleibt unveraendert.
ANSWER_FIXES = {
    # EB504: A-PDF U=√(P·R) / B U=R·P / C U=√(P/R) / D U=P/R
    "EB504": [  # richtig: 2
        "U = √(P / R)",
        "U = P / R",
        "U = √(P · R)",
        "U = R · P",
    ],
    # EB505: A I=√(P/R); U=√(P·R) / B I=√(P·R); U=√(P/R) / C I=√(R/P); U=√(P·R) / D I=√P/R; U=√P·R
    "EB505": [  # richtig: 0
        "I = √(P / R); U = √(P · R)",
        "I = √(P · R); U = √(P / R)",
        "I = √(R / P); U = √(P · R)",
        "I = √P / R; U = √P · R",
    ],
    # EB506: A R=U²/P; R=P/I² / B R=P/U²; R=P·I² / C R=U²·I; R=P/I² / D R=U²/P; R=P·I²
    "EB506": [  # richtig: 3
        "R = P / U²; R = P · I²",
        "R = U² / P; R = P · I²",
        "R = U² · I; R = P / I²",
        "R = U² / P; R = P / I²",
    ],
    # ED101: A 5·U2 / B U2/5 / C 6·U2 / D U2/6
    "ED101": [  # richtig: 0
        "U1 = 5 · U2",
        "U1 = 6 · U2",
        "U1 = U2 / 6",
        "U1 = U2 / 5",
    ],
    # ED102: A U2/6 / B 6·U2 / C U2/5 / D 5·U2
    "ED102": [  # richtig: 3
        "U1 = 5 · U2",
        "U1 = 6 · U2",
        "U1 = U2 / 5",
        "U1 = U2 / 6",
    ],
    # NB501: A U=R·I / B R=U·I / C R=I/U / D I=R·U
    "NB501": [  # richtig: 1
        "R = U · I",
        "U = R · I",
        "R = I / U",
        "I = R · U",
    ],
    # NB502: A I=U/R / B R=U·I / C R=I/U / D I=R·U
    "NB502": [  # richtig: 0
        "I = U / R",
        "R = I / U",
        "R = U · I",
        "I = R · U",
    ],
    # NB503: A R=U/I / B R=U·I / C R=I/U / D I=R·U
    "NB503": [  # richtig: 1
        "R = U · I",
        "R = U / I",
        "I = R · U",
        "R = I / U",
    ],
}

# Textstellen (nach der Normalisierung), in denen die zerfallenen Formeln
# auch in der Erklaerung zitiert wurden.
TEXT_FIXES = [
    # ED102: verlorener Bruchstrich im Fragetext
    ("wenn R1 = 1 6 von R2 ist", "wenn R1 = 1/6 von R2 ist"),
    # Erklaerungen: zitierte Formeln lesbar machen
    (
        "Richtig ist: R= U2 P; R= P I2 — also R = U²/P und R = P/I².",
        "Richtig ist: R = U² / P; R = P / I².",
    ),
    ("Richtig ist: U1 = 5 ⋅U2.", "Richtig ist: U1 = 5 · U2."),
    ("U1 = 6 ⋅U2 addiert", "U1 = 6 · U2 addiert"),
    ("U1 = U2 6 und U1 = U2 5 vertauschen", "U1 = U2 / 6 und U1 = U2 / 5 vertauschen"),
    (
        "Richtig ist: U1 = U2 6, also ein Sechstel",
        "Richtig ist: U1 = U2 / 6, also ein Sechstel",
    ),
    ("U1 = 6 ⋅U2 und U1 = 5 ⋅U2 drehen", "U1 = 6 · U2 und U1 = 5 · U2 drehen"),
    ("U1 = U2 5 setzt ein Fünftel", "U1 = U2 / 5 setzt ein Fünftel"),
    ("Richtig ist: U= R⋅I — also U = R·I.", "Richtig ist: U = R · I."),
    ("Richtig ist: I= U R — also I = U/R.", "Richtig ist: I = U / R."),
    ("Richtig ist: R= U I — also R = U/I.", "Richtig ist: R = U / I."),
    # EG502: Abstand nach dem Operator ergaenzen
    ("−P_Verluste", "− P_Verluste"),
    ("⋅P_Verluste", "⋅ P_Verluste"),
]


def _is_math(ch: str) -> bool:
    return bool(MATH.match(ch))


def normalize_math(text: str) -> str:
    """Schreibt Mathe-Alphanumerik in normale Buchstaben um.

    Aufeinanderfolgende Mathe-Zeichen bilden einen Index (𝑈𝐵𝐸 -> U_BE),
    ein Mathe-Zeichen direkt vor normalem Text wird mit '_' abgetrennt
    (𝑃EIRP -> P_EIRP).
    """
    if not text or not MATH.search(text):
        return text
    out = []
    i = 0
    n = len(text)
    while i < n:
        ch = text[i]
        if _is_math(ch):
            j = i
            while j < n and _is_math(text[j]):
                j += 1
            base = unicodedata.normalize("NFKC", text[i:j])
            nxt = text[j] if j < n else ""
            if len(base) > 1:
                out.append(base[0] + "_" + base[1:])
            elif nxt.isalpha():
                out.append(base + "_")
            else:
                out.append(base)
            i = j
        else:
            out.append(ch)
            i += 1
    return "".join(out)


def main() -> None:
    with open(JSON_PATH, encoding="utf-8") as f:
        questions = json.load(f)

    by_id = {q["id"]: q for q in questions}
    text_fixes_applied = 0
    math_fields = 0

    for q in questions:
        # 1) Mathe-Alphanumerik normalisieren
        for field in ("frage_text", "erklaerung"):
            value = q.get(field) or ""
            new_value = normalize_math(value)
            if new_value != value:
                q[field] = new_value
                math_fields += 1
        antworten = q.get("antworten") or []
        for k, answer in enumerate(antworten):
            new_answer = normalize_math(answer)
            if new_answer != answer:
                antworten[k] = new_answer
                math_fields += 1

        # 2) Textstellen-Fixes
        for field in ("frage_text", "erklaerung"):
            value = q.get(field) or ""
            new_value = value
            for old, new in TEXT_FIXES:
                if old in new_value:
                    new_value = new_value.replace(old, new)
            if new_value != value:
                q[field] = new_value
                text_fixes_applied += 1

    # 3) Formel-Antworten explizit setzen
    for qid, answers in ANSWER_FIXES.items():
        q = by_id[qid]
        assert len(q["antworten"]) == 4, f"{qid}: erwartete 4 Antworten"
        q["antworten"] = list(answers)

    with open(JSON_PATH, "w", encoding="utf-8") as f:
        json.dump(questions, f, ensure_ascii=False, indent=2)

    print(f"Fragen gesamt: {len(questions)}")
    print(f"normalisierte Felder: {math_fields}")
    print(f"Textstellen-Fixes: {text_fixes_applied}")
    print(f"Formel-Antworten gesetzt: {len(ANSWER_FIXES)} Fragen")

    # Kontrolle
    rest = [q["id"] for q in questions if MATH.search(json.dumps(q, ensure_ascii=False))]
    print("Fragen mit verbliebenen Mathe-Zeichen:", len(rest), rest)
    for qid in sorted(ANSWER_FIXES):
        q = by_id[qid]
        print(f"\n{qid} (richtig: {'ABCD'[q['richtige_antwort']]})")
        for i, a in enumerate(q["antworten"]):
            mark = "*" if i == q["richtige_antwort"] else " "
            print(f"  {mark}{'ABCD'[i]}: {a}")


if __name__ == "__main__":
    main()
