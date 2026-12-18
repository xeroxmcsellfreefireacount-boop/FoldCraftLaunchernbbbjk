# XEROX Engine Bundle Format (Phase 3)

The Android app accepts a ZIP containing a **complete, already-built runtime**. The ZIP is extracted to a staging directory, checked, and atomically activated under `filesDir/xerox-engine`.

Required entries (archive may put these at its root, under `engine/`, or under `XEROX-ENGINE/`):

- `bin/box64` — executable ELF64 AArch64 (e_machine 183), built for Android/Bionic or with a compatible Android loader strategy.
- `wine/bin/wine64` — executable ELF64 x86_64 (e_machine 62).
- `wine/lib/wine/x86_64-unix/ntdll.so` — ELF64 x86_64 Wine Unix module (e_machine 62).
- `lib/` — all required ARM64 host-side shared libraries used by Box64 and the runtime.
- The full Wine library tree and required configuration/data files.

The three required files are only a minimum structural check, not proof that all dynamic dependencies are present. A future runtime qualification step must run a self-test on Android and record linker output before marking a bundle production-ready.

Safety limits: 2 GiB source archive, 4 GiB expanded payload, 1 GiB per entry, 100,000 entries. Absolute paths, `..` traversal, and drive-colon paths are rejected. Existing engine directory is backed up during activation.

**Important:** the previously uploaded `winlator-main.zip` audit found its `app`, `vortek`, and `gladio` submodule folders empty; `wine_addons` contained Gecko/Mono installers, not Wine Core. Its `.tzst` files are installable components, not a complete extracted Wine + Box64 runtime. Do not rename those archives to `box64` or `wine64` or treat them as a working engine.

This app is currently arm64-v8a only. Turnip is not valid for Mali GPUs. A successful ZIP structural/ELF check is not equivalent to a successful game launch.
