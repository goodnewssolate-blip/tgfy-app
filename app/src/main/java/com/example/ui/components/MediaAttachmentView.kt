package com.example.ui.components

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.MediaKind
import com.example.data.PhotoCompressionHelper
import com.example.data.VideoClipHelper
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.ForestGreenDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun MediaAttachmentView(
    mediaSource: String,
    mediaKind: MediaKind,
    modifier: Modifier = Modifier,
    inlinePlayable: Boolean = true,
    onFallbackClick: () -> Unit = {}
) {
    if (mediaSource.isBlank()) return

    when (mediaKind) {
        MediaKind.IMAGE -> {
            val isDataUrl = mediaSource.startsWith("data:image", ignoreCase = true)
            val decodedBytes by produceState<ByteArray?>(initialValue = null, key1 = mediaSource) {
                value = if (isDataUrl) {
                    withContext(Dispatchers.Default) {
                        PhotoCompressionHelper.decodeDataUrlBytes(mediaSource)
                    }
                } else {
                    null
                }
            }
            var isError by remember(mediaSource) { mutableStateOf(false) }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = modifier.fillMaxWidth()
            ) {
                if (isError) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BrokenImage,
                            contentDescription = "Photo unavailable",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Photo preview unavailable",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (!isDataUrl || decodedBytes != null) {
                    AsyncImage(
                        model = if (isDataUrl) decodedBytes else mediaSource,
                        contentDescription = "Shared photo",
                        contentScale = ContentScale.Crop,
                        onError = { isError = true },
                        onSuccess = { isError = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 380.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
        }

        MediaKind.VIDEO -> {
            VideoMediaCard(
                videoSource = mediaSource,
                inlinePlayable = inlinePlayable,
                onFallbackClick = onFallbackClick,
                modifier = modifier
            )
        }

        MediaKind.NONE -> Unit
    }
}

@Composable
private fun VideoMediaCard(
    videoSource: String,
    inlinePlayable: Boolean,
    onFallbackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isPlayingInline by remember(videoSource) { mutableStateOf(false) }
    var isVideoPrepared by remember(videoSource) { mutableStateOf(false) }
    var playbackError by remember(videoSource) { mutableStateOf<String?>(null) }
    var thumbnail by remember(videoSource) { mutableStateOf<Bitmap?>(null) }
    var resolvedUri by remember(videoSource) {
        mutableStateOf(if (VideoClipHelper.isClipRef(videoSource)) null else videoSource)
    }

    LaunchedEffect(videoSource) {
        playbackError = null
        val targetUri = try {
            if (VideoClipHelper.isClipRef(videoSource)) {
                VideoClipHelper.resolvePlayableUri(context, videoSource)
            } else {
                videoSource
            }
        } catch (e: Exception) {
            playbackError = e.localizedMessage ?: "Unable to load short video."
            null
        }
        resolvedUri = targetUri
        if (targetUri != null && thumbnail == null) {
            val loaded = withContext(Dispatchers.IO) {
                val retriever = MediaMetadataRetriever()
                try {
                    if (targetUri.startsWith("content://") || targetUri.startsWith("file://")) {
                        retriever.setDataSource(context, Uri.parse(targetUri))
                    } else {
                        retriever.setDataSource(targetUri, emptyMap())
                    }
                    retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.frameAtTime
                } catch (_: Exception) {
                    null
                } finally {
                    runCatching { retriever.release() }
                }
            }
            thumbnail = loaded
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(listOf(ForestGreenDark, EmeraldGreen))
            )
    ) {
        if (isPlayingInline && inlinePlayable) {
            val playable = resolvedUri
            if (playable == null) {
                if (playbackError == null) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            } else {
                var isPaused by remember(playable) { mutableStateOf(false) }
                TextureVideoPlayer(
                    videoUri = playable,
                    isPlaying = !isPaused,
                    isMuted = false,
                    isLooping = false,
                    cropToFill = false,
                    onPrepared = {
                        isVideoPrepared = true
                        playbackError = null
                    },
                    onError = { msg ->
                        isVideoPrepared = true
                        playbackError = msg
                    },
                    onCompletion = {
                        isPlayingInline = false
                        isVideoPrepared = false
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { isPaused = !isPaused }
                )
            }

            if (!isVideoPrepared) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            playbackError?.let { errorMsg ->
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = errorMsg,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        } else {
            val bmp = thumbnail
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Video preview thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        if (inlinePlayable) {
                            isPlayingInline = true
                        } else {
                            onFallbackClick()
                        }
                    }
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Video",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.68f),
                        modifier = Modifier.size(60.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Play video",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    if (bmp == null) {
                        Text(
                            text = "Tap to play video",
                            color = Color.White.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}
