package com.xerox.os

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream

/** JNI boundary for the XEROX Box64 -> Wine x86_64 execution chain. */
object XeroxRuntime {
    private var loaded = false
    private var loadError: String? = null

    init {
        try { System.loadLibrary("xerox_runtime"); loaded = true }
        catch (t: Throwable) { loadError = t.message ?: t.javaClass.simpleName }
    }

    external fun nativeInspectDevice(): String
    private external fun nativeLaunch(box64Path: String, winePath: String, exePath: String,
        prefixPath: String, homePath: String, libraryPath: String, logPath: String): Int

    fun isNativeLoaded() = loaded
    fun deviceInfo(): JSONObject = if (loaded) runCatching { JSONObject(nativeInspectDevice()) }
        .getOrElse { JSONObject().put("error", it.message ?: "Device inspection failed") }
        else JSONObject().put("error", loadError ?: "Native library unavailable")

    fun status(context: Context): RuntimeStatus {
        if (!loaded) return RuntimeStatus(false, "Native bridge unavailable: ${loadError ?: "unknown error"}", emptyList())
        if (android.os.Build.SUPPORTED_ABIS.none { it == "arm64-v8a" })
            return RuntimeStatus(false, "This build requires a 64-bit ARM Android device", listOf("arm64-v8a device ABI"))
        val root = File(context.filesDir, "xerox-engine")
        val box64 = File(root, "bin/box64")
        val wine = File(root, "wine/bin/wine64")
        val ntdll = File(root, "wine/lib/wine/x86_64-unix/ntdll.so")
        val required = listOf(box64, wine, ntdll)
        val missing = required.filter { !it.isFile || !it.canRead() }.map { it.relativeTo(root).path }
        if (missing.isNotEmpty()) return RuntimeStatus(false,
            "Engine bundle missing required files: ${missing.joinToString()}", missing)
        val boxMachine = elfMachine(box64); val wineMachine = elfMachine(wine); val ntdllMachine = elfMachine(ntdll)
        if (boxMachine != 183 || wineMachine != 62 || ntdllMachine != 62)
            return RuntimeStatus(false, "Engine architecture mismatch (Box64=$boxMachine, Wine=$wineMachine, ntdll=$ntdllMachine)", emptyList())
        if (!box64.canExecute() || !wine.canExecute())
            return RuntimeStatus(false, "Runtime executables are not executable; reinstall the engine bundle", emptyList())
        return RuntimeStatus(true, "Box64 ARM64 + Wine x86_64 payload layout and ELF architecture verified", emptyList())
    }

    fun launch(context: Context, game: GameEntry, stagedExe: File): Int {
        val status = status(context)
        if (!status.ready) return -30
        if (!stagedExe.isFile || !stagedExe.canRead()) return -23
        val root = File(context.filesDir, "xerox-engine")
        val prefix = File(context.filesDir, "xerox-prefixes/${game.id}")
        val home = File(context.filesDir, "xerox-home/${game.id}")
        val libs = File(root, "lib")
        val log = File(context.filesDir, "logs/${game.id}.log")
        if (!prefix.mkdirs() && !prefix.isDirectory) return -24
        if (!home.mkdirs() && !home.isDirectory) return -25
        if (!log.parentFile!!.mkdirs() && !log.parentFile!!.isDirectory) return -26
        return nativeLaunch(File(root, "bin/box64").absolutePath,
            File(root, "wine/bin/wine64").absolutePath, stagedExe.absolutePath,
            prefix.absolutePath, home.absolutePath, libs.absolutePath, log.absolutePath)
    }

    private fun elfMachine(file: File): Int = try {
        FileInputStream(file).use { input ->
            val h = ByteArray(20); var n = 0
            while (n < h.size) { val r = input.read(h, n, h.size - n); if (r < 0) break; n += r }
            if (n < 20 || h[0] != 0x7f.toByte() || h[1] != 69.toByte() || h[2] != 76.toByte() || h[3] != 70.toByte()) return -1
            val a = h[18].toInt() and 255; val b = h[19].toInt() and 255
            if (h[5].toInt() == 1) a or (b shl 8) else (a shl 8) or b
        }
    } catch (_: Throwable) { -1 }
}

data class RuntimeStatus(val ready: Boolean, val message: String, val missingFiles: List<String>)
