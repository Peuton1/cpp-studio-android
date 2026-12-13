# Prüfbericht – C++ Studio 1.0.2

Stand: 13. Dezember 2026

## A. Was auf dem Gerät gemeldet wurde

Der Nutzer installierte 1.0.0 auf einem Samsung-Tablet. Jede Kompilierung und der
Selbsttest endeten mit Exit 1:

```
CANNOT LINK EXECUTABLE ".../lib/arm64/libllvmtools.so":
library "libclang-cpp.so" not found: needed by main executable
```

## B. Ursachenanalyse

1. **1.0.0:** Der mitgelieferte clang liegt als `libllvmtools.so` mit
   `DT_NEEDED libclang-cpp.so` und `libLLVM.so` im App-Bibliotheksordner. Android
   ignoriert `LD_LIBRARY_PATH` für Apps und durchsucht den Ordner der Datei nicht.
   Die Bibliotheken hatten keinen `DT_RUNPATH`. Der Prozess startete also nicht;
   clang wurde nie ausgeführt.
2. **1.0.1 (falsche Spur):** Ich hielt die Meldung für einen Linker-Fehler und
   ergänzte `-L<nativeLibDir>` und `-Wl,--as-needed` im Link-Kommando. Das wirkt
   erst, nachdem der Compiler startet, und konnte den Fehler nicht beheben. Die
   Änderung bleibt als Absicherung, war aber nicht die Lösung.
3. **1.0.2 (richtig):** `DT_RUNPATH=$ORIGIN` in `libllvmtools.so`, `libld-gnu-lld.so`,
   `libclang-cpp.so`, `libLLVM.so` (patchelf, im Build-Skript). `$ORIGIN` ist seit
   API 24 dokumentiert. Damit findet der Loader die Nachbarbibliotheken ohne
   Umgebungsvariable. Gebaute Programme erhalten `-Wl,-rpath,<nativeLibraryDir>`
   für `libc++_shared.so`.

## C. Status der Funktionen

| Funktion | Status | Nachweis |
|---|---|---|
| Build (Debug/Release, signiert) | FUNKTIONIERT | `BUILD SUCCESSFUL`, `apksigner verify` |
| Dateiverwaltung | FUNKTIONIERT | 10 JVM-Tests |
| Undo/Redo | FUNKTIONIERT | 6 JVM-Tests |
| C++-Tokenizer | FUNKTIONIERT | 8 JVM-Tests |
| Kommandozeile, Linkersuche, rpath | FUNKTIONIERT | 6 JVM-Tests |
| Testprogramme (Host, g++ 13) | FUNKTIONIERT | 14/14 |
| Laufzeitpfad in der APK | GEPRÜFT | `readelf -d` auf die `.so` aus der APK: `RUNPATH [$ORIGIN]` |
| Download der APK | GEPRÜFT | 94.932.886 Bytes, SHA-256 gleich, Signatur gültig |
| Compiler auf dem Gerät | OFFEN | Fix eingebaut, noch nicht auf Hardware bestätigt |
| Programmstart, stdin/stdout, Abbruch | OFFEN | Code vorhanden, Gerät fehlt |
| Editor, SAF, Rotation, Tastatur, S Pen | OFFEN | Code vorhanden, Gerät fehlt |

„OFFEN“ heißt: nicht auf Android ausgeführt. Ich bezeichne das nicht als fertig.

## D. Fehler, die behoben wurden

| Fehler | Änderung |
|---|---|
| `libclang-cpp.so` nicht gefunden (1.0.0) | `DT_RUNPATH=$ORIGIN` in den vier Compiler-Bibliotheken |
| gebautes Programm hätte `libc++_shared.so` nicht gefunden | `-Wl,-rpath,<nativeLibraryDir>` im Link-Kommando |
| Diagnose fehlte | Bei Startfehler druckt die App Ordner, Dateiliste und Suchpfade |
| Statusleiste unter der Gestenleiste | `navigationBarsPadding()` |
| Konsole unter der Tastatur | `imePadding()` |
| Explorer verdeckte im Hochformat den Editor | Overlay startet geschlossen |
| Ordner umbenennen brach ab | Tabs werden gespeichert, geschlossen, neu geöffnet |
| Abbruch galt als Fehler | eigener Abbruch-Status |
| Binärdateien als Text geöffnet | NUL-Byte-Prüfung |
| Compilerprüfung erst beim ersten Build | `clang --version` beim Start |
| Fokusverlust nach Rotation | Fokus nur ohne offene Datei |
| `F10` startete Programm eines anderen Projekts | Ordnervergleich |
| Projektbuild kompilierte alte Tabs | alle offenen Dateien des Ordners speichern |
| Löschen verwarf Änderungen | vorher speichern |
| Selbsttest nicht abbrechbar | eigener Prozess-Handle |

## E. Messwerte

| Punkt | Wert |
|---|---|
| Version | 1.0.2 (versionCode 3) |
| Architektur | arm64-v8a |
| min / target / compile | 26 / 28 / 35 |
| Release-APK | 94.932.886 Bytes, signiert |
| SHA-256 | `ce2f0cb17ee683df2e0631a17c7a5d9472bd75d2e83edaf13da60ad419582eb5` |
| Zertifikat | `857b552d5c588fb144b921fda401ad31398fe096541825b378956b0f92c7cbe7` |
| JVM-Tests | 30/30 |
| Hosttests | 14/14 |
| Klon baut | ja, `BUILD SUCCESSFUL` |

## F. Was der Nutzer prüfen soll

1. 1.0.2 installieren, App öffnen.
2. Warten auf „Compiler bereit“ oder die Diagnose-Zeilen mitschicken.
3. **⋮** → **Compiler prüfen**. Erwartet: `Hello World!` und „Selbsttest bestanden“.

Bleibt der Fehler, sind die Diagnose-Zeilen aus der Konsole die Grundlage für
den nächsten Schritt. Sie zeigen Ordnerinhalt, Größen und Suchpfade.

## G. Grenzen

- Keine Gerätetests in der Bauumgebung (x86_64, kein KVM, kein Emulator).
- Nur arm64-v8a. Kein Debugger, kein CMake/Make.
- Kein Asset auf GitHub-Releases (Upload-Grenze 25 MB); Download über die Seite.
- `targetSdk 28` ist für Sideloading gedacht.
- Kein Autosave.
