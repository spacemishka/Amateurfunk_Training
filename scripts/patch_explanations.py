"""Ersetzt den generischen Erklaerungs-Stub durch echte Erklaerungstexte.

Hintergrund:
    scripts/extract_bnetza_questions.py schreibt für jede Frage denselben
    Platzhalter als Erklaerung ("Offizielle BnetzA-Prüfungsfrage (ID). Die als
    fachlich korrekt festgelegte Musterlösung lautet: ..."). Der Erklaerungsbild-
    Schirm in der App ist damit für fast alle 1034 Fragen inhaltlich leer.

    Dieses Skript hinterlegt gezielte, nachgerechnete Erklaerungen pro Frage.
    Nur Fragen, die hier wirklich stehen, werden touched - der Rest bleibt am
    Stub. Idempotent: Mehrfachausfuehrung aendert nichts weiter.

    Rechenweg-Nachbau: Die Zahlen einer Rechenaufgabe werden im Skript gegen die
    Musterlösung geprueft (see ASSERTIONS), damit ein Tippfehler im Erklaerungs-
    Text nicht unbemerkt shipped.

Aufruf:
    python scripts/patch_explanations.py            # Trockenlauf
    python scripts/patch_explanations.py --apply    # Schreiben
"""

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
QUESTIONS = ROOT / "app/src/main/assets/questions_klasse_e.json"

# ---------------------------------------------------------------------------
# Elektronik: Vorwiderstand für Z-Diode (EC521)
#
# Gegeben: U_E = 13,8 V, U_Z = 5 V, I_Z = 30 mA, Ausgang unbelastet.
# U_R = 13,8 - 5 = 8,8 V; R_V = 8,8 V / 0,03 A = 293,3 Ohm -> "ca. 293 Ohm".
# Der Stroemungsweg ist trivial: bei unbelastetem Ausgang kann der Strom nur
# durch die Z-Diode abfliessen, also I_R = I_Z.
#
# Der Lockstoff "ca. 460 Ohm" entsteht, wenn man die Diodenspannung vergisst:
# 13,8 V / 30 mA = 460 Ohm. Genau das ist die Rechnung, die Erklaerung muss
# die Differenz (U_E - U_Z) herausarbeiten.
# ---------------------------------------------------------------------------
EXPLANATIONS: dict = {
    "EC521": (
        "Rechnung: Der Vorwiderstand muss die Differenz zwischen Betriebs"
        "spannung und Z-Spannung aufnehmen: U_R = 13,8 V − 5 V = 8,8 V. Bei "
        "unbelastetem Ausgang kann der Strom nur über die Z-Diode abfließen, "
        "also fließt durch R_V genau I_Z = 30 mA. Damit R_V = U_R / I_Z = "
        "8,8 V / 0,03 A ≈ 293 Ω (Musterlösung: ca. 293 Ω).\n\n"
        "Täuschender Fehler: 13,8 V / 30 mA = 460 Ω — hier fehlt der Abzug "
        "der 5 V Z-Spannung; genau daher rührt die Antwort „ca. 460 Ω“.\n\n"
        "Auslegung: P_R = U_R · I_Z = 8,8 V · 0,03 A ≈ 0,26 W, also mindestens "
        "0,5 W Nennleistung. Die Z-Diode muss dabei dauerhaft P_Z = U_Z · I_Z = "
        "5 V · 30 mA = 0,15 W aushalten."
    ),
    # -----------------------------------------------------------------------
    # EC306: Spuleninduktivität Länge-abhaengig (L proportional 1/l)
    "EC306": (
        "Rechnung: Die Induktivität einer Spule ist L = µ₀ · µᵣ · N² · A / l — "
        "sie ist umgekehrt proportional zur Länge l. Gleiche Windungszahl N, "
        "gleicher Querschnitt A und gleiche Umgebung (also gleiches µᵣ) bedeuten: "
        "doppelte Länge → halbe Induktivität. 12 µH / 2 = 6 µH.\n\n"
        "Anschaulich: Bei doppelter Länge verteilt sich dieselbe Windungszahl auf "
        "die doppelte Strecke, die Windungsdichte halbiert sich — und mit ihr das "
        "Magnetfeld pro Längeneinheit.\n\n"
        "Merke: L wächst mit dem QUADRAT der Windungszahl, sinkt aber nur linear "
        "mit der Länge. 48 µH (doppelte Länge verdoppelt) und 24 µH sind die "
        "typischen Fehlschlüsse."
    ),
    # -----------------------------------------------------------------------
    # EC401: U2 = U1 / n bei n = 15:1
    "EC401": (
        "Rechnung: Beim Übertrager gilt U₁ / U₂ = N₁ / N₂ = n. Bei n = 15:1 und "
        "230 V an der Primärwicklung ist U₂ = 230 V / 15 ≈ 15,3 V — also "
        "„etwa 15 V“ zwischen a und b.\n\n"
        "Der Übertrager übersetzt die Spannung im Windungsverhältnis: 15:1 "
        "bedeutet 15-fach mehr Windungen auf der Primärseite, daher ist die "
        "Sekundärspannung 15-mal kleiner.\n\n"
        "Fallstricke: Die übrigen Werte passen zu anderen Verhältnissen — "
        "z. B. 230 V / 20 ≈ 11,5 V („etwa 11 V“) oder zu einer verrechneten "
        "Richtung („etwa 1 V“)."
    ),
    # -----------------------------------------------------------------------
    # EC402: N1 = 5 * N2 -> U2 = U1 / 5
    "EC402": (
        "Rechnung: N₁ = 5 · N₂, also gilt U₂ = U₁ · N₂ / N₁ = U₁ / 5 = "
        "230 V / 5 = 46 V.\n\n"
        "Die Sekundärwicklung hat nur ein Fünftel der Windungen der Primärseite — "
        "die Spannung teilt sich im gleichen Verhältnis.\n\n"
        "Fallstricke: 1150 V ist 230 V · 5 (Verhältnis vertauscht, also ein "
        "Hochsetz-Übertrager); 9,2 V ist 230 V / 25 und 23 V ist 230 V / 10 — "
        "beide nehmen ein falsches Windungsverhältnis an."
    ),
    # -----------------------------------------------------------------------
    # EC403: N2 = N1 * U2 / U1
    "EC403": (
        "Rechnung: Aus U₁ / U₂ = N₁ / N₂ folgt N₂ = N₁ · U₂ / U₁ = "
        "600 · 11,5 V / 230 V = 30 Windungen.\n\n"
        "Kontrolle: 600 / 30 = 20 und 230 V / 11,5 V = 20 — beide Verhältnisse "
        "stimmen, die Rechnung ist konsistent.\n\n"
        "Fallstricke: 20 Windungen ist das Verhältnis U₁/U₂ selbst (nicht die "
        "Windungszahl); 52 Windungen entsteht, wenn man 600 / 11,5 rechnet."
    ),
    # -----------------------------------------------------------------------
    # EC404: N2 = N1 * U2 / U1 (Hochsetzung)
    "EC404": (
        "Rechnung: N₂ = N₁ · U₂ / U₁ = 150 · 180 V / 45 V = 600 Windungen.\n\n"
        "Kontrolle: 180 V / 45 V = 4, also muss die Sekundärwicklung viermal so "
        "viele Windungen haben wie die Primärwicklung: 150 · 4 = 600.\n\n"
        "Fallstricke: 38 Windungen wäre der umgekehrte Weg (150 · 45 / 180), also "
        "eine Spannungssenkung; 30 und 850 Windungen passen zu keinem der beiden "
        "Verhältnisse."
    ),
    # -----------------------------------------------------------------------
    # EC515: LED-Vorwiderstand R = (Uq - Uf) / I
    "EC515": (
        "Rechnung: Der Vorwiderstand muss nur die Differenz zwischen "
        "Quellspannung und Durchlassspannung der LED aufnehmen: "
        "U_R = 5,0 V − 1,4 V = 3,6 V. Bei I = 20 mA = 0,020 A ist "
        "R = U_R / I = 3,6 V / 0,020 A = 180 Ω.\n\n"
        "Auslegung: P_R = U_R · I = 3,6 V · 0,020 A = 72 mW — ein üblicher "
        "0,25-W-Widerstand reicht. 180 Ω ist zudem ein E24-Standardwert; wer "
        "150 Ω nimmt, erhöht den Strom auf 24 mA.\n\n"
        "Fallstricke: 250 Ω ist 5,0 V / 0,020 A (die 1,4 V LED-Spannung nicht "
        "abgezogen); 70 Ω ist 1,4 V / 0,020 A (umgekehrt nur die LED "
        "betrachtet); 320 Ω wäre 3,6 V / 11,25 mA."
    ),
    # -----------------------------------------------------------------------
    # EC610: UBE-Schwelle für leitenden Transistor
    "EC610": (
        "Rechnung/Begründung: Die Basis-Emitter-Strecke ist eine Diode. Sie "
        "leitet erst ab ca. 0,6 V (Silizium) — darunter bleibt der Transistor "
        "gesperrt, oberhalb fließt der Basisstrom und der Transistor geht in "
        "den leitenden Zustand. Gesucht ist also U_BE ≈ +0,6 V (Antwort \u201e0,6 V\u201c).\n\n"
        "Vorzeichen: +0,6 V gilt für den npn-Transistor (Basis positiver als "
        "Emitter); beim pnp-Transistor ist es −0,6 V. 0 V lässt jeden "
        "Transistor sperren, daher ist „0 V“ falsch.\n\n"
        "Merke: Germanium liegt schon bei ca. 0,2–0,3 V — in Prüfungsfragen "
        "wird ohne Angabe immer Silizium mit ca. 0,6–0,7 V gerechnet."
    ),
}

# Zahlenprobe: (qid, Pruefzahl-Parameter, erwartetes Ergebnis) - wird gegen die
# im Erklaerungstext genannten Werte gespiegelt, damit Text und Rechnung
# zueinander gehoeren.
ASSERTIONS = {
    "EC521": lambda: {
        "U_R": 13.8 - 5.0,                       # 8,8 V
        "R_V": (13.8 - 5.0) / 0.030,             # 293,3 Ohm
        "R_V_falsch": 13.8 / 0.030,              # 460 Ohm (Lockstoff)
        "P_R": (13.8 - 5.0) * 0.030,             # 0,264 W
        "P_Z": 5.0 * 0.030,                      # 0,15 W
    },
    "EC306": lambda: {"L2": 12.0 / 2.0},         # 6 uH (L ~ 1/l)
    "EC401": lambda: {"U2": 230.0 / 15.0},       # 15,33 V
    "EC402": lambda: {"U2": 230.0 / 5.0},        # 46 V
    "EC403": lambda: {"N2": 600.0 * 11.5 / 230.0},   # 30 Windungen
    "EC404": lambda: {"N2": 150.0 * 180.0 / 45.0},   # 600 Windungen
    "EC515": lambda: {"R": (5.0 - 1.4) / 0.020,  # 180 Ohm
                      "P_R": (5.0 - 1.4) * 0.020},   # 72 mW
    "EC610": lambda: {"U_BE": 0.6},              # Si-Schwelle
}

# Der gerechnete Wert muss zur als korrekt markierten Antwort passen:
# qid -> (zu pruefender Schluessel aus ASSERTIONS, relative Toleranz).
# So laeuft das Skript nur durch, wenn Erklaerung, Rechnung und Moeglichkeit
# sich wirklich auf denselben Zahlenwert einigen.
ANSWER_CHECK = {
    "EC521": ("R_V", 0.02),
    "EC306": ("L2", 0.02),
    "EC401": ("U2", 0.05),
    "EC402": ("U2", 0.02),
    "EC403": ("N2", 0.02),
    "EC404": ("N2", 0.02),
    "EC515": ("R", 0.02),
    "EC610": ("U_BE", 0.02),
}

NUM_RE = re.compile(r"(\d+(?:[.,]\d+)?)")


def answer_number(text: str):
    """Erste Zahl einer Antwortmoeglichkeit, Komma -> Punkt."""
    m = NUM_RE.search(text.replace("\u2009", " "))
    return float(m.group(1).replace(",", ".")) if m else None


def main() -> int:
    apply = "--apply" in sys.argv

    questions = json.loads(QUESTIONS.read_text(encoding="utf-8"))
    by_id = {q.get("id"): q for q in questions}

    # 1) Rechnung nachbauen und gegen die markierte Antwort pruefen.
    failures = []
    for qid, check in ASSERTIONS.items():
        values = check()
        print(f"{qid} nachgerechnet: "
              + ", ".join(f"{k}={v:.4g}" for k, v in values.items()))

        q = by_id.get(qid)
        if q is None:
            failures.append(f"{qid}: nicht in den Assets")
            continue
        if qid not in ANSWER_CHECK:
            continue
        key, tol = ANSWER_CHECK[qid]
        expected = values[key]
        correct = q["antworten"][q["richtige_antwort"]]
        found = answer_number(correct)
        if found is None:
            failures.append(f"{qid}: Antwort '{correct}' ohne Zahl")
        elif abs(found - expected) > tol * expected:
            failures.append(
                f"{qid}: Rechnung {key}={expected:.4g}, "
                f"markierte Antwort '{correct}' = {found:g}")
        else:
            print(f"  {qid}: {key}={expected:.4g} deckt sich mit "
                  f"'{correct}'")

        # Der Erklaerungstext muss den gerechneten Wert auch nennen.
        text = EXPLANATIONS.get(qid, "")
        if text:
            numbers = [float(m.group(0).replace(",", "."))
                       for m in NUM_RE.finditer(text)]
            if not any(abs(n - expected) <= tol * expected
                       for n in numbers):
                failures.append(
                    f"{qid}: Wert {expected:g} kommt im Erklaerungstext "
                    f"nicht vor")

    if failures:
        print("\nPRUEFFEHLER:")
        for f in failures:
            print("  -", f)
        return 1

    # 2) Erklaerungen schreiben.
    patched, missing = [], []
    for qid, text in EXPLANATIONS.items():
        q = by_id.get(qid)
        if q is None:
            missing.append(qid)
            continue
        if q.get("erklaerung") == text:
            continue
        q["erklaerung"] = text
        patched.append(qid)

    print(f"Erklaerung ersetzt: {len(patched)} "
          f"({', '.join(patched) or '-'})")
    if missing:
        print(f"FEHLT in den Assets: {', '.join(missing)}")
        return 1
    if not apply:
        print("\nTrockenlauf - mit --apply schreiben.")
        return 0

    QUESTIONS.write_text(json.dumps(questions, ensure_ascii=False, indent=2),
                         encoding="utf-8")
    print("Gespeichert:", QUESTIONS.name)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())