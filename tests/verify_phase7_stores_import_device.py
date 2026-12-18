from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
main = (ROOT / 'app/src/main/java/com/xerox/os/MainActivity.kt').read_text()
device = (ROOT / 'app/src/main/java/com/xerox/os/DeviceCompatibility.kt').read_text()
checks = {
    'Steam official store portal': 'https://store.steampowered.com/' in main,
    'Epic official store portal': 'https://store.epicgames.com/' in main,
    'GOG official store portal': 'https://www.gog.com/' in main,
    'itch.io official portal': 'https://itch.io/' in main,
    'Humble official portal': 'https://www.humblebundle.com/home' in main,
    'additional PC stores listed': all(x in main for x in ['Ubisoft Connect', 'EA app', 'Battle.net', 'Amazon Games']),
    'account integration limitations disclosed': 'does not yet import owned libraries' in main,
    'internal XEROX file browser': 'browseGameFiles' in main and 'XEROX FILE BROWSER' in main,
    'folder permission is persisted': 'takePersistableUriPermission' in main,
    'resolution presets': all(x in main for x in ['960x540', '1280x720', '1920x1080', '2560x1440']),
    'Box64 profiles retained': all(x in main for x in ['COMPATIBILITY', 'STABILITY', 'PERFORMANCE']),
    'MediaTek family detection': 'MediaTek (Helio / Dimensity)' in device,
    'Snapdragon family detection': 'Qualcomm Snapdragon' in device,
    'Exynos family detection': 'Samsung Exynos' in device,
    'ARM64 ABI gate': 'arm64-v8a' in device,
    'Mali does not use Turnip': 'Turnip is not applicable' in device,
    'Vulkan capability caveat': 'requires testing' in device,
}
for name, ok in checks.items(): print(('PASS' if ok else 'FAIL') + '  ' + name)
print(f'RESULT: {sum(checks.values())}/{len(checks)}')
if not all(checks.values()): raise SystemExit(1)
