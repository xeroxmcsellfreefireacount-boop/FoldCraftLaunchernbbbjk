# XEROX OS — Native Android starter

**Chosen direction:** Native Android (Kotlin + JNI) with compatibility as the primary goal.

## What is implemented in this starter
- Native Android launcher screen with a red/charcoal XEROX identity.
- Windows EXE document picker using Android Storage Access Framework (SAF).
- Persisted game library and persisted URI read permissions where the provider supports them.
- Per-game settings stored locally: Box64 preset, graphics path, resolution, fullscreen.
- Runtime boundary (`XeroxRuntime`) and JNI/CMake shared-library stub.
- Honest runtime state: launch is blocked until the actual Windows compatibility runtime is integrated.

## What is NOT implemented yet
- Wine prefix creation/management.
- Box64 execution and x86_64 process setup.
- Wine server, wineserver lifecycle, environment setup, mounts, registry and DLL configuration.
- DXVK/VKD3D/WineD3D selection and Vulkan/OpenGL driver initialization.
- ALSA/audio bridge, input bridge, game process monitoring, crash recovery.
- Bundling/extracting the installable runtime payload archives.

This is an Android launcher foundation, **not a playable Windows emulator and not a completed Winlator fork**.

## Build
Open this folder in Android Studio (JDK 17, Android SDK 35, NDK and CMake installed), then build the `app` debug variant. A Gradle wrapper is not included. Android Studio can use its installed Gradle distribution or generate a wrapper locally.

## Uploaded source archive findings
The supplied `winlator-main.zip` README describes Winlator as an Android application that runs Windows x86_64 applications using Wine and Box86/Box64. Its `.gitmodules` file declares three submodules:
- `app` → `winlator-app` (Android app source)
- `vortek`
- `gladio`

In the uploaded ZIP, those submodule directories are empty. The archive does include runtime payload folders such as `installable_components`, `wine_addons`, `glibc_patches`, `input_controls`, and `android_alsa`. Therefore the payloads alone are insufficient to build or launch the engine.

## Compatibility policy
- Prefer a compatibility preset by default; expose performance/stability as per-game choices.
- Detect ABI and GPU at runtime. Do not assume every MediaTek Helio device has the same Vulkan capabilities.
- Turnip is an Adreno-oriented driver path; do not select it for Mali. Mali needs a separately validated Zink/VirGL/native Vulkan path according to the device and driver stack.
- Do not promise all Windows games will run. Compatibility must be established game-by-game and device-by-device.

## Licensing
The uploaded archive includes a LICENSE file. Before redistributing a derived app, preserve required notices and verify the license of every bundled component independently (Wine, Box64, Mesa/Turnip, DXVK, VKD3D, ALSA and other payloads may have different terms). This starter does not copy binary payloads into the APK.

## Runtime phase 1 (JNI execution boundary)

The JNI layer now performs EGL/OpenGL renderer inspection and contains a real `fork`/`execv` path that invokes Box64 with Wine and the selected EXE, configures a per-game Wine prefix/home, and redirects output to an app-private log. The selected EXE is staged from its SAF URI into app-private storage. The runtime still remains **not ready** until Box64, Wine and their required libraries are installed in `filesDir/xerox-engine/`; the uploaded archive does not supply the missing Android orchestration source or a complete runtime root. See `docs/RUNTIME_PHASE_1.md`.


## Launcher Phase 2
The current patch adds complete game-folder import and a redesigned game-library home. See `docs/LAUNCHER_PHASE_2.md` for implemented scope and unverified runtime/input limitations.


## Runtime Phase 3
The app can now import and validate a complete prebuilt engine ZIP. See `docs/ENGINE_BUNDLE_FORMAT.md` and `docs/RUNTIME_PHASE_3.md`. This source package does not include Wine Core or Box64 binaries and therefore is not yet a runnable Windows-game APK.


## Touch controls — Phase 4

The app now includes an editable touch layout and a multi-touch diagnostic screen (virtual joystick, four action buttons, look-delta area, key down/up transitions). Run `python3 tests/verify_touch_controls_phase4.py` for source-level checks.

**Important limitation:** this diagnostic mapper is not yet connected to Wine. The current source has no game renderer/XServer input endpoint or IPC consumer. Do not interpret a passing mapper test as proof that touch controls work inside Windows games. See `docs/TOUCH_CONTROLS_PHASE_4.md`.


## GPU Phase 5
Native Vulkan capability probing and conservative Mali G52/G57 path assessment are documented in `docs/GPU_PHASE_5.md`. Run `python3 tests/verify_gpu_phase5.py`. This does not yet provide a Wine Vulkan renderer or prove game compatibility.

## Phase 6 — console UI and GitHub APK build
The home screen now uses a console-inspired red/charcoal presentation with game cover cards. A GitHub Actions workflow is provided at `.github/workflows/android-apk.yml`; it runs the source checks, builds `:app:assembleDebug`, and uploads the debug APK artifact. See `docs/PHASE_6_UI_AND_CI.md` for device scope and limitations.


## Phase 7 — Store portals, internal file browser, and SoC profiles
The latest revision adds a Game Stores directory (Steam, Epic, GOG, itch.io, Humble, Ubisoft, EA, Battle.net, Amazon Games), a XEROX in-app folder browser after a scoped Android folder grant, MediaTek/Snapdragon/Exynos family hints, ARM64 gating, and per-game resolution/Box64/renderer preference controls. See `docs/PHASE_7_STORES_IMPORT_DEVICE.md`.

**Not yet implemented:** automatic owned-library synchronization or authenticated direct downloads for these stores; a complete Wine/Box64 engine payload; a Wine/XServer renderer and input bridge; or physical-device certification across Helio G85/G99, Snapdragon, and Exynos. The store buttons open official provider portals only. Settings are currently preferences and are not evidence that the runtime applies them to a running game.

## Phase 8 — Console library tools

XEROX remains a PlayStation-inspired Android game launcher. It does **not** present a Windows desktop shell. Wine + Box64, when supplied as a complete compatible runtime, are background compatibility components used to start Windows game executables from the XEROX library.

Phase 8 adds:
- Recursive in-app EXE scanner that imports selected game entries while retaining the selected game-folder permission.
- Local, device-specific compatibility history. Process starts and launch failures are recorded separately; only a user-confirmed gameplay test is marked playable.
- Expanded per-game profiles for Box64 preset, memory target (including a 4 GB low-memory profile), renderer preference, resolution, FPS preference, and input layout. Some preferences remain advisory until the matching runtime/display/input backend is implemented.
- Optional encrypted cloud-save backup/restore over HTTPS WebDAV. Save archives are encrypted locally with AES-256-GCM and PBKDF2-HMAC-SHA256; credentials are used for the operation and are not stored by XEROX. The selected WebDAV server must support PUT and GET. Keep the encryption passphrase safe: XEROX cannot recover it.

Validation is source-level only. No Android APK build, WebDAV server integration test, physical-device test, or Windows-game playability test is claimed by this archive.
