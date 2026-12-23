package com.example.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.TextPaint
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.TgfyAmberBlend
import com.example.ui.theme.TgfyGoldBright
import com.example.ui.theme.TgfyGoldRich
import com.example.ui.theme.TgfyRed
import com.example.ui.theme.TgfyRedDeep
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object QrShareHelper {

    fun buildAppInviteDeepLink(uid: String, handle: String): String {
        val builder = Uri.Builder()
            .scheme("tgfy")
            .authority("invite")
        if (uid.isNotBlank()) {
            builder.appendQueryParameter("uid", uid.trim())
        }
        if (handle.isNotBlank()) {
            builder.appendQueryParameter("handle", handle.trim())
        }
        return builder.build().toString()
    }

    fun buildWebInviteLink(baseUrl: String, uid: String, handle: String): String {
        val normalized = normalizeSiteUrl(baseUrl)
        if (normalized.isBlank()) return ""
        val parsed = runCatching { Uri.parse(normalized) }.getOrNull() ?: return normalized
        val builder = parsed.buildUpon()
        if (uid.isNotBlank() && parsed.getQueryParameter("invite").isNullOrBlank()) {
            builder.appendQueryParameter("invite", uid.trim())
        }
        if (handle.isNotBlank() && parsed.getQueryParameter("handle").isNullOrBlank()) {
            builder.appendQueryParameter("handle", handle.trim())
        }
        return builder.build().toString()
    }

    fun isValidQrTarget(raw: String): Boolean {
        val normalized = normalizeSiteUrl(raw)
        if (normalized.isBlank() || normalized.length > 1800) return false
        val uri = runCatching { Uri.parse(normalized) }.getOrNull() ?: return false
        return !uri.scheme.isNullOrBlank() &&
            (!uri.host.isNullOrBlank() || !uri.path.isNullOrBlank() || !uri.encodedQuery.isNullOrBlank())
    }

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 640,
        darkColor: Int = Color.parseColor("#0B0B0B"),
        lightColor: Int = Color.WHITE
    ): Bitmap? {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return null
        return try {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 3
            )
            val matrix = QRCodeWriter().encode(trimmed, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val w = matrix.width
            val h = matrix.height
            val pixels = IntArray(w * h)
            for (y in 0 until h) {
                val offset = y * w
                for (x in 0 until w) {
                    pixels[offset + x] = if (matrix.get(x, y)) darkColor else lightColor
                }
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, w, 0, 0, w, h)
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun shareQrPoster(context: Context, url: String, handle: String): Result<Unit> {
        val normalized = normalizeSiteUrl(url)
        if (!isValidQrTarget(normalized)) {
            return Result.failure(IllegalArgumentException("Enter a valid link before sharing the QR code."))
        }
        return runCatching {
            val file = withContext(Dispatchers.IO) {
                renderQrPosterToFile(context, normalized, handle)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareText = buildString {
                append("Join me on TGFY — Mindset, Discipline & Daily Growth!")
                append("\n$normalized")
            }
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                clipData = ClipData.newRawUri("TGFY QR Code", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                sendIntent,
                context.getString(R.string.share_card_chooser_title)
            ).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
        }
    }

    private fun renderQrPosterToFile(context: Context, url: String, handle: String): File {
        val width = 1080
        val height = 1380
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val gradPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#7F1212"),
                    Color.parseColor("#C62828"),
                    Color.parseColor("#E07A1F"),
                    Color.parseColor("#B8860B")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), gradPaint)

        val accentColor = Color.parseColor("#FFD54F")
        val whiteColor = Color.WHITE

        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(115, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        }
        canvas.drawRoundRect(RectF(52f, 52f, width - 52f, height - 52f), 40f, 40f, framePaint)

        // Draw TGFY monogram emblem at top
        val logoRaw = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.tgfy_monogram_logo_bw)
        }.getOrNull()
        if (logoRaw != null) {
            val badgeSize = 116
            val circleBitmap = Bitmap.createBitmap(badgeSize, badgeSize, Bitmap.Config.ARGB_8888)
            val circleCanvas = Canvas(circleBitmap)
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            circleCanvas.drawCircle(badgeSize / 2f, badgeSize / 2f, badgeSize / 2f, maskPaint)
            maskPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            circleCanvas.drawBitmap(
                logoRaw,
                null,
                Rect(0, 0, badgeSize, badgeSize),
                maskPaint
            )
            logoRaw.recycle()

            val badgeLeft = (width - badgeSize) / 2f
            val badgeTop = 96f
            canvas.drawBitmap(circleBitmap, badgeLeft, badgeTop, Paint(Paint.FILTER_BITMAP_FLAG))
            circleBitmap.recycle()

            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4f
                color = Color.argb(200, 255, 255, 255)
            }
            canvas.drawCircle(width / 2f, badgeTop + badgeSize / 2f, badgeSize / 2f, ringPaint)
        }

        val serifTypeface = ResourcesCompat.getFont(context, R.font.playfair_display) ?: Typeface.SERIF
        val sansTypeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = whiteColor
            textSize = 76f
            typeface = Typeface.create(serifTypeface, Typeface.BOLD)
            letterSpacing = 0.25f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("TGFY", width / 2f, 300f, titlePaint)

        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 32f
            typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Mindset, Discipline & Daily Growth", width / 2f, 354f, subtitlePaint)

        val qrCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }
        val cardSize = 660f
        val left = (width - cardSize) / 2f
        val top = 408f
        canvas.drawRoundRect(RectF(left, top, left + cardSize, top + cardSize), 36f, 36f, qrCardPaint)

        val qrBmp = generateQrBitmap(url, 600)
            ?: throw IllegalStateException("Could not encode QR code for this link.")
        canvas.drawBitmap(qrBmp, left + 30f, top + 30f, Paint())
        qrBmp.recycle()

        val scanPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = whiteColor
            textSize = 34f
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            letterSpacing = 0.14f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("SCAN TO OPEN TGFY", width / 2f, 1160f, scanPaint)

        val handleText = if (handle.isNotBlank()) "Invited by @$handle" else "tgfy"
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(225, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            textSize = 28f
            typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(handleText, width / 2f, 1218f, footerPaint)

        val displayUrl = if (url.length > 56) url.take(53) + "…" else url
        val linkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 255, 255, 255)
            textSize = 22f
            typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(displayUrl, width / 2f, 1270f, linkPaint)

        val dir = File(context.cacheDir, "cards").apply { mkdirs() }
        val outFile = File(dir, "tgfy_invite_qr.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
        }
        bitmap.recycle()
        return outFile
    }
}

@Composable
fun BrandedQrCard(
    url: String,
    modifier: Modifier = Modifier
) {
    val normalizedUrl = remember(url) { normalizeSiteUrl(url) }
    var qrBitmap by remember(normalizedUrl) { mutableStateOf<Bitmap?>(null) }
    var isGenerating by remember(normalizedUrl) { mutableStateOf(normalizedUrl.isNotBlank()) }

    LaunchedEffect(normalizedUrl) {
        if (normalizedUrl.isBlank()) {
            qrBitmap = null
            isGenerating = false
            return@LaunchedEffect
        }
        isGenerating = true
        qrBitmap = null
        qrBitmap = withContext(Dispatchers.Default) {
            QrShareHelper.generateQrBitmap(normalizedUrl, sizePx = 600)
        }
        isGenerating = false
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(TgfyRedDeep, TgfyRed, TgfyAmberBlend, TgfyGoldRich)
                )
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "TGFY",
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 26.sp,
                letterSpacing = 6.sp,
                color = androidx.compose.ui.graphics.Color.White
            )
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = androidx.compose.ui.graphics.Color.White
            ) {
                val bmp = qrBitmap
                when {
                    normalizedUrl.isBlank() -> {
                        Box(
                            modifier = Modifier
                                .size(210.dp)
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Enter a link below to generate your QR code",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldGreen,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    isGenerating -> {
                        Box(
                            modifier = Modifier.size(210.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    bmp != null -> {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "QR code for $normalizedUrl",
                            contentScale = ContentScale.Fit,
                            filterQuality = FilterQuality.None,
                            modifier = Modifier
                                .size(210.dp)
                                .padding(10.dp)
                        )
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .size(210.dp)
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "This link is too long or invalid for a QR code.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "SCAN TO OPEN TGFY",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                color = TgfyGoldBright
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = normalizedUrl,
                style = MaterialTheme.typography.labelSmall,
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
