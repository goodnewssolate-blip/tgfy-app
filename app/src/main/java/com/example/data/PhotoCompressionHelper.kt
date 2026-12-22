package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

object PhotoCompressionHelper {

    private const val MAX_DIMENSION_PX = 1080
    private const val MAX_BASE64_DATA_URL_LENGTH = 450_000

    /**
     * Opens an InputStream for any content:// or file:// Uri using multiple Android
     * ContentResolver fallbacks so Photo Picker, Google Photos, and DocumentProvider URIs work reliably.
     */
    fun openStreamWithFallbacks(context: Context, uri: Uri): InputStream? {
        if (uri.scheme == "file") {
            val path = uri.path
            if (!path.isNullOrBlank()) {
                val file = File(path)
                if (file.exists() && file.canRead()) {
                    return runCatching { FileInputStream(file) }.getOrNull()
                }
            }
        }
        val resolver = context.contentResolver
        runCatching { resolver.openInputStream(uri) }.getOrNull()?.let { return it }
        runCatching {
            resolver.openTypedAssetFileDescriptor(uri, "image/*", null)?.createInputStream()
        }.getOrNull()?.let { return it }
        runCatching {
            resolver.openAssetFileDescriptor(uri, "r")?.createInputStream()
        }.getOrNull()?.let { return it }
        runCatching {
            resolver.openFileDescriptor(uri, "r")?.let { pfd ->
                ParcelFileDescriptor.AutoCloseInputStream(pfd)
            }
        }.getOrNull()?.let { return it }
        return null
    }

    /**
     * Immediately copies/stages a freshly picked Photo Picker URI into app cacheDir while the
     * Activity's temporary URI grant is active, returning a local file:// URI + MediaKind.
     */
    suspend fun stagePickedMedia(
        context: Context,
        uriString: String,
        fallbackKind: MediaKind = MediaKind.NONE
    ): Pair<String, MediaKind> = withContext(Dispatchers.IO) {
        val uri = Uri.parse(uriString)
        val resolver = context.contentResolver
        val mime = runCatching { resolver.getType(uri) }.getOrNull().orEmpty()
        val resolvedKind = when {
            mime.startsWith("video/", ignoreCase = true) -> MediaKind.VIDEO
            mime.startsWith("image/", ignoreCase = true) -> MediaKind.IMAGE
            fallbackKind != MediaKind.NONE -> fallbackKind
            uriString.contains("video", ignoreCase = true) -> MediaKind.VIDEO
            else -> MediaKind.IMAGE
        }

        val stageDir = File(context.cacheDir, "staged_media").apply { mkdirs() }
        pruneOldStagedFiles(stageDir)

        if (resolvedKind == MediaKind.VIDEO) {
            val sizeBytes = runCatching {
                resolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
            }.getOrNull() ?: -1L
            if (sizeBytes > VideoClipHelper.MAX_VIDEO_CLIP_BYTES.toLong()) {
                return@withContext uriString to MediaKind.VIDEO
            }
            val stream = openStreamWithFallbacks(context, uri)
            if (stream != null) {
                val outFile = File(stageDir, "vid_${UUID.randomUUID()}.mp4")
                val copied = runCatching {
                    stream.use { input ->
                        outFile.outputStream().use { output ->
                            val buf = ByteArray(16_384)
                            var total = 0L
                            while (true) {
                                val r = input.read(buf)
                                if (r <= 0) break
                                total += r
                                if (total > VideoClipHelper.MAX_VIDEO_CLIP_BYTES.toLong()) {
                                    // Too large for local staging; let Storage path handle original URI
                                    return@runCatching false
                                }
                                output.write(buf, 0, r)
                            }
                            output.flush()
                            total > 0L
                        }
                    }
                }.getOrDefault(false)
                if (copied && outFile.exists() && outFile.length() > 0L) {
                    return@withContext Uri.fromFile(outFile).toString() to MediaKind.VIDEO
                }
                outFile.delete()
            }
            return@withContext uriString to MediaKind.VIDEO
        }

        // IMAGE staging: copy raw bytes if stream opens; otherwise decode via ImageDecoder/MediaStore
        val rawFile = File(stageDir, "img_${UUID.randomUUID()}.tmp")
        val streamCopied = openStreamWithFallbacks(context, uri)?.use { input ->
            runCatching {
                rawFile.outputStream().use { output ->
                    val written = input.copyTo(output)
                    output.flush()
                    written > 0L
                }
            }.getOrDefault(false)
        } ?: false

        if (streamCopied && rawFile.exists() && rawFile.length() > 0L) {
            return@withContext Uri.fromFile(rawFile).toString() to MediaKind.IMAGE
        }
        rawFile.delete()

        val decodedBmp = decodeBitmapViaPlatformFallbacks(context, uri)
            ?: error("Unable to open selected photo from phone storage.")
        val jpgFile = File(stageDir, "img_${UUID.randomUUID()}.jpg")
        try {
            jpgFile.outputStream().use { out ->
                decodedBmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
                out.flush()
            }
        } finally {
            decodedBmp.recycle()
        }
        Uri.fromFile(jpgFile).toString() to MediaKind.IMAGE
    }

    suspend fun compressUriToDataUrl(
        context: Context,
        uriString: String,
        onProgress: (Float) -> Unit = {}
    ): String = withContext(Dispatchers.IO) {
        val uri = Uri.parse(uriString)
        onProgress(0.15f)

        var workingBitmap = loadOrientedScaledBitmap(context, uri)
            ?: error("Unable to open selected photo from phone storage.")

        onProgress(0.65f)

        try {
            var quality = 84
            var dataUrl = encodeJpegDataUrl(workingBitmap, quality)

            while (dataUrl.length > MAX_BASE64_DATA_URL_LENGTH && quality > 48) {
                quality -= 10
                dataUrl = encodeJpegDataUrl(workingBitmap, quality)
            }

            if (dataUrl.length > MAX_BASE64_DATA_URL_LENGTH) {
                val smaller = scaleDownIfNeeded(workingBitmap, 720)
                if (smaller !== workingBitmap) {
                    workingBitmap.recycle()
                    workingBitmap = smaller
                }
                quality = 72
                dataUrl = encodeJpegDataUrl(workingBitmap, quality)
                while (dataUrl.length > MAX_BASE64_DATA_URL_LENGTH && quality > 40) {
                    quality -= 10
                    dataUrl = encodeJpegDataUrl(workingBitmap, quality)
                }
            }

            if (dataUrl.length > MAX_BASE64_DATA_URL_LENGTH) {
                error("Photo is too large even after compression. Please pick a smaller image.")
            }

            onProgress(0.9f)
            dataUrl
        } finally {
            workingBitmap.recycle()
        }
    }

    private fun loadOrientedScaledBitmap(context: Context, uri: Uri): Bitmap? {
        var tempFile: File? = null
        val localFile: File? = if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            File(uri.path!!).takeIf { it.exists() && it.length() > 0L }
        } else {
            openStreamWithFallbacks(context, uri)?.let { input ->
                val tmp = File(context.cacheDir, "compress_${UUID.randomUUID()}.tmp")
                val ok = runCatching {
                    input.use { stream ->
                        tmp.outputStream().use { out ->
                            val bytes = stream.copyTo(out)
                            out.flush()
                            bytes > 0L
                        }
                    }
                }.getOrDefault(false)
                if (ok) {
                    tempFile = tmp
                    tmp
                } else {
                    tmp.delete()
                    null
                }
            }
        }

        try {
            if (localFile != null) {
                decodeBitmapFromLocalFile(localFile)?.let { return it }
            }
            return decodeBitmapViaPlatformFallbacks(context, uri)
        } finally {
            tempFile?.delete()
        }
    }

    private fun decodeBitmapFromLocalFile(file: File): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
        val srcWidth = boundsOpts.outWidth
        val srcHeight = boundsOpts.outHeight
        if (srcWidth <= 0 || srcHeight <= 0) {
            return null
        }

        val sampleSize = calculateInSampleSize(srcWidth, srcHeight, MAX_DIMENSION_PX, MAX_DIMENSION_PX)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null

        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val oriented = applyExifOrientation(decoded, orientation)
        if (oriented !== decoded) {
            decoded.recycle()
        }
        val scaled = scaleDownIfNeeded(oriented, MAX_DIMENSION_PX)
        if (scaled !== oriented) {
            oriented.recycle()
        }
        return scaled
    }

    private fun decodeBitmapViaPlatformFallbacks(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching {
                val source = ImageDecoder.createSource(resolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val longest = max(w, h)
                    if (longest > MAX_DIMENSION_PX && longest > 0) {
                        val ratio = MAX_DIMENSION_PX.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (w * ratio).roundToInt().coerceAtLeast(1),
                            (h * ratio).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
            if (decoded != null) {
                val scaled = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)
                if (scaled !== decoded) decoded.recycle()
                return scaled
            }
        }

        @Suppress("DEPRECATION")
        val legacy = runCatching {
            MediaStore.Images.Media.getBitmap(resolver, uri)
        }.getOrNull() ?: return null

        val scaled = scaleDownIfNeeded(legacy, MAX_DIMENSION_PX)
        if (scaled !== legacy) legacy.recycle()
        return scaled
    }

    private fun pruneOldStagedFiles(dir: File) {
        val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
        runCatching {
            dir.listFiles()?.forEach { file ->
                if (file.lastModified() < cutoff) {
                    file.delete()
                }
            }
        }
    }

    fun decodeDataUrlBytes(dataUrl: String): ByteArray? {
        if (!dataUrl.startsWith("data:image/", ignoreCase = true)) return null
        val commaIndex = dataUrl.indexOf(',')
        if (commaIndex < 0 || commaIndex >= dataUrl.length - 1) return null
        val base64Part = dataUrl.substring(commaIndex + 1)
        return runCatching { Base64.decode(base64Part, Base64.DEFAULT) }.getOrNull()
    }

    private fun encodeJpegDataUrl(bitmap: Bitmap, quality: Int): String {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$encoded"
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
