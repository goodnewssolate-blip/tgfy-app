package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChallengeParticipant
import com.example.data.GrowthChallenge
import com.example.data.PassageCategory
import com.example.data.SovereignBadge
import com.example.data.UserProfile
import com.example.ui.components.BadgesFlowRow
import com.example.ui.components.MemberAvatarBadge
import com.example.ui.theme.TgfyGold
import com.example.ui.theme.TgfyGoldRich
import com.example.ui.theme.TgfyGoldSoft
import com.example.ui.theme.TgfyRed
import com.example.ui.theme.TgfyRedDeep

private val HabitTargetPresets = listOf(7L, 14L, 21L, 30L, 66L, 90L)
private val ChallengeDurationPresets = listOf(7L, 14L, 21L, 30L, 60L)

@Composable
internal fun CreateHabitDialog(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onCreate: (title: String, category: PassageCategory, targetDays: Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(PassageCategory.STRENGTH) }
    var targetDays by remember { mutableLongStateOf(30L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Daily Habit") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("Habit Goal") },
                    placeholder = { Text("e.g., Read 20 pages, Workout 30m") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_habit_title_input")
                )

                Text(
                    text = "Focus Area",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PassageCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TgfyGoldSoft,
                                selectedLabelColor = TgfyRedDeep
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                Text(
                    text = "Target Goal (Days)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HabitTargetPresets.forEach { days ->
                        FilterChip(
                            selected = targetDays == days,
                            onClick = { targetDays = days },
                            label = { Text("$days d") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TgfyGoldSoft,
                                selectedLabelColor = TgfyRedDeep
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title.trim(), category, targetDays) },
                enabled = !isSaving && title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = TgfyRed, contentColor = Color.White),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_create_habit_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isSaving) "Saving…" else "Add Habit", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun HostChallengeDialog(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onHost: (title: String, description: String, category: PassageCategory, durationDays: Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(PassageCategory.STRENGTH) }
    var durationDays by remember { mutableLongStateOf(7L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = TgfyGoldRich)
                Text("Host a Growth Challenge")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Launch your own personalized challenge so friends and members can join, follow up daily, and earn recognition.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Challenge Title") },
                    placeholder = { Text("e.g., 7-Day Early Morning Focus") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("host_challenge_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(500) },
                    label = { Text("Daily Rule / Description") },
                    placeholder = { Text("What should everyone complete each day?") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("host_challenge_description_input")
                )
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PassageCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TgfyGoldSoft,
                                selectedLabelColor = TgfyRedDeep
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
                Text(
                    text = "Duration",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ChallengeDurationPresets.forEach { days ->
                        FilterChip(
                            selected = durationDays == days,
                            onClick = { durationDays = days },
                            label = { Text("$days days") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TgfyGoldSoft,
                                selectedLabelColor = TgfyRedDeep
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onHost(title.trim(), description.trim(), category, durationDays) },
                enabled = !isSaving && title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = TgfyRed, contentColor = Color.White),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_host_challenge_button")
            ) {
                Text(if (isSaving) "Launching…" else "Launch Challenge", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun ChallengeDetailDialog(
    challenge: GrowthChallenge,
    currentUserId: String,
    isAdmin: Boolean,
    isJoined: Boolean,
    checkedInToday: Boolean,
    participants: List<ChallengeParticipant>,
    badgesByUid: Map<String, List<SovereignBadge>>,
    onDismiss: () -> Unit,
    onJoin: () -> Unit,
    onCheckIn: () -> Unit,
    onEndChallenge: () -> Unit,
    onDeleteChallenge: () -> Unit,
    onAwardBadgeToUser: (UserProfile) -> Unit
) {
    val canManage = isAdmin || challenge.hostId == currentUserId

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(challenge.title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Hosted by ${challenge.hostName} (@${challenge.hostHandle})",
                    style = MaterialTheme.typography.labelLarge,
                    color = TgfyRed,
                    fontWeight = FontWeight.SemiBold
                )
                if (challenge.description.isNotBlank()) {
                    Text(
                        text = challenge.description,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = TgfyGoldSoft, shape = RoundedCornerShape(50.dp), border = BorderStroke(1.dp, TgfyGold)) {
                        Text(
                            text = "${challenge.durationDays} days • ${challenge.categoryEnum().displayLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TgfyRedDeep,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.People, contentDescription = null, modifier = Modifier.size(16.dp), tint = TgfyRed)
                        Text(
                            text = "${challenge.participantCount} joined",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (challenge.isActive()) {
                    if (!isJoined) {
                        Button(
                            onClick = onJoin,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                        ) {
                            Text("Join This Challenge", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = onCheckIn,
                            enabled = !checkedInToday,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (checkedInToday) "Checked In Today!" else "Check In Today", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Community Leaderboard (${participants.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (participants.isEmpty()) {
                    Text(
                        text = "Loading participants…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    participants.forEachIndexed { idx, p ->
                        val pBadges = badgesByUid[p.uid].orEmpty()
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (idx == 0) TgfyGoldRich else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                    MemberAvatarBadge(
                                        name = p.displayName,
                                        official = p.uid == challenge.hostId && challenge.hostOfficial,
                                        sizeDp = 32
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = p.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "${p.checkInDays} check-ins",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Icon(
                                                Icons.Filled.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = TgfyRed,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "${p.currentStreak}d",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TgfyRed,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    if (isAdmin) {
                                        IconButton(
                                            onClick = {
                                                onAwardBadgeToUser(
                                                    UserProfile(
                                                        id = p.uid,
                                                        uid = p.uid,
                                                        displayName = p.displayName,
                                                        handle = p.handle
                                                    )
                                                )
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.WorkspacePremium,
                                                contentDescription = "Award badge to ${p.displayName}",
                                                tint = TgfyGoldRich
                                            )
                                        }
                                    }
                                }
                                if (pBadges.isNotEmpty()) {
                                    BadgesFlowRow(badges = pBadges.take(3))
                                }
                            }
                        }
                    }
                }

                if (canManage) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (challenge.isActive()) {
                            OutlinedButton(
                                onClick = onEndChallenge,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("End")
                            }
                        }
                        OutlinedButton(
                            onClick = onDeleteChallenge,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
