package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChallengeParticipant
import com.example.data.GrowthChallenge
import com.example.data.GrowthHabit
import com.example.data.GrowthRank
import com.example.data.GrowthRankSummary
import com.example.data.JoinedChallengeMarker
import com.example.data.PassageCategory
import com.example.data.SovereignBadge
import com.example.data.UserProfile
import com.example.ui.components.AwardBadgeDialog
import com.example.ui.components.BadgesFlowRow
import com.example.ui.components.DailyReminderCard
import com.example.ui.components.GrowthRankPill
import com.example.ui.theme.TgfyAmberBlend
import com.example.ui.theme.TgfyGold
import com.example.ui.theme.TgfyGoldBright
import com.example.ui.theme.TgfyGoldRich
import com.example.ui.theme.TgfyGoldSoft
import com.example.ui.theme.TgfyRed
import com.example.ui.theme.TgfyRedDeep
import kotlinx.coroutines.launch

enum class GrowthHubTab(val label: String) {
    HABITS("Habits"),
    CHALLENGES("Challenges"),
    RANKS("Ranks & Alerts")
}

private enum class ChallengeFilter(val label: String) {
    ALL("All"),
    JOINED("Joined"),
    HOSTING("Hosting")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrowthHubScreen(
    myProfile: UserProfile,
    isAdmin: Boolean,
    habits: List<GrowthHabit>,
    challenges: List<GrowthChallenge>,
    joinedMarkers: Map<String, JoinedChallengeMarker>,
    badgesByUid: Map<String, List<SovereignBadge>>,
    rankSummary: GrowthRankSummary,
    selectedChallengeParticipants: List<ChallengeParticipant>,
    isSaving: Boolean,
    initialTab: GrowthHubTab = GrowthHubTab.HABITS,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSelectChallengeDetails: (String?) -> Unit,
    onCreateHabit: (String, PassageCategory, Long, () -> Unit) -> Unit,
    onCheckInHabit: (GrowthHabit) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onHostChallenge: (String, String, PassageCategory, Long, () -> Unit) -> Unit,
    onJoinChallenge: (String) -> Unit,
    onCheckInChallenge: (String) -> Unit,
    onEndChallenge: (String) -> Unit,
    onDeleteChallenge: (String) -> Unit,
    onAwardBadge: (UserProfile, String, String, String, () -> Unit) -> Unit
) {
    BackHandler(onBack = onBack)

    val scope = rememberCoroutineScope()
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var challengeFilter by remember { mutableStateOf(ChallengeFilter.ALL) }
    var showCreateHabit by remember { mutableStateOf(false) }
    var showHostChallenge by remember { mutableStateOf(false) }
    var detailChallenge by remember { mutableStateOf<GrowthChallenge?>(null) }
    var badgeRecipient by remember { mutableStateOf<UserProfile?>(null) }

    val myBadges = badgesByUid[myProfile.uid].orEmpty()
    val bestStreak = remember(habits) { habits.maxOfOrNull { it.bestStreak } ?: 0L }
    val doneTodayCount = remember(habits) { habits.count { it.checkedInToday() } }

    val filteredChallenges = remember(challenges, challengeFilter, joinedMarkers, myProfile.uid) {
        when (challengeFilter) {
            ChallengeFilter.ALL -> challenges
            ChallengeFilter.JOINED -> challenges.filter { joinedMarkers.containsKey(it.id) }
            ChallengeFilter.HOSTING -> challenges.filter { it.hostId == myProfile.uid }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("growth_hub_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = {
                        Column {
                            Text("Growth Hub", fontWeight = FontWeight.Bold)
                            Text(
                                text = "${rankSummary.rank.title} • ${rankSummary.points} pts • $doneTodayCount/${habits.size} today",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            }
        },
        floatingActionButton = {
            if (activeTab == GrowthHubTab.HABITS || activeTab == GrowthHubTab.CHALLENGES) {
                FloatingActionButton(
                    onClick = {
                        if (activeTab == GrowthHubTab.HABITS) showCreateHabit = true
                        else showHostChallenge = true
                    },
                    containerColor = TgfyRed,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("growth_hub_fab")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = if (activeTab == GrowthHubTab.HABITS) "Add habit" else "Host challenge"
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "growth_hero_card") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(TgfyRedDeep, TgfyRed, TgfyAmberBlend, TgfyGoldRich)
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "YOUR GROWTH RANK",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TgfyGoldBright,
                                        letterSpacing = 1.4.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = rankSummary.rank.title,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HeroStatPill(
                                        icon = Icons.Filled.LocalFireDepartment,
                                        text = "${bestStreak}d"
                                    )
                                    HeroStatPill(
                                        icon = Icons.Filled.WorkspacePremium,
                                        text = "${myBadges.size}"
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { rankSummary.progressToNext },
                                color = TgfyGoldBright,
                                trackColor = Color.White.copy(alpha = 0.28f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50.dp))
                            )
                            Text(
                                text = if (rankSummary.pointsToNext > 0) {
                                    "${rankSummary.points} pts • ${rankSummary.pointsToNext} pts to next rank"
                                } else {
                                    "${rankSummary.points} pts • Highest Growth Rank unlocked!"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }

                item(key = "growth_tab_switcher") {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        GrowthHubTab.entries.forEachIndexed { index, tab ->
                            SegmentedButton(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                shape = SegmentedButtonDefaults.itemShape(index, GrowthHubTab.entries.size),
                                modifier = Modifier.testTag("growth_tab_${tab.name.lowercase()}")
                            ) {
                                Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                when (activeTab) {
                    GrowthHubTab.HABITS -> {
                        if (habits.isEmpty()) {
                            item(key = "empty_habits") {
                                GrowthEmptyCard(
                                    title = "Build Your Daily Streaks",
                                    body = "Create your first habit goal (reading, focus, fitness, mindfulness) and check in every day to grow your rank.",
                                    ctaLabel = "Add First Habit",
                                    onClick = { showCreateHabit = true }
                                )
                            }
                        } else {
                            items(habits, key = { it.id }) { habit ->
                                HabitStreakCard(
                                    habit = habit,
                                    onCheckIn = { onCheckInHabit(habit) },
                                    onDelete = { onDeleteHabit(habit.id) }
                                )
                            }
                        }
                    }

                    GrowthHubTab.CHALLENGES -> {
                        item(key = "challenge_filter_row") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ChallengeFilter.entries.forEach { option ->
                                    FilterChip(
                                        selected = challengeFilter == option,
                                        onClick = { challengeFilter = option },
                                        label = { Text(option.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = TgfyGoldSoft,
                                            selectedLabelColor = TgfyRedDeep
                                        ),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                                OutlinedButton(
                                    onClick = { showHostChallenge = true },
                                    shape = RoundedCornerShape(50.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Host")
                                }
                            }
                        }

                        if (filteredChallenges.isEmpty()) {
                            item(key = "empty_challenges") {
                                GrowthEmptyCard(
                                    title = "Host a Personal Challenge",
                                    body = "Start your own 7, 14, or 30-day growth challenge so friends and members can join you and earn Sovereign recognition.",
                                    ctaLabel = "Host a Challenge",
                                    onClick = { showHostChallenge = true }
                                )
                            }
                        } else {
                            items(filteredChallenges, key = { it.id }) { challenge ->
                                val marker = joinedMarkers[challenge.id]
                                val hostBadges = badgesByUid[challenge.hostId].orEmpty()
                                ChallengeCard(
                                    challenge = challenge,
                                    isJoined = marker != null,
                                    checkedInToday = marker?.checkedInToday() == true,
                                    hostBadges = hostBadges,
                                    onOpenDetails = {
                                        detailChallenge = challenge
                                        onSelectChallengeDetails(challenge.id)
                                    },
                                    onJoin = { onJoinChallenge(challenge.id) },
                                    onCheckIn = { onCheckInChallenge(challenge.id) }
                                )
                            }
                        }
                    }

                    GrowthHubTab.RANKS -> {
                        item(key = "my_badges_section") {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.2.dp, TgfyGold.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = TgfyGoldRich)
                                        Text(
                                            text = "Sovereign-Awarded Badges (${myBadges.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (myBadges.isEmpty()) {
                                        Text(
                                            text = "Keep checking in, hosting challenges, and uplifting the community to be recognized with official badges.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        BadgesFlowRow(badges = myBadges)
                                        myBadges.firstOrNull { it.reason.isNotBlank() }?.let { latest ->
                                            Text(
                                                text = "\"${latest.reason}\" — ${latest.awardedByName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "rank_ladder_section") {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Growth Rank Ladder",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    GrowthRank.entries.forEach { tier ->
                                        val unlocked = rankSummary.points >= tier.minPoints
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (unlocked) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                                    contentDescription = null,
                                                    tint = if (unlocked) TgfyRed else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = tier.title,
                                                    fontWeight = if (tier == rankSummary.rank) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            GrowthRankPill(rank = tier, points = tier.minPoints)
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "daily_focus_reminder_section") {
                            DailyReminderCard(
                                onFeedback = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateHabit) {
        CreateHabitDialog(
            isSaving = isSaving,
            onDismiss = { showCreateHabit = false },
            onCreate = { title, cat, target ->
                onCreateHabit(title, cat, target) { showCreateHabit = false }
            }
        )
    }

    if (showHostChallenge) {
        HostChallengeDialog(
            isSaving = isSaving,
            onDismiss = { showHostChallenge = false },
            onHost = { title, desc, cat, duration ->
                onHostChallenge(title, desc, cat, duration) { showHostChallenge = false }
            }
        )
    }

    detailChallenge?.let { ch ->
        val fresh = challenges.firstOrNull { it.id == ch.id } ?: ch
        val marker = joinedMarkers[fresh.id]
        ChallengeDetailDialog(
            challenge = fresh,
            currentUserId = myProfile.uid,
            isAdmin = isAdmin,
            isJoined = marker != null,
            checkedInToday = marker?.checkedInToday() == true,
            participants = selectedChallengeParticipants,
            badgesByUid = badgesByUid,
            onDismiss = {
                detailChallenge = null
                onSelectChallengeDetails(null)
            },
            onJoin = { onJoinChallenge(fresh.id) },
            onCheckIn = { onCheckInChallenge(fresh.id) },
            onEndChallenge = { onEndChallenge(fresh.id) },
            onDeleteChallenge = {
                onDeleteChallenge(fresh.id)
                detailChallenge = null
                onSelectChallengeDetails(null)
            },
            onAwardBadgeToUser = { recipient -> badgeRecipient = recipient }
        )
    }

    badgeRecipient?.let { recipient ->
        AwardBadgeDialog(
            recipient = recipient,
            isSaving = isSaving,
            onDismiss = { badgeRecipient = null },
            onAward = { key, title, reason ->
                onAwardBadge(recipient, key, title, reason) { badgeRecipient = null }
            }
        )
    }
}

@Composable
private fun HeroStatPill(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = Color.White.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, TgfyGoldBright.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = TgfyGoldBright, modifier = Modifier.size(16.dp))
            Text(text = text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun HabitStreakCard(
    habit: GrowthHabit,
    onCheckIn: () -> Unit,
    onDelete: () -> Unit
) {
    val checkedToday = habit.checkedInToday()
    val progress = (habit.totalCheckIns.toFloat() / habit.targetDays.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (checkedToday) TgfyGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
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
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (checkedToday) TgfyGoldSoft else MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (checkedToday) Icons.Filled.CheckCircle else Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (checkedToday) TgfyGoldRich else TgfyRed
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${habit.categoryEnum().displayLabel} • Streak: ${habit.currentStreak}d • Best: ${habit.bestStreak}d",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete habit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = TgfyRed,
                trackColor = TgfyGoldSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${habit.totalCheckIns} / ${habit.targetDays} days",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onCheckIn,
                    enabled = !checkedToday,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TgfyRed,
                        contentColor = Color.White,
                        disabledContainerColor = TgfyGoldSoft,
                        disabledContentColor = TgfyRedDeep
                    ),
                    modifier = Modifier
                        .height(44.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("habit_checkin_${habit.id}")
                ) {
                    Icon(
                        imageVector = if (checkedToday) Icons.Filled.CheckCircle else Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (checkedToday) "Done Today" else "Check In", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ChallengeCard(
    challenge: GrowthChallenge,
    isJoined: Boolean,
    checkedInToday: Boolean,
    hostBadges: List<SovereignBadge>,
    onOpenDetails: () -> Unit,
    onJoin: () -> Unit,
    onCheckIn: () -> Unit
) {
    Surface(
        onClick = onOpenDetails,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (challenge.isActive()) TgfyGold.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("challenge_card_${challenge.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(color = TgfyGoldSoft, shape = RoundedCornerShape(50.dp), border = BorderStroke(1.dp, TgfyGold)) {
                    Text(
                        text = "${challenge.categoryEnum().displayLabel.uppercase()} • ${challenge.durationDays}D",
                        style = MaterialTheme.typography.labelSmall,
                        color = TgfyRedDeep,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = if (challenge.isActive()) "ACTIVE" else "ENDED",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (challenge.isActive()) TgfyRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = challenge.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (challenge.description.isNotBlank()) {
                Text(
                    text = challenge.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Hosted by ${challenge.hostName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (challenge.hostOfficial) {
                    Icon(
                        Icons.Filled.Verified,
                        contentDescription = "Verified Host",
                        tint = TgfyRed,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            if (hostBadges.isNotEmpty()) {
                BadgesFlowRow(badges = hostBadges.take(2))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.People, contentDescription = null, modifier = Modifier.size(16.dp), tint = TgfyRed)
                        Text(
                            text = "${challenge.participantCount}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp), tint = TgfyGoldRich)
                        Text(
                            text = "${challenge.totalCheckIns} check-ins",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                when {
                    !challenge.isActive() -> {
                        OutlinedButton(onClick = onOpenDetails, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Text("Leaderboard")
                        }
                    }
                    !isJoined -> {
                        Button(
                            onClick = onJoin,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TgfyRed, contentColor = Color.White),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Join", fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        Button(
                            onClick = onCheckIn,
                            enabled = !checkedInToday,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TgfyRed,
                                contentColor = Color.White,
                                disabledContainerColor = TgfyGoldSoft,
                                disabledContentColor = TgfyRedDeep
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(if (checkedInToday) "Done Today" else "Check In", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GrowthEmptyCard(
    title: String,
    body: String,
    ctaLabel: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, TgfyGold.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = TgfyGoldRich,
                modifier = Modifier.size(38.dp)
            )
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TgfyRed, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
            ) {
                Text(ctaLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}
