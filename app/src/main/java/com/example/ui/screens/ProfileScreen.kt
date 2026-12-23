package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccountPrivacy
import com.example.data.AdminMember
import com.example.data.AppUpdateConfig
import com.example.data.PostVisibility
import com.example.data.SocialPost
import com.example.data.TgfyNotificationHelper
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.MemberAvatarBadge
import com.example.ui.components.SocialPostCard
import com.example.ui.components.normalizeSiteUrl
import androidx.compose.material.icons.filled.EmojiEvents
import com.example.data.GrowthRankSummary
import com.example.data.SovereignBadge
import com.example.ui.components.BadgesFlowRow
import com.example.ui.components.GrowthRankPill

enum class MyPostsFilter(val label: String) {
    ALL("All"),
    LIVE("Live"),
    DRAFTS("Drafts")
}

@Composable
fun ProfileScreen(
    myProfile: UserProfile,
    friendCount: Int,
    myPostsState: UiState<List<SocialPost>>,
    bookmarkIds: Set<String>,
    amenIds: Set<String>,
    isAdmin: Boolean,
    isBootstrappedAdmin: Boolean,
    coCreators: List<AdminMember>,
    isSaving: Boolean,
    onCreatePost: () -> Unit,
    onEditPost: (SocialPost) -> Unit,
    onOpenPost: (SocialPost) -> Unit,
    onToggleVisibility: (SocialPost) -> Unit,
    onToggleFeatured: (SocialPost) -> Unit,
    onDeletePost: (String) -> Unit,
    onToggleAmen: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onSharePost: (SocialPost) -> Unit,
    onSetPrivateAccount: (Boolean) -> Unit,
    onUpdateProfile: (
        displayName: String,
        handle: String,
        bio: String,
        websiteUrl: String,
        privacy: AccountPrivacy,
        onSuccess: () -> Unit
    ) -> Unit,
    onAddCoCreator: (String, String, () -> Unit) -> Unit,
    onRemoveCoCreator: (String) -> Unit,
    onOpenSavedPosts: () -> Unit = {},
    onOpenSovereignControl: () -> Unit = {},
    appUpdateConfig: AppUpdateConfig? = null,
    currentVersionCode: Int = 1,
    onOpenAppUpdate: () -> Unit = {},
    rankSummary: GrowthRankSummary? = null,
    myBadges: List<SovereignBadge> = emptyList(),
    onOpenGrowthHub: (GrowthHubTab) -> Unit = {},
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val uriHandler = LocalUriHandler.current
    var filter by remember { mutableStateOf(MyPostsFilter.ALL) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showTeamDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var postToDelete by remember { mutableStateOf<SocialPost?>(null) }
    var notificationsEnabled by remember {
        mutableStateOf(TgfyNotificationHelper.isEnabled(context))
    }
    val notificationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        TgfyNotificationHelper.setEnabled(context, granted)
        notificationsEnabled = granted && TgfyNotificationHelper.isEnabled(context)
        if (granted) {
            TgfyNotificationHelper.postNotification(
                context = context,
                notificationId = 1001,
                title = "TGFY Notifications Enabled",
                body = "You'll now receive alerts for messages, friend requests, and app updates."
            )
        }
    }
    val hasNewUpdate = appUpdateConfig != null && appUpdateConfig.versionCode > currentVersionCode

    val postsList = (myPostsState as? UiState.Success)?.data ?: emptyList()
    val filteredPosts = remember(postsList, filter) {
        when (filter) {
            MyPostsFilter.ALL -> postsList
            MyPostsFilter.LIVE -> postsList.filter { it.visibilityEnum() != PostVisibility.DRAFT }
            MyPostsFilter.DRAFTS -> postsList.filter { it.visibilityEnum() == PostVisibility.DRAFT }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "profile_header_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            MemberAvatarBadge(
                                name = myProfile.displayName,
                                official = myProfile.officialCreator || isAdmin,
                                sizeDp = 56
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = myProfile.displayName.ifBlank { "TGFY Member" },
                                        style = MaterialTheme.typography.headlineSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (myProfile.officialCreator || isAdmin) {
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = "Verified TGFY Creator",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "@${myProfile.handle} • $friendCount ${if (friendCount == 1) "friend" else "friends"} • ${postsList.size} ${if (postsList.size == 1) "post" else "posts"}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { showEditProfileDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit profile")
                            }
                        }

                        if (rankSummary != null || myBadges.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                rankSummary?.let { summary ->
                                    GrowthRankPill(rank = summary.rank, points = summary.points)
                                }
                                if (myBadges.isNotEmpty()) {
                                    BadgesFlowRow(badges = myBadges)
                                }
                            }
                        }

                        if (myProfile.bio.isNotBlank()) {
                            Text(
                                text = myProfile.bio,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        if (myProfile.websiteUrl.isNotBlank()) {
                            FilledTonalButton(
                                onClick = {
                                    val url = normalizeSiteUrl(myProfile.websiteUrl)
                                    if (url.isNotBlank()) runCatching { uriHandler.openUri(url) }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = myProfile.websiteUrl,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (myProfile.isPrivateAccount()) Icons.Filled.Lock else Icons.Filled.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Private Account",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (myProfile.isPrivateAccount()) {
                                            "Only accepted friends can view your posts"
                                        } else {
                                            "Anyone in the TGFY community can view your posts"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = myProfile.isPrivateAccount(),
                                    onCheckedChange = onSetPrivateAccount,
                                    enabled = !isSaving,
                                    modifier = Modifier.testTag("private_account_switch")
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (notificationsEnabled) {
                                        Icons.Filled.NotificationsActive
                                    } else {
                                        Icons.Filled.NotificationsOff
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "App Notifications",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (notificationsEnabled) {
                                            "Alerts enabled for updates, messages, and requests"
                                        } else {
                                            "Allow notifications from TGFY"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = notificationsEnabled,
                                    onCheckedChange = { enable ->
                                        if (enable) {
                                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                                                !TgfyNotificationHelper.hasSystemPermission(context)
                                            ) {
                                                notificationPermissionLauncher.launch(
                                                    android.Manifest.permission.POST_NOTIFICATIONS
                                                )
                                            } else {
                                                TgfyNotificationHelper.setEnabled(context, true)
                                                notificationsEnabled = true
                                                TgfyNotificationHelper.postNotification(
                                                    context = context,
                                                    notificationId = 1001,
                                                    title = "TGFY Notifications Enabled",
                                                    body = "You'll now receive alerts for messages, friend requests, and app updates."
                                                )
                                            }
                                        } else {
                                            TgfyNotificationHelper.setEnabled(context, false)
                                            notificationsEnabled = false
                                        }
                                    },
                                    modifier = Modifier.testTag("notifications_switch")
                                )
                            }
                        }

                        if (myProfile.suspended && !isAdmin) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Account Suspended: Posting, commenting, and going live are disabled.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onCreatePost,
                                enabled = !(myProfile.suspended && !isAdmin),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_create_post_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("New Post")
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_sign_out_button")
                            ) {
                                Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.sign_out))
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenSavedPosts,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("profile_saved_posts_button")
                        ) {
                            Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Saved Posts (${bookmarkIds.size})")
                        }

                        FilledTonalButton(
                            onClick = { onOpenGrowthHub(GrowthHubTab.HABITS) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("profile_growth_hub_button")
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Growth Hub, Challenges & Reminders")
                        }

                        FilledTonalButton(
                            onClick = { showQrDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("share_app_qr_button")
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Share TGFY QR Code & Invite Link")
                        }

                        if (hasNewUpdate) {
                            Button(
                                onClick = onOpenAppUpdate,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_app_update_button")
                            ) {
                                Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Update Available (v${appUpdateConfig?.versionName})")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onOpenAppUpdate,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_app_update_button")
                            ) {
                                Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Updates Dashboard")
                            }
                        }

                        if (isAdmin) {
                            Button(
                                onClick = onOpenSovereignControl,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_sovereign_control_button")
                            ) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sovereign App Control")
                            }
                        }

                        if (isBootstrappedAdmin) {
                            OutlinedButton(
                                onClick = { showTeamDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("manage_creators_button")
                            ) {
                                Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Manage TGFY Co-Creators (${coCreators.size})")
                            }
                        }
                    }
                }
            }

            item(key = "my_posts_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Your Posts",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MyPostsFilter.entries.forEach { option ->
                            FilterChip(
                                selected = filter == option,
                                onClick = { filter = option },
                                label = { Text(option.label) },
                                modifier = Modifier.testTag("profile_filter_${option.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            when (myPostsState) {
                is UiState.Loading -> {
                    item(key = "my_posts_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item(key = "my_posts_error") {
                        Text(
                            text = myPostsState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                is UiState.Success -> {
                    if (filteredPosts.isEmpty()) {
                        item(key = "my_posts_empty") {
                            EmptyPassageState(
                                title = stringResource(R.string.empty_profile_posts_title),
                                subtitle = stringResource(R.string.empty_profile_posts_subtitle)
                            )
                        }
                    } else {
                        items(filteredPosts, key = { it.id }) { post ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SocialPostCard(
                                    post = post,
                                    isBookmarked = post.id in bookmarkIds,
                                    isAmened = post.id in amenIds,
                                    onAuthorClick = {},
                                    onPostClick = { onOpenPost(post) },
                                    onToggleAmen = { onToggleAmen(post.id) },
                                    onToggleBookmark = { onToggleBookmark(post.id) },
                                    onShare = { onSharePost(post) }
                                )

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = when (post.visibilityEnum()) {
                                                PostVisibility.DRAFT -> "Draft"
                                                PostVisibility.FRIENDS -> "Friends Only"
                                                PostVisibility.PUBLIC -> "Public"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (post.visibilityEnum() == PostVisibility.DRAFT) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TextButton(
                                                onClick = { onToggleVisibility(post) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Text(
                                                    if (post.visibilityEnum() == PostVisibility.DRAFT) "Publish" else "Move to Draft"
                                                )
                                            }
                                            if (isAdmin) {
                                                IconButton(
                                                    onClick = { onToggleFeatured(post) },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = if (post.featured) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                                        contentDescription = if (post.featured) "Unfeature post" else "Feature post",
                                                        tint = if (post.featured) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { onEditPost(post) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit post")
                                            }
                                            IconButton(
                                                onClick = { postToDelete = post },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    Icons.Filled.DeleteOutline,
                                                    contentDescription = "Delete post",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            initialProfile = myProfile,
            isSaving = isSaving,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, handle, bio, site, privacy ->
                onUpdateProfile(name, handle, bio, site, privacy) {
                    showEditProfileDialog = false
                }
            }
        )
    }

    if (showTeamDialog && isBootstrappedAdmin) {
        ManageCoCreatorsDialog(
            coCreators = coCreators,
            onDismiss = { showTeamDialog = false },
            onAdd = onAddCoCreator,
            onRemove = onRemoveCoCreator
        )
    }

    if (showQrDialog) {
        ShareAppQrDialog(
            myProfile = myProfile,
            onDismiss = { showQrDialog = false }
        )
    }

    postToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { postToDelete = null },
            title = { Text("Delete Post?") },
            text = { Text("This permanently removes the post from the TGFY feed.") },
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
