# Integrationskonzept: MorseTrainer in AmateurfunkTraining

## 1. Executive Summary

Ziel ist die nahtlose Einbindung der eigenständigen App **MorseTrainer** (aus `C:\Users\peter\AndroidStudioProjects\MorseTrainer`) in **AmateurfunkTraining** als eigenes Feature-Modul bzw. Feature-Paket (`feature/morse` bzw. `feature/cw`).

Die Lernenden erhalten damit neben Fragebogen-, Prüfungs-, Formel- und Buchstabiertraining ein integriertes Morse-/CW-Modul nach der Koch-Methode inklusive Audiotraining, Freitext-/Wortübungen und Minispielen.

---

## 2. Bestandsaufnahme & Architekturvergleich

| Komponente / Aspekt | AmateurfunkTraining | MorseTrainer |
|---|---|---|
| **Namespace** | `com.spacemishka.app.amateurfunktraining` | `com.spacemishka.app.morsetrainer` |
| **UI-Framework** | Jetpack Compose (Material3) | Jetpack Compose (Material3) |
| **Navigation** | State-basiert in `MainActivity.kt` (`Screen` sealed interface) | Jetpack Navigation Compose (`NavHost`, `rememberNavController`) |
| **Design System** | RadioNavy / RadioBlue Palette (`ui/theme/Color.kt`, `Theme.kt`) | Slate / Dark Navy / Amber Palette (`ThemeBackground = 0xFF0F172A`, Amber) |
| **Datenbank** | SQLiteOpenHelper (`AmateurfunkDbHelper`) + Repository-Muster | AndroidX Room (`MorseDatabase`, Entities: UserProfile, UserStatistic, Achievement) |
| **Build & Compiler** | AGP 9.5.0, Kotlin 2.2.10, SDK 37 (minSdk 31) | AGP 9.2.1, Kotlin 2.2.10, KSP, Room 2.6.1, SDK 36 (minSdk 31) |
| **DI / Lifecycle** | Hand-rolled lazy Singletons in `MainActivity` + `viewModel` factory | AndroidViewModel (`MorseViewModel(application)`), KTX `viewModels()` |
| **Audio-Engine** | Keine Audio-Engine | Low-Level `AudioTrack` PCM 16-Bit Mono (44.1 kHz) mit Sinus-, Rausch- & Fading-Modulation |

---

## 3. Integrationsarchitektur: Drei Varianten

### Option A: Eigenständiges Gradle-Submodul `:feature:morse` (Empfohlen)
* **Konzept:** Auslagerung des MorseTrainer-Codes in ein modulares Gradle-Library-Modul `:feature:morse`.
* **Vorteile:**
  * Saubere Modulgrenzen ohne Namespace-Konflikte.
  * Room und KSP können spezifisch für `:feature:morse` konfiguriert werden, ohne die Kern-App aufzublähen.
  * MorseTrainer bleibt isoliert testbar und separat wartbar.
* **Aufwand:** Mittel (Erstellen von `settings.gradle.kts`-Include und `feature/morse/build.gradle.kts`).

### Option B: Direkte Quelltext-Integration in `:app` (`com.spacemishka.app.amateurfunktraining.feature.morse`)
* **Konzept:** Übernahme der Klassen direkt in das bestehende `:app`-Modul unter einem neuen Feature-Package.
* **Vorteile:**
  * Einfachste Projektstruktur (Single-Module).
  * Direkter Zugriff auf gemeinsame Theme-Komponenten, Backup-Manager und Navigation.
* **Nachteile:**
  * KSP & Room-Plugins müssen in `:app/build.gradle.kts` aktiviert werden.
* **Aufwand:** Gering.

### Option C: Beibehaltung als eigenständige App mit Deep Link / App-to-App Intent
* **Konzept:** Aufruf via Intent / Package Manager.
* **Nachteile:** Getrennte Installationen, kein gemeinsamer Lernstand, schlechte UX für Lernende.

---

## 4. Konkrete Integrationsschritte (Fahrplan für Option A/B)

### 4.1 Build-Konfiguration anpassen
1. **Room & KSP einbinden:**
   * In `gradle/libs.versions.toml`:
     ```toml
     [versions]
     room = "2.6.1"
     ksp = "2.2.10-2.0.2"

     [libraries]
     androidx-room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
     androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
     androidx-room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
     androidx-navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version = "2.8.7" }

     [plugins]
     google-ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
     ```
2. In `app/build.gradle.kts` KSP-Plugin und Room-Dependencies ergänzen.

### 4.2 Code-Struktur & Package-Migration
Zielverzeichnis: `app/src/main/java/com/spacemishka/app/amateurfunktraining/feature/morse/`
* `audio/MorseAudioEngine.kt` (Direkt portierbar; keine externen Abhängigkeiten, reine Kotlin/Android Media API).
* `domain/KochProgressionEngine.kt` (Reine Geschäftslogik: Koch-Reihenfolge, Lesson Promotion, Farnsworth-Zeiten).
* `data/`
  * `database/MorseDatabase.kt`
  * `entity/` (`UserProfile`, `UserStatistic`, `Achievement`)
  * `dao/` (`UserProfileDao`, `UserStatisticDao`, `AchievementDao`)
* `ui/`
  * `MorseViewModel.kt`, `GameViewModels.kt`
  * `screens/` (`MorseHubScreen`, `KochLessonScreen`, `WordTrainingScreen`, `FreeTextScreen`, Minispiele wie `HangmanScreen`, `QsoSimulatorScreen` etc.)
  * Interne Navigation: Eigenes Sub-NavHost für Morse (oder Integration in den Screen-Graph).

### 4.3 Navigations- & UI-Einbindung
1. **Screen-Graph (`MainActivity.kt`):**
   ```kotlin
   sealed interface Screen {
       // ... bestehende Screens
       data object MorseHub : Screen
       data class MorseFeature(val subRoute: String) : Screen
   }
   ```
2. **Dashboard / HomeScreen:**
   * Neuer Dashboard-Kartenblock auf `HomeScreen.kt`:
     * Titel: **"CW / Morse-Trainer (Koch-Methode)"**
     * Anzeige des aktuellen Status (z. B. "Lektion 4: K, M, R, S – 20 WPM").
     * Schnelleinstieg in die nächste Koch-Lektion sowie Link zur Spiel-/Übersichtsseite.
   * Icon: `Icons.Default.Radio` oder Morse-/Wellen-Icon.

### 4.4 Theme- & Design-Differenzierung
* **Farbschema beibehalten:** Der MorseTrainer behält innerhalb seiner Modul-Screens bewusst sein eigenständiges Farbschema zur visuellen Differenzierung vom Fragen- und Prüfungsteil:
  * `ThemeBackground` (`#0F172A` Slate Dark)
  * `ThemeSurface` (`#1E293B` Slate)
  * `ThemeAmber` (`#F59E0B` Amber Accent für Morse-Elemente, Oszilloskop/Visualizer & Highlights)
  * `ThemeGreen` (`#10B981`) & `ThemeRed` (`#EF4444`)
  * `ThemeSlate700` (`#334155`)
* **Kapselung:** Die MorseTrainer-Screens laufen in einem gekapselten `MorseTheme`-Container (`Surface(color = ThemeBackground)`), sodass der AmateurfunkTraining-Hauptteil (RadioNavy/RadioBlue) unberührt bleibt und die visuelle Identität des Morse-Trainers erhalten bleibt.
* **Dashboard-Repräsentation:** Auf dem `HomeScreen` wird die Morse-Kachel mit dem Amber-Akzent (`#F59E0B`) und passendem Morse-Icon visualisiert, um den Wiedererkennungswert und die funktionale Unterscheidung sicherzustellen.

### 4.5 Datenpersistenz & Backup-Zusammenführung
* **Profilbindung:** Morse-Daten können an das bestehende `BackupManager`-Modul angebunden werden:
  * Erweiterung von `AppBackupDto` um ein optionales `morseData: MorseBackupDto?`.
  * `BackupManager.createBackupJson()` exportiert Profile, Statistiken und Achievements via Room-DAOs.
  * Beim Import werden Morse-Stände restauriert oder zusammengeführt.

### 4.6 Lokalisierung & Ressourcen
* MorseTrainer bringt Strings in `de`, `en`, `es`, `fr` mit.
* Übernahme der String-Ressourcen mit Präfix `cw_` oder `morse_` in `values/strings.xml`, `values-de/strings.xml`, `values-es/strings.xml`, `values-fr/strings.xml`, um Kollisionen zu verhindern:
  * Beispiel: `cw_koch_lesson_title`, `cw_wpm_label`, `cw_profile_title`.

---

## 5. Risiken & Mitigationsstrategien

| Risiko | Auswirkung | Mitigation |
|---|---|---|
| **Audio-Latenz & AudioTrack Lifecycle** | Hänger oder Knacken bei Hintergrundwechsel | `MorseAudioEngine.stop()` in `DisposableEffect` / `onDispose` an Lifecycle binden. |
| **KSP & Room Build-Performance** | Längere Build-Zeiten | KSP Cache aktivieren, Room Schemas optional exportieren oder isoliert im Submodul halten. |
| **Sub-Navigation vs. Single-Activity State** | Back-Button Verhalten uneinheitlich | Im `MorseHub` einen gekapselten `NavHost` verwenden und den Back-Handler sauber auf `Screen.Home` zurückführen. |

---

## 6. Nächste Schritte

1. `gradle/libs.versions.toml` und `app/build.gradle.kts` um Room und KSP ergänzen.
2. `MorseAudioEngine` und `KochProgressionEngine` ins Projekt kopieren und kompilieren.
3. DAOs und Database registrieren.
4. UI-Screens und Entry-Point in `HomeScreen.kt` anbinden (MorseTrainer-Farbschema Slate/Amber bleibt in den CW-Screens vollständig erhalten).
5. Manuelle Prüfung via Simulator / Gerät (Audioausgabe, Speicherstände).
