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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminMember
import com.example.data.AppUpdateConfig
import com.example.data.AppUpdateEntry
import com.example.data.LiveRoom
import com.example.data.LiveRoomStatus
import com.example.data.SocialPost
import com.example.data.UserProfile
import com.example.ui.components.MemberAvatarBadge
import com.example.ui.theme.CrimsonError
import androidx.compose.material.icons.filled.WorkspacePremium
import com.example.data.SovereignBadge
import com.example.ui.components.AwardBadgeDialog
import com.example.ui.components.BadgesFlowRow
import com.example.ui.components.SovereignBadgeChip
import com.example.ui.theme.TgfyGold
import com.example.ui.theme.TgfyGoldRich
import com.example.ui.theme.TgfyGoldSoft
import com.example.ui.theme.TgfyRed

enum class SovereignTab(val label: String) {
    ACCOUNTS("Accounts"),
    POSTS("Posts"),
    LIVE("Live"),
    BADGES("Badges"),
    UPDATE("Update")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SovereignAdminScreen(
    currentUserId: String,
    isBootstrappedAdmin: Boolean,
    profiles: List<UserProfile>,
    allPosts: List<SocialPost>,
    allLiveRooms: List<LiveRoom>,
    coCreators: List<AdminMember>,
    onBack: () -> Unit,
    onInspectProfile: (UserProfile) -> Unit,
    onOpenPost: (SocialPost) -> Unit,
    onDeletePost: (String) -> Unit,
    onToggleFeatured: (SocialPost) -> Unit,
    onDeleteAllPostsByAccount: (UserProfile) -> Unit,
    onSetAccountSuspended: (UserProfile, Boolean) -> Unit,
    onSetAccountOfficial: (UserProfile, Boolean) -> Unit,
    onForceEndLiveRoom: (String) -> Unit,
    onAddCoCreator: (String, String, () -> Unit) -> Unit,
    onRemoveCoCreator: (String) -> Unit,
    appUpdateConfig: AppUpdateConfig? = null,
    appUpdates: List<AppUpdateEntry> = emptyList(),
    initialTab: SovereignTab = SovereignTab.ACCOUNTS,
    onOpenUpdatesDashboard: () -> Unit = {},
    onPublishAppUpdate: (Long, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteAppUpdate: (String) -> Unit = {},
    allBadges: List<SovereignBadge> = emptyList(),
    badgesByUid: Map<String, List<SovereignBadge>> = emptyMap(),
    isSavingGrowth: Boolean = false,
    onAwardBadge: (UserProfile, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onRevokeBadge: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var searchQuery by remember { mutableStateOf("") }
    var accountToWipe by remember { mutableStateOf<UserProfile?>(null) }
    var accountToSuspend by remember { mutableStateOf<UserProfile?>(null) }
    var accountToAwardBadge by remember { mutableStateOf<UserProfile?>(null) }
    var postToDelete by remember { mutableStateOf<SocialPost?>(null) }
    var showTeamDialog by remember { mutableStateOf(false) }

    val postCountsByUid = remember(allPosts) {
        allPosts.groupingBy { it.authorId }.eachCount()
    }

    val trimmed = searchQuery.trim()
    val filteredProfiles = remember(profiles, trimmed) {
        profiles.filter { p ->
            trimmed.isEmpty() ||
                p.displayName.contains(trimmed, ignoreCase = true) ||
                p.handle.contains(trimmed, ignoreCase = true) ||
                p.uid.contains(trimmed, ignoreCase = true)
        }
    }
    val filteredPosts = remember(allPosts, trimmed) {
        allPosts.filter { post ->
            trimmed.isEmpty() ||
                post.authorName.contains(trimmed, ignoreCase = true) ||
                post.authorHandle.contains(trimmed, ignoreCase = true) ||
                post.devotionalNote.contains(trimmed, ignoreCase = true) ||
                post.verseText.contains(trimmed, ignoreCase = true) ||
                post.reference.contains(trimmed, ignoreCase = true) ||
                post.siteTitle.contains(trimmed, ignoreCase = true)
        }
    }
    val activeLiveRooms = remember(allLiveRooms) {
        allLiveRooms.filter { it.statusEnum() == LiveRoomStatus.LIVE }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text("Sovereign App Control")
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sovereign_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (isBootstrappedAdmin) {
                            IconButton(
                                onClick = { showTeamDialog = true },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GroupAdd,
                                    contentDescription = "Manage Co-Moderators",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${profiles.size} accounts • ${allPosts.size} posts • ${activeLiveRooms.size} live streams",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SovereignTab.entries.forEachIndexed { index, tab ->
                        val label = when (tab) {
                            SovereignTab.ACCOUNTS -> "Accounts"
                            SovereignTab.POSTS -> "Posts"
                            SovereignTab.LIVE -> "Live"
                            SovereignTab.BADGES -> "Badges"
                            SovereignTab.UPDATE -> "Update"
                        }
                        SegmentedButton(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            shape = SegmentedButtonDefaults.itemShape(index, SovereignTab.entries.size),
                            modifier = Modifier.testTag("sovereign_tab_${tab.name.lowercase()}")
                        ) {
                            Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter by @handle, name, or post text…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear filter")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sovereign_search_input")
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 760.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    SovereignTab.ACCOUNTS -> {
                        items(filteredProfiles, key = { it.uid }) { profile ->
                            val count = postCountsByUid[profile.uid] ?: 0
                            val isSelf = profile.uid == currentUserId
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (profile.suspended) MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        MemberAvatarBadge(
                                            name = profile.displayName,
                                            official = profile.officialCreator
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = profile.displayName.ifBlank { "Member" },
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (profile.officialCreator) {
                                                    Icon(
                                                        Icons.Filled.Verified,
                                                        contentDescription = "Verified",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "@${profile.handle} • $count ${if (count == 1) "post" else "posts"} • ${if (profile.isPrivateAccount()) "Private" else "Public"}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (profile.suspended) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.errorContainer,
                                                shape = RoundedCornerShape(50.dp)
                                            ) {
                                                Text(
                                                    text = "SUSPENDED",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }

                                    val acctBadges = badgesByUid[profile.uid].orEmpty()
                                    if (acctBadges.isNotEmpty()) {
                                        BadgesFlowRow(
                                            badges = acctBadges,
                                            canRevoke = true,
                                            onRevoke = onRevokeBadge
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onInspectProfile(profile) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                        ) {
                                            Text("View", maxLines = 1)
                                        }
                                        if (!isSelf) {
                                            FilledTonalButton(
                                                onClick = { onSetAccountOfficial(profile, !profile.officialCreator) },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                            ) {
                                                Text(
                                                    if (profile.officialCreator) "Unverify" else "Verify",
                                                    maxLines = 1
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { accountToSuspend = profile },
                                                shape = RoundedCornerShape(12.dp),
                                                colors = if (profile.suspended) {
                                                    ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                                                } else {
                                                    ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = if (profile.suspended) Icons.Filled.CheckCircle else Icons.Filled.Block,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (profile.suspended) "Restore" else "Suspend", maxLines = 1)
                                            }
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { accountToAwardBadge = profile },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, TgfyGold),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(46.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("award_badge_${profile.uid}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.WorkspacePremium,
                                            contentDescription = null,
                                            tint = TgfyGoldRich,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Award Growth Badge", color = TgfyRed, fontWeight = FontWeight.Bold)
                                    }

                                    if (count > 0 && !isSelf) {
                                        Button(
                                            onClick = { accountToWipe = profile },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(46.dp)
                                                .minimumInteractiveComponentSize()
                                                .testTag("wipe_posts_${profile.uid}")
                                        ) {
                                            Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Delete All $count Posts by @${profile.handle}")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SovereignTab.POSTS -> {
                        items(filteredPosts, key = { it.id }) { post ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${post.authorName} (@${post.authorHandle}) • ${post.postTypeEnum().label}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = post.devotionalNote.ifBlank {
                                                post.verseText.ifBlank {
                                                    post.siteTitle.ifBlank { post.reference.ifBlank { "Media / Link Post" } }
                                                }
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        TextButton(
                                            onClick = { onOpenPost(post) },
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Text("Inspect Post")
                                        }
                                    }
                                    IconButton(
                                        onClick = { onToggleFeatured(post) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (post.featured) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                            contentDescription = if (post.featured) "Unfeature" else "Feature",
                                            tint = if (post.featured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { postToDelete = post },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("sovereign_delete_post_${post.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete post",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SovereignTab.LIVE -> {
                        if (activeLiveRooms.isEmpty()) {
                            item(key = "no_live_rooms") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No active live broadcasts right now.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(24.dp)
                                    )
                                }
                            }
                        } else {
                            items(activeLiveRooms, key = { it.id }) { room ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.RadioButtonChecked,
                                            contentDescription = null,
                                            tint = CrimsonError
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = room.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "@${room.hostHandle} • ${room.viewerCount} viewers",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(
                                            onClick = { onForceEndLiveRoom(room.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Force End")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SovereignTab.BADGES -> {
                        item(key = "badges_header_info") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = TgfyGoldSoft,
                                border = BorderStroke(1.dp, TgfyGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Sovereign Badge Rewards (${allBadges.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Open the Accounts tab (or any Challenge Leaderboard) to award prestigious badges to outstanding members and hosts.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (allBadges.isEmpty()) {
                            item(key = "no_badges_awarded") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No badges awarded yet. Reward your first top contributor from Accounts or a Challenge Leaderboard!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(20.dp)
                                    )
                                }
                            }
                        } else {
                            items(allBadges, key = { it.id }) { badge ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, TgfyGold.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            SovereignBadgeChip(badge = badge)
                                            Text(
                                                text = "${badge.recipientName} (@${badge.recipientHandle})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (badge.reason.isNotBlank()) {
                                                Text(
                                                    text = badge.reason,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onRevokeBadge(badge.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Revoke badge",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SovereignTab.UPDATE -> {
                        item(key = "app_update_publisher") {
                            var versionCodeInput by remember(appUpdateConfig?.versionCode) {
                                mutableStateOf(((appUpdateConfig?.versionCode ?: 1L) + 1L).toString())
                            }
                            var versionNameInput by remember(appUpdateConfig?.versionName) {
                                mutableStateOf(appUpdateConfig?.versionName ?: "2.0")
                            }
                            var titleInput by remember(appUpdateConfig?.title) {
                                mutableStateOf(appUpdateConfig?.title ?: "TGFY 2.0 Update")
                            }
                            var notesInput by remember(appUpdateConfig?.releaseNotes) {
                                mutableStateOf(
                                    appUpdateConfig?.releaseNotes
                                        ?: "• Gold, white & red blended growth theme\n• App notifications support\n• Advanced animated intro\n• Offline rolling T.G.F.Y animation"
                                )
                            }
                            var downloadUrlInput by remember(appUpdateConfig?.downloadUrl) {
                                mutableStateOf(
                                    appUpdateConfig?.downloadUrl?.takeIf { it.isNotBlank() }
                                        ?: com.example.data.OFFICIAL_APK_DOWNLOAD_URL
                                )
                            }
                            var alsoPostToFeed by remember { mutableStateOf(true) }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Send Update to Updates Dashboard",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Publishes directly to every phone's Updates Dashboard, lights up the Update badge, and triggers an in-app notification.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = versionCodeInput,
                                            onValueChange = { versionCodeInput = it.filter(Char::isDigit).take(6) },
                                            label = { Text("Version Code") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("admin_update_version_code_input")
                                        )
                                        OutlinedTextField(
                                            value = versionNameInput,
                                            onValueChange = { versionNameInput = it.take(32) },
                                            label = { Text("Version Name") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("admin_update_version_name_input")
                                        )
                                    }
                                    OutlinedTextField(
                                        value = titleInput,
                                        onValueChange = { titleInput = it.take(100) },
                                        label = { Text("Update Headline") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_update_title_input")
                                    )
                                    OutlinedTextField(
                                        value = notesInput,
                                        onValueChange = { notesInput = it.take(1000) },
                                        label = { Text("What's New") },
                                        minLines = 3,
                                        maxLines = 6,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_update_notes_input")
                                    )
                                    OutlinedTextField(
                                        value = downloadUrlInput,
                                        onValueChange = { downloadUrlInput = it.take(500) },
                                        label = { Text("APK Download Link (permanent link pre-filled)") },
                                        placeholder = { Text(com.example.data.OFFICIAL_APK_DOWNLOAD_URL) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_update_url_input")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Also announce in Feed",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Posts a featured card so older app versions see the new link too.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Switch(
                                            checked = alsoPostToFeed,
                                            onCheckedChange = { alsoPostToFeed = it },
                                            modifier = Modifier.testTag("admin_update_announce_feed_switch")
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            val code = versionCodeInput.toLongOrNull()?.coerceAtLeast(1L) ?: 2L
                                            onPublishAppUpdate(
                                                code,
                                                versionNameInput,
                                                titleInput,
                                                notesInput,
                                                downloadUrlInput,
                                                alsoPostToFeed
                                            )
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("admin_publish_update_button")
                                    ) {
                                        Text("Publish to Updates Dashboard")
                                    }
                                    OutlinedButton(
                                        onClick = onOpenUpdatesDashboard,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("admin_open_updates_dashboard_button")
                                    ) {
                                        Text("Open Updates Dashboard (${appUpdates.size})")
                                    }
                                }
                            }
                        }

                        if (appUpdates.isNotEmpty()) {
                            item(key = "published_updates_header") {
                                Text(
                                    text = "Published Dashboard Updates (${appUpdates.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            items(appUpdates, key = { "admin_upd_${it.id}" }) { entry ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "v${entry.versionName} • ${entry.title}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Build ${entry.versionCode} • ${entry.publishedByName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteAppUpdate(entry.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete update entry",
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

    accountToWipe?.let { target ->
        val count = postCountsByUid[target.uid] ?: 0
        AlertDialog(
            onDismissRequest = { accountToWipe = null },
            title = { Text("Delete All Posts from @${target.handle}?") },
            text = {
                Text("This permanently deletes all $count posts created by ${target.displayName} across TGFY.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAllPostsByAccount(target)
                        accountToWipe = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete All ($count)")
                }
            },
            dismissButton = {
                TextButton(onClick = { accountToWipe = null }) { Text("Cancel") }
            }
        )
    }

    accountToSuspend?.let { target ->
        val nextSuspended = !target.suspended
        AlertDialog(
            onDismissRequest = { accountToSuspend = null },
            title = { Text(if (nextSuspended) "Suspend @${target.handle}?" else "Restore @${target.handle}?") },
            text = {
                Text(
                    if (nextSuspended) {
                        "${target.displayName} will be blocked from creating posts, commenting, or starting live streams."
                    } else {
                        "Restore full posting, commenting, and live streaming permissions for ${target.displayName}."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetAccountSuspended(target, nextSuspended)
                        accountToSuspend = null
                    },
                    colors = if (nextSuspended) {
                        ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    } else {
                        ButtonDefaults.buttonColors()
                    }
                ) {
                    Text(if (nextSuspended) "Suspend" else "Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { accountToSuspend = null }) { Text("Cancel") }
            }
        )
    }

    postToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { postToDelete = null },
            title = { Text("Delete Post?") },
            text = { Text("Permanently remove this post by @${target.authorHandle}?") },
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
                TextButton(onClick = { postToDelete = null }) { Text("Cancel") }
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

    accountToAwardBadge?.let { recipient ->
        AwardBadgeDialog(
            recipient = recipient,
            isSaving = isSavingGrowth,
            onDismiss = { accountToAwardBadge = null },
            onAward = { key, title, reason ->
                onAwardBadge(recipient, key, title, reason) { accountToAwardBadge = null }
            }
        )
    }
}
