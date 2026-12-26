# SwipeDrive – Aufbau der App

Stand: Version 1.4 (versionCode 5), Paket `de.swipedrive`

SwipeDrive steuert die gerade laufende Musik-App per Wischgeste: vorheriger Titel, nächster Titel und Play/Pause. Die App ist fürs Auto gedacht und lässt sich ohne Hinsehen bedienen. Sie besteht aus einer einzigen Activity mit Jetpack Compose, fordert keine Berechtigungen an. Für Titel und Liedlänge kann der Nutzer freiwillig den Medienzugriff (Android: „Benachrichtigungszugriff“) erlauben.

## 1. Technik auf einen Blick

| Bereich | Wahl |
|---|---|
| Sprache | Kotlin 2.4.10 |
| UI | Jetpack Compose (BOM 2026.08.00), Material 3 |
| Build | Gradle 9.8.2, Android Gradle Plugin 9.4.1, JDK 17 |
| SDK | minSdk 29 (Android 10), targetSdk 36, compileSdk 37 |
| Abhängigkeiten | nur AndroidX: core-ktx, activity-compose, lifecycle-runtime-compose, compose ui/foundation/material3/icons-extended |
| Tests | JUnit 4 (Gestenerkennung, Abspielposition, Bluetooth-Abbruch) |
| Release | R8 (Minify + Shrink Resources), Signatur v2 + v3 |

## 2. Ordnerstruktur

```
SwipeDrive/
├── settings.gradle.kts         Projektname, Repositories (google, mavenCentral)
├── build.gradle.kts            Plugin-Versionen (AGP, Compose-Compiler)
├── gradle.properties           JVM-Speicher, AndroidX, nonTransitiveRClass
├── local.properties            Pfad zum Android SDK (nicht ins Git)
├── app/
│   ├── build.gradle.kts        App-Konfiguration, Signatur, Abhängigkeiten
│   ├── proguard-rules.pro      leer, keine Sonderregeln nötig
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/de/swipedrive/
│       │   │   ├── MainActivity.kt           Einstieg, Vollbild, Bildschirm-Navigation
│       │   │   ├── gesture/
│       │   │   │   ├── GestureRecognizer.kt   reine Logik: Punkte → Geste
│       │   │   │   └── MediaGestureModifier.kt Touch-Verfolgung in Compose
│       │   │   ├── media/
│       │   │   │   ├── MediaControl.kt        Medientasten an das System senden
│       │   │   │   ├── MediaAccess.kt         Medienzugriff prüfen und anfordern
│       │   │   │   ├── NowPlaying.kt          Datenmodell, Position hochrechnen
│       │   │   │   ├── NowPlayingSource.kt    laufenden Titel beim Player abfragen
│       │   │   │   └── TrackInfoReceiver.kt   Rückfallebene: Titel aus Broadcasts
│       │   │   ├── settings/
│       │   │   │   └── SettingsStore.kt       Einstellungen + Hintergrundbild-Dateien
│       │   │   ├── system/
│       │   │   │   ├── AutoCloser.kt          Schließen bei Sperre / Bluetooth-Abbruch
│       │   │   │   └── BluetoothDropDetector.kt reine Logik: verbunden → getrennt
│       │   │   └── ui/
│       │   │       ├── ControlScreen.kt       Hauptbildschirm (Gestenfläche)
│       │   │       ├── PlaybackBar.kt         Balken mit Position und Liedlänge
│       │   │       ├── SettingsScreen.kt      Einstellungen
│       │   │       ├── CropScreen.kt          Bildausschnitt wählen
│       │   │       └── Background.kt          Schwarz oder Bild, abgedunkelt
│       │   └── res/
│       │       ├── drawable/ic_launcher_foreground.xml
│       │       ├── mipmap-anydpi-v26/ic_launcher.xml   adaptives Icon
│       │       ├── values/strings.xml, themes.xml      App-Name, schwarzes Theme
│       │       └── xml/backup_rules.xml, data_extraction_rules.xml
│       └── test/java/de/swipedrive/        Unit-Tests
└── docs/                       diese Dokumentation
```

## 3. Schichten und Abhängigkeiten

```mermaid
flowchart TD
    MA[MainActivity<br/>Vollbild, Systemleisten,<br/>Bildschirmwahl]
    CS[ControlScreen]
    SS[SettingsScreen]
    CR[CropScreen]
    BG[AppBackground]
    MG[mediaGestures<br/>Modifier]
    GR[GestureRecognizer]
    MC[MediaControl]
    TR[rememberNowPlaying]
    AC[AutoCloser]
    PB[PlaybackBar]
    ST[SettingsStore]

    MA --> CS & SS & CR
    MA --> ST
    MA --> AC -.liest.-> ST
    CS --> MG --> GR
    CS --> MC
    CS --> TR
    CS --> PB
    CS --> BG
    SS --> ST
    CR -.Rect.-> MA -.saveCrop.-> ST
    BG --> ST
```

| Schicht | Klassen | Aufgabe |
|---|---|---|
| Einstieg | `MainActivity`, `App()` | Vollbild, Systemleisten, entscheidet welcher Bildschirm sichtbar ist |
| UI | `ControlScreen`, `SettingsScreen`, `CropScreen`, `AppBackground` | Compose-Bildschirme |
| Eingabe | `mediaGestures`, `GestureRecognizer` | Touch verfolgen, Gesten erkennen |
| Medien | `MediaControl`, `rememberNowPlaying`, `MediaAccess`, `TrackBroadcasts` | Player steuern, Titel und Position lesen |
| System | `AutoCloser`, `BluetoothDropDetector` | App bei Sperre oder Bluetooth-Abbruch schließen |
| Daten | `SettingsStore`, `AppSettings`, `BackgroundMode` | Einstellungen speichern, Bild importieren und zuschneiden |

Es gibt kein ViewModel und keine Dependency Injection. `SettingsStore` und `MediaControl` werden einmal in `MainActivity.onCreate` erzeugt und als Parameter weitergereicht. Den Zustand hält ein `StateFlow<AppSettings>`, den die UI mit `collectAsStateWithLifecycle()` beobachtet.

## 4. Navigation

Es gibt keine Navigation-Bibliothek. `App()` in `MainActivity.kt` wählt mit zwei `rememberSaveable`-Variablen den Bildschirm:

```mermaid
stateDiagram-v2
    [*] --> Steuerung
    Steuerung --> Einstellungen: lange drücken (0,8 s)
    Einstellungen --> Steuerung: Zurück-Button / System-Zurück
    Einstellungen --> Zuschneiden: Bild gewählt / "Ausschnitt anpassen"
    Zuschneiden --> Einstellungen: Übernehmen / Abbrechen / System-Zurück
```

Vorrang: `cropSourcePath != null` → CropScreen, sonst `showSettings` → SettingsScreen, sonst ControlScreen.

## 5. Ablauf einer Geste

```mermaid
sequenceDiagram
    participant F as Finger
    participant M as mediaGestures
    participant R as GestureRecognizer
    participant C as ControlScreen
    participant MC as MediaControl
    participant A as Musik-App

    F->>M: Down / Move / Up
    M->>C: onTrail (Spur je Finger, wird gezeichnet)
    F->>M: alle Finger los
    alt 1 Finger
        M->>R: classifyChevron(Punkte)
    else 2+ Finger
        M->>R: classifyMultiSwipe(Start/Ende je Finger)
    end
    R-->>M: PREVIOUS / NEXT / PLAY_PAUSE / NONE
    M->>C: onGesture(geste, wasAttempt)
    C->>MC: previous() / next() / playPause()
    MC->>A: KeyEvent MEDIA_* über AudioManager
    C->>C: Vibration + großes Symbol (0,9 s), Spur ausblenden (350 ms)
```

Weitere Ereignisse aus `mediaGestures`:

- **Langes Drücken:** Ein Finger bleibt 800 ms ruhig. Dann öffnen sich die Einstellungen.
- **Doppeltipp:** Zwei kurze Tipps (je ≤ 250 ms) an etwa derselben Stelle. Dann ruft die App `showSystemBarsTemporarily()` auf, und Status- und Navigationsleiste sind 3,5 s sichtbar.
- **Fehlversuch:** Die Bewegung war groß, aber keine Geste wurde erkannt. Dann vibriert das Handy mit dem „Fehler“-Muster.

## 6. Hintergrundbild – Datenfluss

```mermaid
flowchart LR
    P[Photo Picker<br/>keine Berechtigung] -->|Uri| I[importPendingSource<br/>neu kodiert, ohne EXIF]
    I --> PS[(background_source_pending)]
    PS --> CR[CropScreen<br/>zoomen/verschieben]
    CR -->|Rect| SC[saveCrop]
    SC --> IMG[(background_image)]
    SC -->|pending → fest| SRC[(background_source)]
    SRC -->|"Ausschnitt anpassen"| CR
    IMG --> BG[AppBackground]
```

Alle Dateien liegen in `filesDir` und sind vom Android-Backup und der Geräteübertragung ausgeschlossen (siehe `res/xml/`).

## 7. Titel und Liedlänge

`rememberNowPlaying` wählt je nach Medienzugriff eine von zwei Quellen:

| | Mit Medienzugriff | Ohne |
|---|---|---|
| Quelle | `MediaSessionManager.getActiveSessions()` | öffentliche „metachanged“-Broadcasts |
| Titel beim Öffnen | sofort, wird aktiv abgefragt | erst beim nächsten Titelwechsel |
| Balken mit Liedlänge | ja, wenn der Player die Länge meldet | nein |
| Spotify | ohne Zusatzeinstellung | nur mit „Device Broadcast Status“ |
| YouTube Music | ja | nein |

Gesammelt wird nur, solange die App sichtbar ist. Bei jeder Rückkehr wird neu abgefragt, damit nie ein alter Titel stehen bleibt. Laufen mehrere Player, zählt der spielende, sonst der zuletzt aktive.

Player melden die Position nur bei Änderungen. Dazwischen rechnet `PlaybackProgress.positionAt()` sie hoch, `PlaybackBar` zeichnet alle 500 ms neu.

## 8. Automatisch schließen

`AutoCloser` hängt am Lebenszyklus der Activity und ruft `finishAndRemoveTask()` auf. Die Musik läuft weiter.

- **Sperren:** `ACTION_SCREEN_OFF`. Meldungen, die verspätet bei wieder eingeschaltetem Bildschirm ankommen, werden ignoriert.
- **Bluetooth:** `AudioDeviceCallback` beobachtet die Audio-Ausgänge (A2DP, BLE). Das braucht keine Berechtigung. Es zählt nur der Wechsel von verbunden zu getrennt, mit 5 s Karenz (1,5 s im Hintergrund).
- **Grenze:** Liegt die App länger im Hintergrund, kann Android sie einfrieren. Dann kommen beide Meldungen nicht an, und sie bleibt in der Übersicht stehen, ohne etwas zu tun.

## 9. Sicherheit und Datenschutz

- **Keine Berechtigungen:** Das Manifest enthält kein `uses-permission`.
- **Medienzugriff (freiwillig):** `MediaAccessService` ist leer und wertet keine Benachrichtigungen aus. Ab Android 12 sind im Manifest alle Benachrichtigungsarten abgewählt.
- **Musiksteuerung:** Sie läuft über `AudioManager.dispatchMediaKeyEvent`, wie eine Bluetooth-Fernbedienung.
- **Bildimport:** Das Bild wird dekodiert und als JPEG neu gespeichert. Dadurch fallen GPS und andere EXIF-Daten weg.
- **Fremde Texte:** Titel aus fremden Apps werden auf 200 Zeichen gekürzt und nur angezeigt.
- **Signaturschlüssel:** Er liegt außerhalb des Projekts in `~/.android-keys/` oder kommt aus Umgebungsvariablen.

## 10. Bauen

```powershell
.\gradlew.bat assembleDebug        # Debug-APK
.\gradlew.bat testDebugUnitTest    # Unit-Tests
.\gradlew.bat assembleRelease      # signierte Release-APK (braucht ~/.android-keys)
```

Die Ausgaben liegen unter `app/build/outputs/apk/<debug|release>/`.
