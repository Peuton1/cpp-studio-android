# C++ Studio

Eine schlanke C++-IDE für Android-Tablets, angelehnt an das Grundkonzept von
[Dev-C++](https://github.com/Embarcadero/Dev-Cpp): Dateien verwalten, Code schreiben,
kompilieren, ausführen. Kein überladenes Werkzeug, keine Cloud.

**Kompilieren und Ausführen laufen vollständig auf dem Tablet, ohne Internet.**
Die App bringt dafür clang 18.1.8 und lld mit.

## Installieren

1. APK von <https://cppstudio-download-ebqwaa-preview.freebuff.site> laden
   (`cpp-studio-1.0.2-arm64.apk`, 94.932.886 Bytes,
   SHA-256 `ce2f0cb17ee683df2e0631a17c7a5d9472bd75d2e83edaf13da60ad419582eb5`).
2. Installieren (arm64, Android 8.0 oder neuer), unbekannte Quelle erlauben.
3. Beim ersten Start entpackt die App den Compiler (ca. 50 MB, einmalig).
4. Menü ⋮ → **Compiler prüfen** startet einen echten Testlauf:
   Quellcode → clang → Linker → Programmstart → Ausgabe.

Schritt für Schritt mit Fehlerbehebung: [INSTALL.md](INSTALL.md).

## Funktionen

- **Editor**: Syntaxfarben für C++, Zeilennummern, Tabs, Suchen/Ersetzen,
  Rückgängig/Wiederholen, einstellbare Schriftgröße.
- **Dateien**: Projekte und Ordner anlegen, Dateien erstellen, öffnen, speichern,
  umbenennen, löschen. Privater App-Speicher, bleibt nach Neustart erhalten.
  Import/Export über SAF.
- **Kompilieren**: clang 18.1.8 gegen NDK-Sysroot (API 26, arm64), C++17/20/23,
  einzelne Datei oder alle `.cpp`/`.c` eines Projekts.
- **Ausführen**: eigener Prozess, stdout/stderr/stdin, interaktive Programme,
  Abbrechen, Exit-Code.
- **Konsole**: Compilerausgabe, Fehler, Programmausgabe, Eingabefeld, Status.
- **Oberfläche**: Material 3, Hell/Dunkel, Querformat mit Explorer links und
  Konsole unten, Hochformat mit einklappbaren Bereichen.
- **Eingabe**: physische Tastatur und S Pen. `Strg+S` speichern, `Strg+O` öffnen,
  `Strg+N` neue Datei, `Strg+F` suchen, `Strg+Z`/`Strg+Y` rückgängig/wiederholen,
  `F9` kompilieren, `F10` ausführen, `F11` kompilieren und ausführen.

## Warum die Bibliotheken einen Laufzeitpfad tragen

Android ignoriert `LD_LIBRARY_PATH` für Apps und durchsucht nicht den Ordner
einer ausführbaren Datei. Der mitgelieferte clang braucht aber `libclang-cpp.so`
und `libLLVM.so` aus demselben Ordner. Ohne Laufzeitpfad stoppt der Loader mit

```
CANNOT LINK EXECUTABLE ".../libllvmtools.so": library "libclang-cpp.so" not found
```

Deshalb setzt `tools/fetch-toolchain.sh` mit `patchelf` den Pfad `$ORIGIN` in die
Bibliotheken (unterstützt seit Android 7.0 / API 24). Gebaute Programme bekommen
`-Wl,-rpath,<nativeLibraryDir>`, damit sie `libc++_shared.so` finden.

## Bauen

Voraussetzungen: JDK 17, Android SDK (Platform 35, Build-Tools 35.0.0),
`local.properties` mit `sdk.dir`.

```bash
bash tools/fetch-toolchain.sh   # Compiler holen und Laufzeitpfad setzen
bash tools/bootstrap.sh         # Gradle-Wrapper erzeugen
./gradlew assembleDebug         # app/build/outputs/apk/debug/
./gradlew testDebugUnitTest     # 30 JVM-Tests
bash tools/run-host-tests.sh    # 14 C++-Testprogramme auf dem Rechner
```

Signierten Release bauen: Schlüssel erzeugen und in `local.properties`
eintragen (`CPPSTUDIO_STORE_FILE`, `_STORE_PASSWORD`, `_KEY_ALIAS`,
`_KEY_PASSWORD`), dann `./gradlew assembleRelease`.

## Warum targetSdk 28?

Seit Android 10 dürfen Apps mit `targetSdk >= 29` keine Dateien aus ihrem
Datenverzeichnis ausführen. Eine IDE muss genau das tun. Die App setzt deshalb
`targetSdk 28` (wie Termux) und erklärt keine Berechtigungen.

## Warum liegt der Compiler nicht im Git?

Rund 150 MB, GitHub lehnt Dateien über 100 MB ab. `tools/fetch-toolchain.sh`
holt dieselbe Version reproduzierbar. Herkunft und Lizenzen:
[NOTICE-toolchain.md](NOTICE-toolchain.md).

## Grenzen

- Nur `arm64-v8a`.
- Kein Debugger, kein CMake/Make.
- Gerätetests sind nicht abgeschlossen; Details in [docs/BERICHT.md](docs/BERICHT.md).

## Lizenz

App-Code: MIT (`LICENSE`). Compiler: siehe `NOTICE-toolchain.md`.
