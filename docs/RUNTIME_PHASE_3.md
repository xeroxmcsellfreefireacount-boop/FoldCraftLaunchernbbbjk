# Runtime Phase 3 — Engine bundle ingestion and architecture validation

## Implemented
- Added an in-app ZIP picker for a complete XEROX engine bundle.
- Added guarded extraction to a staging directory with path traversal and size-limit checks.
- Added ELF machine checks: Box64 must be AArch64 (183); Wine and Wine `ntdll.so` must be x86_64 (62).
- Added executable-bit setup and staged activation with backup/rollback.
- Runtime readiness now checks device ABI, required files, ELF architecture and executable permissions.
- Native launch environment now explicitly selects a 64-bit Wine prefix and suppresses Wine debug noise.

## Not implemented / not claimed
- No Box64 or Wine binaries are bundled in this source ZIP.
- No Wine core was available in the audited upstream source archive.
- No Android linker/dependency self-test has been run.
- No Windows game has been launched or verified.
- Touch input is not connected to Wine/game input yet.

A complete, legally distributable Android-compatible runtime payload and an Android device test are still required before XEROX can claim Windows game execution.
