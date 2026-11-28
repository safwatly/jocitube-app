package com.junkfood.seal.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import androidx.documentfile.provider.DocumentFile
import com.junkfood.seal.util.FileUtil.getFileSize
import com.junkfood.seal.util.PreferenceUtil.getString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * SAF-based SD card helpers for JociTube playlist copy.
 * Never deletes anything on the card. Existing dest names are skipped.
 */
object SdCardManager {

    data class Space(val freeBytes: Long, val totalBytes: Long)

    data class CopyItem(
        val sourcePath: String,
        val destName: String,
    )

    data class CopyResult(
        val copied: Int,
        val skippedExisting: List<String>,
        val failed: List<Pair<String, String>>,
        val folderName: String,
    )

    fun persistTreePermission(context: Context, treeUri: Uri) {
        context.contentResolver.takePersistableUriPermission(
            treeUri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        PreferenceUtil.encodeString(JOCITUBE_SD_TREE_URI, treeUri.toString())
    }

    fun savedTreeUri(): Uri? =
        JOCITUBE_SD_TREE_URI.getString().ifEmpty { null }?.let { Uri.parse(it) }

    fun querySpace(context: Context, treeUri: Uri): Space? {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return null
        val volume = docId.substringBefore(':', missingDelimiterValue = docId)
        val dir: File? = when {
            volume.equals("primary", ignoreCase = true) -> Environment.getExternalStorageDirectory()
            else -> {
                val byPath = File("/storage/$volume")
                if (byPath.exists()) byPath else volumeDirectory(context, volume)
            }
        }
        if (dir == null || !dir.exists()) return null
        val free = dir.usableSpace
        val total = dir.totalSpace
        if (total <= 0L) return null
        return Space(freeBytes = free, totalBytes = total)
    }

    private fun volumeDirectory(context: Context, volume: String): File? {
        if (Build.VERSION.SDK_INT < 24) return null
        val sm = context.getSystemService(StorageManager::class.java) ?: return null
        sm.storageVolumes.forEach { vol ->
            val uuid = vol.uuid
            val matches = uuid != null && uuid.equals(volume, ignoreCase = true)
            if (!matches && !(volume.equals("primary", true) && vol.isPrimary)) return@forEach
            if (Build.VERSION.SDK_INT >= 30) {
                vol.directory?.let { return it }
            }
            // StorageVolume.getPath() is not in the public SDK at compileSdk 34.
            // Call it reflectively so API 24-29 can still report card space.
            val path = runCatching {
                vol.javaClass.getMethod("getPath").invoke(vol) as? String
            }.getOrNull()
            path?.let { return File(it) }
        }
        return null
    }

    fun neededBytes(sourcePaths: List<String>): Long =
        sourcePaths.sumOf { path ->
            val size = path.getFileSize()
            if (size > 0L) size else File(path).length()
        }

    /**
     * @return true if there is enough free space, false if not, null if space is unknown.
     */
    fun hasEnoughSpace(space: Space?, neededBytes: Long, marginBytes: Long = 1024L * 1024L): Boolean? {
        if (space == null) return null
        return space.freeBytes >= neededBytes + marginBytes
    }

    fun sanitizeFatName(name: String): String {
        val cleaned = name.map { ch ->
            if (ch in "<>:\"/\\|?*" || ch.code < 32) '_' else ch
        }.joinToString("")
            .trim()
            .trimEnd('.')
        return cleaned.ifBlank { "track" }
    }

    suspend fun copyPlaylist(
        context: Context,
        treeUri: Uri,
        playlistName: String,
        items: List<CopyItem>,
        onProgress: (copied: Int, total: Int, currentName: String) -> Unit = { _, _, _ -> },
    ): CopyResult = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(context, treeUri)
            ?: return@withContext CopyResult(0, emptyList(), listOf("" to "Could not open the SD card folder."), "")
        val jociName = "JociTube"
        val joci = root.findFile(jociName)?.takeIf { it.isDirectory }
            ?: root.createDirectory(jociName)
            ?: return@withContext CopyResult(0, emptyList(), listOf("" to "Could not create the JociTube folder."), "")
        val folderName = sanitizeFatName(playlistName)
        val destFolder = joci.findFile(folderName)?.takeIf { it.isDirectory }
            ?: joci.createDirectory(folderName)
            ?: return@withContext CopyResult(0, emptyList(), listOf("" to "Could not create the playlist folder."), "")

        var copied = 0
        val skipped = mutableListOf<String>()
        val failed = mutableListOf<Pair<String, String>>()
        items.forEachIndexed { index, item ->
            val destName = sanitizeFatName(item.destName)
            withContext(Dispatchers.Main) { onProgress(index, items.size, destName) }
            if (destFolder.findFile(destName) != null) {
                skipped += destName
                return@forEachIndexed
            }
            val mime = MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(destName.substringAfterLast('.', "mp3"))
                ?: "audio/mpeg"
            val dest = destFolder.createFile(mime, destName)
            if (dest == null) {
                failed += destName to "Could not create the file."
                return@forEachIndexed
            }
            val copiedOk = runCatching {
                val input = openSource(context, item.sourcePath)
                    ?: error("Could not open the source file.")
                input.use { inputStream ->
                    val output = context.contentResolver.openOutputStream(dest.uri)
                        ?: error("Could not open the destination file.")
                    output.use { outputStream ->
                        inputStream.copyTo(outputStream)
                        outputStream.flush()
                    }
                }
            }
            if (copiedOk.isSuccess) {
                copied++
            } else {
                failed += destName to (copiedOk.exceptionOrNull()?.message ?: "Copy failed.")
                // Do not delete the failed dest; never delete anything on the card.
            }
        }
        withContext(Dispatchers.Main) { onProgress(items.size, items.size, "") }
        CopyResult(copied, skipped, failed, "JociTube/$folderName")
    }

    private fun openSource(context: Context, path: String) = when {
        path.startsWith("content://") -> context.contentResolver.openInputStream(Uri.parse(path))
        File(path).isFile -> File(path).inputStream()
        else -> runCatching {
            context.contentResolver.openInputStream(Uri.parse(path))
        }.getOrNull()
    }

    fun readHeaderAndTail(context: Context, path: String): Pair<ByteArray?, ByteArray?> {
        return runCatching {
            val file = File(path)
            if (file.isFile) {
                val header = file.inputStream().use { stream ->
                    val buf = ByteArray(minOf(65_536L, file.length()).toInt().coerceAtLeast(0))
                    val n = stream.read(buf)
                    if (n <= 0) ByteArray(0) else buf.copyOf(n)
                }
                val tail = if (file.length() >= 128) {
                    file.inputStream().use { stream ->
                        stream.skip(file.length() - 128)
                        val buf = ByteArray(128)
                        val n = stream.read(buf)
                        if (n <= 0) null else buf.copyOf(n)
                    }
                } else null
                header to tail
            } else {
                val uri = Uri.parse(path)
                val stream = context.contentResolver.openInputStream(uri) ?: return@runCatching null to null
                stream.use {
                    val buf = ByteArray(65_536)
                    val n = it.read(buf)
                    (if (n <= 0) ByteArray(0) else buf.copyOf(n)) to null
                }
            }
        }.getOrDefault(null to null)
    }
}
