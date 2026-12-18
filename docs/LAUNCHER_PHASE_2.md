# XEROX Gaming Hub — Launcher Phase 2

## Implemented in this source patch
- Reworked the native Android home screen into a red/black PC game library.
- Added SAF whole-folder import. The user selects a game directory, XEROX scans for EXE files, and the user chooses the main executable.
- Persists the folder URI and relative EXE path.
- Stages the entire directory tree into app-private storage before launch, preserving DLLs and game data.
- Launches with the staged EXE parent directory as the process working directory.
- Existing per-game resolution, Box64 preset, graphics-path and fullscreen preferences remain editable.
- Clear readiness messaging prevents claiming a game is running when Wine/Box64 payload is absent.

## Not implemented / not verified
- No Wine core or Box64 executable payload is bundled in this project archive.
- No Android APK was built in this environment (Android SDK/Gradle are unavailable).
- No Windows game was launched or tested on a physical Android device.
- Touch overlay-to-Wine input injection is not implemented. A visual overlay alone would not make touch controls work; this requires the runtime's virtual mouse/keyboard/gamepad input backend and multi-touch routing.
- Mali/Vulkan driver integration and per-game compatibility database are not complete.

## Build requirements
- JDK 17, Android SDK Platform 35, Android NDK and CMake, Gradle 8.9+ (wrapper should be added by the developer/build environment).
- AndroidX DocumentFile 1.0.1 is added for Storage Access Framework tree traversal.

## Test status
Run `python3 tests/verify_launcher_phase2.py` for source-level checks. This is not a substitute for an Android build or device/gameplay test.
