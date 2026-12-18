package com.xerox.os

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.File

/** Copies a complete SAF-selected game folder into private storage, preserving relative paths. */
class RuntimeManager(private val context: Context) {
    data class StageResult(val file: File?, val error: String? = null, val gameRoot: File? = null)

    fun stageExecutable(game: GameEntry): StageResult {
        if (game.gameFolderUri.isBlank() || game.executableRelativePath.isBlank()) {
            return StageResult(null, "This entry only has an EXE reference. Re-import the complete game folder so its DLL and data files are included.")
        }
        val tree = DocumentFile.fromTreeUri(context, Uri.parse(game.gameFolderUri))
            ?: return StageResult(null, "Android cannot reopen this game folder. Re-import it and grant folder access.")
        val root = File(context.filesDir, "games/${game.id}/payload")
        if (root.exists()) root.deleteRecursively()
        if (!root.mkdirs()) return StageResult(null, "Cannot create the private game folder.")
        return try {
            copyTree(tree, root)
            val exe = File(root, game.executableRelativePath).canonicalFile
            if (!exe.toPath().startsWith(root.canonicalFile.toPath()))
                return StageResult(null, "Invalid executable path.")
            if (!exe.isFile || exe.length() == 0L)
                return StageResult(null, "The selected EXE was not found after importing the game folder.")
            StageResult(exe, gameRoot = root)
        } catch (t: Throwable) {
            root.deleteRecursively()
            StageResult(null, "Could not import the complete game folder: ${t.message ?: t.javaClass.simpleName}")
        }
    }

    private fun copyTree(source: DocumentFile, destination: File) {
        source.listFiles().forEach { child ->
            val name = child.name ?: throw IllegalStateException("A game file has no readable name")
            val target = File(destination, name)
            if (child.isDirectory) {
                if (!target.mkdirs() && !target.isDirectory) throw IllegalStateException("Cannot create $name")
                copyTree(child, target)
            } else if (child.isFile) {
                val input = context.contentResolver.openInputStream(child.uri)
                    ?: throw IllegalStateException("Cannot read $name")
                input.use { src -> target.outputStream().use { dst -> src.copyTo(dst) } }
            }
        }
    }
}
