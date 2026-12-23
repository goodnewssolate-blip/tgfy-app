package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.MediaKind
import com.example.data.PassageFontStyle
import com.example.data.PassageTextAlign
import com.example.data.PassageTheme
import com.example.data.PhotoCompressionHelper
import com.example.data.PostType
import com.example.data.SocialPost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object CardShareHelper {

    suspend fun sharePost(context: Context, post: SocialPost) {
        when {
            post.postTypeEnum() == PostType.SCRIPTURE_CARD && post.verseText.isNotBlank() -> {
                val file = withContext(Dispatchers.IO) {
                    renderPassageBitmapToFile(context, post)
                }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val shareText = buildShareText(post)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, shareText)
                    clipData = android.content.ClipData.newRawUri("TGFY Growth Card", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    Intent.createChooser(intent, context.getString(R.string.share_card_chooser_title)).apply {
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
            post.mediaKindEnum() == MediaKind.IMAGE && post.mediaUrl.startsWith("data:image/", ignoreCase = true) -> {
                val decoded = PhotoCompressionHelper.decodeDataUrlBytes(post.mediaUrl)
                if (decoded != null) {
                    val file = withContext(Dispatchers.IO) {
                        val dir = File(context.cacheDir, "cards").apply { mkdirs() }
                        val safeId = post.id.ifBlank { "photo" }.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                        val outFile = File(dir, "tgfy_photo_$safeId.jpg")
                        FileOutputStream(outFile).use { it.write(decoded) }
                        outFile
                    }
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/jpeg"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TEXT, buildShareText(post))
                        clipData = android.content.ClipData.newRawUri("TGFY Photo", uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(
                        Intent.createChooser(intent, context.getString(R.string.share_card_chooser_title)).apply {
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                } else {
                    sharePostText(context, post)
                }
            }
            else -> sharePostText(context, post)
        }
    }

    fun sharePostText(context: Context, post: SocialPost) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, buildShareText(post))
        }
        context.startActivity(
            Intent.createChooser(intent, context.getString(R.string.share_card_chooser_title)).apply {
                if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    fun shareLocalMedia(context: Context, uriString: String, mediaType: String, caption: String) {
        if (uriString.isBlank()) return
        val mime = if (mediaType == "video") "video/*" else "image/*"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, Uri.parse(uriString))
            if (caption.isNotBlank()) {
                putExtra(Intent.EXTRA_TEXT, "$caption\n\nShared via TGFY")
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, context.getString(R.string.share_card_chooser_title))
        )
    }

    private fun buildShareText(post: SocialPost): String = buildString {
        if (post.verseText.isNotBlank()) {
            append("\"${post.verseText}\"")
            if (post.reference.isNotBlank()) {
                append("\n— ${post.reference}")
                if (post.translation.isNotBlank()) append(" (${post.translation})")
            }
        }
        if (post.devotionalNote.isNotBlank()) {
            if (isNotEmpty()) append("\n\n")
            append(post.devotionalNote)
        }
        if (post.mediaUrl.isNotBlank() && !post.mediaUrl.startsWith("data:", ignoreCase = true)) {
            if (isNotEmpty()) append("\n\n")
            append(post.mediaUrl)
        }
        if (post.siteTitle.isNotBlank()) {
            if (isNotEmpty()) append("\n\n")
            append(post.siteTitle)
        }
        if (post.siteUrl.isNotBlank()) {
            append("\n${post.siteUrl}")
        }
        append("\n\nShared by @${post.authorHandle} on TGFY")
    }

    private fun renderPassageBitmapToFile(context: Context, post: SocialPost): File {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val theme = post.themeEnum()

        val drawableRes = when (theme) {
            PassageTheme.DAWN_HILLS -> R.drawable.img_bg_dawn_hills_1795538057100
            PassageTheme.OLIVE_LINEN -> R.drawable.img_bg_olive_linen_1795538058001
            PassageTheme.STARLIT_MIDNIGHT -> R.drawable.img_bg_starlit_midnight_1795538057229
            PassageTheme.SANCTUARY_ARCH -> R.drawable.img_hero_sanctuary_1795538058011
            else -> null
        }

        if (drawableRes != null) {
            val bg = BitmapFactory.decodeResource(context.resources, drawableRes)
            if (bg != null) {
                val srcAspect = bg.width.toFloat() / bg.height.toFloat()
                val dstAspect = width.toFloat() / height.toFloat()
                val srcRect = if (srcAspect > dstAspect) {
                    val cropW = (bg.height * dstAspect).toInt()
                    val left = (bg.width - cropW) / 2
                    Rect(left, 0, left + cropW, bg.height)
                } else {
                    val cropH = (bg.width / dstAspect).toInt()
                    val top = (bg.height - cropH) / 2
                    Rect(0, top, bg.width, top + cropH)
                }
                canvas.drawBitmap(bg, srcRect, Rect(0, 0, width, height), Paint(Paint.FILTER_BITMAP_FLAG))
                bg.recycle()
            }
            val scrimColor = if (theme.isDarkBackdrop) Color.argb(172, 92, 13, 13) else Color.argb(190, 255, 251, 245)
            canvas.drawColor(scrimColor)
        } else {
            val colors = when (theme) {
                PassageTheme.NAVY_GOLD -> intArrayOf(
                    Color.parseColor("#6B0F1A"),
                    Color.parseColor("#C62828"),
                    Color.parseColor("#B8860B")
                )
                PassageTheme.WARM_PARCHMENT -> intArrayOf(
                    Color.parseColor("#FFFFFF"),
                    Color.parseColor("#FFF3CC"),
                    Color.parseColor("#FCE2E2")
                )
                PassageTheme.SAGE_CREAM -> intArrayOf(
                    Color.parseColor("#7F1212"),
                    Color.parseColor("#C62828"),
                    Color.parseColor("#E07A1F"),
                    Color.parseColor("#B8860B")
                )
                PassageTheme.TERRACOTTA_DUSK -> intArrayOf(
                    Color.parseColor("#C62828"),
                    Color.parseColor("#E07A1F"),
                    Color.parseColor("#B8860B")
                )
                else -> intArrayOf(
                    Color.parseColor("#7F1212"),
                    Color.parseColor("#C62828"),
                    Color.parseColor("#D4AF37")
                )
            }
            val gradPaint = Paint().apply {
                shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), colors, null, Shader.TileMode.CLAMP)
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), gradPaint)
        }

        val textColor = if (theme.isDarkBackdrop) Color.parseColor("#FFFFFF") else Color.parseColor("#231616")
        val accentColor = when {
            theme.isDarkBackdrop -> Color.parseColor("#FFD54F")
            else -> Color.parseColor("#C62828")
        }

        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(95, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        }
        canvas.drawRoundRect(RectF(56f, 56f, width - 56f, height - 56f), 40f, 40f, framePaint)

        val serifTypeface = ResourcesCompat.getFont(context, R.font.playfair_display) ?: Typeface.SERIF
        val sansTypeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF

        val chosenTypeface = when (post.fontStyleEnum()) {
            PassageFontStyle.SERIF -> serifTypeface
            PassageFontStyle.ITALIC -> Typeface.create(serifTypeface, Typeface.ITALIC)
            PassageFontStyle.SANS -> sansTypeface
        }

        val catPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 34f
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            letterSpacing = 0.14f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(post.categoryEnum().displayLabel.uppercase(), width / 2f, 160f, catPaint)

        val horizontalMargin = 120
        val verseWidth = width - (horizontalMargin * 2)
        val verseSize = when {
            post.verseText.length < 110 -> 58f
            post.verseText.length < 220 -> 48f
            else -> 38f
        }
        val versePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = verseSize
            typeface = chosenTypeface
        }
        val alignment = if (post.textAlignEnum() == PassageTextAlign.CENTER) {
            Layout.Alignment.ALIGN_CENTER
        } else {
            Layout.Alignment.ALIGN_NORMAL
        }
        val staticLayout = StaticLayout.Builder
            .obtain(post.verseText, 0, post.verseText.length, versePaint, verseWidth)
            .setAlignment(alignment)
            .setLineSpacing(14f, 1.15f)
            .build()

        val textY = ((height - staticLayout.height) / 2f) - 20f
        canvas.save()
        canvas.translate(horizontalMargin.toFloat(), textY.coerceAtLeast(220f))
        staticLayout.draw(canvas)
        canvas.restore()

        val refY = (textY.coerceAtLeast(220f) + staticLayout.height + 72f).coerceAtMost(height - 200f)
        val refPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 40f
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            textAlign = if (post.textAlignEnum() == PassageTextAlign.CENTER) Paint.Align.CENTER else Paint.Align.LEFT
        }
        val refX = if (post.textAlignEnum() == PassageTextAlign.CENTER) width / 2f else horizontalMargin.toFloat()
        canvas.drawText("${post.reference}  •  ${post.translation}", refX, refY, refPaint)

        if (post.showBrandMark) {
            val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(215, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
                textSize = 30f
                typeface = Typeface.create(sansTypeface, Typeface.BOLD)
                letterSpacing = 0.25f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("TGFY", width / 2f, height - 108f, brandPaint)
        }

        val dir = File(context.cacheDir, "cards").apply { mkdirs() }
        val safeId = post.id.ifBlank { "preview" }.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val outFile = File(dir, "tgfy_$safeId.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
        }
        bitmap.recycle()
        return outFile
    }
}
