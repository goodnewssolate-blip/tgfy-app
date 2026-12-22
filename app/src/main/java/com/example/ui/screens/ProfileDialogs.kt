package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccountPrivacy
import com.example.data.AdminMember
import com.example.data.UserProfile
import com.example.ui.components.BrandedQrCard
import com.example.ui.components.QrShareHelper
import com.example.ui.components.normalizeSiteUrl
import kotlinx.coroutines.launch

@Composable
internal fun EditProfileDialog(
    initialProfile: UserProfile,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, AccountPrivacy) -> Unit
) {
    var displayName by remember { mutableStateOf(initialProfile.displayName) }
    var handle by remember { mutableStateOf(initialProfile.handle) }
    var bio by remember { mutableStateOf(initialProfile.bio) }
    var websiteUrl by remember { mutableStateOf(initialProfile.websiteUrl) }
    var isPrivate by remember { mutableStateOf(initialProfile.isPrivateAccount()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(60) },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input")
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it.take(32) },
                    label = { Text("Handle (@)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_handle_input")
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(300) },
                    label = { Text("Bio") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_bio_input")
                )
                OutlinedTextField(
                    value = websiteUrl,
                    onValueChange = { websiteUrl = it.take(300) },
                    label = { Text("Your Website / Blog URL") },
                    placeholder = { Text("https://yoursite.com") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_website_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Private Account (Friends Only)", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = isPrivate,
                        onCheckedChange = { isPrivate = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        displayName,
                        handle,
                        bio,
                        websiteUrl,
                        if (isPrivate) AccountPrivacy.PRIVATE else AccountPrivacy.PUBLIC
                    )
                },
                enabled = displayName.isNotBlank() && !isSaving,
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text(if (isSaving) "Saving…" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
internal fun ManageCoCreatorsDialog(
    coCreators: List<AdminMember>,
    onDismiss: () -> Unit,
    onAdd: (String, String, () -> Unit) -> Unit,
    onRemove: (String) -> Unit
) {
    var uidInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("TGFY Co-Creators") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Grant official creator & featured curation permissions by User ID.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = uidInput,
                    onValueChange = { uidInput = it },
                    label = { Text("User UID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onAdd(uidInput, emailInput) {
                            uidInput = ""
                            emailInput = ""
                        }
                    },
                    enabled = uidInput.isNotBlank() && emailInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Add Co-Creator")
                }
                coCreators.forEach { member ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.email, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                member.uid,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onRemove(member.uid) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove co-creator")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@Composable
internal fun ShareAppQrDialog(
    myProfile: UserProfile,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) {
        context.getSharedPreferences("tgfy_qr_prefs", android.content.Context.MODE_PRIVATE)
    }
    val appDeepLink = remember(myProfile.uid, myProfile.handle) {
        QrShareHelper.buildAppInviteDeepLink(myProfile.uid, myProfile.handle)
    }
    val playStoreUrl = stringResource(R.string.tgfy_play_store_url)
    var savedDownloadUrl by remember {
        mutableStateOf(prefs.getString("custom_share_url", "").orEmpty())
    }
    var qrUrl by remember(appDeepLink) {
        mutableStateOf(savedDownloadUrl.ifBlank { appDeepLink })
    }
    var copiedNotice by remember { mutableStateOf(false) }
    var shareError by remember { mutableStateOf<String?>(null) }

    val isAppInviteLink = qrUrl.trim().startsWith("tgfy://", ignoreCase = true)
    val helperHint = when {
        isAppInviteLink -> "Opens the installed TGFY app straight to your profile. For new users without the app, paste your Play Store or APK download URL below."
        else -> "Saved for your QR code and shared links—opens directly in any phone camera or browser."
    }

    fun persistIfCustom(url: String) {
        val trimmed = url.trim()
        if (!trimmed.startsWith("tgfy://", ignoreCase = true) && QrShareHelper.isValidQrTarget(trimmed)) {
            val normalized = normalizeSiteUrl(trimmed)
            prefs.edit().putString("custom_share_url", normalized).apply()
            savedDownloadUrl = normalized
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("TGFY QR Code") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BrandedQrCard(url = qrUrl)

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SuggestionChip(
                        onClick = {
                            qrUrl = appDeepLink
                            copiedNotice = false
                            shareError = null
                        },
                        label = { Text("App Invite") }
                    )
                    if (myProfile.websiteUrl.isNotBlank()) {
                        SuggestionChip(
                            onClick = {
                                val site = normalizeSiteUrl(myProfile.websiteUrl)
                                qrUrl = site
                                persistIfCustom(site)
                                copiedNotice = false
                                shareError = null
                            },
                            label = { Text("My Website") }
                        )
                    }
                    if (savedDownloadUrl.isNotBlank()) {
                        SuggestionChip(
                            onClick = {
                                qrUrl = savedDownloadUrl
                                copiedNotice = false
                                shareError = null
                            },
                            label = { Text("Saved Link") }
                        )
                    }
                    SuggestionChip(
                        onClick = {
                            qrUrl = playStoreUrl
                            copiedNotice = false
                            shareError = null
                        },
                        label = { Text("Play Store") }
                    )
                }

                OutlinedTextField(
                    value = qrUrl,
                    onValueChange = {
                        qrUrl = it
                        copiedNotice = false
                        shareError = null
                    },
                    label = { Text("QR Link (Website, APK Link, or App Invite)") },
                    supportingText = { Text(helperHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qr_url_input")
                )

                if (shareError != null) {
                    Text(
                        text = shareError ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val normalized = normalizeSiteUrl(qrUrl)
                            if (normalized.isNotBlank()) {
                                persistIfCustom(normalized)
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText("TGFY Link", normalized))
                                copiedNotice = true
                                shareError = null
                            }
                        },
                        enabled = QrShareHelper.isValidQrTarget(qrUrl),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("copy_qr_link_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (copiedNotice) "Copied" else "Copy")
                    }
                    Button(
                        onClick = {
                            shareError = null
                            persistIfCustom(qrUrl)
                            scope.launch {
                                QrShareHelper.shareQrPoster(
                                    context = context,
                                    url = qrUrl,
                                    handle = myProfile.handle
                                ).onFailure { err ->
                                    shareError = err.localizedMessage ?: "Unable to share QR code."
                                }
                            }
                        },
                        enabled = QrShareHelper.isValidQrTarget(qrUrl),
                        modifier = Modifier
                            .weight(1.3f)
                            .minimumInteractiveComponentSize()
                            .testTag("share_qr_poster_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share QR")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
internal fun AppUpdateDialog(
    updateConfig: com.example.data.AppUpdateConfig?,
    currentVersionName: String,
    currentVersionCode: Int,
    onDismiss: () -> Unit
) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val hasNewer = updateConfig != null && updateConfig.versionCode > currentVersionCode
    val titleText = updateConfig?.title?.takeIf { it.isNotBlank() } ?: "TGFY App Update"
    val notesText = updateConfig?.releaseNotes?.takeIf { it.isNotBlank() }
        ?: "Includes:\n• Black & white monochrome theme\n• Advanced animated intro screen\n• Offline rolling T.G.F.Y animation\n• App notifications support\n• Live update alerts across devices"
    val targetUrl = updateConfig?.downloadUrl?.trim().orEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titleText) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (hasNewer && updateConfig != null) {
                        "Version ${updateConfig.versionName} is available (installed: v$currentVersionName)."
                    } else {
                        "Current version: v$currentVersionName" +
                            if (updateConfig != null) " • Latest notice: v${updateConfig.versionName}" else ""
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = notesText,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (targetUrl.isNotBlank()) {
                    Text(
                        text = "An external link is attached if you want to open it as well.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (targetUrl.isNotBlank()) {
                Button(
                    onClick = {
                        val normalized = normalizeSiteUrl(targetUrl)
                        if (normalized.isNotBlank()) {
                            runCatching { uriHandler.openUri(normalized) }
                        }
                        onDismiss()
                    },
                    modifier = Modifier.testTag("confirm_app_update_button")
                ) {
                    Text("Open Link")
                }
            } else {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("confirm_app_update_button")
                ) {
                    Text("Update Now")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Later")
            }
        }
    )
}

