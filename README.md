# Crimson Skies

An original 3D arcade flight-combat game built in Java with libGDX. The project is designed around a shared game core with a desktop LWJGL3 launcher and browser builds through **gdx-teavm**, including WebAssembly GC.

## Current playable slice

- Procedurally generated low-poly aircraft and ocean; no external assets are required yet.
- Cockpit and chase cameras, swept delta-wing fighters, and aerodynamic arcade flight handling with lift, drag, wind, and stall behavior.
- Three hostile fighters with pursuit, turning and return fire.
- Forward guns, target-locked homing missiles, health and a radar.
- A first mission with a clear completion / aircraft-lost state.

## Controls

| Key | Action |
| --- | --- |
| S / W | Pitch up / down |
| A / D | Yaw left / right |
| Q / E | Roll |
| Left Shift / Left Ctrl | Increase / decrease throttle |
| X | Fire guns |
| Z | Fire a lock-on missile |
| C | Toggle cockpit / chase camera |
| R | Restart after mission end |

## Build

Requires JDK 17 or newer. The included Gradle wrapper downloads the pinned Gradle version automatically.

Run the desktop build:

```sh
./gradlew :desktop:run
```

Build the browser WebAssembly GC target:

```sh
./gradlew :web:gdx_teavm_web_wasm_build
```

Build the JavaScript browser target as a compatibility option:

```sh
./gradlew :web:gdx_teavm_web_js_build
```

To run the web development server, use the corresponding `gdx_teavm_web_wasm_run` or `gdx_teavm_web_js_run` task. If a task name differs in a future plugin release, list the generated tasks with `./gradlew :web:tasks --all`.

The browser build needs a browser with WebGL 2 and WebAssembly GC support. The JavaScript target is included as a fallback for browsers that do not support the Wasm GC runtime.

## Direction

The next milestones are a proper hangar and aircraft unlock tree, mission selection and briefing, additional mission types, improved flight physics, audio, and original visual assets. Aircraft and mission data will remain in the shared Java core so desktop and web builds stay in sync.
