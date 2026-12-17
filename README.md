# Quake 1 Android Engine

An ARMv7 Android port built around the open-source FTEQW engine. The project targets 32-bit Android systems such as devices using the `armeabi-v7a` ABI.

## Features

- Native FTEQW engine with OpenGL ES rendering and Android audio support.
- Sensor-landscape gameplay with immersive full-screen mode; both left- and right-facing landscape orientations are accepted.
- Native rendering runs in a dedicated Android `SurfaceView` sized by the landscape layout, with the touch UI composed above it.
- FTEQW `gl_screenangle 90` rotation for the 3D view and HUD, plus landscape SurfaceHolder/EGL buffer enforcement and native-window dimension diagnostics.
- Enlarged on-screen movement pad, look area, Fire and Jump controls.
- PAK import through Android's Storage Access Framework.
- A packaged `code_q` source workspace containing native engine C/C++ sources, headers, QuakeC gameplay scripts, and build metadata.
- In-app source editor with file browser, Save, and Build actions.
- Clang NDK folder import for on-device C/C++ compilation attempts.
- Bundled ARMv7 FTEQCC executable for compiling QuakeC gameplay scripts on the phone.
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

The **Build** button chooses the compiler based on the selected file:

- For `.qc` or `.src`, it uses the ARMv7 FTEQCC compiler bundled in the APK. It finds the nearest `progs.src`, `csprogs.src`, `ssqc.src`, or `menu.src` manifest and compiles that QuakeC project. When the selected project is `quakec/basemod`, the resulting `progs.dat` is copied to the game's `id1` folder so the next game launch uses the updated gameplay code.
- For `.c`, `.cpp`, `.cc`, or `.cxx`, it attempts a complete Android engine rebuild when the imported toolchain contains executable CMake and a compatible `android.toolchain.cmake` file. The rebuilt `libftedroid.so` is saved privately and loaded on the next launch.
- If the C/C++ toolchain does not contain CMake and the Android NDK CMake toolchain file, the editor can compile only the selected translation unit to an object file as a compiler check. An object file is not a complete engine and is not loaded by the game.

The **Import Clang NDK** action provides the Clang compiler/sysroot used for native C/C++ work. FTEQCC is packaged separately for the phone's ARMv7 ABI, so QuakeC builds do not require the user to provide another compiler.

For an immediate, reproducible APK build, use GitHub Actions as described below. Editing native C/C++ engine files requires a full native-library rebuild; editing a source file alone does not change the installed engine.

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

The CI patch script applies Android-only fixes to the pinned FTEQW checkout during the build. It enables the GLES backend, corrects Android NDK compilation issues, includes the built-in server sources, fixes Android audio/window declarations, makes the native Activity safe when launched without a data URI, replaces the Activity-owned whole-window surface with a dedicated `SurfaceView`, keeps the window in sensor-landscape, composes touch controls above the game surface, restores immersive mode after focus changes, sets FTEQW `gl_screenangle` to 90 degrees so the 3D scene and 2D HUD are rotated together into landscape, enforces the SurfaceHolder buffer size to match the landscape view, corrects portrait `ANativeWindow` buffer geometry before EGL creation, logs both native-window and EGL dimensions, and permits an on-device rebuilt `libftedroid.so` to be loaded on the next launch.

These changes are applied to the CI working copy of the submodule. The upstream submodule commit is not modified.

## License and third-party code

FTEQW is included as a pinned Git submodule. Review `LICENSE` and `THIRD_PARTY_NOTICES.md` for project and third-party license information. Commercial Quake PAK files are not included.
