package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PassageFontStyle
import com.example.data.PassageOrnament
import com.example.data.PassageTextAlign
import com.example.data.PassageTheme
import com.example.data.SocialPost
import com.example.ui.theme.InkCharcoal
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.TgfyAmberBlend
import com.example.ui.theme.TgfyGold
import com.example.ui.theme.TgfyGoldBright
import com.example.ui.theme.TgfyGoldRich
import com.example.ui.theme.TgfyGoldSoft
import com.example.ui.theme.TgfyRed
import com.example.ui.theme.TgfyRedDeep
import com.example.ui.theme.TgfyRoseSoft
import com.example.ui.theme.TgfyWhiteWarm
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class ThemeVisualSpec(
    val drawableRes: Int?,
    val gradientColors: List<Color>,
    val scrimColor: Color,
    val primaryText: Color,
    val accentColor: Color,
    val borderColor: Color
)

fun PassageTheme.visualSpec(): ThemeVisualSpec = when (this) {
    PassageTheme.DAWN_HILLS -> ThemeVisualSpec(
        drawableRes = R.drawable.img_bg_dawn_hills_1795538057100,
        gradientColors = listOf(TgfyWhiteWarm, Color(0xFFFFE6A3), Color(0xFFFAD1D1)),
        scrimColor = Color(0xC8FFFBF5),
        primaryText = InkCharcoal,
        accentColor = TgfyRed,
        borderColor = TgfyGold.copy(alpha = 0.6f)
    )
    PassageTheme.OLIVE_LINEN -> ThemeVisualSpec(
        drawableRes = R.drawable.img_bg_olive_linen_1795538058001,
        gradientColors = listOf(Color.White, TgfyRoseSoft, TgfyGoldSoft),
        scrimColor = Color(0xB8FFFFFF),
        primaryText = InkCharcoal,
        accentColor = TgfyGoldRich,
        borderColor = TgfyRed.copy(alpha = 0.4f)
    )
    PassageTheme.STARLIT_MIDNIGHT -> ThemeVisualSpec(
        drawableRes = R.drawable.img_bg_starlit_midnight_1795538057229,
        gradientColors = listOf(Color(0xFF4A0A0A), TgfyRedDeep, TgfyRed),
        scrimColor = Color(0xB0520B0B),
        primaryText = Color.White,
        accentColor = TgfyGoldBright,
        borderColor = TgfyGold.copy(alpha = 0.7f)
    )
    PassageTheme.SANCTUARY_ARCH -> ThemeVisualSpec(
        drawableRes = R.drawable.img_hero_sanctuary_1795538058011,
        gradientColors = listOf(TgfyRedDeep, TgfyRed, TgfyAmberBlend),
        scrimColor = Color(0xA65C0D0D),
        primaryText = Color.White,
        accentColor = TgfyGoldBright,
        borderColor = TgfyGoldBright.copy(alpha = 0.65f)
    )
    PassageTheme.NAVY_GOLD -> ThemeVisualSpec(
        drawableRes = null,
        gradientColors = listOf(Color(0xFF6B0F1A), TgfyRed, TgfyGoldRich),
        scrimColor = Color.Transparent,
        primaryText = Color.White,
        accentColor = TgfyGoldBright,
        borderColor = TgfyGoldBright.copy(alpha = 0.7f)
    )
    PassageTheme.WARM_PARCHMENT -> ThemeVisualSpec(
        drawableRes = null,
        gradientColors = listOf(Color.White, TgfyGoldSoft, Color(0xFFFCE2E2)),
        scrimColor = Color.Transparent,
        primaryText = InkCharcoal,
        accentColor = TgfyRed,
        borderColor = TgfyGold.copy(alpha = 0.75f)
    )
    PassageTheme.SAGE_CREAM -> ThemeVisualSpec(
        drawableRes = null,
        gradientColors = listOf(TgfyRedDeep, TgfyRed, TgfyAmberBlend, TgfyGoldRich),
        scrimColor = Color.Transparent,
        primaryText = Color.White,
        accentColor = TgfyGoldBright,
        borderColor = TgfyGoldBright.copy(alpha = 0.7f)
    )
    PassageTheme.TERRACOTTA_DUSK -> ThemeVisualSpec(
        drawableRes = null,
        gradientColors = listOf(TgfyRed, TgfyAmberBlend, TgfyGoldRich),
        scrimColor = Color.Transparent,
        primaryText = Color.White,
        accentColor = TgfyGoldSoft,
        borderColor = Color.White.copy(alpha = 0.6f)
    )
}

@Composable
fun DesignedPassageCard(
    post: SocialPost,
    modifier: Modifier = Modifier,
    compactPreview: Boolean = false
) {
    val theme = post.themeEnum()
    val spec = theme.visualSpec()
    val fontStyle = post.fontStyleEnum()
    val textAlign = post.textAlignEnum()
    val ornament = post.ornamentEnum()

    val verseFontFamily = when (fontStyle) {
        PassageFontStyle.SERIF, PassageFontStyle.ITALIC -> PlayfairDisplayFontFamily
        PassageFontStyle.SANS -> PlusJakartaSansFontFamily
    }
    val verseFontStyle = if (fontStyle == PassageFontStyle.ITALIC) FontStyle.Italic else FontStyle.Normal
    val composeAlign = if (textAlign == PassageTextAlign.CENTER) TextAlign.Center else TextAlign.Start
    val columnAlign = if (textAlign == PassageTextAlign.CENTER) Alignment.CenterHorizontally else Alignment.Start

    val verseSize = when {
        compactPreview -> 17.sp
        post.verseText.length < 110 -> 23.sp
        post.verseText.length < 220 -> 20.sp
        else -> 17.sp
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(spec.gradientColors))
    ) {
        if (spec.drawableRes != null) {
            AsyncDrawableImage(
                resId = spec.drawableRes,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(spec.scrimColor)
            )
        } else {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(spec.accentColor.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.15f),
                        radius = size.maxDimension * 0.72f
                    )
                )
            }
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(12.dp)
                .border(BorderStroke(1.dp, spec.borderColor), RoundedCornerShape(16.dp))
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = if (compactPreview) 20.dp else 26.dp),
            horizontalAlignment = columnAlign
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (textAlign == PassageTextAlign.CENTER) {
                    Arrangement.Center
                } else {
                    Arrangement.SpaceBetween
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = spec.accentColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50.dp),
                    border = BorderStroke(0.75.dp, spec.accentColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = post.categoryEnum().displayLabel.uppercase(),
                        color = spec.accentColor,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                if (post.featured) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "★ FEATURED",
                        color = spec.accentColor,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (compactPreview) 14.dp else 18.dp))

            PassageOrnamentHeader(
                ornament = ornament,
                accentColor = spec.accentColor,
                centered = textAlign == PassageTextAlign.CENTER
            )

            if (ornament != PassageOrnament.NONE) {
                Spacer(modifier = Modifier.height(if (compactPreview) 10.dp else 14.dp))
            }

            Text(
                text = post.verseText.ifBlank { "Your growth insight or daily affirmation will appear here." },
                color = spec.primaryText.copy(alpha = if (post.verseText.isBlank()) 0.5f else 1f),
                fontFamily = verseFontFamily,
                fontStyle = verseFontStyle,
                fontWeight = FontWeight.Medium,
                fontSize = verseSize,
                lineHeight = verseSize * 1.42f,
                textAlign = composeAlign,
                maxLines = if (compactPreview) 5 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(if (compactPreview) 14.dp else 18.dp))

            Text(
                text = buildString {
                    append(post.reference.ifBlank { "Title or Focus" })
                    if (post.translation.isNotBlank()) {
                        append("  •  ${post.translation}")
                    }
                },
                color = spec.accentColor,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (compactPreview) 13.sp else 14.sp,
                letterSpacing = 0.6.sp,
                textAlign = composeAlign,
                modifier = Modifier.fillMaxWidth()
            )

            if (post.showBrandMark) {
                Spacer(modifier = Modifier.height(if (compactPreview) 10.dp else 16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(spec.accentColor.copy(alpha = 0.7f))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "TGFY",
                        color = spec.primaryText.copy(alpha = 0.72f),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 3.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(spec.accentColor.copy(alpha = 0.7f))
                    )
                }
            }
        }
    }
}

@Composable
private fun PassageOrnamentHeader(
    ornament: PassageOrnament,
    accentColor: Color,
    centered: Boolean
) {
    when (ornament) {
        PassageOrnament.CROSS_RAYS -> {
            Canvas(modifier = Modifier.size(34.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawCircle(
                    color = accentColor,
                    radius = 3.dp.toPx(),
                    center = Offset(cx, cy)
                )
                for (i in 0 until 8) {
                    val angleDeg = i * 45.0
                    val rad = angleDeg * PI / 180.0
                    val r1 = 6.dp.toPx()
                    val r2 = if (i % 2 == 0) 14.dp.toPx() else 10.dp.toPx()
                    drawLine(
                        color = accentColor.copy(alpha = if (i % 2 == 0) 0.9f else 0.55f),
                        start = Offset(cx + (r1 * cos(rad)).toFloat(), cy + (r1 * sin(rad)).toFloat()),
                        end = Offset(cx + (r2 * cos(rad)).toFloat(), cy + (r2 * sin(rad)).toFloat()),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        PassageOrnament.DIVIDER -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(1.5.dp)
                        .background(accentColor.copy(alpha = 0.7f))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(1.5.dp)
                        .background(accentColor.copy(alpha = 0.7f))
                )
            }
        }
        PassageOrnament.QUOTES -> {
            Text(
                text = "“",
                color = accentColor,
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 40.sp,
                lineHeight = 32.sp,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }
        PassageOrnament.NONE -> Unit
    }
}
