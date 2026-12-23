package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.FriendConnection
import com.example.data.FriendStatus
import com.example.data.PostVisibility
import com.example.data.SocialPost
import com.example.data.UserProfile
import com.example.ui.components.MemberAvatarBadge
import com.example.ui.components.SocialPostCard
import com.example.ui.components.normalizeSiteUrl
import androidx.compose.material.icons.filled.WorkspacePremium
import com.example.data.SovereignBadge
import com.example.ui.components.AwardBadgeDialog
import com.example.ui.components.BadgesFlowRow
import com.example.ui.theme.TgfyGold
import com.example.ui.theme.TgfyGoldRich
import com.example.ui.theme.TgfyRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileDialogScreen(
    currentUserId: String,
    isAdmin: Boolean = false,
    profile: UserProfile,
    connection: FriendConnection?,
    visiblePosts: List<SocialPost>,
    bookmarkIds: Set<String>,
    amenIds: Set<String>,
    onBack: () -> Unit,
    onMessageClick: (UserProfile) -> Unit,
    onSendRequest: () -> Unit,
    onAcceptRequest: (String) -> Unit,
    onRemoveConnection: (String, Boolean) -> Unit,
    onPostClick: (SocialPost) -> Unit,
    onToggleAmen: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onSharePost: (SocialPost) -> Unit,
    onDeletePost: (String) -> Unit = {},
    onDeleteAllPostsByAccount: (UserProfile) -> Unit = {},
    onSetAccountSuspended: (UserProfile, Boolean) -> Unit = { _, _ -> },
    onSetAccountOfficial: (UserProfile, Boolean) -> Unit = { _, _ -> },
    userBadges: List<SovereignBadge> = emptyList(),
    isSavingGrowth: Boolean = false,
    onAwardBadge: (UserProfile, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onRevokeBadge: (String) -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    BackHandler(onBack = onBack)
    val uriHandler = LocalUriHandler.current
    var showWipeConfirm by remember { mutableStateOf(false) }
    var showAwardBadgeDialog by remember { mutableStateOf(false) }
    val isFriend = connection?.statusEnum() == FriendStatus.ACCEPTED
    val canSeePrivateContent = isAdmin || !profile.isPrivateAccount() || isFriend || profile.uid == currentUserId

    val authorPosts = visiblePosts.filter {
        it.authorId == profile.uid && it.visibilityEnum() != PostVisibility.DRAFT
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("@${profile.handle}") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("user_profile_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "user_profile_card") {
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
                                name = profile.displayName,
                                official = profile.officialCreator,
                                sizeDp = 56
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.headlineMedium
                                    )
                                    if (profile.officialCreator) {
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = "Verified TGFY Creator",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "@${profile.handle}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (userBadges.isNotEmpty()) {
                            BadgesFlowRow(
                                badges = userBadges,
                                canRevoke = isAdmin,
                                onRevoke = onRevokeBadge
                            )
                        }

                        if (profile.bio.isNotBlank()) {
                            Text(
                                text = profile.bio,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }

                        if (profile.websiteUrl.isNotBlank()) {
                            FilledTonalButton(
                                onClick = {
                                    val url = normalizeSiteUrl(profile.websiteUrl)
                                    if (url.isNotBlank()) runCatching { uriHandler.openUri(url) }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(profile.websiteUrl)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            }
                        }

                        if (profile.uid != currentUserId) {
                            FilledTonalButton(
                                onClick = { onMessageClick(profile) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("user_profile_message_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Message ${profile.displayName}")
                            }

                            when {
                                connection == null || (connection.statusEnum() == FriendStatus.DECLINED && connection.fromUid == currentUserId) -> {
                                    Button(
                                        onClick = onSendRequest,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Add Friend")
                                    }
                                }
                                connection.statusEnum() == FriendStatus.PENDING && connection.fromUid == currentUserId -> {
                                    OutlinedButton(
                                        onClick = { onRemoveConnection(connection.id, false) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                    ) {
                                        Text("Friend Request Sent (Cancel)")
                                    }
                                }
                                connection.statusEnum() == FriendStatus.PENDING && connection.toUid == currentUserId -> {
                                    Button(
                                        onClick = { onAcceptRequest(connection.id) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                    ) {
                                        Text("Accept Friend Request")
                                    }
                                }
                                connection.statusEnum() == FriendStatus.ACCEPTED -> {
                                    OutlinedButton(
                                        onClick = { onRemoveConnection(connection.id, true) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                    ) {
                                        Text("Friends ✓ (Remove)")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isAdmin && profile.uid != currentUserId) {
                item(key = "sovereign_account_controls") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Sovereign Account Controls",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onSetAccountSuspended(profile, !profile.suspended) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = if (profile.suspended) {
                                        ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                                    } else {
                                        ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("user_profile_suspend_button")
                                ) {
                                    Icon(
                                        imageVector = if (profile.suspended) Icons.Filled.CheckCircle else Icons.Filled.Block,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (profile.suspended) "Restore" else "Suspend")
                                }
                                FilledTonalButton(
                                    onClick = { onSetAccountOfficial(profile, !profile.officialCreator) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("user_profile_verify_button")
                                ) {
                                    Text(if (profile.officialCreator) "Unverify" else "Verify Badge")
                                }
                            }
                            Button(
                                onClick = { showAwardBadgeDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TgfyRed,
                                    contentColor = androidx.compose.ui.graphics.Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("user_profile_award_badge_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WorkspacePremium,
                                    contentDescription = null,
                                    tint = TgfyGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Award Growth Badge")
                            }
                            if (authorPosts.isNotEmpty()) {
                                Button(
                                    onClick = { showWipeConfirm = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("user_profile_wipe_posts_button")
                                ) {
                                    Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Delete All ${authorPosts.size} Posts by @${profile.handle}")
                                }
                            }
                        }
                    }
                }
            }

            if (!canSeePrivateContent) {
                item(key = "private_lock_notice") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "This Account is Private",
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Become friends with ${profile.displayName} to see their growth cards, resources, and posts.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else if (authorPosts.isEmpty()) {
                item(key = "user_posts_empty") {
                    EmptyPassageState(
                        title = "No Posts Yet",
                        subtitle = "${profile.displayName} hasn't shared any posts yet."
                    )
                }
            } else {
                items(authorPosts, key = { it.id }) { post ->
                    SocialPostCard(
                        post = post,
                        isBookmarked = post.id in bookmarkIds,
                        isAmened = post.id in amenIds,
                        onAuthorClick = {},
                        onPostClick = { onPostClick(post) },
                        onToggleAmen = { onToggleAmen(post.id) },
                        onToggleBookmark = { onToggleBookmark(post.id) },
                        onShare = { onSharePost(post) },
                        canDelete = isAdmin || post.authorId == currentUserId,
                        onDelete = { onDeletePost(post.id) }
                    )
                }
            }
        }
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            title = { Text("Delete All Posts by @${profile.handle}?") },
            text = { Text("Permanently remove all ${authorPosts.size} posts from this account?") },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeConfirm = false
                        onDeleteAllPostsByAccount(profile)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showAwardBadgeDialog && isAdmin) {
        AwardBadgeDialog(
            recipient = profile,
            isSaving = isSavingGrowth,
            onDismiss = { showAwardBadgeDialog = false },
            onAward = { key, title, reason ->
                onAwardBadge(profile, key, title, reason) { showAwardBadgeDialog = false }
            }
        )
    }
}
