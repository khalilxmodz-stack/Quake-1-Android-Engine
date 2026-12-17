#!/usr/bin/env python3
"""Apply local Android-only compatibility fixes to the pinned FTEQW checkout."""
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
ENGINE = ROOT / "third_party" / "fteqw"


def replace_once(path: Path, old: str, new: str) -> None:
    if not path.is_file():
        raise SystemExit(f"Required FTEQW source file is missing: {path}")
    source = path.read_text(encoding="utf-8").replace("\r\n", "\n")
    if new in source:
        print(f"[OK] Already patched: {path.relative_to(ROOT)}")
        return
    count = source.count(old)
    if count != 1:
        raise SystemExit(
            f"Expected one matching block in {path.relative_to(ROOT)}, found {count}"
        )
    path.write_text(source.replace(old, new, 1), encoding="utf-8")
    print(f"[PATCHED] {path.relative_to(ROOT)}")


cmake_old = """SET(OpenGL_GL_PREFERENCE LEGACY)
FIND_PACKAGE(OpenGL)
IF(OpenGL_FOUND)
	SET(FTE_LIB_DEFINES ${FTE_LIB_DEFINES};GLQUAKE)
ELSE()
	MESSAGE(WARNING "opengl library NOT available. Will depend upon vulkan.")
	SET(FTE_LIB_DEFINES ${FTE_LIB_DEFINES};NO_OPENGL)
ENDIF()"""

cmake_new = """IF(ANDROID)
	# Android's video backend uses GLES headers and loads GLESv1/2/3 dynamically.
	# Desktop OpenGL discovery does not find Android's NDK GLES implementation.
	SET(FTE_LIB_DEFINES ${FTE_LIB_DEFINES};GLQUAKE)
ELSE()
	SET(OpenGL_GL_PREFERENCE LEGACY)
	FIND_PACKAGE(OpenGL)
	IF(OpenGL_FOUND)
		SET(FTE_LIB_DEFINES ${FTE_LIB_DEFINES};GLQUAKE)
	ELSE()
		MESSAGE(WARNING "opengl library NOT available. Will depend upon vulkan.")
		SET(FTE_LIB_DEFINES ${FTE_LIB_DEFINES};NO_OPENGL)
	ENDIF()
ENDIF()"""

replace_once(ENGINE / "CMakeLists.txt", cmake_old, cmake_new)
replace_once(
    ENGINE / "engine" / "gl" / "gl_viddroid.c",
    "	return VK_Init(info, extnames, VKVID_CreateSurface, NULL);",
    "	return VK_Init(info, extnames, 1, VKVID_CreateSurface, NULL);",
)
replace_once(
    ENGINE / "engine" / "common" / "bothdefs.h",
    """#ifdef ANDROID
	#define NO_PNG
	#define NO_JPEG
	#define NO_OGG
#endif""",
    """#ifdef ANDROID
	#ifndef NO_PNG
		#define NO_PNG
	#endif
	#ifndef NO_JPEG
		#define NO_JPEG
	#endif
	#ifndef NO_OGG
		#define NO_OGG
	#endif
#endif""",
)
replace_once(
    ENGINE / "engine" / "gl" / "gl_viddroid.c",
    "void GLVID_SetCaption(const const char *caption)",
    "void GLVID_SetCaption(const char *caption)",
)
replace_once(
    ENGINE / "CMakeLists.txt",
    """		SET_TARGET_PROPERTIES(ftedroid PROPERTIES COMPILE_DEFINITIONS "${FTE_LIB_DEFINES};${FTE_DEFINES};${FTE_REVISON}")
		TARGET_INCLUDE_DIRECTORIES(ftedroid PUBLIC ${FTE_INCLUDES})""",
    """		SET_TARGET_PROPERTIES(ftedroid PROPERTIES COMPILE_DEFINITIONS "${FTE_LIB_DEFINES};${FTE_DEFINES};${FTE_REVISON}")
		# Keep legacy engine warnings visible without failing Android builds on
		# known conversion, tautological comparison and unused-but-set warnings.
		TARGET_COMPILE_OPTIONS(ftedroid PRIVATE
			-Wno-error=constant-conversion
			-Wno-error=tautological-constant-out-of-range-compare
			-Wno-error=unused-but-set-variable
		)
		TARGET_INCLUDE_DIRECTORIES(ftedroid PUBLIC ${FTE_INCLUDES})""",
)
replace_once(
    ENGINE / "engine" / "qclib" / "progsint.h",
    "\t#if (__GNUC__ >= 4)\n\t\t#define safeswitch",
    "\t#if (__GNUC__ >= 4) && !defined(ANDROID)\n\t\t#define safeswitch",
)
clmain_path = ENGINE / "engine" / "client" / "cl_main.c"
clmain_source = clmain_path.read_text(encoding="utf-8").replace("\r\n", "\n")
old_context = "#endif*/\n\t\tCL_Disconnect_f ();\n\tCL_BeginServerConnect"
new_context = "#endif*/\n\tCL_Disconnect_f ();\n\tCL_BeginServerConnect"
if old_context in clmain_source:
    clmain_source = clmain_source.replace(old_context, new_context, 1)
elif new_context not in clmain_source:
    raise SystemExit("Could not find the Android disconnect context")
clmain_path.write_text(clmain_source, encoding="utf-8")
print("[PATCHED] third_party/fteqw/engine/client/cl_main.c")
replace_once(
    ENGINE / "engine" / "client" / "p_script.c",
    "ptype->looks.stretch!=0.05",
    "ptype->looks.stretch!=0.05f",
)
replace_once(
    ENGINE / "engine" / "client" / "p_script.c",
    "ptype->clipbounce != 0.8",
    "ptype->clipbounce != 0.8f",
)
replace_once(
    ENGINE / "engine" / "gl" / "gl_backend.c",
    "\t\tvec4_t pendingcolourflat;",
    "\t\tavec4_t pendingcolourflat;",
)
replace_once(
    ENGINE / "engine" / "gl" / "gl_backend.c",
    "static void colourgen(const shaderpass_t *pass, int cnt, vec4_t *src, vec4_t *dst, const mesh_t *mesh)",
    "static void colourgen(const shaderpass_t *pass, int cnt, avec4_t *src, avec4_t *dst, const mesh_t *mesh)",
)
replace_once(
    ENGINE / "engine" / "vk" / "vk_backend.c",
    "static void colourgen(const shaderpass_t *pass, int cnt, byte_vec4_t *srcb, avec4_t *srcf, vec4_t *dst, const mesh_t *mesh)",
    "static void colourgen(const shaderpass_t *pass, int cnt, byte_vec4_t *srcb, avec4_t *srcf, avec4_t *dst, const mesh_t *mesh)",
)
replace_once(
    ENGINE / "engine" / "vk" / "vk_backend.c",
    "\t\t\tvec4_t *fte_restrict map;\n\t\t\tunsigned int mno;\n\t\t\tmap = VKBE_AllocateStreamingSpace(DB_VBO, vertcount * sizeof(vec4_t), buffer, offset);",
    "\t\t\tavec4_t *fte_restrict map;\n\t\t\tunsigned int mno;\n\t\t\tmap = VKBE_AllocateStreamingSpace(DB_VBO, vertcount * sizeof(avec4_t), buffer, offset);",
)
replace_once(
    ENGINE / "engine" / "vk" / "vk_backend.c",
    "\t\tvec4_t *fte_restrict map;\n\t\tunsigned int mno;\n\t\tmap = VKBE_AllocateStreamingSpace(DB_VBO, vertcount * sizeof(vec4_t), buffer, offset);",
    "\t\tavec4_t *fte_restrict map;\n\t\tunsigned int mno;\n\t\tmap = VKBE_AllocateStreamingSpace(DB_VBO, vertcount * sizeof(avec4_t), buffer, offset);",
)
replace_once(
    ENGINE / "engine" / "gl" / "gl_viddroid.c",
    "ANativeWindow *sys_nativewindow;",
    "extern ANativeWindow *sys_nativewindow;",
)
replace_once(
    ENGINE / "CMakeLists.txt",
    """\t\tADD_LIBRARY(ftedroid MODULE
\t\t\t${FTE_ARCH_FILES}
\t\t\t${FTE_COMMON_FILES}
\t\t\t${FTE_CLIENT_FILES}
\t\t)""",
    """\t\tADD_LIBRARY(ftedroid MODULE
\t\t\t${FTE_ARCH_FILES}
\t\t\t${FTE_COMMON_FILES}
\t\t\t${FTE_CLIENT_FILES}
\t\t\t${FTE_SERVER_FILES}
\t\t)""",
)
sound_path = ENGINE / "engine" / "client" / "snd_droid.c"
sound_lines = sound_path.read_text(encoding="utf-8").replace("\r\n", "\n").splitlines()
old_sound_decl = "extern int sys_soundflags;"
new_sound_decl = "int sys_soundflags;"
if old_sound_decl in sound_lines:
    sound_lines[sound_lines.index(old_sound_decl)] = new_sound_decl
elif new_sound_decl not in sound_lines:
    raise SystemExit("Could not find the Android sound flag declaration")
sound_path.write_text("\n".join(sound_lines) + "\n", encoding="utf-8")
print("[PATCHED] third_party/fteqw/engine/client/snd_droid.c")
print("FTEQW Android compatibility patches are ready.")

# Keep the launcher entry path safe when Android starts the Activity with ACTION_MAIN
# (which has no file URI). The upstream code previously passed null to a JNI String.
activity_path = ENGINE / "engine" / "droid" / "src" / "com" / "fteqw" / "FTENativeActivity.java"
replace_once(
    activity_path,
    """protected void onCreate(android.os.Bundle savedInstanceState)
	{
		getWindow().takeSurface(this);""",
    """protected void onCreate(android.os.Bundle savedInstanceState)
	{
		super.onCreate(savedInstanceState);
		getWindow().takeSurface(this);""",
)
replace_once(
    activity_path,
    """		super.onCreate(savedInstanceState);
	}
	
	//random helpers""",
    """		// super.onCreate(savedInstanceState) is called at the start.
	}

	//random helpers""",
)
replace_once(
    activity_path,
    """		String s = intent.getScheme();
		if (s=="content")""",
    """		// The launcher starts without a data URI; never pass null into JNI.
		if (intent == null || intent.getData() == null)
			return;
		String s = intent.getScheme();
		if ("content".equals(s))""",
)


# Native landscape mode, optional rebuilt engine loading, and an Android touch overlay.
replace_once(
    activity_path,
    """static
\t{
\t\tSystem.loadLibrary("ftedroid");\t//registers the methods properly.
\t}""",
    """private static boolean sEngineLibraryLoaded;
\tprivate void loadEngineLibrary()
\t{
\t\tif (sEngineLibraryLoaded)
\t\t\treturn;
\t\tjava.io.File customEngine = new java.io.File(getFilesDir(), "compiled_engine/libftedroid.so");
\t\tif (customEngine.isFile())
\t\t\tSystem.load(customEngine.getAbsolutePath());
\t\telse
\t\t\tSystem.loadLibrary("ftedroid");
\t\tsEngineLibraryLoaded = true;
\t}""",
)
replace_once(
    activity_path,
    """private NativeContentView mNativeContentView;""",
    """private android.view.SurfaceView mGameSurface;
\tprivate QuakeTouchOverlay mTouchOverlay;
\tprivate android.widget.FrameLayout mGameFrame;
\tprivate int mFixedSurfaceWidth = -1;
\tprivate int mFixedSurfaceHeight = -1;""",
)
replace_once(
    activity_path,
    """\t\tsuper.onCreate(savedInstanceState);
\t\tgetWindow().takeSurface(this);""",
    """\t\tsuper.onCreate(savedInstanceState);
\t\tloadEngineLibrary();
\t\tsetRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);""",
)
replace_once(
    activity_path,
    """\t\tmNativeContentView = new NativeContentView(this);
\t\tmNativeContentView.mActivity = this;
\t\tsetContentView(mNativeContentView);
\t\tmNativeContentView.requestFocus();
\t\tmNativeContentView.getViewTreeObserver().addOnGlobalLayoutListener(this);""",
    """\t\tandroid.widget.FrameLayout gameFrame = new android.widget.FrameLayout(this);
\t\tmGameFrame = gameFrame;
\t\tmGameSurface = new android.view.SurfaceView(this);
\t\tmGameSurface.setFocusable(true);
\t\tmGameSurface.setFocusableInTouchMode(true);
\t\tmGameSurface.getHolder().setFormat(android.graphics.PixelFormat.RGB_565);
\t\tmGameSurface.getHolder().addCallback(this);
\t\tgameFrame.addView(mGameSurface, new android.widget.FrameLayout.LayoutParams(
\t\t\t\tandroid.widget.FrameLayout.LayoutParams.MATCH_PARENT,
\t\t\t\tandroid.widget.FrameLayout.LayoutParams.MATCH_PARENT));
\t\tmTouchOverlay = new QuakeTouchOverlay(this);
\t\tmTouchOverlay.setVisibility(android.view.View.VISIBLE);
\t\tgameFrame.addView(mTouchOverlay, new android.widget.FrameLayout.LayoutParams(
\t\t\t\tandroid.widget.FrameLayout.LayoutParams.MATCH_PARENT,
\t\t\t\tandroid.widget.FrameLayout.LayoutParams.MATCH_PARENT));
\t\tsetContentView(gameFrame);
\t\tmGameSurface.requestFocus();
\t\tgameFrame.getViewTreeObserver().addOnGlobalLayoutListener(this);
\t\tapplyImmersiveMode();""",
)
replace_once(
    activity_path,
    """\tpublic boolean dispatchTouchEvent(MotionEvent event)
\t{\t//works when mouse is pressed...
\t\treturn motionEvent(event);
\t}""",
    """\tpublic boolean dispatchTouchEvent(MotionEvent event)
\t{
\t\tif (mTouchOverlay != null)
\t\t\treturn mTouchOverlay.handleMotionEvent(event);
\t\treturn motionEvent(event);
\t}""",
)
replace_once(
    activity_path,
    """\t//random helpers""",
    """\tprivate void applyImmersiveMode()
\t{
\t\tgetWindow().getDecorView().setSystemUiVisibility(
\t\t\t\tandroid.view.View.SYSTEM_UI_FLAG_FULLSCREEN
\t\t\t\t| android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
\t\t\t\t| android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
\t\t\t\t| android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
\t\t\t\t| android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
\t\t\t\t| android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
\t}
\t@Override
\tpublic void onWindowFocusChanged(boolean hasFocus)
\t{
\t\tsuper.onWindowFocusChanged(hasFocus);
\t\tif (hasFocus)
\t\t\tapplyImmersiveMode();
\t}

\t//random helpers""",
)

replace_once(
    activity_path,
    """\tpublic void surfaceChanged(android.view.SurfaceHolder holder, int format, int width, int height)
\t{
\t\tsurfacechange(true, true, holder, holder.getSurface());
\t}""",
    """\tpublic void surfaceChanged(android.view.SurfaceHolder holder, int format, int width, int height)
\t{
\t\tint frameWidth = (mGameFrame != null) ? mGameFrame.getWidth() : mGameSurface.getWidth();
\t\tint frameHeight = (mGameFrame != null) ? mGameFrame.getHeight() : mGameSurface.getHeight();
\t\tandroid.util.Log.i("FTEDroid", "Surface buffer=" + width + "x" + height
\t\t\t\t+ " view=" + frameWidth + "x" + frameHeight
\t\t\t\t+ " config=" + getResources().getConfiguration().orientation);
\t\tif (frameWidth > frameHeight && frameWidth > 0 && frameHeight > 0
\t\t\t\t&& (width != frameWidth || height != frameHeight))
\t\t{
\t\t\tmFixedSurfaceWidth = frameWidth;
\t\t\tmFixedSurfaceHeight = frameHeight;
\t\t\tandroid.util.Log.w("FTEDroid", "Correcting SurfaceHolder buffer to landscape "
\t\t\t\t\t+ frameWidth + "x" + frameHeight);
\t\t\tholder.setFixedSize(frameWidth, frameHeight);
\t\t\treturn;
\t\t}
\t\tif (frameWidth < frameHeight)
\t\t{
\t\t\tandroid.util.Log.e("FTEDroid", "Game view is still portrait: " + frameWidth + "x" + frameHeight);
\t\t\tsetRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
\t\t\tif (mGameFrame != null)
\t\t\t\tmGameFrame.requestLayout();
\t\t}
\t\tsurfacechange(true, true, holder, holder.getSurface());
\t}

\tprivate void enforceLandscapeSurfaceSize()
\t{
\t\tif (mGameFrame == null || mGameSurface == null)
\t\t\treturn;
\t\tint width = mGameFrame.getWidth();
\t\tint height = mGameFrame.getHeight();
\t\tif (width > height && width > 0 && height > 0
\t\t\t\t&& (mFixedSurfaceWidth != width || mFixedSurfaceHeight != height))
\t\t{
\t\t\tmFixedSurfaceWidth = width;
\t\t\tmFixedSurfaceHeight = height;
\t\t\tandroid.util.Log.i("FTEDroid", "Enforcing landscape buffer " + width + "x" + height);
\t\t\tmGameSurface.getHolder().setFixedSize(width, height);
\t\t}
\t}

\t@Override
\tpublic void onConfigurationChanged(android.content.res.Configuration configuration)
\t{
\t\tsuper.onConfigurationChanged(configuration);
\t\tapplyImmersiveMode();
\t\tif (configuration.orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE)
\t\t\tsetRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
\t\tif (mGameFrame != null)
\t\t{
\t\t\tmGameFrame.requestLayout();
\t\t\tmGameFrame.post(new Runnable()
\t\t\t{
\t\t\t\t@Override public void run() { enforceLandscapeSurfaceSize(); }
\t\t\t});
\t\t}
\t}""",
)

replace_once(
    ENGINE / "engine" / "client" / "sys_droid.c",
    """\t\tHost_Init(&parms);
\t\tSys_Printf("Host Inited\\n");""",
    """\t\tHost_Init(&parms);
\t\t// User config files can restore a portrait screen angle. Force the
\t\t// landscape rotation after Host_Init has loaded all saved configs.
\t\tcvar_t *screenAngle = Cvar_FindVar("gl_screenangle");
\t\tif (screenAngle)
\t\t\tCvar_ForceSet(screenAngle, "90");
\t\telse
\t\t\tSys_Printf("WARNING: gl_screenangle cvar was not registered.\\n");
\t\tSys_Printf("Host Inited\\n");""",
)

replace_once(
    ENGINE / "engine" / "gl" / "gl_viddroid.c",
    "extern cvar_t vid_vsync;",
    "extern cvar_t vid_vsync;\nextern cvar_t sys_orientation;",
)

replace_once(
    ENGINE / "engine" / "gl" / "gl_viddroid.c",
    """\tif (!sys_nativewindow)
\t{
\t\tSys_Printf("GLVID_Init failed: no window known yet\\n");
\t\treturn false;\t//not at this time...
\t}

//\tvid.pixelwidth = ANativeWindow_getWidth(sys_window);
//\tvid.pixelheight = ANativeWindow_getHeight(sys_window);""",
    """\tif (!sys_nativewindow)
\t{
\t\tSys_Printf("GLVID_Init failed: no window known yet\\n");
\t\treturn false;\t//not at this time...
\t}

\t// A SurfaceView can retain portrait buffer geometry after the Activity is
\t// switched to landscape. Correct producer buffers before creating EGL.
\tint nativeWidth = ANativeWindow_getWidth(sys_nativewindow);
\tint nativeHeight = ANativeWindow_getHeight(sys_nativewindow);
\tif (sys_orientation.string && !strcmp(sys_orientation.string, "landscape")
\t\t\t&& nativeWidth > 0 && nativeHeight > nativeWidth)
\t{
\t\tint nativeFormat = ANativeWindow_getFormat(sys_nativewindow);
\t\tint geometryResult = ANativeWindow_setBuffersGeometry(
\t\t\t\tsys_nativewindow, nativeHeight, nativeWidth, nativeFormat);
\t\tSys_Printf("Android landscape buffer correction: %dx%d -> %dx%d (result %d)\\n",
\t\t\t\tnativeWidth, nativeHeight, nativeHeight, nativeWidth, geometryResult);
\t}
\telse
\t{
\t\tSys_Printf("Android native window before EGL: %dx%d\\n", nativeWidth, nativeHeight);
\t}

//\tvid.pixelwidth = ANativeWindow_getWidth(sys_window);
//\tvid.pixelheight = ANativeWindow_getHeight(sys_window);""",
)
replace_once(
    ENGINE / "engine" / "gl" / "gl_viddroid.c",
    """\teglQuerySurface(sys_display, sys_surface, EGL_WIDTH, &w);
\teglQuerySurface(sys_display, sys_surface, EGL_HEIGHT, &h);
\tvid.pixelwidth = w;
\tvid.pixelheight = h;""",
    """\teglQuerySurface(sys_display, sys_surface, EGL_WIDTH, &w);
\teglQuerySurface(sys_display, sys_surface, EGL_HEIGHT, &h);
\tSys_Printf("Android EGL surface after orientation correction: %dx%d\\n", w, h);
\tif (sys_orientation.string && !strcmp(sys_orientation.string, "landscape") && w < h)
\t\tSys_Printf("WARNING: EGL surface is still portrait despite landscape request (%dx%d).\\n", w, h);
\tvid.pixelwidth = w;
\tvid.pixelheight = h;""",
)

replace_once(
    activity_path,
    """\tprivate boolean motionEvent(MotionEvent event)
\t{""",
    """\tstatic void sendTouchKey(int deviceId, boolean down, int androidKey)
\t{
\t\tkeypress(deviceId, down, androidKey, 0);
\t}
\tstatic void sendTouchMouse(int deviceId, int buttons)
\t{
\t\tmousepress(deviceId, buttons);
\t}
\tstatic void sendTouchMotion(int deviceId, int action, float x, float y, float size)
\t{
\t\tmotion(deviceId, action, x, y, 0, size);
\t}

\tprivate boolean motionEvent(MotionEvent event)
\t{""",
)

replace_once(
    activity_path,
    """else if (ors.equalsIgnoreCase("landscape"))
					ori = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;""",
    """else if (ors.equalsIgnoreCase("landscape"))
					ori = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE;""",
)
replace_once(
    activity_path,
    """\t\tsetRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);""",
    """\t\tsetRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);""",
)

replace_once(
    ENGINE / "engine" / "droid" / "fte.cfg",
    """exec touch.cfg""",
    """// The native Android overlay supplies movement, fire, jump and look input.
sys_orientation "landscape"
// FTEQW must rotate its own 3D view and 2D HUD to match the landscape Android frame.
gl_screenangle "90"
bind w +forward
bind s +back
bind a +moveleft
bind d +moveright
bind mouse1 +attack
bind mouse2 +jump""",
)
