# Where to study the Quake engine

The engine source is pinned under `third_party/fteqw`.

Useful starting points:

- `engine/client/cl_main.c` — client frame orchestration.
- `engine/client/cl_input.c` — keyboard, mouse and movement input.
- `engine/client/cl_parse.c` — server message parsing.
- `engine/client/snd_droid.c` — Android audio backend.
- `engine/client/sys_droid.c` — Android platform lifecycle and filesystem setup.
- `engine/gl/gl_viddroid.c` — Android graphics/surface backend.
- `engine/droid/configs/touch.cfg` — on-screen touch controls and bindings.

FTEQW is a feature-rich Quake engine rather than a line-for-line copy of the original 1996 executable. It is selected here for its existing Android backend. The launcher can be built separately from the engine, and the original Quake gameplay code can be studied in focused modules.
