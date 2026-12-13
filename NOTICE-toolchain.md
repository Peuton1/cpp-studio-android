# Toolchain: Herkunft und Lizenzen

C++ Studio kompiliert auf dem Gerät. Google liefert im Android NDK **keinen** Compiler,
der auf Android selbst läuft: jede `clang`-Datei im NDK ist ein Programm für
Linux-x86_64, macOS oder Windows. Ein eigenes LLVM-Cross-Build für Android arm64
braucht etwa 13 GB und mehrere Stunden.

Deshalb bündelt die App einen fertigen, für Android arm64 gebauten Compiler:

- Quelle: `CodeAssist-NDK-Plugin-3.28.0.apk`,
  Release `v3.28.0` von https://github.com/tyron12233/CodeAssist
- Inhalt: clang 18.1.8, lld 18.1.8, LLVM-Binutils, NDK-r27-Sysroot (API 26, arm64)
- Ablage in dieser App:
  - `jniLibs/arm64-v8a/` – ausführbare Programme (`libllvmtools.so`,
    `libld-gnu-lld.so`, `libLLVM.so`, `libclang-cpp.so`, `libc++_shared.so`)
  - `assets/toolchain.zip` – nur gelesene Dateien (Header, Link-Bibliotheken,
    clang-Ressourcen)
- Abruf: `tools/fetch-toolchain.sh` (die Binärdateien sind bewusst nicht im Git,
  weil sie rund 150 MB belegen)

## Lizenzen

| Bestandteil | Lizenz |
|---|---|
| LLVM / clang / lld | Apache License 2.0 mit LLVM Exception |
| libc++ / libc++abi | MIT |
| Android NDK Sysroot (Bionic-Header, Stubs) | Apache License 2.0 |

Die Lizenztexte liegen im Release der CodeAssist-NDK-Plugins und in den
Upstream-Projekten (https://llvm.org/LICENSE.txt, https://libcxx.llvm.org).
Die Binärdateien werden unverändert weitergegeben.

C++ Studio selbst steht unter der MIT-Lizenz (siehe `LICENSE`).
