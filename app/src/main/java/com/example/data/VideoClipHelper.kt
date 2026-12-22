package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

object VideoClipHelper {

    const val CLIP_PREFIX = "clip://"
    const val MAX_VIDEO_CLIP_BYTES = 3_500_000
    private const val CHUNK_RAW_BYTES = 350_000

    fun isClipRef(source: String): Boolean = source.startsWith(CLIP_PREFIX)

    fun extractClipId(source: String): String = source.removePrefix(CLIP_PREFIX).trim()

    suspend fun uploadVideoClip(
        context: Context,
        db: FirebaseFirestore,
        uid: String,
        localUriString: String,
        mimeType: String,
        visibility: PostVisibility,
        allowedViewerIds: List<String>,
        onProgress: (Float) -> Unit
    ): String {
        val uri = Uri.parse(localUriString)
        val rawBytes = withContext(Dispatchers.IO) {
            onProgress(0.08f)
            val input = PhotoCompressionHelper.openStreamWithFallbacks(context, uri)
                ?: error("Unable to open selected video from phone storage.")
            input.use { stream ->
                val baos = ByteArrayOutputStream()
                val buffer = ByteArray(16_384)
                var total = 0
                while (true) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_VIDEO_CLIP_BYTES) {
                        error("Short video exceeds 3.5 MB direct upload limit. Pick a shorter clip or paste a direct video URL.")
                    }
                    baos.write(buffer, 0, read)
                }
                baos.toByteArray()
            }
        }

        if (rawBytes.isEmpty()) {
            error("Selected video file is empty.")
        }

        val clipId = UUID.randomUUID().toString().replace("-", "")
        val safeVisibility = if (visibility == PostVisibility.FRIENDS) {
            PostVisibility.FRIENDS.raw
        } else {
            PostVisibility.PUBLIC.raw
        }
        val viewers = (listOf(uid) + allowedViewerIds).distinct().take(100)
        val safeMime = mimeType.trim().ifBlank { "video/mp4" }.take(60)
        val totalChunks = ((rawBytes.size + CHUNK_RAW_BYTES - 1) / CHUNK_RAW_BYTES).coerceAtLeast(1)
        if (totalChunks > 12) {
            error("Short video exceeds chunk limit. Pick a shorter clip or paste a direct video URL.")
        }

        val metaRef = db.collection("videoClips").document(clipId)
        metaRef.set(
            mapOf(
                "ownerId" to uid,
                "mimeType" to safeMime,
                "totalChunks" to totalChunks,
                "totalBytes" to rawBytes.size,
                "visibility" to safeVisibility,
                "allowedViewerIds" to viewers,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        onProgress(0.2f)

        for (i in 0 until totalChunks) {
            val start = i * CHUNK_RAW_BYTES
            val end = minOf(rawBytes.size, start + CHUNK_RAW_BYTES)
            val slice = rawBytes.copyOfRange(start, end)
            val encoded = Base64.encodeToString(slice, Base64.NO_WRAP)

            metaRef.collection("chunks").document("chunk_$i").set(
                mapOf(
                    "clipId" to clipId,
                    "ownerId" to uid,
                    "index" to i,
                    "data" to encoded,
                    "visibility" to safeVisibility,
                    "allowedViewerIds" to viewers
                )
            ).await()

            val fraction = 0.2f + (0.75f * (i + 1).toFloat() / totalChunks.toFloat())
            onProgress(fraction.coerceIn(0f, 0.98f))
        }

        // Cache locally so the uploader can play immediately without re-downloading
        withContext(Dispatchers.IO) {
            runCatching {
                val cacheDir = File(context.cacheDir, "video_clips").apply { mkdirs() }
                val cacheFile = File(cacheDir, "$clipId.mp4")
                cacheFile.writeBytes(rawBytes)
            }
        }

        onProgress(1f)
        return "$CLIP_PREFIX$clipId"
    }

    suspend fun resolvePlayableUri(
        context: Context,
        mediaSource: String
    ): String {
        if (!isClipRef(mediaSource)) return mediaSource
        val databaseId = context.applicationContext.getString(com.example.R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        return resolvePlayableUri(context, db, mediaSource)
    }

    suspend fun resolvePlayableUri(
        context: Context,
        db: FirebaseFirestore,
        mediaSource: String
    ): String {
        if (!isClipRef(mediaSource)) return mediaSource
        val clipId = extractClipId(mediaSource)
        if (clipId.isBlank()) error("Invalid short video reference.")

        val cacheDir = File(context.cacheDir, "video_clips").apply { mkdirs() }
        val cacheFile = File(cacheDir, "$clipId.mp4")
        if (cacheFile.exists() && cacheFile.length() > 0L) {
            return Uri.fromFile(cacheFile).toString()
        }

        val chunksSnap = db.collection("videoClips")
            .document(clipId)
            .collection("chunks")
            .get()
            .await()

        if (chunksSnap.isEmpty) {
            error("Short video clip is no longer available.")
        }

        val orderedDocs = chunksSnap.documents.sortedBy { doc ->
            (doc.getLong("index") ?: 0L).toInt()
        }

        withContext(Dispatchers.IO) {
            val tmpFile = File(cacheDir, "$clipId.tmp")
            tmpFile.outputStream().use { out ->
                for (doc in orderedDocs) {
                    val encoded = doc.getString("data").orEmpty()
                    if (encoded.isNotBlank()) {
                        val decoded = Base64.decode(encoded, Base64.DEFAULT)
                        out.write(decoded)
                    }
                }
                out.flush()
            }
            if (cacheFile.exists()) cacheFile.delete()
            tmpFile.renameTo(cacheFile)
        }

        return Uri.fromFile(cacheFile).toString()
    }
}
