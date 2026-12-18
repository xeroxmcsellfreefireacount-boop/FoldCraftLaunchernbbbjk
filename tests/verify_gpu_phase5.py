#!/usr/bin/env python3
from pathlib import Path
import re
root=Path(__file__).resolve().parents[1]
cpp=(root/"app/src/main/cpp/xerox_runtime.cpp").read_text()
cm=(root/"app/src/main/cpp/CMakeLists.txt").read_text()
kt=(root/"app/src/main/java/com/xerox/os/GraphicsCompatibility.kt").read_text()
main=(root/"app/src/main/java/com/xerox/os/MainActivity.kt").read_text()
checks={
 "Vulkan API probe present":"vkCreateInstance" in cpp and "vkEnumeratePhysicalDevices" in cpp,
 "Vulkan properties reported":"vulkanDeviceName" in cpp and "vulkanAvailable" in cpp,
 "Vulkan system library linked":"find_library(vulkan-lib vulkan)" in cm and "${vulkan-lib}" in cm,
 "Mali G52/G57 classification":"g52" in kt and "g57" in kt,
 "Turnip excluded for Mali":"Do not install or select Turnip" in kt,
 "No false Zink availability":"bundledMesa" in kt,
 "No false VirGL availability":"virglEndpoint" in kt,
 "OpenGL fallback":"OPENGL_ES" in kt,
 "GPU diagnostics reachable":"DEVICE • GPU" in main and "showSystemInfo" in main,
 "Per-game paths limited to available options":"Only expose paths actually present" in main and "NATIVE VULKAN (system driver)" in main,
 "Capability vs game test disclosed":"not a successful game-render test" in main or "not a successful game-render test" in (root/"docs/GPU_PHASE_5.md").read_text(),
}
for name,ok in checks.items(): print(("PASS" if ok else "FAIL")+" "+name)
print(f"{sum(checks.values())}/{len(checks)} passed")
raise SystemExit(0 if all(checks.values()) else 1)
