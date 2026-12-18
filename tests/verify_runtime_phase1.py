from pathlib import Path

root = Path(__file__).resolve().parents[1]
kt = (root / 'app/src/main/java/com/xerox/os/XeroxRuntime.kt').read_text()
cpp = (root / 'app/src/main/cpp/xerox_runtime.cpp').read_text()
cmake = (root / 'app/src/main/cpp/CMakeLists.txt').read_text()
gradle = (root / 'app/build.gradle.kts').read_text()
activity = (root / 'app/src/main/java/com/xerox/os/MainActivity.kt').read_text()

checks = {
    'JNI device inspection declared and implemented': 'nativeInspectDevice' in kt and 'Java_com_xerox_os_XeroxRuntime_nativeInspectDevice' in cpp,
    'JNI launch declared and implemented': 'private external fun nativeLaunch' in kt and 'Java_com_xerox_os_XeroxRuntime_nativeLaunch' in cpp,
    'EGL and GLES linked': 'find_library(egl-lib EGL)' in cmake and 'find_library(gles-lib GLESv2)' in cmake,
    'Box64 launch environment configured': 'BOX64_LD_LIBRARY_PATH' in cpp and 'BOX64_DYNAREC' in cpp,
    'Wine prefix configured': 'WINEPREFIX' in cpp,
    'Child output logged': 'dup2(logFd, STDOUT_FILENO)' in cpp and 'dup2(logFd, STDERR_FILENO)' in cpp,
    'Runtime readiness checks actual binaries': 'bin/box64' in kt and 'wine/bin/wine64' in kt,
    'EXE staged into private storage': 'filesDir, "games/${game.id}/payload"' in (root / 'app/src/main/java/com/xerox/os/RuntimeManager.kt').read_text(),
    'ARM64-only ABI for Box64': 'abiFilters += listOf("arm64-v8a")' in gradle,
    'Launch blocked if engine missing': 'XEROX engine is not ready' in activity,
}
for label, ok in checks.items():
    print(('PASS' if ok else 'FAIL') + ' - ' + label)
if not all(checks.values()):
    raise SystemExit(1)
