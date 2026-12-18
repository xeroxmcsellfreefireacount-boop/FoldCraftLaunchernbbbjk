package com.xerox.os

import android.os.Build

/** SoC-family guidance is informational; actual GPU/driver capabilities come from EGL/Vulkan probes. */
object DeviceCompatibility {
    data class Profile(val socFamily: String, val abiStatus: String, val gpuPath: String, val note: String)

    fun detect(gpu: GraphicsCompatibility.Assessment): Profile {
        val vendor = Build.MANUFACTURER.orEmpty().lowercase()
        val hardware = (Build.HARDWARE + " " + Build.BOARD + " " + Build.PRODUCT + " " + Build.MODEL).lowercase()
        val soc = when {
            vendor.contains("mediatek") || hardware.contains("mt6") || hardware.contains("mt8") || hardware.contains("helio") || hardware.contains("dimensity") -> "MediaTek (Helio / Dimensity)"
            vendor.contains("qualcomm") || hardware.contains("qcom") || hardware.contains("snapdragon") -> "Qualcomm Snapdragon"
            vendor.contains("samsung") || hardware.contains("exynos") -> "Samsung Exynos / Samsung SoC"
            else -> "Other / unidentified ARM platform"
        }
        val arm64 = Build.SUPPORTED_ABIS.any { it.equals("arm64-v8a", true) }
        val gpuPath = when {
            gpu.family.startsWith("Mali") -> "Mali: Android system OpenGL ES; system Vulkan when enumerated. Turnip is not applicable."
            gpu.family.startsWith("Adreno") -> "Adreno: Android system OpenGL ES/Vulkan; Turnip only as a separately bundled and validated option."
            else -> "Use detected Android system graphics APIs; no vendor-specific driver is assumed."
        }
        val note = if (arm64) "ARM64 userspace is present. This is the target ABI for Box64 + x86_64 Wine; individual SoC/GPU and game compatibility still requires testing. 4 GB RAM devices need low-memory profiles." else "This build targets arm64-v8a only. This device does not report arm64-v8a, so the native runtime cannot be considered supported by this APK."
        return Profile(soc, if (arm64) "ARM64 supported by this build" else "ARM64 ABI unavailable", gpuPath, note)
    }
}
