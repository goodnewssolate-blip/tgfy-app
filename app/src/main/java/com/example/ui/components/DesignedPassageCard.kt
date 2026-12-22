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
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.InkCharcoal
import com.example.ui.theme.JadeAccent
import com.example.ui.theme.JadeLight
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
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
        gradientColors = listOf(Color(0xFFF4F4F4), Color(0xFFE0E0E0)),
        scrimColor = Color(0xB8FFFFFF),
        primaryText = InkCharcoal,
        accentColor = Color(0xFF111111),
        borderColor = Color(0x40111111)
    )
    PassageTheme.OLIVE_LINEN -> ThemeVisualSpec(
        drawableRes = R.drawable.img_bg_olive_linen_1795538058001,
        gradientColors = listOf(Color(0xFFFAFAFA), Color(0xFFEAEAEA)),
        scrimColor = Color(0xA6FFFFFF),
        primaryText = InkCharcoal,
        accentColor = EmeraldGreen,
        borderColor = Color(0x40111111)
    )
    PassageTheme.STARLIT_MIDNIGHT -> ThemeVisualSpec(
        drawableRes = R.drawable.img_bg_starlit_midnight_1795538057229,
        gradientColors = listOf(Color(0xFF0A0A0A), Color(0xFF1E1E1E)),
        scrimColor = Color(0x99000000),
        primaryText = Color.White,
        accentColor = JadeLight,
        borderColor = Color(0x55FFFFFF)
    )
    PassageTheme.SANCTUARY_ARCH -> ThemeVisualSpec(
        drawableRes = R.drawable.img_hero_sanctuary_1795538058011,
        gradientColors = listOf(EmeraldGreen, ForestGreenDark),
        scrimColor = Color(0xB3000000),
        primaryText = Color.White,
        accentColor = JadeLight,
        borderColor = Color(0x55FFFFFF)
    )
    PassageTheme.NAVY_GOLD -> ThemeVisualSpec(
        drawableRes = null,
        gradientColors = listOf(Color(0xFF1A1A1A), Color(0xFF050505)),
        scrimColor = Color.Transparent,
        primaryText = Color.White,
        accentColor = Color(0xFFD9D9D9),
        borderColor = Color(0x55FFFFFF)
    )
    PassageTheme.WARM_PARCHMENT -> ThemeVisualSpec(
        drawableRes = null,
        gradientColors = listOf(Color.White, Color(0xFFEDEDED)),
        scrimColor = Color.Transparent,
        primaryText = InkCharcoal,
        accentColor = EmeraldGreen,
        borderColor = Color(0x40111111)
    )
    PassageTheme.SAGE_CREAM -> ThemeVisualSpec(
        drawableRes = null,
        gradientColors = listOf(Color(0xFF191919), Color(0xFF000000)),
        scrimColor = Color.Transparent,
        primaryText = Color.White,
        accentColor = JadeLight,
        borderColor = Color(0x55FFFFFF)
    )
    PassageTheme.TERRACOTTA_DUSK -> ThemeVisualSpec(
        drawableRes = null,
        gradientColors = listOf(Color(0xFF2D2D2D), Color(0xFF0B0B0B)),
        scrimColor = Color.Transparent,
        primaryText = Color.White,
        accentColor = JadeLight,
        borderColor = Color(0x55FFFFFF)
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
                        colors = listOf(spec.accentColor.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.15f),
                        radius = size.maxDimension * 0.65f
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
                        text = post.category.uppercase(),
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
                text = post.verseText.ifBlank { "Your Bible passage text will appear here as you design." },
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
                    append(post.reference.ifBlank { "Book Chapter:Verse" })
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
                val stroke = 2.dp.toPx()
                drawLine(
                    color = accentColor,
                    start = Offset(cx, cy - 11.dp.toPx()),
                    end = Offset(cx, cy + 12.dp.toPx()),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accentColor,
                    start = Offset(cx - 7.dp.toPx(), cy - 3.dp.toPx()),
                    end = Offset(cx + 7.dp.toPx(), cy - 3.dp.toPx()),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                for (angleDeg in listOf(-55, -28, 0, 28, 55)) {
                    val rad = (angleDeg - 90) * PI / 180.0
                    val r1 = 12.dp.toPx()
                    val r2 = 16.dp.toPx()
                    drawLine(
                        color = accentColor.copy(alpha = 0.65f),
                        start = Offset(cx + (r1 * cos(rad)).toFloat(), cy + (r1 * sin(rad)).toFloat()),
                        end = Offset(cx + (r2 * cos(rad)).toFloat(), cy + (r2 * sin(rad)).toFloat()),
                        strokeWidth = 1.4.dp.toPx(),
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
