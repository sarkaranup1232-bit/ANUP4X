package ai.skydive.agent.intelligence

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class IndexedFileEntry(
    val name: String,
    val sizeBytes: Long,
    val modifiedMs: Long,
    val category: String
)

data class FileInventorySnapshot(
    val totalAccessibleCount: Int,
    val imagesCount: Int,
    val videoCount: Int,
    val audioCount: Int,
    val docsCount: Int,
    val recentSamples: List<IndexedFileEntry>,
    val scannedAtMs: Long,
    val scopeNote: String
)

/**
 * Scoped-storage compliant file & media inventory using MediaStore + app-private documents only.
 * Never requests broad storage permissions and clearly labels results as accessible locations only.
 */
object FileInventoryManager {

    const val SCOPED_NOTE =
        "Counts cover only Android-accessible MediaStore collections and app documents, not protected private directories."

    suspend fun scanAccessibleFiles(
        context: Context,
        extraLogsCount: Int = 0,
        extraMacrosCount: Int = 0
    ): FileInventorySnapshot = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val samples = mutableListOf<IndexedFileEntry>()

        fun queryCollection(uri: Uri, category: String): Int {
            return runCatching {
                val projection = arrayOf(
                    MediaStore.MediaColumns.DISPLAY_NAME,
                    MediaStore.MediaColumns.SIZE,
                    MediaStore.MediaColumns.DATE_MODIFIED
                )
                context.contentResolver.query(
                    uri,
                    projection,
                    null,
                    null,
                    "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
                )?.use { cursor ->
                    var count = 0
                    val nameIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                    val modIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                    while (cursor.moveToNext()) {
                        count++
                        if (samples.size < 10 && nameIdx >= 0) {
                            val name = cursor.getString(nameIdx).orEmpty()
                            if (name.isNotBlank()) {
                                val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                                val modSec = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                                samples.add(
                                    IndexedFileEntry(
                                        name = name,
                                        sizeBytes = size,
                                        modifiedMs = modSec * 1000L,
                                        category = category
                                    )
                                )
                            }
                        }
                    }
                    count
                } ?: 0
            }.getOrDefault(0)
        }

        val images = queryCollection(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image")
        val videos = queryCollection(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, "video")
        val audio = queryCollection(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, "audio")

        var docs = 0
        runCatching {
            val files = context.filesDir.listFiles().orEmpty()
            docs = files.count { it.isFile }
            files.filter { it.isFile }
                .sortedByDescending { it.lastModified() }
                .take(4)
                .forEach { file ->
                    if (samples.size < 12) {
                        samples.add(
                            IndexedFileEntry(
                                name = file.name,
                                sizeBytes = file.length(),
                                modifiedMs = file.lastModified(),
                                category = "document"
                            )
                        )
                    }
                }
        }

        val total = images + videos + audio + docs + extraLogsCount + extraMacrosCount
        FileInventorySnapshot(
            totalAccessibleCount = total,
            imagesCount = images,
            videoCount = videos,
            audioCount = audio,
            docsCount = docs,
            recentSamples = samples,
            scannedAtMs = now,
            scopeNote = SCOPED_NOTE
        )
    }

    fun formatSummary(snapshot: FileInventorySnapshot, bengali: Boolean): String = if (bengali) {
        "অনুমোদিত স্ক্যান করা জায়গাগুলোতে ${snapshot.imagesCount}টি ছবি, ${snapshot.videoCount}টি ভিডিও, ${snapshot.audioCount}টি অডিও এবং ${snapshot.docsCount}টি ডকুমেন্ট পাওয়া গেছে।"
    } else {
        "Across accessible scanned locations, I found ${snapshot.imagesCount} photos, ${snapshot.videoCount} videos, ${snapshot.audioCount} audio items, and ${snapshot.docsCount} documents."
    }
}
