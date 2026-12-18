package com.xerox.os

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.CipherOutputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Optional encrypted WebDAV save backup. Credentials and passphrase are used for this operation only. */
object CloudSaveManager {
    private const val MAGIC = "XSC1"
    private const val MAX_BYTES = 2L * 1024 * 1024 * 1024
    private const val MAX_ENTRIES = 100_000

    fun backup(context: Context, folderUri: Uri, endpoint: String, username: String, password: String, passphrase: CharArray): String {
        val zip = File(context.cacheDir, "xerox-save-${System.currentTimeMillis()}.zip")
        val encrypted = File(context.cacheDir, "xerox-save-${System.currentTimeMillis()}.xsc")
        try {
            require(endpoint.startsWith("https://", true)) { "Cloud save endpoint must use HTTPS" }
            require(passphrase.size >= 10) { "Use an encryption passphrase of at least 10 characters" }
            val root = DocumentFile.fromTreeUri(context, folderUri) ?: error("Cannot open selected save folder")
            ZipOutputStream(BufferedOutputStream(FileOutputStream(zip))).use { out ->
                var count = 0
                var totalBackupBytes = 0L
                fun add(dir: DocumentFile, prefix: String) {
                    dir.listFiles().forEach { child ->
                        count++; require(count <= MAX_ENTRIES) { "Too many save files" }
                        val name = child.name ?: return@forEach
                        val path = if (prefix.isEmpty()) name else "$prefix/$name"
                        if (child.isDirectory) {
                            out.putNextEntry(ZipEntry("$path/")); out.closeEntry(); add(child, path)
                        } else if (child.isFile) {
                            out.putNextEntry(ZipEntry(path))
                            context.contentResolver.openInputStream(child.uri)?.use { input ->
                                val buffer = ByteArray(64 * 1024); var total = 0L
                                while (true) { val n = input.read(buffer); if (n < 0) break; total += n; totalBackupBytes += n
                                    require(total <= MAX_BYTES && totalBackupBytes <= MAX_BYTES) { "Save backup exceeds size limit" }; out.write(buffer, 0, n) }
                            } ?: error("Cannot read $path")
                            out.closeEntry()
                        }
                    }
                }
                add(root, "")
            }
            encrypt(zip, encrypted, passphrase)
            put(endpoint, encrypted, username, password)
            return "Encrypted save backup uploaded successfully."
        } finally { zip.delete(); encrypted.delete(); passphrase.fill('\u0000') }
    }

    fun restore(context: Context, folderUri: Uri, endpoint: String, username: String, password: String, passphrase: CharArray): String {
        val encrypted = File(context.cacheDir, "xerox-restore-${System.currentTimeMillis()}.xsc")
        val zip = File(context.cacheDir, "xerox-restore-${System.currentTimeMillis()}.zip")
        try {
            require(endpoint.startsWith("https://", true)) { "Cloud save endpoint must use HTTPS" }
            require(passphrase.size >= 10) { "Use the same encryption passphrase used for backup" }
            get(endpoint, encrypted, username, password)
            decryptToZip(encrypted, zip, passphrase) // authenticate the complete archive before touching destination files
            val root = DocumentFile.fromTreeUri(context, folderUri) ?: error("Cannot open selected destination folder")
            extractZip(context, zip, root)
            return "Encrypted save backup restored. Existing files with matching names were replaced."
        } finally { encrypted.delete(); zip.delete(); passphrase.fill('\u0000') }
    }

    private fun key(pass: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(pass, salt, 180_000, 256)
        return try { SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded, "AES") }
        finally { spec.clearPassword() }
    }

    private fun encrypt(input: File, output: File, pass: CharArray) {
        val salt = ByteArray(16); val nonce = ByteArray(12); SecureRandom().nextBytes(salt); SecureRandom().nextBytes(nonce)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(pass, salt), GCMParameterSpec(128, nonce))
        FileOutputStream(output).use { raw ->
            raw.write(MAGIC.toByteArray(Charsets.US_ASCII)); raw.write(salt); raw.write(nonce)
            CipherOutputStream(raw, cipher).use { encrypted -> FileInputStream(input).use { it.copyTo(encrypted) } }
        }
    }

    private fun decryptToZip(encrypted: File, zipFile: File, pass: CharArray) {
        FileInputStream(encrypted).use { raw ->
            val header = ByteArray(32); var got = 0
            while (got < header.size) { val n = raw.read(header, got, header.size - got); if (n < 0) error("Invalid backup header"); got += n }
            require(String(header, 0, 4, Charsets.US_ASCII) == MAGIC) { "Not a XEROX encrypted save backup" }
            val salt = header.copyOfRange(4, 20); val nonce = header.copyOfRange(20, 32)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(pass, salt), GCMParameterSpec(128, nonce))
            FileOutputStream(zipFile).use { output ->
                val buffer = ByteArray(64 * 1024); var total = 0L
                while (true) {
                    val n = raw.read(buffer); if (n < 0) break
                    val clear = cipher.update(buffer, 0, n)
                    if (clear != null && clear.isNotEmpty()) { total += clear.size; require(total <= MAX_BYTES) { "Decrypted backup exceeds size limit" }; output.write(clear) }
                }
                // GCM authentication is checked here; do not extract the temporary ZIP unless this succeeds.
                val finalBytes = cipher.doFinal()
                if (finalBytes.isNotEmpty()) { total += finalBytes.size; require(total <= MAX_BYTES) { "Decrypted backup exceeds size limit" }; output.write(finalBytes) }
            }
        }
    }

    private fun extractZip(context: Context, zipFile: File, root: DocumentFile) {
        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zip ->
            var entries = 0; var total = 0L
            while (true) {
                val e = zip.nextEntry ?: break; entries++; require(entries <= MAX_ENTRIES) { "Backup has too many entries" }
                val name = e.name.replace('\\', '/')
                require(!name.startsWith('/') && name.trimEnd('/').split('/').none { it == ".." || it.isBlank() }) { "Unsafe path in backup" }
                var parent = root
                val parts = name.trimEnd('/').split('/')
                for (part in parts.dropLast(if (e.isDirectory) 0 else 1)) {
                    parent = parent.findFile(part)?.takeIf { it.isDirectory } ?: parent.createDirectory(part)
                        ?: error("Cannot create save directory")
                }
                if (!e.isDirectory) {
                    val fileName = parts.last(); parent.findFile(fileName)?.delete()
                    val target = parent.createFile("application/octet-stream", fileName) ?: error("Cannot create $fileName")
                    context.contentResolver.openOutputStream(target.uri, "w")?.use { out ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) { val n = zip.read(buffer); if (n < 0) break; total += n
                            require(total <= MAX_BYTES) { "Restored backup exceeds size limit" }; out.write(buffer, 0, n) }
                    } ?: error("Cannot write $fileName")
                }
                zip.closeEntry()
            }
        }
    }

    private fun put(endpoint: String, file: File, user: String, pass: String) {
        val c = URL(endpoint).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "PUT"; c.doOutput = true; c.connectTimeout = 20_000; c.readTimeout = 60_000
            c.setRequestProperty("Content-Type", "application/vnd.xerox.savebackup")
            auth(c, user, pass); c.setFixedLengthStreamingMode(file.length())
            FileInputStream(file).use { input -> c.outputStream.use { output -> input.copyTo(output) } }
            val code = c.responseCode; require(code in 200..299) { "WebDAV upload failed (HTTP $code)" }
        } finally { c.disconnect() }
    }

    private fun get(endpoint: String, file: File, user: String, pass: String) {
        val c = URL(endpoint).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "GET"; c.connectTimeout = 20_000; c.readTimeout = 60_000; auth(c, user, pass)
            val code = c.responseCode; require(code in 200..299) { "WebDAV download failed (HTTP $code)" }
            c.inputStream.use { input -> FileOutputStream(file).use { output ->
                val buffer = ByteArray(64 * 1024); var total = 0L
                while (true) { val n = input.read(buffer); if (n < 0) break; total += n
                    require(total <= MAX_BYTES) { "Cloud backup exceeds size limit" }; output.write(buffer, 0, n) }
            } }
        } finally { c.disconnect() }
    }

    private fun auth(c: HttpURLConnection, user: String, pass: String) {
        if (user.isNotEmpty()) c.setRequestProperty("Authorization", "Basic " + Base64.getEncoder().encodeToString("$user:$pass".toByteArray(Charsets.UTF_8)))
    }
}
