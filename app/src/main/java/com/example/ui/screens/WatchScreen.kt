package com.example.ui.screens
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.LiveRoom
import com.example.data.PhotoCompressionHelper
import com.example.data.SocialPost
import com.example.data.VideoClipHelper
import com.example.ui.components.MemberAvatarBadge
import com.example.ui.components.TextureVideoPlayer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.JadeLight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class WatchSection(val label: String) {
    SHORT_VIDEOS("Short Videos"),
    LIVE_NOW("Live Now")
}

@Composable
fun WatchScreen(
    shortVideoPosts: List<SocialPost>,
    liveRooms: List<LiveRoom>,
    currentUserId: String,
    isAdmin: Boolean,
    isSuspended: Boolean,
    bookmarkIds: Set<String>,
    amenIds: Set<String>,
    onGoLive: () -> Unit,
    onUploadShortVideo: () -> Unit,
    onJoinLiveRoom: (LiveRoom) -> Unit,
    onForceEndLiveRoom: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    onPostClick: (SocialPost) -> Unit,
    onToggleAmen: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onSharePost: (SocialPost) -> Unit,
    onDeletePost: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var section by remember { mutableStateOf(WatchSection.SHORT_VIDEOS) }
    var isMuted by remember { mutableStateOf(false) }
    var postToDelete by remember { mutableStateOf<SocialPost?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        // Top Watch Header Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                        WatchSection.entries.forEachIndexed { index, item ->
                            val label = if (item == WatchSection.LIVE_NOW && liveRooms.isNotEmpty()) {
                                "${item.label} (${liveRooms.size})"
                            } else {
                                item.label
                            }
                            SegmentedButton(
                                selected = section == item,
                                onClick = { section = item },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = WatchSection.entries.size
                                ),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = MaterialTheme.colorScheme.primary,
                                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                                    inactiveContainerColor = MaterialTheme.colorScheme.surface,
                                    inactiveContentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("watch_section_${item.name.lowercase()}")
                            ) {
                                Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Button(
                        onClick = onGoLive,
                        enabled = !(isSuspended && !isAdmin),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("watch_go_live_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RadioButtonChecked,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Go Live", maxLines = 1)
                    }
                }
            }
        }

        when (section) {
            WatchSection.SHORT_VIDEOS -> {
                if (shortVideoPosts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.widthIn(max = 420.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(72.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.VideoLibrary,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Watch Short Videos",
                                style = MaterialTheme.typography.headlineSmall,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Short focus tips, routines, and growth videos posted by TGFY members appear here for vertical swiping.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onUploadShortVideo,
                                enabled = !(isSuspended && !isAdmin),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("empty_upload_short_video_button")
                            ) {
                                Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Upload a Short Video")
                            }
                        }
                    }
                } else {
                    val pagerState = rememberPagerState(pageCount = { shortVideoPosts.size })

                    Box(modifier = Modifier.fillMaxSize()) {
                        VerticalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            val post = shortVideoPosts[page]
                            val isActivePage = pagerState.settledPage == page
                            ShortVideoReelPage(
                                post = post,
                                isActivePage = isActivePage,
                                isMuted = isMuted,
                                isAmened = post.id in amenIds,
                                isBookmarked = post.id in bookmarkIds,
                                canDelete = post.authorId == currentUserId || isAdmin,
                                onToggleMute = { isMuted = !isMuted },
                                onAuthorClick = { onAuthorClick(post.authorId) },
                                onOpenDetail = { onPostClick(post) },
                                onToggleAmen = { onToggleAmen(post.id) },
                                onToggleBookmark = { onToggleBookmark(post.id) },
                                onShare = { onSharePost(post) },
                                onDelete = { postToDelete = post }
                            )
                        }

                        // Floating Upload Short Video button at top-end
                        FilledTonalButton(
                            onClick = onUploadShortVideo,
                            enabled = !(isSuspended && !isAdmin),
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("watch_upload_short_video_button")
                        ) {
                            Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Post Clip")
                        }
                    }
                }
            }

            WatchSection.LIVE_NOW -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                            .align(Alignment.TopCenter),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (liveRooms.isEmpty()) {
                            item(key = "live_empty") {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.RadioButtonChecked,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                        Text(
                                            text = "No Live Broadcasts Right Now",
                                            style = MaterialTheme.typography.titleLarge,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "Start a live focus, coaching, or Q&A session for your friends and community.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Button(
                                            onClick = onGoLive,
                                            enabled = !(isSuspended && !isAdmin),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.RadioButtonChecked, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Start Live Broadcast")
                                        }
                                    }
                                }
                            }
                        } else {
                            items(liveRooms, key = { it.id }) { room ->
                                LiveRoomPreviewCard(
                                    room = room,
                                    canForceEnd = isAdmin || room.hostId == currentUserId,
                                    onJoin = { onJoinLiveRoom(room) },
                                    onHostClick = { onAuthorClick(room.hostId) },
                                    onForceEnd = { onForceEndLiveRoom(room.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    postToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { postToDelete = null },
            title = { Text("Delete Short Video?") },
            text = { Text("Remove this video by @${target.authorHandle} from TGFY?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePost(target.id)
                        postToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { postToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ShortVideoReelPage(
    post: SocialPost,
    isActivePage: Boolean,
    isMuted: Boolean,
    isAmened: Boolean,
    isBookmarked: Boolean,
    canDelete: Boolean,
    onToggleMute: () -> Unit,
    onAuthorClick: () -> Unit,
    onOpenDetail: () -> Unit,
    onToggleAmen: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var resolvedUri by remember(post.mediaUrl) {
        mutableStateOf(if (VideoClipHelper.isClipRef(post.mediaUrl)) null else post.mediaUrl)
    }
    var loadError by remember(post.mediaUrl) { mutableStateOf<String?>(null) }
    var isPaused by remember(post.id) { mutableStateOf(false) }
    var isPrepared by remember(post.id, isActivePage) { mutableStateOf(false) }

    LaunchedEffect(post.mediaUrl) {
        loadError = null
        try {
            resolvedUri = if (VideoClipHelper.isClipRef(post.mediaUrl)) {
                VideoClipHelper.resolvePlayableUri(context, post.mediaUrl)
            } else {
                post.mediaUrl
            }
        } catch (e: Exception) {
            loadError = e.localizedMessage ?: "Unable to load video clip."
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { isPaused = !isPaused }
    ) {
        val playable = resolvedUri
        if (playable != null && isActivePage) {
            TextureVideoPlayer(
                videoUri = playable,
                isPlaying = !isPaused,
                isMuted = isMuted,
                isLooping = true,
                cropToFill = true,
                onPrepared = {
                    isPrepared = true
                    loadError = null
                },
                onError = { msg ->
                    isPrepared = true
                    loadError = msg
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (loadError != null) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Text(
                    text = loadError ?: "Video unavailable",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else if (!isPrepared || playable == null) {
            CircularProgressIndicator(
                color = JadeLight,
                modifier = Modifier.align(Alignment.Center)
            )
        } else if (isPaused) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.6f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(70.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Resume video",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
        }

        // Bottom gradient scrim for readable text
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                    )
                )
        )

        // Mute button top-start
        IconButton(
            onClick = onToggleMute,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
        ) {
            Icon(
                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = if (isMuted) "Unmute" else "Mute",
                tint = Color.White
            )
        }

        // Right engagement rail
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ReelActionIcon(
                icon = if (isAmened) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                label = if (post.amenCount > 0) post.amenCount.toString() else "Inspire",
                tint = if (isAmened) JadeLight else Color.White,
                onClick = onToggleAmen
            )
            ReelActionIcon(
                icon = Icons.Outlined.ChatBubbleOutline,
                label = post.commentCount.toString(),
                tint = Color.White,
                onClick = onOpenDetail
            )
            ReelActionIcon(
                icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                label = if (isBookmarked) "Saved" else "Save",
                tint = if (isBookmarked) JadeLight else Color.White,
                onClick = onToggleBookmark
            )
            ReelActionIcon(
                icon = Icons.Outlined.Share,
                label = "Share",
                tint = Color.White,
                onClick = onShare
            )
            if (canDelete) {
                ReelActionIcon(
                    icon = Icons.Filled.DeleteOutline,
                    label = "Delete",
                    tint = Color(0xFFFF8A80),
                    onClick = onDelete
                )
            }
        }

        // Bottom creator & caption metadata
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 84.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.clickable(onClick = onAuthorClick)
            ) {
                MemberAvatarBadge(
                    name = post.authorName,
                    official = post.authorOfficial,
                    sizeDp = 38
                )
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = post.authorName.ifBlank { "TGFY Member" },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        if (post.authorOfficial) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Verified Creator",
                                tint = JadeLight,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = "@${post.authorHandle} • ${com.example.data.PassageCategory.fromRaw(post.category).displayLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }

            if (post.devotionalNote.isNotBlank()) {
                Text(
                    text = post.devotionalNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (post.verseText.isNotBlank()) {
                Text(
                    text = "\"${post.verseText}\" — ${post.reference}",
                    style = MaterialTheme.typography.labelMedium,
                    color = JadeLight,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ReelActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.45f),
            modifier = Modifier.size(46.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun LiveRoomPreviewCard(
    room: LiveRoom,
    canForceEnd: Boolean,
    onJoin: () -> Unit,
    onHostClick: () -> Unit,
    onForceEnd: () -> Unit
) {
    val frameBytes by produceState<ByteArray?>(initialValue = null, key1 = room.liveFrameUrl) {
        value = if (room.liveFrameUrl.isNotBlank()) {
            withContext(Dispatchers.Default) {
                PhotoCompressionHelper.decodeDataUrlBytes(room.liveFrameUrl)
            }
        } else {
            null
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onJoin)
            .testTag("live_room_card_${room.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Brush.linearGradient(listOf(ForestGreenDark, EmeraldGreen)))
            ) {
                if (frameBytes != null) {
                    AsyncImage(
                        model = frameBytes,
                        contentDescription = "Live stream preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RadioButtonChecked,
                            contentDescription = null,
                            tint = JadeLight,
                            modifier = Modifier.size(42.dp)
                        )
                        Text(
                            text = "LIVE AUDIO & FELLOWSHIP",
                            style = MaterialTheme.typography.labelMedium,
                            color = JadeLight,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // LIVE + Viewer badges
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = CrimsonError,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = "LIVE",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${room.viewerCount}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.clickable(onClick = onHostClick)
                ) {
                    MemberAvatarBadge(name = room.hostName, official = room.hostOfficial)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = room.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${room.hostName} (@${room.hostHandle}) • ${com.example.data.PassageCategory.fromRaw(room.category).displayLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (room.hostOfficial) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verified Creator",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                if (room.pinnedVerse.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Pinned: ${room.pinnedVerse}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onJoin,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("Watch Live")
                    }
                    if (canForceEnd) {
                        OutlinedButton(
                            onClick = onForceEnd,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.StopCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("End Live")
                        }
                    }
                }
            }
        }
    }
}
