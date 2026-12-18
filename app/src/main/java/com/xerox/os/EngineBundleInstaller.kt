package com.xerox.os

import android.content.Context
import android.net.Uri
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.util.zip.ZipInputStream

/** Installs a complete, prebuilt XEROX engine bundle from a user-selected ZIP.
 * This does not turn Winlator component archives (.tzst) into a Wine runtime.
 */
object EngineBundleInstaller {
    private const val MAX_EXPANDED_BYTES = 4L * 1024 * 1024 * 1024
    private const val MAX_ENTRIES = 100_000
    private const val MAX_ENTRY_BYTES = 1024L * 1024 * 1024

    data class Result(val success: Boolean, val message: String)

    fun install(context: Context, uri: Uri): Result {
        val resolver = context.contentResolver
        val root = File(context.filesDir, "xerox-engine")
        val staging = File(context.filesDir, "xerox-engine-installing")
        val backup = File(context.filesDir, "xerox-engine-backup")
        return try {
            val source = resolver.openInputStream(uri) ?: return Result(false, "Cannot open selected bundle")
            staging.deleteRecursively()
            if (!staging.mkdirs()) return Result(false, "Cannot create engine staging directory")
            var expanded = 0L
            var entries = 0
            source.use { raw -> ZipInputStream(BufferedInputStream(raw)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    entries++
                    if (entries > MAX_ENTRIES) error("Bundle contains too many files")
                    val name = entry.name.replace('\\', '/')
                    if (name.startsWith('/') || name.split('/').any { it == ".." } || name.contains(':'))
                        error("Unsafe path in engine bundle: $name")
                    val relative = name.removePrefix("XEROX-ENGINE/").removePrefix("engine/")
                    if (relative.isBlank()) { zip.closeEntry(); continue }
                    val out = File(staging, relative).canonicalFile
                    if (!out.toPath().startsWith(staging.canonicalFile.toPath())) error("Bundle path escaped install directory")
                    if (entry.isDirectory) {
                        if (!out.mkdirs() && !out.isDirectory) error("Cannot create ${entry.name}")
                    } else {
                        out.parentFile?.mkdirs()
                        var entryBytes = 0L
                        out.outputStream().buffered().use { dst ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val n = zip.read(buffer)
                                if (n < 0) break
                                entryBytes += n; expanded += n
                                if (entryBytes > MAX_ENTRY_BYTES || expanded > MAX_EXPANDED_BYTES)
                                    error("Engine bundle exceeds safe extraction limits")
                                dst.write(buffer, 0, n)
                            }
                        }
                    }
                    zip.closeEntry()
                }
            } }
            val box64 = File(staging, "bin/box64")
            val wine = File(staging, "wine/bin/wine64")
            val ntdll = File(staging, "wine/lib/wine/x86_64-unix/ntdll.so")
            if (!box64.isFile || !wine.isFile || !ntdll.isFile)
                error("Incomplete bundle. Required: bin/box64, wine/bin/wine64 and wine/lib/wine/x86_64-unix/ntdll.so")
            val boxMachine = elfMachine(box64)
            val wineMachine = elfMachine(wine)
            val ntdllMachine = elfMachine(ntdll)
            if (boxMachine != 183) error("Box64 must be an AArch64/ARM64 ELF executable (machine=$boxMachine)")
            if (wineMachine != 62 || ntdllMachine != 62)
                error("Wine executable and ntdll.so must be x86_64 ELF files (wine=$wineMachine, ntdll=$ntdllMachine)")
            if (!box64.setExecutable(true, true) || !wine.setExecutable(true, true))
                error("Could not mark runtime executables as executable")
            File(staging, "bin").listFiles()?.filter { it.isFile && it.name.startsWith("box64") }?.forEach { it.setExecutable(true, true) }
            backup.deleteRecursively()
            if (root.exists() && !root.renameTo(backup)) error("Cannot move current engine to backup")
            if (!staging.renameTo(root)) {
                if (backup.exists()) backup.renameTo(root)
                error("Cannot activate new engine bundle")
            }
            backup.deleteRecursively()
            Result(true, "Engine bundle installed and ELF architectures verified")
        } catch (t: Throwable) {
            staging.deleteRecursively()
            Result(false, t.message ?: t.javaClass.simpleName)
        }
    }

    private fun elfMachine(file: File): Int {
        FileInputStream(file).use { input ->
            val h = ByteArray(20)
            var offset = 0
            while (offset < h.size) {
                val n = input.read(h, offset, h.size - offset)
                if (n < 0) break
                offset += n
            }
            if (offset < h.size || h[0] != 0x7f.toByte() || h[1] != 'E'.code.toByte() ||
                h[2] != 'L'.code.toByte() || h[3] != 'F'.code.toByte()) return -1
            val little = h[5].toInt() == 1
            val a = h[18].toInt() and 0xff
            val b = h[19].toInt() and 0xff
            return if (little) a or (b shl 8) else (a shl 8) or b
        }
    }
}
