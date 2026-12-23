package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GrowthRank
import com.example.data.SovereignBadge
import com.example.data.SovereignBadgePresets
import com.example.data.UserProfile
import com.example.ui.theme.TgfyAmberBlend
import com.example.ui.theme.TgfyGold
import com.example.ui.theme.TgfyGoldBright
import com.example.ui.theme.TgfyGoldRich
import com.example.ui.theme.TgfyGoldSoft
import com.example.ui.theme.TgfyRed
import com.example.ui.theme.TgfyRedDeep

fun badgeIconForKey(key: String): ImageVector = when (key.uppercase()) {
    "TOP_MENTOR" -> Icons.Filled.WorkspacePremium
    "STREAK_CHAMPION" -> Icons.Filled.LocalFireDepartment
    "CHALLENGE_HOST" -> Icons.Filled.EmojiEvents
    "CONSISTENCY_LEGEND" -> Icons.Filled.MilitaryTech
    "FOUNDING_LEADER" -> Icons.Filled.WorkspacePremium
    else -> Icons.Filled.Star
}

@Composable
fun GrowthRankPill(
    rank: GrowthRank,
    points: Int? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = TgfyGoldSoft,
        border = BorderStroke(1.dp, TgfyGold),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = TgfyRed,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (points != null) "${rank.title} • $points pts" else rank.title,
                style = MaterialTheme.typography.labelSmall,
                color = TgfyRedDeep,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SovereignBadgeChip(
    badge: SovereignBadge,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(TgfyRedDeep, TgfyRed, TgfyAmberBlend)
                )
            )
            .padding(start = 10.dp, end = if (onRemove != null) 6.dp else 10.dp, top = 5.dp, bottom = 5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = badgeIconForKey(badge.badgeKey),
                contentDescription = null,
                tint = TgfyGoldBright,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = badge.title,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            if (onRemove != null) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(20.dp)
                        .clip(RoundedCornerShape(50.dp))
                        .clickable(onClick = onRemove),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Revoke ${badge.title} badge",
                        tint = TgfyGoldBright,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BadgesFlowRow(
    badges: List<SovereignBadge>,
    canRevoke: Boolean = false,
    onRevoke: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (badges.isEmpty()) return
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        badges.forEach { badge ->
            SovereignBadgeChip(
                badge = badge,
                onRemove = if (canRevoke) ({ onRevoke(badge.id) }) else null
            )
        }
    }
}

@Composable
fun AwardBadgeDialog(
    recipient: UserProfile,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onAward: (badgeKey: String, title: String, reason: String) -> Unit
) {
    var selectedPreset by remember { mutableStateOf(SovereignBadgePresets.first()) }
    var customTitle by remember { mutableStateOf(SovereignBadgePresets.first().title) }
    var reason by remember { mutableStateOf(SovereignBadgePresets.first().defaultReason) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = null,
                    tint = TgfyGoldRich
                )
                Text("Award Badge to @${recipient.handle}")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Recognize ${recipient.displayName} with a Sovereign-awarded growth badge shown across their profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SovereignBadgePresets.forEach { preset ->
                        val selected = selectedPreset.key == preset.key
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedPreset = preset
                                customTitle = preset.title
                                reason = preset.defaultReason
                            },
                            label = { Text(preset.title) },
                            leadingIcon = {
                                Icon(
                                    imageVector = badgeIconForKey(preset.key),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TgfyGoldSoft,
                                selectedLabelColor = TgfyRedDeep,
                                selectedLeadingIconColor = TgfyRed
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it.take(40) },
                    label = { Text("Badge Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("award_badge_title_input")
                )

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(240) },
                    label = { Text("Citation / Reason") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("award_badge_reason_input")
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TgfyGoldSoft.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, TgfyGold.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Preview:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TgfyRedDeep
                        )
                        SovereignBadgeChip(
                            badge = SovereignBadge(
                                badgeKey = selectedPreset.key,
                                title = customTitle.ifBlank { selectedPreset.title }
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = customTitle.trim().ifBlank { selectedPreset.title }
                    onAward(selectedPreset.key, cleanTitle, reason.trim())
                },
                enabled = !isSaving && customTitle.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TgfyRed,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_award_badge_button")
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isSaving) "Awarding…" else "Award Badge", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
