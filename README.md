# Quake 1 Android Engine

An ARMv7 Android port built around the open-source FTEQW engine. The project targets 32-bit Android systems such as devices using the `armeabi-v7a` ABI.

## Features

- Native FTEQW engine with OpenGL ES rendering and Android audio support.
- Landscape-only gameplay with immersive full-screen mode.
- On-screen movement pad, look area, Fire and Jump controls.
- PAK import through Android's Storage Access Framework.
- A packaged `code_q` source workspace containing native engine C/C++ sources, headers, QuakeC gameplay scripts, and build metadata.
- In-app source editor with file browser, Save, and Build actions.
- Clang NDK folder import for on-device compilation attempts.
- GitHub Actions build for the ARMv7 debug APK.

## Game data

The engine source does not include commercial Quake game data. Select **Import Quake PAK files** and import a legally obtained `pak0.pak`. A registered/full copy may also provide `pak1.pak`.

The launcher stores game data in:

```
Android/data/com.quake1.android/files/id1/
```

Then press **Run Quake**.

## Source workspace: code_q

The first app build packages the source files from the pinned FTEQW submodule. On first launch, the app copies them into:

```
Android/data/com.quake1.android/files/code_q/
```

Important folders:

- `engine/` — native engine C files, C++ files, headers, and platform code.
- `quakec/basemod/` — original Quake gameplay scripts, including weapons, monsters, player behavior, items, and world logic.
- `plugins/` — optional engine plugin source.
- `CMakeLists.txt` — upstream FTEQW build configuration.

The original Quake gameplay scripts are QuakeC (`.qc`), not C or C++. The native renderer, platform layer, networking, and engine logic are primarily C/C++. The pinned FTEQW source revision does not contain a separate set of assembly (`.asm`/`.S`) game files; no fake assembly files are added.

Open **Open Code Editor** to browse and edit source files in the app. The editor saves changes directly into the `code_q` workspace. The same directory can be opened by a file manager that has permission to browse Android's app-specific external-storage folders.

## Importing the Clang NDK

Press **Import Clang NDK** and select the extracted toolchain root folder. For the LaraForge on-device toolchain layout, select the directory that contains both:

```
toolchain.properties
usr/
  bin/
  include/
  lib/
  arm-linux-androideabi/
```

The app copies the selected folder into its private files area and marks compiler executables as executable. Importing a toolchain does not automatically mean that it contains all tools required to rebuild the complete FTEQW engine.

## Build button and build requirements

The editor's **Build** button looks for all of the following in the imported toolchain:

1. An executable `clang` and `clang++`.
2. An executable `cmake`.
3. A compatible Android NDK CMake toolchain file named `android.toolchain.cmake`.

When all three are available, the app configures the project for `armeabi-v7a`, builds the `ftedroid` native library, and stores the resulting `libftedroid.so` in the app's private `compiled_engine` folder. The next game launch loads that rebuilt library instead of the APK's default native library.

When CMake or the Android toolchain file is missing, Build falls back to compiling the currently selected `.c`, `.cpp`, `.cc`, or `.cxx` file into an object file as a compiler check. This object file is **not** a complete game build and is not loaded by the engine. QuakeC scripts require the FTEQCC compiler to produce `progs.dat`; the current Android editor does not yet package an on-device FTEQCC compiler.

For an immediate, reproducible APK build, use GitHub Actions as described below. Editing native C/C++ engine files requires rebuilding the native library; editing a source file alone does not change the installed engine.

## Build the Android APK

Clone the project with its FTEQW submodule:

```bash
git clone --recurse-submodules https://github.com/khalilxmodz-stack/Quake-1-Android-Engine.git
cd Quake-1-Android-Engine
```

The CI workflow applies Android compatibility patches, packages the editable source workspace, runs structural checks, and builds the ARMv7 APK:

```bash
python3 scripts/patch_fte_android.py
python3 scripts/package_code_project.py
python3 scripts/verify_project.py
gradle --no-daemon :app:assembleDebug
```

Output:

```
app/build/outputs/apk/debug/app-debug.apk
```

The Android app uses `armeabi-v7a`. A successful CI build verifies that the APK and native engine compile; it does not replace real-device testing of rendering, touch controls, and user-imported toolchains.

## Android compatibility patches

The CI patch script applies Android-only fixes to the pinned FTEQW checkout during the build. It enables the GLES backend, corrects Android NDK compilation issues, includes the built-in server sources, fixes Android audio/window declarations, makes the native Activity safe when launched without a data URI, adds landscape/touch support, and permits an on-device rebuilt `libftedroid.so` to be loaded on the next launch.

These changes are applied to the CI working copy of the submodule. The upstream submodule commit is not modified.

## License and third-party code

FTEQW is included as a pinned Git submodule. Review `LICENSE` and `THIRD_PARTY_NOTICES.md` for project and third-party license information. Commercial Quake PAK files are not included.
