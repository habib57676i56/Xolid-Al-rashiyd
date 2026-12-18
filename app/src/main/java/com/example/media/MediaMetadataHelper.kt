package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.UUID

data class YoutubeOEmbedInfo(
    val videoId: String,
    val title: String,
    val authorName: String,
    val thumbnailUrl: String
)

data class ImportedDeviceVideo(
    val id: String,
    val localVideoPath: String,
    val thumbnailPath: String?,
    val durationSeconds: Long,
    val displayTitle: String
)

object MediaMetadataHelper {

    private val httpClient by lazy { OkHttpClient() }

    /**
     * Parses YouTube video IDs from watch, youtu.be, shorts, live, embed, v/, and mobile URLs,
     * as well as raw 11-character IDs.
     */
    fun extractYoutubeId(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank()) return null

        if (!trimmed.contains("http") && !trimmed.contains("/") && !trimmed.contains("?") && !trimmed.contains(".")) {
            return trimmed.takeIf { it.length in 8..20 && it.matches(Regex("^[a-zA-Z0-9_-]+$")) }
        }

        val patterns = listOf(
            Regex("(?:youtu\\.be/)([a-zA-Z0-9_-]{6,})"),
            Regex("[?&]v=([a-zA-Z0-9_-]{6,})"),
            Regex("/embed/([a-zA-Z0-9_-]{6,})"),
            Regex("/shorts/([a-zA-Z0-9_-]{6,})"),
            Regex("/live/([a-zA-Z0-9_-]{6,})"),
            Regex("/v/([a-zA-Z0-9_-]{6,})")
        )
        for (pattern in patterns) {
            val match = pattern.find(trimmed)
            if (match != null) {
                return match.groupValues[1].take(32)
            }
        }
        return null
    }

    /**
     * Normalizes common cloud video share links (Google Drive, Dropbox) into streamable direct URLs.
     */
    fun normalizeDirectVideoUrl(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank()) return null

        // Google Drive share link: https://drive.google.com/file/d/<ID>/view?usp=sharing
        val driveFileRegex = Regex("https?://drive\\.google\\.com/file/d/([a-zA-Z0-9_-]+)")
        driveFileRegex.find(trimmed)?.let { match ->
            val id = match.groupValues[1]
            return "https://drive.google.com/uc?export=download&id=$id"
        }
        val driveOpenRegex = Regex("https?://drive\\.google\\.com/open\\?id=([a-zA-Z0-9_-]+)")
        driveOpenRegex.find(trimmed)?.let { match ->
            val id = match.groupValues[1]
            return "https://drive.google.com/uc?export=download&id=$id"
        }

        // Dropbox link: ?dl=0 -> ?dl=1
        if (trimmed.contains("dropbox.com", ignoreCase = true)) {
            return if (trimmed.contains("dl=0")) {
                trimmed.replace("dl=0", "dl=1")
            } else if (!trimmed.contains("dl=1")) {
                val sep = if (trimmed.contains("?")) "&" else "?"
                "$trimmed${sep}dl=1"
            } else trimmed
        }

        return trimmed
    }

    /**
     * Fetches title, channel name, and thumbnail for a YouTube video via public oEmbed API.
     */
    suspend fun fetchYoutubeInfo(rawUrlOrId: String): Result<YoutubeOEmbedInfo> = withContext(Dispatchers.IO) {
        try {
            val videoId = extractYoutubeId(rawUrlOrId)
                ?: return@withContext Result.failure(IllegalArgumentException("Invalid YouTube link or video ID"))
            val watchUrl = "https://www.youtube.com/watch?v=$videoId"
            val encoded = URLEncoder.encode(watchUrl, "UTF-8")
            val req = Request.Builder()
                .url("https://www.youtube.com/oembed?url=$encoded&format=json")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.success(
                        YoutubeOEmbedInfo(
                            videoId = videoId,
                            title = "",
                            authorName = "",
                            thumbnailUrl = "https://img.youtube.com/vi/$videoId/hqdefault.jpg"
                        )
                    )
                }
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                Result.success(
                    YoutubeOEmbedInfo(
                        videoId = videoId,
                        title = json.optString("title", ""),
                        authorName = json.optString("author_name", ""),
                        thumbnailUrl = json.optString("thumbnail_url", "https://img.youtube.com/vi/$videoId/hqdefault.jpg")
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Copies a user-picked video URI into app-private storage, extracts its duration & a poster frame,
     * and returns the imported local video metadata for instant in-app ExoPlayer playback.
     */
    suspend fun importDeviceVideo(
        context: Context,
        sourceUri: Uri,
        suggestedTitle: String? = null
    ): Result<ImportedDeviceVideo> = withContext(Dispatchers.IO) {
        try {
            val id = "local_vid_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val mediaDir = File(context.filesDir, "offline_media").apply { mkdirs() }
            val targetVideo = File(mediaDir, "$id.mp4")

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(targetVideo).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected video file."))

            var durationSeconds = 0L
            var thumbPath: String? = null
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(targetVideo.absolutePath)
                val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                durationSeconds = (durMs / 1000L).coerceAtLeast(0L)
                val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime
                if (frame != null) {
                    val thumbFile = File(mediaDir, "${id}_thumb.jpg")
                    FileOutputStream(thumbFile).use { out ->
                        frame.compress(Bitmap.CompressFormat.JPEG, 82, out)
                    }
                    frame.recycle()
                    thumbPath = thumbFile.absolutePath
                }
            } catch (_: Exception) {
                // Non-fatal metadata/thumbnail extraction error
            } finally {
                runCatching { retriever.release() }
            }

            val cleanTitle = suggestedTitle?.trim()?.takeIf { it.isNotBlank() }
                ?: sourceUri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')
                ?: "Uploaded Video"

            Result.success(
                ImportedDeviceVideo(
                    id = id,
                    localVideoPath = targetVideo.absolutePath,
                    thumbnailPath = thumbPath,
                    durationSeconds = durationSeconds,
                    displayTitle = cleanTitle.take(200)
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
