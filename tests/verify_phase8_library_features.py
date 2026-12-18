from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
main = (ROOT / 'app/src/main/java/com/xerox/os/MainActivity.kt').read_text()
cloud = (ROOT / 'app/src/main/java/com/xerox/os/CloudSaveManager.kt').read_text()
compat = (ROOT / 'app/src/main/java/com/xerox/os/CompatibilityDatabase.kt').read_text()
game = (ROOT / 'app/src/main/java/com/xerox/os/GameEntry.kt').read_text()
manifest = (ROOT / 'app/src/main/AndroidManifest.xml').read_text()
checks = {
    'console-first shell copy': 'GAMING HUB  /  PC GAMES' in main and 'YOUR PC GAMES.' in main,
    'auto executable scanner is exposed': 'AUTO SCAN • FIND GAME EXE FILES' in main and 'scanAndImport' in main,
    'scanner keeps complete folder URI': 'library.addFolder(title, rootUri, rel)' in main,
    'compatibility database UI': 'showCompatibilityDatabase' in main,
    'manual playable status requires user confirmation': 'USER_CONFIRMED_PLAYABLE' in main and 'I tested it • Mark playable' in main,
    'process start is not counted as playable': 'PROCESS_STARTED_UNVERIFIED' in main,
    'per-game profile presets': all(x in main for x in ['LOW_RAM_4GB', 'BALANCED', 'VISUAL']),
    'per-game profile fields persisted': all(x in game for x in ['profileName', 'memoryProfile', 'fpsLimit', 'inputProfile']),
    'cloud saves UI': 'Encrypted Cloud Saves' in main,
    'AES-GCM encryption': 'AES/GCM/NoPadding' in cloud,
    'PBKDF2 key derivation': 'PBKDF2WithHmacSHA256' in cloud,
    'WebDAV upload and restore': 'requestMethod = "PUT"' in cloud and 'requestMethod = "GET"' in cloud,
    'authenticate encrypted archive before restoring files': cloud.index('decryptToZip(encrypted, zip, passphrase)') < cloud.index('extractZip(context, zip, root)'),
    'HTTPS-only cloud endpoint': 'startsWith("https://"' in cloud,
    'internet permission declared': 'android.permission.INTERNET' in manifest,
    'cloud credentials not persisted': 'SharedPreferences' not in cloud,
}
for name, ok in checks.items(): print(('PASS' if ok else 'FAIL') + '  ' + name)
print(f'RESULT: {sum(checks.values())}/{len(checks)}')
if not all(checks.values()): raise SystemExit(1)
