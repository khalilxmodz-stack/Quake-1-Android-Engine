#!/usr/bin/env python3
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
REQUIRED = [
    ROOT / ".gitmodules",
    ROOT / "settings.gradle",
    ROOT / "app/build.gradle",
    ROOT / "app/src/main/AndroidManifest.xml",
    ROOT / "app/src/main/java/com/fteqw/QuakeLauncherActivity.java",
    ROOT / "third_party/fteqw/CMakeLists.txt",
    ROOT / "third_party/fteqw/engine/droid/src/com/fteqw/FTENativeActivity.java",
    ROOT / "third_party/fteqw/engine/client/sys_droid.c",
]

missing = [str(path.relative_to(ROOT)) for path in REQUIRED if not path.is_file()]
if missing:
    print("Missing required project files:")
    for item in missing:
        print(f" - {item}")
    sys.exit(1)

gradle = (ROOT / "app/build.gradle").read_text(encoding="utf-8")
manifest = (ROOT / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
launcher = (ROOT / "app/src/main/java/com/fteqw/QuakeLauncherActivity.java").read_text(encoding="utf-8")

checks = {
    "ARMv7 ABI filter": "armeabi-v7a" in gradle,
    "Android FTEQW CMake target": "FTE_ENGINE_FTEDROID" in gradle,
    "native engine activity": "com.fteqw.FTENativeActivity" in manifest,
    "SAF document picker": "ACTION_OPEN_DOCUMENT" in launcher,
    "PAK0 import validation": 'pak0.pak' in launcher,
    "touchscreen engine source": (ROOT / "third_party/fteqw/engine/droid/configs/touch.cfg").is_file(),
}

failed = [name for name, passed in checks.items() if not passed]
for name, passed in checks.items():
    print(f"[{'OK' if passed else 'FAIL'}] {name}")

if failed:
    sys.exit(1)

print("Project structure checks passed.")
