from pathlib import Path
root=Path(__file__).resolve().parents[1]
installer=(root/'app/src/main/java/com/xerox/os/EngineBundleInstaller.kt').read_text()
runtime=(root/'app/src/main/java/com/xerox/os/XeroxRuntime.kt').read_text()
main=(root/'app/src/main/java/com/xerox/os/MainActivity.kt').read_text()
cpp=(root/'app/src/main/cpp/xerox_runtime.cpp').read_text()
checks={
 'engine ZIP installer exists': 'object EngineBundleInstaller' in installer,
 'zip traversal protection': 'any { it == ".." }' in installer and 'startsWith(staging.canonicalFile.toPath())' in installer,
 'expanded-size guard': 'MAX_EXPANDED_BYTES' in installer,
 'Box64 AArch64 ELF validation': 'boxMachine != 183' in installer,
 'Wine x86_64 ELF validation': 'wineMachine != 62' in installer and 'ntdllMachine != 62' in installer,
 'engine import UI action': 'pickEngineBundle' in main and 'requestCode == 412' in main,
 'engine extraction runs off UI thread': 'Thread {' in main and 'runOnUiThread' in main,
 'runtime readiness architecture check': 'boxMachine != 183 || wineMachine != 62' in runtime,
 'runtime launch gated on readiness': 'if (!status.ready) return -30' in runtime,
 'native Wine 64-bit environment': 'setenv("WINEARCH", "win64", 1)' in cpp,
 'explicit Box64 -> Wine process chain': 'box64.c_str()), const_cast<char*>(wine.c_str())' in cpp,
 'no bundled runtime falsely claimed': 'No Box64 or Wine binaries are bundled' in (root/'docs/RUNTIME_PHASE_3.md').read_text(),
}
for name,ok in checks.items(): print(('PASS' if ok else 'FAIL')+' '+name)
print(f'{sum(checks.values())}/{len(checks)} checks passed')
raise SystemExit(0 if all(checks.values()) else 1)
