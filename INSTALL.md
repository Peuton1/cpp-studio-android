# Installieren und arbeiten mit C++ Studio

## 1. Was du brauchst

| Punkt | Wert |
|---|---|
| Gerät | Android-Tablet mit **arm64** (z. B. Samsung Galaxy Tab S10 FE) |
| Android | 8.0 oder neuer |
| Datei | `cpp-studio-1.0.2-arm64.apk` |
| Größe | 94.932.886 Bytes (ca. 90,5 MiB) |
| SHA-256 | `ce2f0cb17ee683df2e0631a17c7a5d9472bd75d2e83edaf13da60ad419582eb5` |
| Internet | nur für den Download nötig, die App arbeitet offline |

Download-Seite: <https://cppstudio-download-ebqwaa-preview.freebuff.site>
Direkte Datei: <https://cppstudio-download-ebqwaa-preview.freebuff.site/cpp-studio-1.0.2-arm64.apk>

## 2. Installieren

1. Öffne die Download-Seite im Browser des Tablets.
2. Tippe auf **APK herunterladen** (Ordner **Downloads**).
3. Tippe die Datei an.
4. Android fragt nach der Erlaubnis: **Einstellungen** → **Dieser Quelle vertrauen**
   → zurück → **Installieren**.
5. Play Protect warnt: **Trotzdem installieren**.

Eine alte Version wird überschrieben; die App-Daten bleiben erhalten.

## 3. Erster Start

1. App **C++ Studio** öffnen.
2. Der erste Start entpackt den Compiler (ca. 50 MB).
3. In der Konsole erscheint:

```
Compiler bereit: clang version 18.1.8 ...
```

Kommt stattdessen „Der Compiler antwortet nicht“, druckt die App danach eine
**Diagnose**: Ordner, Dateiliste mit Größen und Suchpfade. Diese Zeilen bitte
mitschicken.

## 4. Compiler prüfen

1. Oben rechts **⋮** tippen.
2. **Compiler prüfen** wählen.
3. Erwartet:

```
--- Compiler-Selbsttest ---
$ .../clang --driver-mode=g++ ...
Hello World!
Selbsttest bestanden: Kompilieren und Ausführen funktionieren.
```

Damit sind clang, Linker, ausführbare Datei und Programmstart auf dem Gerät
nachgewiesen.

## 5. Arbeitsablauf

| Schritt | Aktion | Taste |
|---|---|---|
| Datei öffnen | Explorer links, Datei antippen | – |
| Schreiben | in den Editor tippen | – |
| Speichern | Diskette oder Menü | `Strg+S` |
| Kompilieren | Hammer oder Menü | `F9` |
| Ausführen | Play-Symbol | `F10` |
| Kompilieren und ausführen | **Build & Run** | `F11` |
| Abbrechen | Stopp-Symbol in der Konsole | – |
| Suchen | Menü → Suchen und ersetzen | `Strg+F` |

Die Konsole zeigt Fehler mit Datei und Zeile. Ein Programm mit `cin` wartet auf
das Eingabefeld unter der Konsole; Text tippen, dann **Senden**.

## 6. Erstes eigenes Programm

1. `main.cpp` ist geöffnet. Ersetze den Inhalt:

```cpp
#include <iostream>
#include <string>

int main() {
    std::string name;
    std::cout << "Wie heißt du? ";
    std::getline(std::cin, name);
    std::cout << "Hallo, " << name << "!" << std::endl;
    return 0;
}
```

2. `Strg+S`, dann `F11`.
3. Namen in das Eingabefeld tippen, **Senden**.
4. Erwartet: `Wie heißt du? Hallo, Anna!`

## 7. Wenn etwas nicht geht

| Meldung | Ursache | Lösung |
|---|---|---|
| `library "libclang-cpp.so" not found` | 1.0.0/1.0.1: Android-Loader fand die Compiler-Bibliotheken nicht | 1.0.2 installieren; dort tragen die Bibliotheken den Laufzeitpfad `$ORIGIN` |
| „App nicht installiert“ | falsche Architektur oder Android zu alt | arm64 und Android 8+ nötig |
| Play Protect blockiert | unbekannte Quelle | „Trotzdem installieren“ |
| „Der Compiler antwortet nicht“ | Entpacken unvollständig, Speicher voll | Diagnose-Ausgabe prüfen; App-Daten löschen, App neu starten |
| „Compiler wird vorbereitet …“ bleibt stehen | erster Start dauert | 30 Sekunden warten |
| `error:` in der Konsole | Fehler im Quellcode | Zeile prüfen, korrigieren, `F9` |
| Tastatur verdeckt den Editor | – | Konsole ausblenden |

## 8. Grenzen

- Nur `arm64-v8a`, Android 8.0 oder neuer.
- Kein Google Play, kein Debugger, kein CMake/Make.
- Kein Autosave: vor dem Schließen speichern (`Strg+S`).
- Gerätetests sind nicht abgeschlossen; der Selbsttest zeigt den Stand auf
deinem Gerät.
