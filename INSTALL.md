# Installieren und arbeiten mit C++ Studio

Diese Anleitung beschreibt den ganzen Weg: Datei auf das Tablet bringen,
installieren, Compiler prüfen, Programm schreiben und starten.

## 1. Was du brauchst

| Punkt | Wert |
|---|---|
| Gerät | Android-Tablet mit **arm64** (z. B. Samsung Galaxy Tab S10 FE) |
| Android | 8.0 oder neuer |
| Datei | `cpp-studio-1.0.1-arm64.apk` |
| Größe | 94.924.250 Bytes (ca. 90,5 MiB) |
| SHA-256 | `3fa42a72e15d14a8485d42f3721075eddb4f7678d91510518cb52a9a4533e081` |
| Internet | nur für den Download nötig, die App arbeitet offline |

Die Datei liegt im Projektordner unter `dist/cpp-studio-1.0.1-arm64.apk`.
Im Chat öffnet der Link in der rechten Leiste die Datei; dort kannst du sie
herunterladen.

Zusätzlich liegt sie auf einer Download-Seite mit direkter Datei:

- Seite: <https://cppstudio-download-ebqwaa-preview.freebuff.site>
- Datei: <https://cppstudio-download-ebqwaa-preview.freebuff.site/cpp-studio-1.0.1-arm64.apk>

## 2. Datei auf das Tablet bringen

Weg A – Download auf dem Tablet:

1. Öffne im Browser des Tablets die Seite
   <https://cppstudio-download-ebqwaa-preview.freebuff.site>.
2. Tippe auf **APK herunterladen**.
3. Die Datei landet im Ordner **Downloads**.

Weg B – über USB:

1. Schließe das Tablet an den Rechner.
2. Kopiere die APK in den Ordner **Download** auf dem Tablet.

## 3. Installation erlauben

Android blockiert Apps aus unbekannten Quellen. Das ist normal.

1. Tippe im Dateimanager auf die APK.
2. Android fragt: „Aus dieser Quelle installieren?“ → **Einstellungen** öffnen.
3. Schalte **Dieser Quelle vertrauen** (oder „Unbekannte Apps zulassen“) ein.
4. Zurück, dann **Installieren**.

Kommt eine Play-Protect-Warnung: **Trotzdem installieren** wählen. Die App
braucht keine Berechtigungen und kein Internet.

## 4. Erster Start

1. App **C++ Studio** öffnen.
2. Der erste Start entpackt den Compiler (ca. 50 MB, wenige Sekunden).
3. In der Konsole erscheint:

```
Compiler bereit: clang version 18.1.8 ...
```

Das ist der Beweis, dass der Compiler auf dem Gerät läuft. Erscheint stattdessen
eine Fehlermeldung, siehe Abschnitt 8.

## 5. Compiler prüfen (Gerätetest in 10 Sekunden)

1. Oben rechts auf **⋮** tippen.
2. **Compiler prüfen** wählen.
3. Erwartete Ausgabe in der Konsole:

```
--- Compiler-Selbsttest ---
$ .../clang --driver-mode=g++ ...
Hello World!
Selbsttest bestanden: Kompilieren und Ausführen funktionieren.
```

Damit sind Quellcode, clang, Linker, ausführbare Datei und Programmstart auf
deinem Tablet nachgewiesen.

## 6. Der Arbeitsablauf

| Schritt | Aktion | Taste |
|---|---|---|
| Datei öffnen | Explorer links, Datei antippen | – |
| Schreiben | in den Editor tippen | – |
| Speichern | Disketten-Symbol oder Menü | `Strg+S` |
| Kompilieren | Hammer-Symbol oder Menü | `F9` |
| Ausführen | Play-Symbol | `F10` |
| Kompilieren und ausführen | Schaltfläche **Build & Run** | `F11` |
| Abbrechen | Stopp-Symbol in der Konsole | – |
| Suchen | Menü → Suchen und ersetzen | `Strg+F` |
| Rückgängig | Menü | `Strg+Z` |

Die Konsole unten zeigt Compilerfehler mit Datei und Zeile. Ein Programm mit
`cin` wartet auf das Eingabefeld unter der Konsole; Text tippen, dann **Senden**.

## 7. Erstes eigenes Programm

1. `main.cpp` ist schon geöffnet.
2. Ersetze den Inhalt durch:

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

3. `Strg+S`, dann `F11`.
4. In das Eingabefeld unter der Konsole einen Namen tippen und **Senden**.
5. Erwartete Ausgabe:

```
Wie heißt du? Hallo, Anna!
```

Mehr Testprogramme liegen in `tests/cpp/` im Repository.

## 8. Wenn etwas nicht geht

| Meldung | Ursache | Lösung |
|---|---|---|
| „App nicht installiert“ | falsche Architektur oder zu altes Android | Gerät muss arm64 und Android 8+ haben |
| Play Protect blockiert | unbekannte Quelle | „Trotzdem installieren“ |
| `` library "libclang-cpp.so" not found `` | alte Version 1.0.0 | Version 1.0.1 installieren, dort ist der Fehler behoben |
| „Der Compiler antwortet nicht“ | Entpacken unvollständig oder Speicher voll | Speicherplatz prüfen, App-Daten löschen, App neu starten |
| „Compiler wird vorbereitet …“ bleibt stehen | erster Start dauert | 30 Sekunden warten |
| Kompilierung meldet `error:` | Fehler im Quellcode | Zeile in der Meldung prüfen, korrigieren, `F9` |
| Programm startet nicht | `targetSdk`-Schutz des Systems | App ist auf `targetSdk 28` gesetzt; bei Fehler den Selbsttest ausführen |
| Tastatur verdeckt den Editor | – | Editor scrollt automatisch; Konsole bei Bedarf ausblenden |

## 9. Was die App nicht kann

- Kein Google-Play-Upload (`targetSdk 28` ist für Sideloading gedacht).
- Keine x86-Emulatoren, keine 32-Bit-Geräte.
- Kein Debugger, kein CMake/Make.
- Kein Autosave: vor dem Schließen speichern (`Strg+S`).
