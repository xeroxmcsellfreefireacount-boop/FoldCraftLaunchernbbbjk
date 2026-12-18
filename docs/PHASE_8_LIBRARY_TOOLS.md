# Phase 8 — Library tools

## User-facing shell
The app remains a console-style game library. There is no Windows desktop, Start menu, taskbar, or Windows shell presented to the user. Wine and Box64 are background compatibility components, not the product UI.

## 1. Auto Game Scanner
The user grants scoped access to a folder through Android Storage Access Framework. XEROX recursively scans up to the existing scanner limits, lists discovered `.exe` files, and imports selected entries while retaining the whole source-folder URI. It does not copy only the EXE and discard DLL/data files.

## 2. Compatibility Database
Results are stored locally with game, device, Android version, ABI, GPU and timestamp. `PROCESS_STARTED_UNVERIFIED` is not a playable result. The user can explicitly mark a game `USER_CONFIRMED_PLAYABLE` only after manually reaching gameplay. No cloud/community database upload is performed.

## 3. Per-game profiles
Saved fields include profile template, Box64 preset, memory target, renderer preference, resolution, FPS preference and input layout. The app clearly labels preferences that are not yet consumed by the runtime backend. Detection of Vulkan does not prove DXVK/VKD3D or game support.

## 5. Encrypted Cloud Saves
A selected folder is archived and encrypted locally with AES-256-GCM using a key derived with PBKDF2-HMAC-SHA256. Upload/download use HTTPS WebDAV PUT/GET. The app does not persist WebDAV credentials or the encryption passphrase. Restoring replaces files with matching names in the selected destination; the user must choose the correct save folder. This is optional and requires a WebDAV service.

## Validation
`tests/verify_phase8_library_features.py` checks source wiring and security choices. It is not a runtime test, cryptographic audit, WebDAV integration test, or game compatibility certification.
