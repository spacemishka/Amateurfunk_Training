# Amateurfunk Training – Klasse E

> **Die kostenlose, werbefreie Lern-App für die deutsche Amateurfunk-Prüfung Klasse E.**  
> Entwickelt mit Kotlin & Jetpack Compose. Vollständig Open Source.

---

## Features

| Feature | Beschreibung |
|---|---|
| 📚 **Fragenkatalog** | Alle 1034 offiziellen BNetzA-Prüfungsfragen für Klasse E (204 Vorschriften + 172 Betrieb + 658 Technik) inkl. Schaltbildern & Diagrammen |
| 🔍 **Fragensuche** | Schnelle Suche nach Frage-ID (z. B. `EI502`) oder Stichworten mit direktem Übungsstart |
| 🃏 **Leitner-System** | Intelligentes Karteikarten-Lernen mit 5 Boxen (Spaced Repetition), Lesezeichen & Problemfragen |
| 🎯 **Prüfungssimulation** | Realistische BNetzA-Prüfung mit Timer, Prüfungsreife-Indikator, Auswertung & Fehlertraining |
| 📖 **Themenlexikon** | Alle Themengebiete als strukturierte Kurzartikel mit direkter Verknüpfung zu passenden Fragen |
| 📐 **Formelsammlung & Tabellen** | Nachschlagewerk für Formeln, Q-Schlüssel, Landeskenner, Klasse-E-Bandplan & Vorschriften |
| 🧮 **Formel-Rechner** | Interaktiver Rechner mit Prüfungs-Presets (Ohmsches Gesetz, dB, Wellenlänge $\lambda$, Dipol) |
| 🔤 **ITU-Buchstabier-Trainer** | Interaktives Quiz zum ICAO/ITU-Alphabet (Einzelbuchstaben & Rufzeichen buchstabieren) |
| 🌍 **Länderkenner-Trainer** | Interaktives Quiz für prüfungsrelevante ITU-Präfixe (`BD302–BD318`) in 3 Modi (*Präfix ➔ Land*, *Land ➔ Präfix*, *Kontinent-Check*) |
| 📡 **Morse-Trainer (CW)** | *(Nur Flavour `full`)* Koch-Methode, Gehörlesetraining, WPM-Tempo, Freitext, QSO-Simulator & Minispiele |
| 📊 **Lernstatistik** | Fortschrittsübersicht pro Fachgebiet, Lernstreak und Prüfungshistorie |
| 💾 **Backup & Restore** | Export/Import des kompletten Lernstands als JSON (SAF, kein Cloud-Zwang) |
| ♿ **Barrierefreiheit & Tablet** | Große Touch-Targets, dynamische Schriftgrößen, Kontrast-optimiertes UI & adaptives Zweispalten-Layout |

### Product Flavors (Editionen)

Die App wird in zwei Editionen gebaut:
- **`standard`** (`com.spacemishka.app.amateurfunktraining`): Kompakte Prüfungsvorbereitung für Klasse E.
- **`full`** (`com.spacemishka.app.amateurfunktraining.full`): Enthält zusätzlich den vollständigen CW-/Morse-Trainer (`FEATURE_MORSE = true`).

---

## Screenshots

> *App auf Android-Gerät oder Emulator starten – keine Screenshots im Repository.*

---

## Technologie-Stack

- **Sprache:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Persistenz:** SQLite (via `AmateurfunkDbHelper`) sowie Room (für den Morse-Trainer im `full`-Flavour)
- **Serialisierung:** `kotlinx.serialization`
- **Architektur:** MVVM mit Repository-Pattern
- **Minimum Android:** API 31 (Android 12)
- **Target Android:** API 37

---

## Schnellstart

### Voraussetzungen

- Android Studio Ladybug (2024.2) oder neuer
- Android SDK 37
- JDK 17

### Repository klonen & bauen

```bash
git clone https://github.com/spacemishka/amateurfunk-training.git
cd amateurfunk-training
./gradlew assembleStandardDebug assembleFullDebug
```

Die APKs liegen nach dem Build unter:
```
app/build/outputs/apk/standard/debug/app-standard-debug.apk
app/build/outputs/apk/full/debug/app-full-debug.apk
```

### Auf Gerät/Emulator installieren

```bash
# Beide Flavors installieren
./gradlew installStandardDebug installFullDebug
```

---

## Tests ausführen

```bash
# Unit-Tests
./gradlew test

# Instrumented Tests (Gerät/Emulator erforderlich)
./gradlew connectedAndroidTest
```

---

## Release-Builds (CI/CD)

Bei jedem Git-Tag im Format `vMAJOR.MINOR.PATCH` wird automatisch eine
Release-APK kompiliert und als GitHub/GitLab-Release veröffentlicht.

```bash
# Neues Release erstellen
git tag -a v1.6.0 -m "Release 1.6.0"
git push origin v1.6.0
```

Die Pipeline führt automatisch durch:
1. Unit-Tests (`./gradlew test`)
2. `assembleRelease` für beide Flavors (`standard` & `full`) mit versioniertem APK-Namen
3. Optionale APK-Signierung (mit Keystore-Secrets oder automatischem CI-Schlüssel)
4. Release-Asset-Upload (`AmateurfunkTraining-<version>-standard.apk` & `AmateurfunkTraining-<version>-full.apk`)

Details: [`.github/workflows/release.yml`](.github/workflows/release.yml) &
[`.gitlab-ci.yml`](.gitlab-ci.yml)

---

## Beitragen

Beiträge sind willkommen! Bitte beachte die **Upstream-Contribution-Pflicht**
aus der [Lizenz](LICENSE.md) (Abschnitt 3.5):

1. **Fork** des Repositories erstellen
2. **Feature-Branch** anlegen: `git checkout -b feature/mein-beitrag`
3. Änderungen implementieren und **testen** (`./gradlew test`)
4. **Pull Request** (GitHub) oder **Merge Request** (GitLab) öffnen

Bitte beschreibe im PR/MR klar, was geändert wurde und warum.

### Code-Stil

- Kotlin-Konventionen gemäß [kotlinlang.org/docs/coding-conventions.html](https://kotlinlang.org/docs/coding-conventions.html)
- Jetpack Compose Best Practices
- Neue Features mit Unit-Tests absichern

---

## Projektstruktur

```
app/src/main/java/…/amateurfunktraining/
├── core/
│   ├── backup/        # BackupManager (Export/Import)
│   ├── calculator/    # Formelrechner-Logik
│   ├── data/          # Repositories (SQLite, Assets, InMemory)
│   ├── exam/          # Prüfungssimulations-Engine
│   ├── leitner/       # Leitner-Berechnung & Lernstreak
│   └── model/         # Domänenmodelle & DTOs
├── feature/
│   ├── home/          # Startseite & Lernfortschritt
│   ├── practice/      # Leitner-Karteikarten- & Fehlertraining
│   ├── exam/          # Prüfungssimulation
│   ├── search/        # Fragen- & ID-Suche
│   ├── topic/         # Themenlexikon
│   ├── reference/     # Formelsammlung, Q-Codes, Landeskenner, Bandplan & Vorschriften
│   ├── calculator/    # Formel- & Einheitenrechner
│   ├── phonetic/      # ITU-Buchstabier-Trainer
│   ├── prefix/        # Länderkenner-Trainer
│   ├── morse/         # CW-/Morse-Trainer (Flavour `full`)
│   ├── onboarding/    # Einführungsdialog
│   └── settings/      # Einstellungen & Backup
└── ui/                # Theme & adaptives Tablet-/Smartphone-Layout
```

---

## Lizenz

Dieses Projekt steht unter der
**[Non-Commercial Open Source License (NC-OSL) v1.1](LICENSE.md)**.

- ✅ Kostenlose Nutzung für immer
- ✅ Quellcode einsehen, lernen, modifizieren
- ✅ Weitergabe unter gleicher Lizenz
- ❌ Keine kommerzielle Nutzung (kein Verkauf, keine Werbung, keine kostenpflichtigen Dienste)
- 🔄 Weiterentwicklungen müssen als PR/MR an dieses Projekt zurückgegeben werden

Copyright © 2024–present spacemishka and contributors
