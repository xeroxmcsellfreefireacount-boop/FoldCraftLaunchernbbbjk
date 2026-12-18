# Phase 7 — Store portal, in-app folder browser, and device profiles

## Implemented in this source revision
- Added a Game Stores directory for Steam, Epic Games Store, GOG, itch.io, Humble Store, Ubisoft Connect, EA app, Battle.net, and Amazon Games. Store actions open the official provider site; XEROX never collects store passwords.
- Added an XEROX-styled in-app folder browser after the user grants access to a selected folder through Android Storage Access Framework. The system picker is used to grant the scoped folder permission; subsequent folder navigation and EXE selection happen in XEROX UI. The permission is persisted when Android allows it.
- Added device-family classification hints for MediaTek Helio/Dimensity, Qualcomm Snapdragon, and Samsung Exynos, plus an ARM64 ABI gate. Actual GPU identification continues to use EGL/Vulkan device probes.
- Added per-game Box64 preset choices and resolution presets, and renderer choices limited to detected system OpenGL ES/Vulkan paths. Mali is never offered Turnip.
- Added Phase 7 static source checks to the GitHub Actions workflow.

## Important limitations (not implemented by this phase)
- Store pages are official sign-in/store portals, **not account-library synchronization**. Steam/Epic/GOG/itch.io/Humble ownership sync and authenticated downloads are not implemented in this revision. They require provider-specific APIs, OAuth scopes, tokens, and policy-compliant download handling.
- Android does not grant unrestricted access to all files merely because the user says yes. This implementation uses the Storage Access Framework's scoped folder grant and the XEROX in-app browser. It does not request `MANAGE_EXTERNAL_STORAGE`.
- Resolution/renderer and Box64 preset selections are stored as game preferences. The current runtime does not yet have a complete XServer/display and Wine graphics backend, so these settings are not proof that a Windows game will render at that resolution or through that renderer.
- MediaTek, Snapdragon, and Exynos are classified as target SoC families, not certified as fully compatible. Support depends on ARM64 ABI, actual GPU/driver, RAM, Android build, runtime payload, and game. No Helio G85/G99 physical-device test was performed.
- No complete Box64/Wine engine binaries are included. The existing runtime remains blocked until a complete, license-compliant engine bundle is installed.

## Validation
Run `python3 tests/verify_phase7_stores_import_device.py` plus all earlier `tests/verify_*.py` scripts. These are source-level checks only; they do not replace Gradle compilation, device testing, store OAuth verification, or game execution tests.
