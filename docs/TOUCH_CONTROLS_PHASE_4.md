# XEROX Touch Controls — Phase 4

## Implemented in this phase
- Persisted per-app touch mapping profile (W/A/S/D + four configurable action keys by default).
- Touch layout diagnostic view with a virtual joystick, four action buttons, look-delta area, pointer-ID tracking, multi-touch support, and release-on-cancel behavior.
- Editable mappings stored in app preferences.
- Diagnostic event sink records key down/up and look deltas for the mapper test.

## Critical integration limitation
This is a functioning Android touch mapper/diagnostic, **not yet an in-game Wine controller**. The current project does not contain a game rendering surface, XServer/Vortek input endpoint, or a runtime IPC protocol that consumes touch events. `XeroxRuntime.nativeLaunch()` only forks/execs Box64 and Wine; it does not attach the process to an Android-rendered game surface. Android also does not permit an ordinary app to inject arbitrary touch events into another process. Therefore the diagnostic sink deliberately does not pretend to send input into Wine.

## Required next integration
Integrate a licensed/compatible XServer or equivalent renderer/input backend (the upstream source audit records the relevant submodule as absent), define an IPC transport for pointer/key events, connect this overlay to the renderer surface, then validate on-device against a known test application and a real game. Until then, game-control support must be shown as **not connected**.

## Validation scope
Run `python3 tests/verify_touch_controls_phase4.py`. These are source-level regression checks only. They do not prove Android rendering, multi-touch hardware behavior, Wine input delivery, or game compatibility. APK build and physical-device testing remain outstanding because Android SDK/NDK/Gradle are not available in the current build environment.
