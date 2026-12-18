#!/usr/bin/env python3
"""Source-level checks for the Phase 4 touch mapper; not device/game tests."""
from pathlib import Path
root = Path(__file__).resolve().parents[1]
kt = (root / 'app/src/main/java/com/xerox/os/TouchControls.kt').read_text()
main = (root / 'app/src/main/java/com/xerox/os/MainActivity.kt').read_text()
checks = {
    'profile has eight configurable bindings': all(x in kt for x in ['moveUp:', 'moveDown:', 'moveLeft:', 'moveRight:', 'actionA:', 'actionB:', 'actionX:', 'actionY:']),
    'profile is persisted as JSON': 'toJson()' in kt and 'fromJson(raw' in kt and 'xerox_touch_controls' in main,
    'multi-touch pointer IDs are tracked': 'getPointerId(i)' in kt and 'active = mutableMapOf<Int, String>()' in kt,
    'joystick maps four directions': all(x in kt for x in ['profile.moveLeft', 'profile.moveRight', 'profile.moveUp', 'profile.moveDown']),
    'button press and release transitions exist': 'setKey(hit.third, true)' in kt and 'setKey(it, false)' in kt,
    'look movement emits deltas': 'sink.lookDelta(' in kt,
    'cancel releases held controls': 'MotionEvent.ACTION_CANCEL' in kt and 'active.clear()' in kt,
    'mapper UI can be opened': 'showTouchControls()' in main and 'showTouchTest(profile)' in main,
    'mapping editor saves configuration': 'saveTouchProfile(TouchControlProfile(' in main,
    'does not claim Wine injection': 'not sent to a running PC game' in main and 'no Wine/XServer input endpoint' in kt,
}
for name, ok in checks.items(): print(('PASS' if ok else 'FAIL') + ' ' + name)
print(f'{sum(checks.values())}/{len(checks)} checks passed')
raise SystemExit(0 if all(checks.values()) else 1)
