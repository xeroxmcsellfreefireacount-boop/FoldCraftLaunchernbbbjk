# GPU / Vulkan diagnostics — Phase 5

## Implemented
- Native JNI probe creates a Vulkan 1.0 instance and enumerates physical devices through Android's system Vulkan loader. It reports device name, vendor/device IDs and Vulkan API version alongside EGL/OpenGL details.
- Kotlin assessment recognizes Mali-G52/G57 renderer strings (common pairings for Helio G85/G99, not proof of the exact SoC) and conservatively recommends the system Vulkan driver only when a Vulkan physical device is enumerated.
- Mali is never directed to Turnip. System OpenGL ES is the fallback when Vulkan enumeration fails.
- Zink and VirGL are not advertised as available unless their required Mesa bundle / renderer endpoint is actually supplied; neither is bundled here.

## Important limitations
This phase probes the Android system GPU driver; it does not ship a Mali driver, Mesa stack, Zink, VirGL, DXVK or VKD3D, and does not connect Vulkan selection to a Wine renderer yet. A successful Vulkan enumeration is not proof that a Windows game can render. No Helio G85/G99 physical device is attached to this build environment, so device-specific compatibility cannot be claimed.

## Validation
Run `python3 tests/verify_gpu_phase5.py` for static integration checks. Android NDK/SDK and a device are required for native compilation and runtime Vulkan validation.
