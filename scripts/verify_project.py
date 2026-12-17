#!/usr/bin/env python3
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
ENGINE = ROOT / "third_party" / "fteqw"
REQUIRED = [
    ROOT / ".gitmodules",
    ROOT / "settings.gradle",
    ROOT / "app/build.gradle",
    ROOT / "app/src/main/AndroidManifest.xml",
    ROOT / "app/src/main/java/com/fteqw/QuakeLauncherActivity.java",
    ROOT / "app/src/main/java/com/fteqw/CodeEditorActivity.java",
    ROOT / "app/src/main/java/com/fteqw/QuakeTouchOverlay.java",
    ROOT / "scripts/package_code_project.py",
    ROOT / "scripts/build_android_fteqcc.sh",
    ROOT / "tools/fteqcc/CMakeLists.txt",
    ROOT / "scripts/patch_fte_android.py",
    ENGINE / "CMakeLists.txt",
    ENGINE / "engine/droid/src/com/fteqw/FTENativeActivity.java",
    ENGINE / "engine/client/sys_droid.c",
    ENGINE / "engine/client/snd_droid.c",
    ENGINE / "engine/gl/gl_viddroid.c",
    ENGINE / "engine/common/bothdefs.h",
    ENGINE / "engine/qclib/progsint.h",
    ENGINE / "engine/client/cl_main.c",
    ENGINE / "engine/client/p_script.c",
    ENGINE / "engine/gl/gl_backend.c",
    ENGINE / "engine/vk/vk_backend.c",
    ENGINE / "engine/gl/gl_viddroid.c",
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
editor = (ROOT / "app/src/main/java/com/fteqw/CodeEditorActivity.java").read_text(encoding="utf-8")
touch_overlay = (ROOT / "app/src/main/java/com/fteqw/QuakeTouchOverlay.java").read_text(encoding="utf-8")
patcher = (ROOT / "scripts/patch_fte_android.py").read_text(encoding="utf-8")
native_activity = (ENGINE / "engine/droid/src/com/fteqw/FTENativeActivity.java").read_text(encoding="utf-8")
package_script = (ROOT / "scripts/package_code_project.py").read_text(encoding="utf-8")
cmake = (ENGINE / "CMakeLists.txt").read_text(encoding="utf-8")
video = (ENGINE / "engine/gl/gl_viddroid.c").read_text(encoding="utf-8")
bothdefs = (ENGINE / "engine/common/bothdefs.h").read_text(encoding="utf-8")
progsint = (ENGINE / "engine/qclib/progsint.h").read_text(encoding="utf-8")
clmain = (ENGINE / "engine/client/cl_main.c").read_text(encoding="utf-8")
pscript = (ENGINE / "engine/client/p_script.c").read_text(encoding="utf-8")
glbackend = (ENGINE / "engine/gl/gl_backend.c").read_text(encoding="utf-8")
vkbackend = (ENGINE / "engine/vk/vk_backend.c").read_text(encoding="utf-8")
glviddroid = (ENGINE / "engine/gl/gl_viddroid.c").read_text(encoding="utf-8")
ftedroid_target = cmake.split("ADD_LIBRARY(ftedroid MODULE", 1)[1].split(")", 1)[0]
sysdroid = (ENGINE / "engine/client/sys_droid.c").read_text(encoding="utf-8")
snddroid = (ENGINE / "engine/client/snd_droid.c").read_text(encoding="utf-8")

checks = {
    "ARMv7 ABI filter": "armeabi-v7a" in gradle,
    "Build only the Android engine target": 'targets "ftedroid"' in gradle,
    "Android engine includes built-in server": "${FTE_SERVER_FILES}" in ftedroid_target,
    "Android GLES renderer enabled": "IF(ANDROID)" in cmake and "FTE_LIB_DEFINES};GLQUAKE" in cmake,
    "Updated Vulkan initializer": "VK_Init(info, extnames, 1, VKVID_CreateSurface, NULL)" in video,
    "Android GL caption declaration": "void GLVID_SetCaption(const char *caption)" in video and "const const char" not in video,
    "Android QuakeC switch macros use safe Android branch": "#if (__GNUC__ >= 4) && !defined(ANDROID)" in progsint,
    "CL_Disconnect indentation is warning-free": "#endif*/\n\tCL_Disconnect_f ();\n\tCL_BeginServerConnect" in clmain,
    "Float literals match float fields": "ptype->looks.stretch!=0.05f" in pscript and "ptype->clipbounce != 0.8f" in pscript,
    "OpenGL colour arrays use 16-byte aligned types": "avec4_t pendingcolourflat;" in glbackend and "int cnt, avec4_t *src, avec4_t *dst" in glbackend,
    "Vulkan colour arrays use 16-byte aligned types": "avec4_t *fte_restrict map;" in vkbackend and "avec4_t *dst, const mesh_t *mesh)" in vkbackend,
    "Android native window has a single definition": (
        any(line.strip() == "ANativeWindow *sys_nativewindow;" for line in sysdroid.splitlines())
        and any(line.strip() == "extern ANativeWindow *sys_nativewindow;" for line in glviddroid.splitlines())
        and not any(line.strip() == "ANativeWindow *sys_nativewindow;" for line in glviddroid.splitlines())
    ),
    "Android sound status flag is defined once": (
        any(line.strip() == "int sys_soundflags;" for line in snddroid.splitlines())
        and not any(line.strip() == "extern int sys_soundflags;" for line in snddroid.splitlines())
    ),
    "Known legacy warning handling": all(flag in cmake for flag in (
        "-Wno-error=constant-conversion",
        "-Wno-error=tautological-constant-out-of-range-compare",
        "-Wno-error=unused-but-set-variable",
    )),
    "native engine activity": "com.fteqw.FTENativeActivity" in manifest,
    "SAF PAK document picker": "ACTION_OPEN_DOCUMENT" in launcher,
    "Clang NDK folder import": "ACTION_OPEN_DOCUMENT_TREE" in launcher and "Import Clang NDK" in launcher,
    "Source editor entry point": "Open Code Editor" in launcher and "CodeEditorActivity" in manifest,
    "Editable Quake source project": "code_q" in launcher and "FTEQW" in package_script,
    "Editor supports native C/C++ build": "cmake" in editor and "libftedroid.so" in editor,
    "Editor discovers imported Clang": "clang++" in editor and "clang-ndk" in editor,
    "QuakeC build uses bundled FTEQCC": "buildQuakeC()" in editor and "bin/armeabi-v7a/fteqcc" in editor and "Compile QuakeC" in editor,
    "ARMv7 FTEQCC source target is built": "add_executable(fteqcc" in (ROOT / "tools/fteqcc/CMakeLists.txt").read_text(encoding="utf-8") and "NO_ZLIB" in (ROOT / "tools/fteqcc/CMakeLists.txt").read_text(encoding="utf-8"),
    "Dedicated SurfaceView owns the native game surface": "mGameSurface = new android.view.SurfaceView(this)" in patcher and "mGameSurface.getHolder().addCallback(this)" in patcher,
    "SurfaceView is measured inside the landscape FrameLayout": "gameFrame.addView(mGameSurface" in patcher and "setContentView(gameFrame)" in patcher,
    "Activity no longer keeps the whole Window surface": "mGameSurface.getHolder().addCallback(this)" in patcher and "mGameSurface.requestFocus()" in patcher,
    "Fullscreen flags are restored after window focus": "applyImmersiveMode()" in patcher and "onWindowFocusChanged(boolean hasFocus)" in patcher,
    "Surface dimensions are logged for orientation diagnostics": "Surface buffer=" in patcher and "view=" in patcher,
    "Surface buffer is corrected to match landscape view": "holder.setFixedSize(frameWidth, frameHeight)" in patcher and "enforceLandscapeSurfaceSize()" in patcher,
    "Orientation config changes trigger layout and buffer correction": "onConfigurationChanged(android.content.res.Configuration configuration)" in patcher and "mGameFrame.requestLayout()" in patcher,
    "Native EGL buffer geometry is corrected when portrait": "ANativeWindow_setBuffersGeometry" in patcher and "ANativeWindow_getWidth(sys_nativewindow)" in patcher and "nativeHeight, nativeWidth" in patcher,
    "EGL dimensions are logged after correction": "Android EGL surface after orientation correction" in patcher and "WARNING: EGL surface is still portrait" in patcher,
    "On-screen touch overlay": "QuakeTouchOverlay" in patcher and "sendTouchKey" in patcher and "handleMotionEvent" in touch_overlay,
    "Touch controls use enlarged hit targets": "padRadius() { return dp(112); }" in touch_overlay and "actionRadius() { return dp(60); }" in touch_overlay and "float r = dp(40);" in touch_overlay,
    "Landscape supports reverse landscape rotation": "SCREEN_ORIENTATION_SENSOR_LANDSCAPE" in patcher and "screenOrientation=\"sensorLandscape\"" in manifest,
    "ARMv7 FTEQCC asset exists": (ROOT / "app/src/main/assets/bin/armeabi-v7a/fteqcc").is_file(),
    "Touch movement and action bindings": all(key in patcher for key in ("bind w +forward", "bind s +back", "bind mouse1 +attack", 'sys_orientation "landscape"')),
    "FTEQW renderer rotates its scene and HUD for landscape": 'gl_screenangle "90"' in patcher,
    "Optional rebuilt native library can be loaded": "compiled_engine/libftedroid.so" in patcher,
    "Packaged source project root": (ROOT / "app/src/main/assets/code_q/CMakeLists.txt").is_file(),
    "Packaged QuakeC gameplay source": (ROOT / "app/src/main/assets/code_q/quakec/basemod/weapons.qc").is_file(),
    "Native Activity calls super.onCreate before SurfaceView setup": native_activity.index("super.onCreate(savedInstanceState);") < native_activity.index("getWindow().setFormat(android.graphics.PixelFormat.RGB_565);"),
    "Native Activity uses SurfaceView instead of taking the whole Window surface": "mGameSurface = new android.view.SurfaceView(this)" in native_activity and "mGameSurface.getHolder().addCallback(this)" in native_activity and "getWindow().takeSurface(this)" not in native_activity,
    "Native Activity calls super.onCreate exactly once": native_activity.count("super.onCreate(savedInstanceState);") == 1,
    "Launcher intent without data URI is safe": "if (intent == null || intent.getData() == null)" in native_activity,
    "Content URI scheme uses value equality": 'if ("content".equals(s))' in native_activity,
    "PAK0 import validation": "pak0.pak" in launcher,
    "Android no-media defines are guarded": all(
        f"#ifndef {macro}" in bothdefs for macro in ("NO_PNG", "NO_JPEG", "NO_OGG")
    ),
    "touchscreen controls": (ENGINE / "engine/droid/configs/touch.cfg").is_file(),
}

failed = [name for name, passed in checks.items() if not passed]
for name, passed in checks.items():
    print(f"[{'OK' if passed else 'FAIL'}] {name}")

if failed:
    sys.exit(1)

print("Project structure checks passed.")
