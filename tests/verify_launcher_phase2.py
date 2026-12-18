from pathlib import Path
root = Path(__file__).resolve().parents[1]
checks = {
    "SAF folder picker": 'ACTION_OPEN_DOCUMENT_TREE' in (root/'app/src/main/java/com/xerox/os/MainActivity.kt').read_text(),
    "EXE scan": 'endsWith(".exe"' in (root/'app/src/main/java/com/xerox/os/MainActivity.kt').read_text(),
    "whole-folder copy": 'copyTree(tree, root)' in (root/'app/src/main/java/com/xerox/os/RuntimeManager.kt').read_text(),
    "path traversal guard": 'startsWith(root.canonicalFile.toPath())' in (root/'app/src/main/java/com/xerox/os/RuntimeManager.kt').read_text(),
    "persisted folder URI": 'gameFolderUri' in (root/'app/src/main/java/com/xerox/os/GameLibrary.kt').read_text(),
    "native working directory": 'chdir(exe.substr(0, slash).c_str())' in (root/'app/src/main/cpp/xerox_runtime.cpp').read_text(),
    "honest runtime readiness": 'does not contain the complete Wine + Box64 runtime' in (root/'app/src/main/java/com/xerox/os/MainActivity.kt').read_text(),
    "touch input limitation documented": 'Touch overlay-to-Wine input injection is not implemented' in (root/'docs/LAUNCHER_PHASE_2.md').read_text(),
}
for name, ok in checks.items(): print(('PASS' if ok else 'FAIL') + '  ' + name)
if not all(checks.values()): raise SystemExit(1)
print(f'{len(checks)}/{len(checks)} source checks passed')
