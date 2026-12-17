# Third-party notices

## FTEQW

- Project: https://github.com/fte-team/fteqw
- Pinned upstream commit: `f09ac7cccd2d713ddf881d3f1324703082c2cfe4`
- Location: `third_party/fteqw`
- License: GNU General Public License, version 2 (GPL-2.0).
- The engine is pinned as a Git submodule. Its upstream commit and repository history remain unchanged. The Android build applies local Android compatibility edits to the CI checkout only (GLES feature define, updated Vulkan initializer signature, and guarded Android media feature macros, and the duplicate `const` in the Android GL backend, and scoped warning handling for legacy engine code, and Android-safe QuakeC switch macros, the misleading indentation in the client disconnect code, and inclusion of the built-in server source list for single-player support), via `scripts/patch_fte_android.py`. These are not committed back to the upstream FTEQW project.

The Android launcher written for this repository is separate project code. This repository does not include Quake commercial game data, such as `pak0.pak` or `pak1.pak`. Users must provide game data they are legally entitled to use.

See the FTEQW repository's `README.md` and `LICENSE` for full terms.
