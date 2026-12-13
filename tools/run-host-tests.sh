#!/usr/bin/env bash
# Compiles and runs the C++ test programs in tests/cpp on the build machine.
# This checks the test programs themselves. It does NOT replace a run on the tablet.
set -u

CXX="${CXX:-g++}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WORK="$(mktemp -d)"
PASS=0
FAIL=0
LINES=()

pass() { PASS=$((PASS + 1)); LINES+=("PASS  $1"); }
fail() { FAIL=$((FAIL + 1)); LINES+=("FAIL  $1 - $2"); }

compile_run() { # name standard source expected [stdin]
  local name="$1" std="$2" src="$3" expected="$4" input="${5-}"
  local bin="$WORK/$(basename "$src" .cpp)"
  if ! "$CXX" -std="$std" -Wall -Wextra -o "$bin" "$src" >"$WORK/err" 2>&1; then
    fail "$name" "Compilerfehler: $(head -1 "$WORK/err")"
    return
  fi
  local out
  if [ -n "$input" ]; then
    out="$(printf '%s\n' "$input" | "$bin")"
  else
    out="$("$bin")"
  fi
  if [[ "$out" == *"$expected"* ]]; then
    pass "$name"
  else
    fail "$name" "erwartet '$expected', erhalten '$out'"
  fi
}

echo "C++ Studio - Host-Tests der Testprogramme ($("$CXX" --version | head -1))"
echo

compile_run "01 Hello World"        c++17 "$ROOT/tests/cpp/01_hello.cpp"        "Hello World!"
compile_run "02 Variablen/Typen"    c++17 "$ROOT/tests/cpp/02_datentypen.cpp"    "42 3.5 A true C++"
compile_run "03 Berechnungen"       c++17 "$ROOT/tests/cpp/03_rechnen.cpp"      "10 4 21 2 2.33333"
compile_run "04 Bedingungen"        c++17 "$ROOT/tests/cpp/04_bedingungen.cpp"  "gerade vier"
compile_run "05 Schleifen"          c++17 "$ROOT/tests/cpp/05_schleifen.cpp"    "1 2 3 | 3 2 1 | 1"
compile_run "06 Funktionen"         c++17 "$ROOT/tests/cpp/06_funktionen.cpp"   "25 25"
compile_run "07 Arrays und Vektoren" c++17 "$ROOT/tests/cpp/07_vektoren.cpp"    "6 10 5"
compile_run "08 Programmeingabe"    c++17 "$ROOT/tests/cpp/08_eingabe.cpp"      "Du bist 33 Jahre alt." "33"
compile_run "11 C++17"              c++17 "$ROOT/tests/cpp/11_cpp17.cpp"        "C++17 17 3"
compile_run "12 C++20"              c++20 "$ROOT/tests/cpp/12_cpp20.cpp"        "C++20 10 1"
compile_run "13 C++23"              c++23 "$ROOT/tests/cpp/13_cpp23.cpp"        "C++23 1"

# 09: several translation units
if "$CXX" -std=c++17 -Wall -o "$WORK/projekt" \
    "$ROOT/tests/cpp/09_projekt/main.cpp" "$ROOT/tests/cpp/09_projekt/funktionen.cpp" >"$WORK/err" 2>&1; then
  out="$("$WORK/projekt")"
  if [[ "$out" == *"42"* ]]; then pass "09 Mehrere Quelldateien"; else fail "09 Mehrere Quelldateien" "Ausgabe '$out'"; fi
else
  fail "09 Mehrere Quelldateien" "Compilerfehler: $(head -1 "$WORK/err")"
fi

# 10: invalid code must fail
if "$CXX" -std=c++17 -o "$WORK/fehler" "$ROOT/tests/cpp/10_fehler.cpp" >"$WORK/err" 2>&1; then
  fail "10 Compilerfehler wird erkannt" "ungueltiger Code wurde akzeptiert"
else
  if grep -q "error" "$WORK/err"; then
    pass "10 Compilerfehler wird erkannt"
  else
    fail "10 Compilerfehler wird erkannt" "keine Fehlermeldung"
  fi
fi

# 16: large file (1500 functions)
{
  echo "#include <iostream>"
  for i in $(seq 1 1500); do
    echo "int f$i(int x) { return x + $i; }"
  done
  echo "int main() {"
  echo "    int s = 0;"
  for i in $(seq 1 1500); do echo "    s += f$i(1);"; done
  echo "    std::cout << s << std::endl;"
  echo "    return 0;"
  echo "}"
} > "$WORK/gross.cpp"
start=$(date +%s)
if "$CXX" -std=c++17 -O0 -o "$WORK/gross" "$WORK/gross.cpp" >"$WORK/err" 2>&1; then
  out="$("$WORK/gross")"
  dur=$(( $(date +%s) - start ))
  if [ "$out" = "1127250" ]; then pass "16 Grosse Datei (1500 Funktionen, ${dur}s)"; else fail "16 Grosse Datei" "Ausgabe '$out'"; fi
else
  fail "16 Grosse Datei" "Compilerfehler: $(head -1 "$WORK/err")"
fi

echo
for line in "${LINES[@]}"; do echo "  $line"; done
echo
echo "Ergebnis: $PASS bestanden, $FAIL fehlgeschlagen"
rm -rf "$WORK"
[ "$FAIL" -eq 0 ]
