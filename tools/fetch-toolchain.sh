#!/usr/bin/env bash
# Fetches the prebuilt on-device clang toolchain and puts it into the app module.
#
# Google's NDK ships host compilers only (linux-x86_64, macOS, Windows); none of them
# can run on a tablet. This script takes the arm64 clang that ships inside the
# CodeAssist NDK plugin APK (clang 18.1.8 + lld + an NDK r27 sysroot) and splits it
# the way Android requires:
#   * executables that we run  -> app/src/main/jniLibs/arm64-v8a/*.so
#     (the installer unpacks those into an executable directory)
#   * files that are only read -> app/src/main/assets/toolchain.zip (headers, libs)
set -euo pipefail

APK_URL="https://github.com/tyron12233/CodeAssist/releases/download/v3.28.0/CodeAssist-NDK-Plugin-3.28.0.apk"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
CACHE="${CPPSTUDIO_CACHE:-${TMPDIR:-/tmp}/cppstudio-toolchain}"
APK="$CACHE/ndk-plugin.apk"

mkdir -p "$CACHE" "$ROOT/app/src/main/jniLibs/arm64-v8a" "$ROOT/app/src/main/assets"

if [ ! -f "$APK" ]; then
  echo "Downloading toolchain ($(basename "$APK")) ..."
  curl -fL --retry 3 -o "$APK" "$APK_URL"
fi

rm -rf "$CACHE/extract"
mkdir -p "$CACHE/extract"
unzip -q -o "$APK" -d "$CACHE/extract"

cp "$CACHE/extract"/lib/arm64-v8a/libLLVM.so \
   "$CACHE/extract"/lib/arm64-v8a/libclang-cpp.so \
   "$CACHE/extract"/lib/arm64-v8a/libllvmtools.so \
   "$CACHE/extract"/lib/arm64-v8a/libld-gnu-lld.so \
   "$CACHE/extract"/lib/arm64-v8a/libc++_shared.so \
   "$ROOT/app/src/main/jniLibs/arm64-v8a/"
cp "$CACHE/extract/assets/toolchain.zip" "$ROOT/app/src/main/assets/toolchain.zip"

# Android's loader ignores LD_LIBRARY_PATH for apps and does not search the directory
# of an executable. Without a run path the compiler stops with
#   CANNOT LINK EXECUTABLE ".../libllvmtools.so": library "libclang-cpp.so" not found
# DT_RUNPATH=$ORIGIN (supported since API 24) makes every library find its siblings
# in the app's native library directory.
PATCHELF="$(command -v patchelf || true)"
if [ -z "$PATCHELF" ]; then
  echo "Installing patchelf ..."
  python3 -m pip install --quiet --upgrade patchelf
  PATCHELF="$(python3 -c 'import sysconfig; print(sysconfig.get_path("scripts") + "/patchelf")')"
fi
for lib in libllvmtools.so libld-gnu-lld.so libclang-cpp.so libLLVM.so; do
  "$PATCHELF" --set-rpath '$ORIGIN' "$ROOT/app/src/main/jniLibs/arm64-v8a/$lib"
  printf '%-20s %s\n' "$lib" "$("$PATCHELF" --print-rpath "$ROOT/app/src/main/jniLibs/arm64-v8a/$lib")"
done

echo "jniLibs:"
ls -l "$ROOT/app/src/main/jniLibs/arm64-v8a"
echo "assets:"
ls -l "$ROOT/app/src/main/assets/toolchain.zip"
