#!/usr/bin/env python3
"""Package editable FTEQW source files into the Android app's code_q assets."""
from pathlib import Path
import shutil

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "third_party" / "fteqw"
DEST = ROOT / "app" / "src" / "main" / "assets" / "code_q"

EXTENSIONS = {
    ".c", ".h", ".cc", ".cpp", ".cxx", ".qc", ".src", ".asm", ".s", ".S",
    ".inc", ".def", ".cmake", ".py", ".sh", ".mk", ".in",
}
SPECIAL_NAMES = {"CMakeLists.txt", "Makefile", "README", "LICENSE"}
SKIP_PARTS = {".git", "build", "Build", "CMakeFiles", "__pycache__"}

if not (SOURCE / "CMakeLists.txt").is_file():
    raise SystemExit("FTEQW submodule is missing. Checkout with submodules enabled.")

if DEST.exists():
    shutil.rmtree(DEST)
DEST.mkdir(parents=True)

copied = 0
total_bytes = 0
for path in SOURCE.rglob("*"):
    if not path.is_file() or any(part in SKIP_PARTS for part in path.parts):
        continue
    if path.name not in SPECIAL_NAMES and path.suffix not in EXTENSIONS:
        continue
    relative = path.relative_to(SOURCE)
    target = DEST / relative
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(path, target)
    copied += 1
    total_bytes += path.stat().st_size

guide = DEST / "CODE_Q_README.md"
guide.write_text(
    """# code_q - Quake source workspace

This folder contains editable FTEQW engine sources (C/C++/headers), QuakeC
gameplay scripts, and build metadata from the pinned FTEQW submodule.

- engine/ contains the native engine code.
- quakec/basemod/ contains the original Quake gameplay source scripts.
- plugins/ contains optional engine plugin source.
- CMakeLists.txt is the upstream engine build definition.

PAK files are game data and are not source code. Editing a .pak does not
change the C/C++ engine. Edit QuakeC scripts for gameplay rules or C/C++
engine files for engine behavior.

QuakeC .qc/.src gameplay projects are compiled by the ARMv7 FTEQCC binary
bundled separately in the APK. The in-app Build action can place a rebuilt
basemod progs.dat into the game's id1 folder.

A full native C/C++ engine rebuild still needs executable CMake and a
compatible Android NDK CMake toolchain file in the imported toolchain. Without
those files the editor only compiles one selected C/C++ translation unit to
an object file; that object alone is not a rebuilt engine.
""",
    encoding="utf-8",
)
print(f"Packaged {copied} source/build files ({total_bytes / (1024 * 1024):.1f} MiB) into {DEST}")
