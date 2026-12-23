package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.TgfyAmberBlend
import com.example.ui.theme.TgfyGold
import com.example.ui.theme.TgfyGoldBright
import com.example.ui.theme.TgfyRed
import com.example.ui.theme.TgfyRedDeep
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TgfyIntroScreen(
    onIntroFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var step by remember { mutableIntStateOf(0) }
    var showBoldLockup by remember { mutableStateOf(false) }
    var animationsReady by remember { mutableStateOf(false) }

    val emblemScale = remember { Animatable(0.6f) }
    val emblemAlpha = remember { Animatable(0f) }
    val rippleProgress = remember { Animatable(0f) }
    val lineProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Yield two frames so the initial SurfaceSyncGroup transaction completes before starting animations or GPU layers.
        withFrameNanos { }
        withFrameNanos { }
        animationsReady = true
        launch { emblemAlpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing)) }
        launch {
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            rippleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing)
            )
        }
        delay(220L)
        step = 1 // T
        delay(170L)
        step = 2 // .
        delay(120L)
        step = 3 // G
        delay(170L)
        step = 4 // .
        delay(120L)
        step = 5 // F
        delay(170L)
        step = 6 // .
        delay(120L)
        step = 7 // Y
        delay(220L)
        showBoldLockup = true
        launch {
            lineProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        delay(1050L)
        onIntroFinished()
    }

    val backgroundBrush = remember {
        Brush.verticalGradient(
            colors = listOf(TgfyRedDeep, TgfyRed, TgfyAmberBlend, TgfyRedDeep)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("tgfy_intro_screen")
    ) {
        if (animationsReady) {
            IntroArchitecturalHairlines()
            IntroRadialSpotlight(modifier = Modifier.align(Alignment.Center))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Orbiting dual gold/white rings framing the TGFY monogram (composed after Frame 0 settles)
            Box(
                modifier = Modifier.size(156.dp),
                contentAlignment = Alignment.Center
            ) {
                if (animationsReady) {
                    IntroOrbitRings(rippleProgress = rippleProgress.value)
                }

                AsyncDrawableImage(
                    resId = R.drawable.tgfy_monogram_logo_bw,
                    contentDescription = "TGFY Emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(106.dp)
                        .graphicsLayer {
                            if (animationsReady) {
                                val s = emblemScale.value
                                scaleX = s
                                scaleY = s
                                alpha = emblemAlpha.value
                            } else {
                                alpha = 0f
                            }
                        }
                        .clip(CircleShape)
                        .border(BorderStroke(2.5.dp, Brush.linearGradient(listOf(TgfyGoldBright, Color.White, TgfyGold))), CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Choreographed monochrome T . G . F . Y kinetic lockup
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IntroKineticLetter(letter = "T", visible = step >= 1)
                IntroKineticDot(visible = step >= 2)
                IntroKineticLetter(letter = "G", visible = step >= 3)
                IntroKineticDot(visible = step >= 4)
                IntroKineticLetter(letter = "F", visible = step >= 5)
                IntroKineticDot(visible = step >= 6)
                IntroKineticLetter(letter = "Y", visible = step >= 7)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Expanding crisp white architectural rule (scaled on GPU, zero relayout)
            Box(
                modifier = Modifier
                    .width(180.dp)
                    .height(1.5.dp)
                    .graphicsLayer {
                        scaleX = lineProgress.value
                    }
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, TgfyGoldBright, Color.White, TgfyGold, Color.Transparent)
                        )
                    )
            )

            Spacer(modifier = Modifier.height(18.dp))

            AnimatedVisibility(
                visible = showBoldLockup,
                enter = fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it / 2 },
                exit = fadeOut()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.brand_tagline).uppercase(),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 2.6.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = TgfyGoldBright.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(1.dp, TgfyGoldBright.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = "GROWTH EDITION",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 2.sp,
                            color = TgfyGoldBright,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        TextButton(
            onClick = onIntroFinished,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .minimumInteractiveComponentSize()
                .testTag("intro_skip_button")
        ) {
            Text(
                text = "Enter",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.88f)
            )
        }
    }
}

@Composable
private fun IntroKineticLetter(
    letter: String,
    visible: Boolean
) {
    val scale = remember { Animatable(0.4f) }
    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(24f) }

    LaunchedEffect(visible) {
        if (visible) {
            launch { alpha.animateTo(1f, tween(200)) }
            launch {
                offsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
        }
    }

    Text(
        text = letter,
        fontFamily = PlayfairDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 48.sp,
        color = Color.White,
        modifier = Modifier.graphicsLayer {
            translationY = offsetY.value.dp.toPx()
            val s = scale.value
            scaleX = s
            scaleY = s
            this.alpha = alpha.value
        }
    )
}

@Composable
private fun IntroArchitecturalHairlines() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                val cx = size.width / 2f
                val cy = size.height * 0.43f
                val stroke = 1.dp.toPx()
                val lineColor = TgfyGoldBright.copy(alpha = 0.14f)
                onDrawBehind {
                    drawLine(lineColor, Offset(0f, cy), Offset(size.width, cy), stroke)
                    drawLine(lineColor, Offset(cx, 0f), Offset(cx, size.height), stroke)
                }
            }
    )
}

@Composable
private fun IntroRadialSpotlight(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "intro_halo")
    val haloPulse = infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_pulse"
    )
    Box(
        modifier = modifier
            .size(320.dp)
            .graphicsLayer {
                val s = haloPulse.value
                scaleX = s
                scaleY = s
                translationY = -48.dp.toPx()
            }
            .drawWithCache {
                val haloCenter = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f
                val brush = Brush.radialGradient(
                    colors = listOf(
                        TgfyGoldBright.copy(alpha = 0.42f),
                        Color.White.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = haloCenter,
                    radius = radius
                )
                onDrawBehind {
                    drawCircle(brush = brush, radius = radius, center = haloCenter)
                }
            }
    )
}

@Composable
private fun IntroOrbitRings(rippleProgress: Float) {
    val infiniteTransition = rememberInfiniteTransition(label = "intro_orbit")
    val outerOrbit = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_orbit"
    )
    val innerOrbit = infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_orbit"
    )

    Box(
        modifier = Modifier
            .size(144.dp)
            .graphicsLayer {
                val s = 0.72f + rippleProgress * 0.85f
                scaleX = s
                scaleY = s
                alpha = (1f - rippleProgress).coerceIn(0f, 1f) * 0.65f
            }
            .border(BorderStroke(2.dp, TgfyGoldBright), CircleShape)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { rotationZ = outerOrbit.value }
            .drawWithCache {
                val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                val diameter = size.minDimension - 8.dp.toPx()
                val topLeft = Offset(
                    (size.width - diameter) / 2f,
                    (size.height - diameter) / 2f
                )
                val arcSize = Size(diameter, diameter)
                val c1 = TgfyGoldBright.copy(alpha = 0.9f)
                val c2 = Color.White.copy(alpha = 0.7f)
                onDrawBehind {
                    drawArc(c1, 0f, 110f, false, topLeft, arcSize, style = stroke)
                    drawArc(c2, 180f, 80f, false, topLeft, arcSize, style = stroke)
                }
            }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { rotationZ = innerOrbit.value }
            .drawWithCache {
                val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                val diameter = size.minDimension - 28.dp.toPx()
                val topLeft = Offset(
                    (size.width - diameter) / 2f,
                    (size.height - diameter) / 2f
                )
                val arcSize = Size(diameter, diameter)
                val c = Color.White.copy(alpha = 0.82f)
                onDrawBehind {
                    drawArc(c, 45f, 120f, false, topLeft, arcSize, style = stroke)
                }
            }
    )
}

@Composable
private fun IntroKineticDot(visible: Boolean) {
    val scale = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }
    Box(
        modifier = Modifier
            .padding(horizontal = 6.dp)
            .size(7.dp)
            .graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .background(TgfyGoldBright.copy(alpha = if (visible) 1f else 0.2f))
    )
}
