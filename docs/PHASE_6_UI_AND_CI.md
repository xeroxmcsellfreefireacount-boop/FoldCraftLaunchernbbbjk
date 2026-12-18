# Phase 6 — Console-style UI and GitHub APK pipeline

## Implemented in this phase
- Reworked the home screen into a dark red/charcoal console-inspired layout.
- Added a featured hero panel, clear import action, device diagnostics entry, and touch setup entry.
- Game library entries now use distinct generated cover panels and clearer card spacing.
- Added `.github/workflows/android-apk.yml` to run the existing source checks and build `:app:assembleDebug` on GitHub Actions.
- Workflow uploads `app-debug.apk` as the `XEROX-Gaming-Hub-debug-APK` artifact.

## Device architecture scope
The current native build targets `arm64-v8a`, which is the intended ABI for Box64 + x86_64 Wine. MediaTek Helio, Qualcomm Snapdragon and Samsung Exynos are not selected by brand name: the app probes Android ABI, OpenGL and Vulkan at runtime. Actual support remains GPU-driver-, Android-version- and game-dependent. A 32-bit-only Android device is not supported by this Box64 build.

## Not completed by this phase
- Wine/XServer input injection: the touch screen remains a diagnostic mapper until a real runtime input backend is integrated.
- Full Box64 + Wine payload: users still need a complete compatible engine bundle; this repository does not contain it.
- DXVK/VKD3D, Zink/VirGL, audio, gamepad mapping and process supervision.
- A successful Android APK build in this authoring environment; it has no Gradle executable or Android SDK/NDK. GitHub Actions is configured but must be run in the user's repository to produce the APK.
- Physical-device tests on Helio G85/G99, Snapdragon and Exynos devices.

## GitHub build
Push this project to a repository's `main` or `master` branch, or use Actions → Build XEROX Gaming Hub APK → Run workflow. Download the `XEROX-Gaming-Hub-debug-APK` artifact from the completed run. It is a debug-signed APK for testing, not a Play Store release.
