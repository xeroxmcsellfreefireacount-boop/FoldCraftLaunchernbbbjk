# XEROX OS — Runtime Phase 1

## What this phase implements

- A JNI runtime boundary backed by a real Android NDK shared library.
- EGL/OpenGL device inspection (vendor, renderer and GL version) to inform graphics-path selection.
- A compatibility-runtime layout contract under `filesDir/xerox-engine/`:
  - `bin/box64`
  - `wine/bin/wine64`
  - `wine/lib/wine/x86_64-unix/ntdll.so`
  - `lib/` for runtime shared libraries
- Private staging of the selected EXE from its Android Storage Access Framework URI.
- A native `fork`/`execv` launch path that sets `WINEPREFIX`, `HOME`, `TMPDIR`, Box64 environment variables and captures stdout/stderr to an app-private log.
- Explicit error codes for missing Box64, Wine or unreadable EXE.
- ARM64-only build ABI filter because this compatibility path uses Box64 for x86_64 Windows programs.

## What is still not present

The uploaded `winlator-main.zip` does **not** contain the Android `app`, `gladio`, or `vortek` submodule source trees; `.gitmodules` points to separate repositories and the folders are empty in the archive. The archive does contain component payload archives such as Box64, DXVK, VKD3D, Turnip and Wine add-ons, but it does not provide the complete Android-side orchestration source or a ready-to-use installed Wine root in the expected runtime layout.

Therefore this phase does not claim that Windows games are runnable yet. `XeroxRuntime.status()` intentionally blocks launching until actual Box64 and Wine binaries plus their dependent libraries are installed under the expected paths. The JNI launch path is implemented, but cannot be end-to-end validated with the supplied archive alone.

## Important limitations

- Only the selected EXE is staged in this phase. Many Windows games need adjacent DLLs, data files and working-directory layout. A folder-import/staging feature is required before testing multi-file games.
- `fork`/`execv` returning a PID confirms process creation, not successful Wine startup or game compatibility. Inspect `filesDir/logs/<game-id>.log` and add process monitoring in the next phase.
- GPU detection currently reports the EGL/OpenGL renderer. Vulkan capability/extension enumeration and driver selection remain future work.
- Do not force Turnip on Mali GPUs. Helio G85/G99 use Mali GPU families; validate the native Vulkan/Zink/VirGL route on each device.
- Box64/Wine runtime binaries and every bundled component have their own license and ABI requirements. Audit each before packaging or redistribution.

## Runtime directory contract

```text
<app filesDir>/
  xerox-engine/
    bin/box64
    wine/bin/wine64
    wine/lib/wine/x86_64-unix/ntdll.so
    lib/
  xerox-prefixes/<game-id>/
  xerox-home/<game-id>/
  games/<game-id>/game.exe
  logs/<game-id>.log
```

## Error codes

- `-20`: required runtime files are not executable/present at the high-level check.
- `-21`: Box64 is missing or not executable.
- `-22`: Wine is missing or not executable.
- `-23`: staged EXE is not readable.
- Other negative values: native `errno` (fork failure) or internal bridge failure.
