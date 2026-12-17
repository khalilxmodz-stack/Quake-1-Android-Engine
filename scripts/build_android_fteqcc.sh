#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ANDROID_SDK_ROOT="\${ANDROID_SDK_ROOT:-\${ANDROID_HOME:-}}"
if [[ -z "$ANDROID_SDK_ROOT" ]]; then
  echo "ANDROID_SDK_ROOT/ANDROID_HOME is not set" >&2
  exit 1
fi

NDK_VERSION="\${ANDROID_NDK_VERSION:-27.2.12479018}"
NDK_ROOT="$ANDROID_SDK_ROOT/ndk/$NDK_VERSION"
TOOLCHAIN_FILE="$NDK_ROOT/build/cmake/android.toolchain.cmake"
CMAKE_BIN="$ANDROID_SDK_ROOT/cmake/3.22.1/bin/cmake"

if [[ ! -f "$TOOLCHAIN_FILE" ]]; then
  echo "Android NDK toolchain file not found: $TOOLCHAIN_FILE" >&2
  exit 1
fi
if [[ ! -x "$CMAKE_BIN" ]]; then
  echo "CMake 3.22.1 not found: $CMAKE_BIN" >&2
  exit 1
fi

BUILD_DIR="$ROOT/build/fteqcc-armv7"
ASSET_DIR="$ROOT/app/src/main/assets/bin/armeabi-v7a"
mkdir -p "$ASSET_DIR"

"$CMAKE_BIN" -S "$ROOT/tools/fteqcc" -B "$BUILD_DIR" \
  -DCMAKE_TOOLCHAIN_FILE="$TOOLCHAIN_FILE" \
  -DANDROID_ABI=armeabi-v7a \
  -DANDROID_PLATFORM=android-23 \
  -DCMAKE_BUILD_TYPE=Release \
  -DCMAKE_RUNTIME_OUTPUT_DIRECTORY="$ASSET_DIR"

"$CMAKE_BIN" --build "$BUILD_DIR" --target fteqcc --parallel 2

if [[ ! -f "$ASSET_DIR/fteqcc" ]]; then
  BUILT="$(find "$BUILD_DIR" -type f -name fteqcc -print -quit)"
  if [[ -z "$BUILT" ]]; then
    echo "FTEQCC executable was not produced" >&2
    exit 1
  fi
  cp "$BUILT" "$ASSET_DIR/fteqcc"
fi

chmod 755 "$ASSET_DIR/fteqcc"
file "$ASSET_DIR/fteqcc"
echo "Packaged ARMv7 FTEQCC at app/src/main/assets/bin/armeabi-v7a/fteqcc"
