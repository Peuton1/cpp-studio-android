# C++ Studio

Eine schlanke C++-IDE für Android-Tablets, angelehnt an das Grundkonzept von
[Dev-C++](https://github.com/Embarcadero/Dev-Cpp): Dateien verwalten, Code schreiben,
kompilieren, ausführen. Kein überladenes Werkzeug, keine Cloud.

**Kompilieren und Ausführen laufen vollständig auf dem Tablet, ohne Internet.**
Die App bringt dafür clang 18.1.8 und lld mit.

## Installieren

Die vollständige Anleitung mit Fehlerbehebung steht in [INSTALL.md](INSTALL.md).
Direkt zur Datei: <https://cppstudio-download-ebqwaa-preview.freebuff.site/cpp-studio-1.0.0-arm64.apk>

1. `cpp-studio-1.0.0-arm64.apk` auf das Tablet kopieren und installieren
   (Android 8.0 oder neuer, arm64-Gerät, z. B. Samsung Galaxy Tab S10 FE).
   Die Datei liegt im Projektordner unter `dist/` und auf der Download-Seite
   <https://cppstudio-download-ebqwaa-preview.freebuff.site>; Größe 94.923.206 Bytes,
   SHA-256 `b7de1e0aefdee981223653460bd5414780e73478b5387d3d44891eb53ec0c281`.
2. Beim ersten Start entpackt die App einmalig den Compiler (ca. 50 MB,
   wenige Sekunden). Danach funktioniert alles offline.
3. Menü → **Compiler prüfen** startet einen echten Testlauf:
   Quellcode → clang → ausführbare Datei → Programmstart → Ausgabe.

## Funktionen

- **Editor**: Syntaxfarben für C++ (Schlüsselwörter, Typen, Strings, Zahlen,
  Kommentare, Präprozessorzeilen), Zeilennummern, Tabs für mehrere Dateien,
  Suchen und Ersetzen, Rückgängig/Wiederholen, einstellbare Schriftgröße.
- **Dateien**: Projekte und Ordner anlegen, Dateien erstellen, öffnen, speichern,
  umbenennen, löschen. Alles liegt im privaten App-Speicher und bleibt nach einem
  Neustart erhalten. Import und Export über das Android-Dateiauswahlsystem (SAF).
- **Kompilieren**: eingebettetes clang 18.1.8 gegen NDK-Sysroot (API 26, arm64),
  C++17, C++20 oder C++23. Einzelne Datei oder alle `.cpp`/`.c` eines Projekts,
  mit gemeinsamem Linken.
- **Ausführen**: eigener Prozess, stdout/stderr/stdin, interaktive Programme,
  Abbrechen, Exit-Code. Ein laufendes Programm blockiert die App nicht.
- **Konsole**: Compilerausgabe, Fehler, Warnungen, Programmausgabe, Eingabefeld,
  Leeren, Abbrechen, Statuszeile.
- **Oberfläche**: Material 3, Hell/Dunkel, Querformat mit Dateiexplorer links,
  Editor in der Mitte und Konsole unten; Hochformat mit einklappbarem Explorer
  und einklappbarer Konsole.
- **Eingabe**: physische Tastatur und S Pen. Kürzel: `Strg+S` speichern,
  `Strg+O` öffnen, `Strg+N` neue Datei, `Strg+F` suchen, `Strg+Z` rückgängig,
  `Strg+Y` wiederholen, `F9` kompilieren, `F10` ausführen, `F11` kompilieren und
  ausführen.

## Bauen

Voraussetzungen: JDK 17, Android SDK (Platform 35, Build-Tools 35.0.0).
`local.properties` muss `sdk.dir` enthalten.

```bash
bash tools/fetch-toolchain.sh   # holt den arm64-Compiler (einmalig, ca. 47 MB)
bash tools/bootstrap.sh         # erzeugt gradle/wrapper/gradle-wrapper.jar
./gradlew assembleDebug         # APK: app/build/outputs/apk/debug/
./gradlew testDebugUnitTest     # 29 JVM-Tests
bash tools/run-host-tests.sh    # 14 C++-Testprogramme auf dem Rechner
```

Release mit eigenem Schlüssel signieren:

```bash
keytool -genkeypair -keystore .local/cppstudio.jks -alias cppstudio \
  -keyalg RSA -keysize 2048 -validity 10000
```

Danach in `local.properties` ergänzen:

```properties
CPPSTUDIO_STORE_FILE=.local/cppstudio.jks
CPPSTUDIO_STORE_PASSWORD=...
CPPSTUDIO_KEY_ALIAS=cppstudio
CPPSTUDIO_KEY_PASSWORD=...
```

`./gradlew assembleRelease` erzeugt dann eine signierte APK.

## Warum targetSdk 28?

Seit Android 10 dürfen Apps mit `targetSdk >= 29` keine Dateien mehr aus ihrem
Datenverzeichnis ausführen. Eine IDE muss aber genau das tun. Die App setzt
deshalb `targetSdk 28` (wie Termux) und erklärt keine Berechtigungen. Alle
Dateien liegen im privaten App-Speicher; externe Dateien laufen über SAF.

## Warum liegt der Compiler nicht im Git?

Er belegt rund 150 MB (5 ausführbare Bibliotheken plus Header/Sysroot im Asset).
GitHub lehnt Dateien über 100 MB ab. `tools/fetch-toolchain.sh` lädt dieselbe
Version reproduzierbar herunter und legt sie an die richtige Stelle. Herkunft
und Lizenzen stehen in [NOTICE-toolchain.md](NOTICE-toolchain.md).

## Aufbau

```
app/src/main/java/com/cppstudio/
  MainActivity.kt              Einstiegspunkt
  data/Workspace.kt            Dateien, Ordner, Import
  data/SettingsStore.kt        Einstellungen
  editor/SyntaxHighlighter.kt  C++-Tokenizer
  editor/HighlightTransformation.kt  Farben im Textfeld
  editor/UndoManager.kt        Rückgängig/Wiederholen
  runner/ProgramRunner.kt      Prozess mit stdin/stdout/stderr
  toolchain/CommandBuilder.kt  clang-Kommandozeile (testbar)
  toolchain/ToolchainInstaller.kt  Entpacken des Assets
  ui/StudioApp.kt              Oberfläche
  ui/StudioViewModel.kt        Zustand, Kompilieren, Ausführen
  ui/Theme.kt                  Material 3, Editorfarben
app/src/test/java/...          29 JVM-Tests
app/src/main/jniLibs/          Compiler-Binärdateien (nicht im Git)
app/src/main/assets/toolchain.zip  Header und Sysroot (nicht im Git)
tests/cpp/                     C++-Testprogramme
tools/                         Hilfsskripte
docs/BERICHT.md                Prüfbericht, Messwerte, offene Punkte
```

## Grenzen

- Nur `arm64-v8a` (alle aktuellen Tablets).
- Keine Build-Dateien (CMake/Make werden nicht ausgeführt), dafür
  Einzeldatei- und Projektordner-Build.
- Kein Debugger.
- Gerätetests stehen noch aus; die Bauumgebung hatte kein Android-Gerät und
  keinen Emulator. Details und eine Testanleitung: [docs/BERICHT.md](docs/BERICHT.md).

## Lizenz

App-Code: MIT (siehe `LICENSE`). Compiler: siehe `NOTICE-toolchain.md`.
