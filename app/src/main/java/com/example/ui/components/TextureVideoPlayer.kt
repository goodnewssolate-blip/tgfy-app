package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * TextureView-backed MediaPlayer composable.
 * Unlike VideoView (which extends SurfaceView), TextureView renders directly
 * into the Compose hardware-accelerated tree and avoids SurfaceSyncGroup 1000ms
 * transaction timeouts and SurfaceView punch-through artifacts inside pagers/lists.
 */
@Composable
fun TextureVideoPlayer(
    videoUri: String,
    isPlaying: Boolean,
    isMuted: Boolean,
    isLooping: Boolean,
    modifier: Modifier = Modifier,
    cropToFill: Boolean = false,
    onPrepared: () -> Unit = {},
    onError: (String) -> Unit = {},
    onCompletion: () -> Unit = {}
) {
    val currentOnPrepared by rememberUpdatedState(onPrepared)
    val currentOnError by rememberUpdatedState(onError)
    val currentOnCompletion by rememberUpdatedState(onCompletion)
    val currentIsPlaying by rememberUpdatedState(isPlaying)
    val currentIsMuted by rememberUpdatedState(isMuted)
    val currentIsLooping by rememberUpdatedState(isLooping)

    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var surfaceRef by remember { mutableStateOf<Surface?>(null) }
    var surfaceTextureRef by remember { mutableStateOf<SurfaceTexture?>(null) }
    var isPrepared by remember(videoUri) { mutableStateOf(false) }
    var videoWidth by remember(videoUri) { mutableIntStateOf(0) }
    var videoHeight by remember(videoUri) { mutableIntStateOf(0) }

    fun releasePlayer() {
        runCatching {
            mediaPlayerRef?.setSurface(null)
            mediaPlayerRef?.release()
        }
        mediaPlayerRef = null
        isPrepared = false
    }

    fun applyTransform(view: TextureView) {
        if (view.width <= 0 || view.height <= 0 || videoWidth <= 0 || videoHeight <= 0) return
        val vw = view.width.toFloat()
        val vh = view.height.toFloat()
        val vidW = videoWidth.toFloat()
        val vidH = videoHeight.toFloat()

        val scaleX = vidW / vw
        val scaleY = vidH / vh
        val targetScale = if (cropToFill) {
            maxOf(vw / vidW, vh / vidH)
        } else {
            minOf(vw / vidW, vh / vidH)
        }
        val finalScaleX = (vidW * targetScale) / vw
        val finalScaleY = (vidH * targetScale) / vh
        // Correct aspect matrix around view center
        val matrix = Matrix()
        matrix.setScale(finalScaleX, finalScaleY, vw / 2f, vh / 2f)
        // Avoid unused warning if needed
        if (scaleX > 0f && scaleY > 0f) {
            view.setTransform(matrix)
        }
    }

    fun startPlayerForSurface(view: TextureView, surfaceTexture: SurfaceTexture) {
        releasePlayer()
        runCatching { surfaceRef?.release() }
        val surface = Surface(surfaceTexture)
        surfaceRef = surface
        isPrepared = false

        val player = MediaPlayer()
        mediaPlayerRef = player
        try {
            player.setSurface(surface)
            player.isLooping = currentIsLooping
            val vol = if (currentIsMuted) 0f else 1f
            player.setVolume(vol, vol)

            player.setOnVideoSizeChangedListener { _, width, height ->
                videoWidth = width
                videoHeight = height
                applyTransform(view)
            }
            player.setOnPreparedListener { mp ->
                if (mediaPlayerRef !== mp) return@setOnPreparedListener
                isPrepared = true
                mp.isLooping = currentIsLooping
                val v = if (currentIsMuted) 0f else 1f
                mp.setVolume(v, v)
                videoWidth = mp.videoWidth
                videoHeight = mp.videoHeight
                applyTransform(view)
                currentOnPrepared()
                if (currentIsPlaying) {
                    runCatching { mp.start() }
                }
            }
            player.setOnCompletionListener {
                if (!currentIsLooping) {
                    currentOnCompletion()
                }
            }
            player.setOnErrorListener { _, _, _ ->
                isPrepared = true
                currentOnError("Unable to play this video clip.")
                true
            }
            player.setDataSource(view.context.applicationContext, Uri.parse(videoUri))
            player.prepareAsync()
        } catch (e: Exception) {
            releasePlayer()
            currentOnError(e.localizedMessage ?: "Unable to open this video clip.")
        }
    }

    LaunchedEffect(videoUri, surfaceTextureRef, textureViewRef) {
        val view = textureViewRef ?: return@LaunchedEffect
        val st = surfaceTextureRef ?: return@LaunchedEffect
        startPlayerForSurface(view, st)
    }

    LaunchedEffect(isMuted, mediaPlayerRef, isPrepared) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        val vol = if (isMuted) 0f else 1f
        runCatching { mp.setVolume(vol, vol) }
    }

    LaunchedEffect(isLooping, mediaPlayerRef, isPrepared) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        runCatching { mp.isLooping = isLooping }
    }

    LaunchedEffect(isPlaying, isPrepared, mediaPlayerRef) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        if (!isPrepared) return@LaunchedEffect
        runCatching {
            if (isPlaying && !mp.isPlaying) {
                mp.start()
            } else if (!isPlaying && mp.isPlaying) {
                mp.pause()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            releasePlayer()
            runCatching { surfaceRef?.release() }
            surfaceRef = null
            surfaceTextureRef = null
            textureViewRef = null
        }
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = false
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(
                        surface: SurfaceTexture,
                        width: Int,
                        height: Int
                    ) {
                        surfaceTextureRef = surface
                        applyTransform(this@apply)
                    }

                    override fun onSurfaceTextureSizeChanged(
                        surface: SurfaceTexture,
                        width: Int,
                        height: Int
                    ) {
                        applyTransform(this@apply)
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        releasePlayer()
                        runCatching { surfaceRef?.release() }
                        surfaceRef = null
                        surfaceTextureRef = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                }
                textureViewRef = this
            }
        },
        modifier = modifier
    )
}
