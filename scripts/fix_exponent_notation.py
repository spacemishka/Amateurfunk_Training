"""
Schreibt flache Zehnerpotenzen in richtige Hochzahlen um.

Beim PDF-Import verlor der Exponent seine Hochstellung:
    '42 ⋅103 A.'   statt   '42 · 10³ A.'
    '42 ⋅10−3 A.'  statt   '42 · 10⁻³ A.'
Damit liest sich die Antwort wie „42 · 103" bzw. „42 · 10-3" — die Frage
ist nicht eindeutig zu beantworten. Betroffen: EA108-EA114 (Antworten,
Fragetexte und die Erklaerungen, die die Antworten woertlich zitieren).

Ausserdem mit erledigt:
  - Malzeichen vereinheitlicht (⋅ -> ·)
  - Artefakt "4, 2" -> "4,2" (EA110)
  - Einheit an der Hochzahl abgetrennt ("10²Ω" -> "10² Ω", EA112)
"""
import json
import re

JSON_PATH = "app/src/main/assets/questions_klasse_e.json"

# Nur diese Fragen enthalten echte Zehnerpotenzen (globaler Scan: keine weiteren).
TARGET_IDS = ("EA108", "EA109", "EA110", "EA111", "EA112", "EA113", "EA114")

SUP = {"0": "⁰", "1": "¹", "2": "²", "3": "³", "4": "⁴",
       "5": "⁵", "6": "⁶", "7": "⁷", "8": "⁸", "9": "⁹"}


def fix_notation(text: str) -> str:
    if not text:
        return text
    # Malzeichen vereinheitlichen
    text = text.replace("⋅", "·")
    # Zahlen-Artefakt aus dem PDF: "4, 2" -> "4,2"
    text = re.sub(r"(\d),\s+(\d)", r"\1,\2", text)

    # Flacher Exponent NUR direkt nach einem Malzeichen umstellen, damit
    # Hunderter wie "100 µV" unangetastet bleiben.
    def repl(m: re.Match) -> str:
        times, sign, digit = m.group(1), m.group(2), m.group(3)
        return f"{times} 10" + ("⁻" if sign else "") + SUP[digit]

    text = re.sub(r"([·×])\s?10([−\-]?)(\d)(?!\d)", repl, text)

    # Einheit direkt an der Hochzahl abtrennen: "10²Ω" -> "10² Ω"
    text = re.sub(r"(10[⁰¹²³⁴⁵⁶⁷⁸⁹⁻⁺]+)(?=[A-Za-zÄÖÜäöüΩµ])", r"\1 ", text)
    return text


def main() -> None:
    with open(JSON_PATH, encoding="utf-8") as f:
        questions = json.load(f)
    by_id = {q["id"]: q for q in questions}

    changed = 0
    for qid in TARGET_IDS:
        q = by_id[qid]
        for field in ("frage_text", "erklaerung"):
            old = q.get(field) or ""
            new = fix_notation(old)
            if new != old:
                q[field] = new
                changed += 1
        antworten = q.get("antworten") or []
        for k, answer in enumerate(antworten):
            new = fix_notation(answer)
            if new != answer:
                antworten[k] = new
                changed += 1
        print(f"{qid} (richtig: {'ABCD'[q['richtige_antwort']]})")
        for i, a in enumerate(antworten):
            mark = "*" if i == q["richtige_antwort"] else " "
            print(f"  {mark}{'ABCD'[i]}: {a}")
        print(f"  Frage: {q['frage_text']}")
        print(f"  Erklaerung: {q['erklaerung'].splitlines()[0]}")
        print()

    with open(JSON_PATH, "w", encoding="utf-8") as f:
        json.dump(questions, f, ensure_ascii=False, indent=2)

    print(f"geaenderte Felder: {changed}")

    # Kontrolle: in den Zielfragen darf kein flacher Exponent uebrig sein.
    # Hunderter ("100 µV") matchen nicht, weil nach "10" die Ziffer von einer
    # weiteren Ziffer gefolgt waere.
    flat_minus = re.compile(r"10[−\-]\d")
    flat_mul = re.compile(r"[·×]\s?10\d(?!\d)")
    problems = []
    for qid in TARGET_IDS:
        q = by_id[qid]
        blob = " ".join([q["frage_text"], q["erklaerung"], *q["antworten"]])
        for pattern in (flat_minus, flat_mul):
            for m in pattern.finditer(blob):
                problems.append((qid, blob[max(0, m.start() - 10):m.end() + 4]))
    print("verbleibende flache Exponenten in den Zielfragen:", len(problems))
    for qid, snippet in problems[:10]:
        print("  ", qid, repr(snippet))

    # Global: negative Exponenten (10-3) gibt es nur in den Zielfragen
    andere = []
    for q in questions:
        if q["id"] in TARGET_IDS:
            continue
        blob = " ".join([q.get("frage_text") or "", q.get("erklaerung") or ""]
                        + list(q.get("antworten") or []))
        if flat_minus.search(blob):
            andere.append(q["id"])
    print("Fragen ausserhalb der Zielliste mit 10-<Ziffer>:", len(andere), andere)


if __name__ == "__main__":
    main()
