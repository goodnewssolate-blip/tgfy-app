package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FetchedSiteMetadata
import com.example.data.MediaKind
import com.example.data.PassageCategory
import com.example.data.PassageFontStyle
import com.example.data.PassageOrnament
import com.example.data.PassageTextAlign
import com.example.data.PassageTheme
import com.example.data.PhotoCompressionHelper
import com.example.data.PostDraftInput
import com.example.data.PostType
import com.example.data.PostVisibility
import com.example.data.SocialPost
import com.example.data.StudioQuickTemplates
import com.example.data.UserProfile
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.CardShareHelper
import com.example.ui.components.DesignedPassageCard
import com.example.ui.components.MediaAttachmentView
import com.example.ui.components.SiteAttachmentPreviewCard
import com.example.ui.components.visualSpec
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostComposerScreen(
    initialPost: SocialPost?,
    defaultPostType: PostType = PostType.SCRIPTURE_CARD,
    myProfile: UserProfile,
    isAdmin: Boolean,
    isSaving: Boolean,
    uploadProgress: Float?,
    isFetchingSite: Boolean,
    onFetchSiteMetadata: (String, (FetchedSiteMetadata) -> Unit) -> Unit,
    onBack: () -> Unit,
    onSave: (PostDraftInput) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var postType by rememberSaveable(initialPost?.id, defaultPostType) {
        mutableStateOf(initialPost?.postTypeEnum() ?: defaultPostType)
    }
    var visibility by rememberSaveable(initialPost?.id, myProfile.accountPrivacy) {
        mutableStateOf(
            when (initialPost?.visibilityEnum()) {
                PostVisibility.PUBLIC -> PostVisibility.PUBLIC
                PostVisibility.FRIENDS -> PostVisibility.FRIENDS
                else -> if (myProfile.isPrivateAccount()) PostVisibility.FRIENDS else PostVisibility.PUBLIC
            }
        )
    }
    var reference by rememberSaveable(initialPost?.id) { mutableStateOf(initialPost?.reference ?: "") }
    var translation by rememberSaveable(initialPost?.id) { mutableStateOf(initialPost?.translation?.ifBlank { "GROWTH" } ?: "GROWTH") }
    var verseText by rememberSaveable(initialPost?.id) { mutableStateOf(initialPost?.verseText ?: "") }
    var devotionalNote by rememberSaveable(initialPost?.id) { mutableStateOf(initialPost?.devotionalNote ?: "") }
    var category by remember(initialPost?.id) {
        mutableStateOf(initialPost?.categoryEnum() ?: PassageCategory.GRACE)
    }
    var theme by remember(initialPost?.id) {
        mutableStateOf(initialPost?.themeEnum() ?: PassageTheme.SAGE_CREAM)
    }
    var fontStyle by remember(initialPost?.id) {
        mutableStateOf(initialPost?.fontStyleEnum() ?: PassageFontStyle.SERIF)
    }
    var textAlign by remember(initialPost?.id) {
        mutableStateOf(initialPost?.textAlignEnum() ?: PassageTextAlign.CENTER)
    }
    var ornament by remember(initialPost?.id) {
        mutableStateOf(initialPost?.ornamentEnum() ?: PassageOrnament.CROSS_RAYS)
    }
    var showBrandMark by rememberSaveable(initialPost?.id) {
        mutableStateOf(initialPost?.showBrandMark ?: true)
    }
    var featured by rememberSaveable(initialPost?.id) {
        mutableStateOf(initialPost?.featured ?: false)
    }
    var mediaUrl by rememberSaveable(initialPost?.id) { mutableStateOf(initialPost?.mediaUrl ?: "") }
    var mediaType by rememberSaveable(initialPost?.id) { mutableStateOf(initialPost?.mediaType ?: "") }
    var localMediaUri by rememberSaveable(initialPost?.id) { mutableStateOf("") }
    var lastRequestedMediaKind by remember { mutableStateOf(MediaKind.NONE) }
    var isStagingMedia by remember { mutableStateOf(false) }
    var mediaPickError by remember { mutableStateOf<String?>(null) }

    var siteUrl by rememberSaveable(initialPost?.id) { mutableStateOf(initialPost?.siteUrl ?: "") }
    var siteTitle by rememberSaveable(initialPost?.id) { mutableStateOf(initialPost?.siteTitle ?: "") }
    var siteDescription by rememberSaveable(initialPost?.id) { mutableStateOf(initialPost?.siteDescription ?: "") }
    var siteImageUrl by rememberSaveable(initialPost?.id) { mutableStateOf(initialPost?.siteImageUrl ?: "") }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            mediaPickError = null
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val requestedKind = lastRequestedMediaKind
            isStagingMedia = true
            scope.launch {
                try {
                    val (stagedUri, resolvedKind) = PhotoCompressionHelper.stagePickedMedia(
                        context = context,
                        uriString = uri.toString(),
                        fallbackKind = requestedKind
                    )
                    localMediaUri = stagedUri
                    mediaUrl = ""
                    mediaType = resolvedKind.raw
                } catch (e: Exception) {
                    mediaPickError = e.localizedMessage ?: "Unable to open selected media from phone storage."
                } finally {
                    isStagingMedia = false
                }
            }
        }
    }

    val previewPost = SocialPost(
        id = initialPost?.id ?: "preview",
        authorId = myProfile.uid,
        authorName = myProfile.displayName,
        authorHandle = myProfile.handle,
        authorOfficial = myProfile.officialCreator,
        postType = postType.raw,
        visibility = visibility.raw,
        reference = reference,
        translation = translation,
        verseText = verseText,
        devotionalNote = devotionalNote,
        category = category.label,
        themeId = theme.id,
        fontStyle = fontStyle.raw,
        textAlign = textAlign.raw,
        ornament = ornament.raw,
        showBrandMark = showBrandMark,
        featured = featured,
        mediaUrl = localMediaUri.ifBlank { mediaUrl },
        mediaType = mediaType,
        siteUrl = siteUrl,
        siteTitle = siteTitle,
        siteDescription = siteDescription,
        siteImageUrl = siteImageUrl
    )

    val isSuspendedBlocked = myProfile.suspended && !isAdmin
    val canPublish = !isSuspendedBlocked && !isStagingMedia && when (postType) {
        PostType.SCRIPTURE_CARD -> reference.isNotBlank() && verseText.isNotBlank()
        PostType.MEDIA -> localMediaUri.isNotBlank() || mediaUrl.isNotBlank()
        PostType.SITE_SHARE -> siteUrl.isNotBlank() || siteImageUrl.isNotBlank()
        PostType.THOUGHT -> devotionalNote.isNotBlank() || verseText.isNotBlank()
    } && !isSaving

    fun buildInput(targetVis: PostVisibility) = PostDraftInput(
        existingId = initialPost?.id,
        postType = postType,
        visibility = targetVis,
        reference = reference,
        translation = translation,
        verseText = verseText,
        devotionalNote = devotionalNote,
        category = category,
        theme = theme,
        fontStyle = fontStyle,
        textAlign = textAlign,
        ornament = ornament,
        showBrandMark = showBrandMark,
        featured = if (isAdmin) featured else false,
        mediaUrl = mediaUrl,
        mediaType = mediaType,
        localMediaUri = localMediaUri,
        siteUrl = siteUrl,
        siteTitle = siteTitle,
        siteDescription = siteDescription,
        siteImageUrl = siteImageUrl
    )

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(if (initialPost == null) "Create Post" else "Edit Post") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("composer_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    if (isSaving && uploadProgress != null) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            Text(
                                text = if (mediaType == MediaKind.IMAGE.raw) {
                                    "Preparing & uploading photo… ${(uploadProgress * 100f).roundToInt()}%"
                                } else {
                                    "Uploading from phone… ${(uploadProgress * 100f).roundToInt()}%"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { uploadProgress },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSave(buildInput(PostVisibility.DRAFT)) },
                            enabled = canPublish,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("save_draft_button")
                        ) {
                            Text("Save Draft")
                        }
                        Button(
                            onClick = { onSave(buildInput(visibility)) },
                            enabled = canPublish,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(50.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("publish_post_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(if (visibility == PostVisibility.FRIENDS) "Share to Friends" else "Publish")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isSuspendedBlocked) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Your account is currently suspended from publishing posts. Contact TGFY administration.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    PostType.entries.forEachIndexed { index, type ->
                        SegmentedButton(
                            selected = postType == type,
                            onClick = { postType = type },
                            shape = SegmentedButtonDefaults.itemShape(index, PostType.entries.size),
                            modifier = Modifier.testTag("composer_type_${type.name.lowercase()}")
                        ) {
                            Text(
                                text = type.label,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                // Audience Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = visibility == PostVisibility.PUBLIC,
                        onClick = { visibility = PostVisibility.PUBLIC },
                        leadingIcon = { Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Public") },
                        modifier = Modifier.testTag("audience_public")
                    )
                    FilterChip(
                        selected = visibility == PostVisibility.FRIENDS,
                        onClick = { visibility = PostVisibility.FRIENDS },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Friends Only") },
                        modifier = Modifier.testTag("audience_friends")
                    )
                }

                when (postType) {
                    PostType.SCRIPTURE_CARD -> {
                        DesignedPassageCard(post = previewPost, compactPreview = true)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudioQuickTemplates.forEach { tpl ->
                                SuggestionChip(
                                    onClick = {
                                        reference = tpl.reference
                                        translation = tpl.translation
                                        verseText = tpl.verseText
                                        devotionalNote = tpl.devotionalNote
                                        category = tpl.category
                                        theme = tpl.theme
                                    },
                                    icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(tpl.reference) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = reference,
                            onValueChange = { reference = it.take(80) },
                            label = { Text("Card Title or Focus (e.g. Stay Consistent)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("composer_reference_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("GROWTH", "MINDSET", "HABIT", "FOCUS", "DAILY").forEach { ver ->
                                FilterChip(
                                    selected = translation.equals(ver, ignoreCase = true),
                                    onClick = { translation = ver },
                                    label = { Text(ver) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = verseText,
                            onValueChange = { verseText = it.take(1200) },
                            label = { Text("Growth Insight or Quote") },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("composer_verse_input")
                        )

                        Text("Card Theme", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PassageTheme.entries.forEach { themeOption ->
                                val spec = themeOption.visualSpec()
                                val selected = theme == themeOption
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { theme = themeOption }
                                        .padding(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Brush.linearGradient(spec.gradientColors))
                                            .border(
                                                BorderStroke(
                                                    if (selected) 3.dp else 1.dp,
                                                    if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                                                ),
                                                RoundedCornerShape(12.dp)
                                            )
                                    ) {
                                        if (spec.drawableRes != null) {
                                            AsyncDrawableImage(
                                                resId = spec.drawableRes,
                                                contentDescription = themeOption.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.matchParentSize()
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(themeOption.displayName, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PassageFontStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = fontStyle == style,
                                    onClick = { fontStyle = style },
                                    label = { Text(style.label) }
                                )
                            }
                            PassageTextAlign.entries.forEach { align ->
                                FilterChip(
                                    selected = textAlign == align,
                                    onClick = { textAlign = align },
                                    label = { Text(align.label) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PassageOrnament.entries.forEach { orn ->
                                FilterChip(
                                    selected = ornament == orn,
                                    onClick = { ornament = orn },
                                    label = { Text(orn.label) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Show TGFY Brand Mark", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = showBrandMark, onCheckedChange = { showBrandMark = it })
                        }
                    }

                    PostType.MEDIA -> {
                        Text(
                            text = "Photo or Short Video",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Pick a photo or short video clip (up to 3.5 MB) directly from phone storage, or paste an MP4 video link below to feature in Watch & Feed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = {
                                lastRequestedMediaKind = MediaKind.NONE
                                mediaPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("pick_media_button")
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Choose Photo or Video from Phone")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    lastRequestedMediaKind = MediaKind.IMAGE
                                    mediaPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("pick_image_only_button")
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Photos")
                            }
                            FilledTonalButton(
                                onClick = {
                                    lastRequestedMediaKind = MediaKind.VIDEO
                                    mediaPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("pick_video_only_button")
                            ) {
                                Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Short Videos")
                            }
                        }

                        OutlinedTextField(
                            value = if (localMediaUri.isNotBlank()) "" else if (mediaUrl.startsWith("data:") || mediaUrl.startsWith("clip://")) "" else mediaUrl,
                            onValueChange = { entered ->
                                localMediaUri = ""
                                mediaUrl = entered.take(2000)
                                val trimmed = entered.trim()
                                mediaType = if (trimmed.isNotBlank()) MediaKind.VIDEO.raw else ""
                            },
                            label = { Text("Or Paste Direct Video URL (MP4)") },
                            placeholder = { Text("https://example.com/short-clip.mp4") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("composer_video_url_input")
                        )

                        if (isStagingMedia) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 6.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Preparing selected media from phone…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        mediaPickError?.let { err ->
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = err,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        val activeMediaSource = localMediaUri.ifBlank { mediaUrl }
                        val activeKind = MediaKind.fromRaw(mediaType)
                        if (activeMediaSource.isNotBlank() && activeKind != MediaKind.NONE) {
                            MediaAttachmentView(
                                mediaSource = activeMediaSource,
                                mediaKind = activeKind,
                                inlinePlayable = true
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (localMediaUri.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            CardShareHelper.shareLocalMedia(
                                                context = context,
                                                uriString = localMediaUri,
                                                mediaType = mediaType,
                                                caption = devotionalNote
                                            )
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("share_local_media_button")
                                    ) {
                                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Send via Phone Apps")
                                    }
                                } else {
                                    Spacer(modifier = Modifier.width(1.dp))
                                }

                                TextButton(
                                    onClick = {
                                        localMediaUri = ""
                                        mediaUrl = ""
                                        mediaType = ""
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Remove", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = verseText,
                            onValueChange = { verseText = it.take(1200) },
                            label = { Text("Growth Quote or Takeaway (Optional)") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = reference,
                            onValueChange = { reference = it.take(80) },
                            label = { Text("Title or Source (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    PostType.SITE_SHARE -> {
                        Text(
                            text = "Upload from Your Site",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Paste a link or image URL from your website to import its title, summary, and cover image.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (myProfile.websiteUrl.isNotBlank() && siteUrl.isBlank()) {
                            SuggestionChip(
                                onClick = {
                                    siteUrl = myProfile.websiteUrl
                                    onFetchSiteMetadata(myProfile.websiteUrl) { meta ->
                                        siteUrl = meta.normalizedUrl
                                        if (meta.title.isNotBlank()) siteTitle = meta.title
                                        if (meta.description.isNotBlank()) siteDescription = meta.description
                                        if (meta.imageUrl.isNotBlank()) siteImageUrl = meta.imageUrl
                                    }
                                },
                                icon = { Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Import from ${myProfile.websiteUrl}") }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = siteUrl,
                                onValueChange = { siteUrl = it.take(500) },
                                label = { Text("Site or Image URL") },
                                placeholder = { Text("https://yoursite.com/article") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("composer_site_url_input")
                            )
                            Button(
                                onClick = {
                                    onFetchSiteMetadata(siteUrl) { meta ->
                                        siteUrl = meta.normalizedUrl
                                        if (meta.title.isNotBlank()) siteTitle = meta.title
                                        if (meta.description.isNotBlank()) siteDescription = meta.description
                                        if (meta.imageUrl.isNotBlank()) siteImageUrl = meta.imageUrl
                                    }
                                },
                                enabled = siteUrl.isNotBlank() && !isFetchingSite,
                                modifier = Modifier
                                    .height(54.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("import_site_button")
                            ) {
                                if (isFetchingSite) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text("Import")
                                }
                            }
                        }

                        if (siteUrl.isNotBlank() || siteImageUrl.isNotBlank() || siteTitle.isNotBlank()) {
                            SiteAttachmentPreviewCard(
                                siteUrl = siteUrl,
                                siteTitle = siteTitle,
                                siteDescription = siteDescription,
                                siteImageUrl = siteImageUrl,
                                onOpenSite = {}
                            )
                        }

                        OutlinedTextField(
                            value = siteTitle,
                            onValueChange = { siteTitle = it.take(160) },
                            label = { Text("Title from Site") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("composer_site_title_input")
                        )
                        OutlinedTextField(
                            value = siteDescription,
                            onValueChange = { siteDescription = it.take(400) },
                            label = { Text("Summary / Excerpt") },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = siteImageUrl,
                            onValueChange = { siteImageUrl = it.take(500) },
                            label = { Text("Image URL (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    PostType.THOUGHT -> {
                        OutlinedTextField(
                            value = verseText,
                            onValueChange = { verseText = it.take(1200) },
                            label = { Text("Growth Quote or Takeaway (Optional)") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = reference,
                            onValueChange = { reference = it.take(80) },
                            label = { Text("Title or Source (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                OutlinedTextField(
                    value = devotionalNote,
                    onValueChange = { devotionalNote = it.take(1200) },
                    label = {
                        Text(
                            if (postType == PostType.THOUGHT) "What are you working on today?"
                            else "Caption or Daily Takeaway"
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("composer_note_input")
                )

                Text("Topic Category", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PassageCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayLabel) }
                        )
                    }
                }

                if (isAdmin) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Feature in Community Feed", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Pin this post near the top for all TGFY members",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = featured, onCheckedChange = { featured = it })
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
