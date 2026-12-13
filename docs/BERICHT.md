# Abschlussbericht – C++ Studio 1.0.1

Stand: 13. Dezember 2026

## 0. Ausgangslage (Phase 1)

Das Arbeitsverzeichnis war **leer**. Es gab kein Android-Projekt, keine Kotlin-
oder C++-Dateien, keine Gradle-Konfiguration, keine APK und keinen Compiler.
Die Bestandsaufnahme ergab daher: alles fehlt. Die App wurde vollständig neu
gebaut; die folgende Liste beschreibt den erreichten Stand, nicht einen alten.

Untersucht und festgelegt wurden:

| Bereich | Befund | Entscheidung |
|---|---|---|
| Compiler | NDK hat keinen Android-Host-Compiler | arm64-clang 18.1.8 + lld bündeln |
| Ausführen | Android 10+ verbietet exec aus App-Daten | `targetSdk 28` (wie Termux) |
| Compilerdateien | nur aus `nativeLibraryDir` ausführbar | `.so` in `jniLibs`, Header im Asset |
| Speicher | kein Zugriff auf fremde Ordner nötig | privater Speicher + SAF |

## A. Funktionen mit Status

| Funktion | Status | Nachweis |
|---|---|---|
| Gradle-Build (Debug) | FUNKTIONIERT | `BUILD SUCCESSFUL`, APK erzeugt |
| Gradle-Build (Release, signiert) | FUNKTIONIERT | `apksigner verify` bestätigt Signatur |
| Dateiverwaltung (anlegen, lesen, schreiben, umbenennen, löschen) | FUNKTIONIERT | 10 JVM-Tests |
| Undo/Redo-Logik | FUNKTIONIERT | 6 JVM-Tests |
| C++-Tokenizer für Syntaxfarben | FUNKTIONIERT | 8 JVM-Tests |
| clang-Kommandozeile und Linkersuche | FUNKTIONIERT | 6 JVM-Tests |
| Testprogramme (Hello World bis C++23, Projekt, Fehlerfall, große Datei) | FUNKTIONIERT | 14 Hosttests mit g++ 13 |
| Eingebetteter Compiler auf dem Gerät | TEILWEISE BELEGT | Fehler „libclang-cpp.so not found“ aus 1.0.0 behoben; Neubau ungetestet |
| Programmausführung mit stdin/stdout/stderr | UNGETESTET | Code vorhanden, Gerät fehlt |
| Editor-Darstellung, Zeilennummern, Tabs | UNGETESTET | Code vorhanden, Gerät fehlt |
| Import/Export über SAF | UNGETESTET | Code vorhanden, Gerät fehlt |
| Konsole, Abbrechen, Statuszeile | UNGETESTET | Code vorhanden, Gerät fehlt |
| Rotation, Tablet-Layout, Tastatur, S Pen | UNGETESTET | Code vorhanden, Gerät fehlt |
| Download der APK von der Download-Seite | FUNKTIONIERT | 94.924.250 Bytes, SHA-256 gleich |

„UNGETESTET“ heißt: implementiert und kompiliert, aber nicht auf Android
ausgeführt. Das wird hier nicht als fertig bezeichnet.

## B. Neu implementiert

- Projekt von Grund auf: Gradle 8.7, AGP 8.6.1, Kotlin 1.9.25, Compose Material 3.
- Editor: `BasicTextField` mit eigener Zeilennummern-Leiste (gleiche Metriken,
  gemeinsames Scrollen), Syntaxfarben über `VisualTransformation`,
  Undo/Redo mit Zusammenfassung von Tippschritten, Suchen/Ersetzen.
- Dateiexplorer als Baum mit Kontextmenü, Anlegen, Umbenennen, Löschen.
- Projekte: Ordner mit `main.cpp`, Kompilieren aller `.cpp`/`.c` im Ordner.
- Compiler-Anbindung: Multicall-Treiber `libllvmtools.so clang --driver-mode=g++`,
  `-resource-dir`, `--sysroot`, `--ld-path=libld-gnu-lld.so`, `-std=c++17/20/23`,
  Ziel `aarch64-linux-android26`, `-lc++_shared`.
- Programmausführung: eigener Prozess, Streaming-Ausgabe, Eingabe, Abbrechen,
  Exit-Code, `LD_LIBRARY_PATH` für libc++.
- Konsole mit Scrollback, Teilzeilen (Prompts ohne Zeilenumbruch), Eingabefeld.
- Toolchain-Installer: entpackt `assets/toolchain.zip` mit Zip-Slip-Schutz.
- Selbsttest „Compiler prüfen“: kompiliert und startet ein echtes Programm.
- Startprüfung: `clang --version` wird ausgeführt und die echte Version angezeigt.
- Einstellungen: C++-Standard, Schriftgröße, Hell/Dunkel/System, Projektbuild.
- Tastaturkürzel und Layout für Quer- und Hochformat.
- Download-Seite mit direkter APK (byte-gleich geprüft).

## C. Behobene Fehler

### Während der Entwicklung

| Fehler | Ursache | Änderung | Retest |
|---|---|---|---|
| Build nicht möglich | kein JDK/SDK/Gradle in der Umgebung | JDK 17, SDK 35, Gradle 8.7 installiert | Build läuft |
| `toHandle` nicht auflösbar | Android-`Process` hat kein `ProcessHandle` | Nachfahren-Beendigung entfernt, `destroy`/`destroyForcibly` | kompiliert |
| `focusable` nicht auflösbar | falscher Import (`ui.focus`) | Import `foundation.focusable` | kompiliert |
| JVM-Signaturkonflikt | Eigenschaft `standard` erzeugt `setStandard` | Methoden in `selectStandard`, `updateFontSize`, `selectTheme` umbenannt | kompiliert |
| Release-Build brach ab | Gradle-Daemon ohne Speicher (3-GB-Umgebung) | Heap 1536 MB, paralleles Bauen aus | Release baut |
| Hosttest „große Datei“ rot | falsche erwartete Summe (1126500 statt 1127250) | Erwartung korrigiert | 14/14 grün |

### Nach der Prüfung (Audit)

| Fehler | Auswirkung | Änderung | Retest |
|---|---|---|---|
| Statusleiste lag unter der Gestenleiste | letzte Zeile schlecht lesbar | `navigationBarsPadding()` an der Statusleiste | Build + Tests grün |
| Konsole wurde vom Bildschirm-Keyboard verdeckt | Eingabe bei `cin`-Programmen unbrauchbar | `imePadding()` am Scaffold | Build + Tests grün |
| Explorer im Hochformat verdeckte beim Start den Editor | falscher erster Eindruck | eigener Overlay-Zustand, startet geschlossen | Build + Tests grün |
| Ordner umbenennen zeigte einen Fehler | offene Tabs behielten alte Pfade | Tabs speichern/schließen, Pfade neu aufbauen, wieder öffnen | Build + Tests grün |
| Abbruch wurde als „fehlgeschlagen“ gemeldet | irreführende Meldung | eigener Abbruch-Status | Build + Tests grün |
| Binärdateien wurden als Text geöffnet | Datenverlust möglich | NUL-Byte-Prüfung vor dem Öffnen | Build + Tests grün |
| Compiler wurde erst beim ersten Build geprüft | Fehler zeigte sich spät | `clang --version` beim Start, echte Version in der Konsole | Build + Tests grün |
| Rotation nahm der Editor die Tastatur weg | Tippen ging nach Drehen verloren | Fokus nur, wenn keine Datei offen ist | Build + Tests grün |
| `F10` startete das Programm eines anderen Projekts | falsches Binary lief still | Start nur, wenn der Ordner zum aktiven Tab passt | Build + Tests grün |
| Projektbuild kompilierte alte Inhalte anderer Tabs | veralteter Code im Binary | vor dem Build alle offenen Dateien des Ordners speichern | Build + Tests grün |
| Löschen verwarf ungespeicherte Änderungen | Datenverlust ohne Hinweis | offene Dateien im Löschbereich vorher speichern | Build + Tests grün |
| Selbsttest ließ sich nicht abbrechen | Stop-Knopf wirkungslos | eigener Prozess-Handle, Abbruch meldet „abgebrochen“ | Build + Tests grün |
| **Linker fand `libclang-cpp.so` nicht (1.0.0)** | **jede Kompilierung auf dem Gerät endete mit Exit 1** | **`-L` für das App-Verzeichnis, `-Wl,--as-needed`** | **30 Tests + Build grün; Gerät offen** |

## D. Offene Punkte und Einschränkungen

1. **Keine Gerätetests.** Die Bauumgebung hat kein Android-Gerät und keinen
   Emulator (x86_64-Server ohne KVM). Kompilieren und Ausführen auf dem Tablet
   sind deshalb nicht belegt. Der Selbsttest im Menü schließt diese Lücke auf
   dem Gerät in wenigen Sekunden.
2. **Nur arm64-v8a.** Kein x86-Emulator-APK, keine 32-Bit-Geräte.
3. **Kein Debugger, kein CMake/Make.** Bewusst außerhalb des Umfangs.
4. **Toolchain nicht im Repository.** Rund 150 MB; GitHub lehnt Dateien über
   100 MB ab. `tools/fetch-toolchain.sh` reproduziert sie.
5. **Kein Asset auf der GitHub-Release-Seite.** Die GitHub-Anbindung nimmt die
   95-MB-Datei nicht an (Upload nur über den Dateispeicher des Chats, Grenze
   25 MB). Die APK liegt deshalb auf der Download-Seite und im Chat; die
   Release-Seite und die Dokumentation verlinken dorthin.
6. **Erster Start dauert.** Der Compiler wird einmalig entpackt (ca. 50 MB).
7. **`targetSdk 28`** ist für Sideloading gedacht, nicht für Google Play.
8. **Kein Autosave.** Ungespeicherte Änderungen gehen verloren, wenn Android den
   App-Prozess beendet. Gespeicherte Dateien bleiben erhalten; offene Tabs werden
   beim nächsten Start wiederhergestellt.
9. **Import öffnet jede Textdatei**, auch mit fremder Endung. Binärdateien werden
   abgelehnt.

## E. Testergebnisse

Automatisch ausgeführt in dieser Umgebung:

| Test | Ergebnis | Bemerkung |
|---|---|---|
| JVM-Unit-Tests (30) | PASS | Dateien, Undo, Tokenizer, Kommandobau, Linkersuche |
| Hello World (Host, g++ 17) | PASS | Ausgabe `Hello World!` |
| Variablen und Datentypen | PASS | `42 3.5 A true C++` |
| Berechnungen | PASS | `10 4 21 2 2.33333` |
| Bedingungen | PASS | `gerade vier` |
| Schleifen | PASS | `1 2 3 / 3 2 1 / 1` |
| Funktionen | PASS | `25 25` |
| Arrays und Vektoren | PASS | `6 10 5` |
| Eingabe (cin/cout) | PASS | Eingabe 33 → `Du bist 33 Jahre alt.` |
| Mehrere Quelldateien | PASS | `main.cpp` + `funktionen.cpp` → `42` |
| Compilerfehler wird erkannt | PASS | fehlendes `;` → Fehler, kein Programm |
| C++17 | PASS | `C++17 17 3` |
| C++20 | PASS | `C++20 10 1` |
| C++23 | PASS | `C++23 1` |
| Große Datei (1500 Funktionen) | PASS | übersetzt und läuft |
| APK-Signatur und Manifest | PASS | `com.cppstudio` 1.0.1, arm64, `extractNativeLibs=true` |
| Download von der Download-Seite | PASS | 94.924.250 Bytes, SHA-256 gleich, Signatur gültig |
| Klon des Repositories baut | PASS | frischer Klon, 30 Tests, Debug-APK |
| Gerätetests (Tests 1–17 auf dem Tablet) | NICHT AUSGEFÜHRT | kein Gerät verfügbar |
| Offlinebetrieb auf dem Gerät | NICHT AUSGEFÜHRT | App hat keine Internet-Berechtigung |
| Neustart / Dateien bleiben erhalten | NICHT AUSGEFÜHRT | privater Speicher, Code vorhanden |
| Programmabbruch | NICHT AUSGEFÜHRT | Code vorhanden |

Die Hosttests prüfen die Testprogramme, **nicht** die Android-Toolchain.

## F. Build-Ergebnis

| Punkt | Wert |
|---|---|
| Version | 1.0.1 (versionCode 2) |
| Architektur | arm64-v8a |
| minSdk / targetSdk / compileSdk | 26 / 28 / 35 |
| Build-Varianten | debug und release (signiert) |
| Debug-APK | 104 MB |
| Release-APK | 94.924.250 Bytes (ca. 90,5 MiB), signiert |
| SHA-256 der APK | `3fa42a72e15d14a8485d42f3721075eddb4f7678d91510518cb52a9a4533e081` |
| Download | <https://cppstudio-download-ebqwaa-preview.freebuff.site> (byte-gleich geprüft) |
| Zertifikat SHA-256 | `857b552d5c588fb144b921fda401ad31398fe096541825b378956b0f92c7cbe7` |
| Build-Erfolg | ja, `BUILD SUCCESSFUL` |
| Dateiname | `cpp-studio-1.0.1-arm64.apk` |
| Enthalten | 5 Compiler-Binärdateien, Sysroot-Asset, alle Ressourcen |

## G. Abschlussstatus

**EINGESCHRÄNKT FERTIG** – alle Kernfunktionen sind implementiert, der Build
ist erfolgreich, die prüfbaren Teile sind getestet und die APK ist herunterladbar.
Der Link-Fehler aus 1.0.0 ist behoben, aber noch nicht auf einem Gerät bestätigt.

## Testanleitung für das Tablet

1. APK 1.0.1 installieren, App starten. Warten, bis in der Konsole
   „Compiler bereit: …“ steht (erster Start).
2. Menü → **Compiler prüfen**. Erwartet: Kompilierausgabe und
   `Hello World!`, danach „Selbsttest bestanden“.
3. `main.cpp` öffnen, ändern, `Strg+S`, `F11`.
4. Test 8: Eingabeprogramm aus `tests/cpp/08_eingabe.cpp` einfügen, `F11`,
   in das Eingabefeld `33` tippen, Senden. Erwartet:
   `Du bist 33 Jahre alt.`
5. Test 9: Projekt `MeinProjekt` um `funktionen.cpp` und `funktionen.h`
   erweitern (Inhalt aus `tests/cpp/09_projekt/`), `F11`. Erwartet: `42`.
6. Test 10: Semikolon löschen, `F9`. Erwartet: Fehlermeldung, kein Start.
7. Test 11–13: Einstellungen → C++17/20/23, jeweils Testprogramm starten.
8. Test 14: Flugmodus einschalten, App neu starten, kompilieren, ausführen.
9. Test 15: Gerät neu starten, App öffnen: Dateien und offene Tabs sind da.
10. Test 16: große Datei öffnen (z. B. 1500 Zeilen), scrollen, tippen.
11. Test 17: Endlosschleife starten, „Abbrechen“ drücken, App weiter bedienen.
12. Rotation, Tastatur, S Pen und Import/Export prüfen.
