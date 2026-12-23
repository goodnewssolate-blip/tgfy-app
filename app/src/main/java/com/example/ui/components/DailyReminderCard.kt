package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DailyReminderScheduler
import com.example.data.DailyReminderSettings
import com.example.data.TgfyNotificationHelper
import com.example.ui.theme.TgfyGold
import com.example.ui.theme.TgfyGoldSoft
import com.example.ui.theme.TgfyRed
import com.example.ui.theme.TgfyRedDeep

private val ReminderTimePresets = listOf(
    6 to 0,
    7 to 0,
    8 to 0,
    12 to 0,
    18 to 0,
    20 to 0,
    21 to 0
)

@Composable
fun DailyReminderCard(
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(DailyReminderScheduler.loadSettings(context)) }
    var messageDraft by remember(settings.message) { mutableStateOf(settings.message) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            TgfyNotificationHelper.setEnabled(context, true)
            val updated = settings.copy(enabled = true, message = messageDraft)
            DailyReminderScheduler.saveAndSchedule(context, updated)
            settings = updated
            onFeedback("Daily focus reminder set for ${updated.formattedTime()}.")
        } else {
            onFeedback("Allow notifications to turn on daily reminders.")
        }
    }

    val applySettings: (DailyReminderSettings) -> Unit = { next ->
        val saved = next.copy(
            message = messageDraft.trim().ifBlank { DailyReminderScheduler.DEFAULT_MESSAGE }
        )
        DailyReminderScheduler.saveAndSchedule(context, saved)
        settings = saved
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, TgfyGold.copy(alpha = 0.65f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Alarm,
                    contentDescription = null,
                    tint = TgfyRed,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daily Focus Reminder",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (settings.enabled) {
                            "Scheduled daily around ${settings.formattedTime()}"
                        } else {
                            "Get a gentle daily nudge to check in & grow"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.enabled,
                    onCheckedChange = { enable ->
                        if (enable) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !TgfyNotificationHelper.hasSystemPermission(context)
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                TgfyNotificationHelper.setEnabled(context, true)
                                applySettings(settings.copy(enabled = true))
                                onFeedback("Daily reminder set for ${settings.formattedTime()}.")
                            }
                        } else {
                            applySettings(settings.copy(enabled = false))
                            onFeedback("Daily focus reminder paused.")
                        }
                    },
                    modifier = Modifier.testTag("daily_reminder_switch")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReminderTimePresets.forEach { (h, m) ->
                    val candidate = settings.copy(hour = h, minute = m)
                    val selected = settings.hour == h && settings.minute == m
                    FilterChip(
                        selected = selected,
                        onClick = {
                            applySettings(settings.copy(hour = h, minute = m))
                            if (settings.enabled) {
                                onFeedback("Reminder moved to ${candidate.formattedTime()}.")
                            }
                        },
                        label = { Text(candidate.formattedTime()) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TgfyGoldSoft,
                            selectedLabelColor = TgfyRedDeep
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Fine-tune time",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            val totalMin = (settings.hour * 60 + settings.minute - 30 + 1440) % 1440
                            applySettings(settings.copy(hour = totalMin / 60, minute = totalMin % 60))
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "30 minutes earlier")
                    }
                    Surface(
                        color = TgfyGoldSoft,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TgfyGold)
                    ) {
                        Text(
                            text = settings.formattedTime(),
                            color = TgfyRedDeep,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            val totalMin = (settings.hour * 60 + settings.minute + 30) % 1440
                            applySettings(settings.copy(hour = totalMin / 60, minute = totalMin % 60))
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "30 minutes later")
                    }
                }
            }

            OutlinedTextField(
                value = messageDraft,
                onValueChange = { messageDraft = it.take(180) },
                label = { Text("Reminder Message") },
                maxLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_reminder_message_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        applySettings(settings)
                        onFeedback(
                            if (settings.enabled) "Saved! Daily nudge around ${settings.formattedTime()}."
                            else "Reminder preferences saved."
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("save_reminder_button")
                ) {
                    Text("Save Reminder", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !TgfyNotificationHelper.hasSystemPermission(context)
                        ) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            TgfyNotificationHelper.setEnabled(context, true)
                            applySettings(settings)
                            DailyReminderScheduler.sendTestReminder(context)
                            onFeedback("Test reminder sent!")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("test_reminder_button")
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test")
                }
            }
        }
    }
}
