package com.xerox.os

import org.json.JSONObject

/** Conservative GPU path selection. Never recommends Turnip for Mali. */
object GraphicsCompatibility {
    data class Assessment(val family: String, val detectedGpu: String, val recommendedPath: String, val availablePaths: List<String>, val note: String)

    fun assess(info: JSONObject, bundledMesa: Boolean = false, virglEndpoint: Boolean = false): Assessment {
        val renderer = info.optString("glRenderer", "unknown")
        val vkName = info.optString("vulkanDeviceName", "")
        val combined = "$renderer $vkName".lowercase()
        val mali = combined.contains("mali")
        val adreno = combined.contains("adreno")
        val g52 = combined.contains("g52")
        val g57 = combined.contains("g57")
        val vk = info.optBoolean("vulkanAvailable", false)
        val paths = mutableListOf("OpenGL ES (system)")
        if (vk) paths.add("Native Vulkan (system driver)")
        if (bundledMesa) paths.add("Zink (bundled Mesa required)")
        if (virglEndpoint) paths.add("VirGL (renderer endpoint required)")
        val family = when { mali && g52 -> "Mali-G52 family (commonly Helio G85)"; mali && g57 -> "Mali-G57 family (commonly Helio G99)"; mali -> "Mali GPU"; adreno -> "Adreno GPU"; else -> "Unknown / other GPU" }
        val recommended = when { vk -> "NATIVE_VULKAN"; virglEndpoint -> "VIRGL"; bundledMesa -> "ZINK"; else -> "OPENGL_ES" }
        val note = when {
            mali && vk -> "Use the Android-provided Mali Vulkan driver. Do not install or select Turnip."
            mali -> "No Vulkan device was detected. Use system OpenGL ES; Vulkan gaming is not verified on this device."
            adreno && vk -> "System Vulkan detected. Turnip is optional only with a matching, tested Adreno stack."
            !vk -> "Vulkan was not detected; fallback to system OpenGL ES."
            else -> "GPU family not confidently identified; use the system driver and validate per game."
        }
        return Assessment(family, if (vkName.isNotBlank()) vkName else renderer, recommended, paths, note)
    }
}
