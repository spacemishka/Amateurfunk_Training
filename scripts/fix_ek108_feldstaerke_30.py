"""
Erklaert die 30 in der Feldstaerke-Formel E = Wurzel(30 * EIRP) / d.

Der Faktor 30 fiel beim Lernen aus dem Nichts: EK108 rechnete
    s = √(30 · EIRP) / E = √(30 · 652) / 28 ≈ 5,0 m
ohne zu sagen, woher die 30 kommt. Herleitung (Freiraum, isotroper Strahler):
    Leistungsdichte   S = EIRP / (4 · pi · s²)
    ebene Welle       S = E² / (120 · pi · Ohm)      (120·pi ≈ 377 Ohm)
    gleichsetzen      E² = (120·pi / 4·pi) · EIRP / s² = 30 · EIRP / s²
Die 30 ist also 120·pi / 4·pi.

Mit erledigt:
  - Formelsammlung: G wurde dort als "Bezug Halbwellendipol" beschrieben,
    die 30 gilt aber fuer die EIRP (isotrop). Beschreibung korrigiert und
    die Herleitung ergaenzt.
  - PDF-Zahlenartefakte: EK108 "7, 5 dBd" -> "7,5 dBd",
    EG506 "(Faktor 1, 64)" -> "(Faktor 1,64)".
"""
import json

QUESTIONS = "app/src/main/assets/questions_klasse_e.json"
FORMULAS = "app/src/main/assets/formulas_klasse_e.json"

HERLEITUNG = (
    "Woher die 30 kommt: Im Abstand s verteilt sich die Leistung EIRP gleichmäßig auf eine "
    "Kugeloberfläche von 4π · s², die Leistungsdichte ist also S = EIRP / (4π · s²). In einer "
    "ebenen Welle hängen Leistungsdichte und Feldstärke über S = E² / (120π Ω) zusammen, mit "
    "120π Ω ≈ 377 Ω als Wellenwiderstand des Freiraums. Gleichsetzen: "
    "E² / (120π Ω) = EIRP / (4π · s²)  →  E² = (120π / 4π) · EIRP / s² = 30 · EIRP / s². "
    "Die 30 ist also der Quotient 120π / 4π; nach s umgestellt bleibt s = √(30 · EIRP) / E. "
    "Wichtig: Die 30 gilt für die EIRP, also für den Gewinn in dBi. Mit ERP (Bezug Dipol) "
    "lautet der Faktor 30 · 1,64 ≈ 49,2."
)

TEXT_FIXES = [
    # EK108: PDF-Artefakt in der Frage
    ("Gewinn von 7, 5 dBd", "Gewinn von 7,5 dBd"),
    # EG506: PDF-Artefakt in der Frage
    ("(Faktor 1, 64)", "(Faktor 1,64)"),
]

# Anker: Ende des Rechnung-Absatzes von EK108
EK108_ANKER = "≈ 139,9 / 28 ≈ 5,0 m.\n\n"

ALT_BESCHREIBUNG = (
    '"beschreibung": "E = Feldstärke, P = in die Antenne eingekoppelte Leistung (W), '
    'G = Antennengewinn (Bezug Halbwellendipol), d = Entfernung (m). '
    'Gilt für die Freiraumausbreitung im Fernfeld ab d > λ/(2π).",'
)
NEUE_BESCHREIBUNG = (
    '"beschreibung": "E = Feldstärke (V/m), P = in die Antenne eingekoppelte Leistung (W), '
    'G = Antennengewinn als Faktor bezogen auf den Kugelstrahler (isotrop), also '
    '10^(G[dBi]/10) — ein Dipol hat 2,15 dBi = Faktor 1,64; P · G ist die EIRP. '
    'd = Entfernung (m). Gilt für die Freiraumausbreitung im Fernfeld ab d > λ/(2π). '
    'Die 30 ist 120π / 4π: Leistungsdichte EIRP / (4π · d²) gleichgesetzt mit E² / (120π Ω).",'
)
ALT_G = '        "name": "Antennengewinn",'
NEUES_G = '        "name": "Antennengewinn (Faktor, Bezug isotrop)",'
ALT_TIPP = '"pruefungs_tipp": "Im Fernfeld fällt die Feldstärke umgekehrt proportional mit der Entfernung (1/d) – Verdopplung der Entfernung halbiert E."'
NEUER_TIPP = (
    ALT_TIPP[:-1]
    + ' Die 30 in der Formel ist 120π / 4π und gilt für die EIRP (Gewinn in dBi); '
      'mit ERP (Bezug Dipol) wäre der Faktor 30 · 1,64 ≈ 49,2."'
)

# String-Patch auf der Rohdatei: json.dump wuerde die kompakten Einzeiler
# in "variablen" (z. B. { "symbol": "U", ... }) umformatieren -> 200 Zeilen Rauschen.
FORMULA_TEXT_FIXES = [
    (ALT_BESCHREIBUNG, NEUE_BESCHREIBUNG),
    (ALT_G, NEUES_G),
    (ALT_TIPP, NEUER_TIPP),
]


def main() -> None:
    with open(QUESTIONS, encoding="utf-8") as f:
        questions = json.load(f)
    by_id = {q["id"]: q for q in questions}

    # 1) Zahlenartefakte
    for old, new in TEXT_FIXES:
        hits = 0
        for q in questions:
            for field in ("frage_text", "erklaerung"):
                value = q.get(field) or ""
                if old in value:
                    q[field] = value.replace(old, new)
                    hits += 1
                    print(f"{q['id']} {field}: {old!r} -> {new!r}")
        if hits == 0:
            print(f"Artefakt nicht mehr gefunden (schon korrigiert): {old!r}")

    # 2) EK108: Herleitung der 30 einfuegen
    ek108 = by_id["EK108"]
    erk = ek108["erklaerung"]
    if "Woher die 30 kommt" in erk:
        print("EK108: Herleitung schon vorhanden")
    else:
        assert erk.count(EK108_ANKER) == 1, "Anker im EK108-Erklaerungstext nicht eindeutig"
        ek108["erklaerung"] = erk.replace(EK108_ANKER, EK108_ANKER + HERLEITUNG + "\n\n")
        print("EK108: Herleitung der 30 ergaenzt")

    with open(QUESTIONS, "w", encoding="utf-8") as f:
        json.dump(questions, f, ensure_ascii=False, indent=2)

    # 3) Formelsammlung: String-Patch auf der Rohdatei (siehe FORMULA_TEXT_FIXES)
    with open(FORMULAS, encoding="utf-8", newline="") as f:
        raw = f.read()
    patched = 0
    for old, new in FORMULA_TEXT_FIXES:
        if new in raw:
            continue
        assert raw.count(old) == 1, f"Anker nicht eindeutig: {old[:70]!r}"
        raw = raw.replace(old, new)
        patched += 1
    if patched:
        with open(FORMULAS, "w", encoding="utf-8", newline="") as f:
            f.write(raw)
        print(f"Formelsammlung: {patched} Stellen gepatcht")
    else:
        print("Formelsammlung: schon aktuell")

    print("\nEK108-Frage:", by_id["EK108"]["frage_text"][:120], "...")
    print("\nEK108-Erklaerung:")
    print(by_id["EK108"]["erklaerung"])


if __name__ == "__main__":
    main()
