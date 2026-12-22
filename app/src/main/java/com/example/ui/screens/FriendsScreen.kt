package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FriendConnection
import com.example.data.FriendStatus
import com.example.data.UserProfile
import com.example.ui.components.MemberAvatarBadge

@Composable
fun FriendsScreen(
    currentUserId: String,
    profiles: List<UserProfile>,
    connections: List<FriendConnection>,
    onProfileClick: (UserProfile) -> Unit,
    onMessageClick: (UserProfile) -> Unit,
    onSendRequest: (UserProfile) -> Unit,
    onAcceptRequest: (String) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onRemoveConnection: (connectionId: String, wasFriend: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }

    val incomingRequests = connections.filter {
        it.statusEnum() == FriendStatus.PENDING && it.toUid == currentUserId
    }
    val acceptedFriends = connections.filter {
        it.statusEnum() == FriendStatus.ACCEPTED
    }
    val connectionByOtherUid = connections.associateBy { it.otherUid(currentUserId) }
    val profileMap = profiles.associateBy { it.uid }

    val otherProfiles = profiles
        .filter { it.uid != currentUserId }
        .filter { profile ->
            val q = search.trim()
            q.isEmpty() ||
                profile.displayName.contains(q, ignoreCase = true) ||
                profile.handle.contains(q, ignoreCase = true) ||
                profile.bio.contains(q, ignoreCase = true)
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
            item(key = "friends_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Friends & People",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Find people by name or @handle") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search people") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("friends_search_input")
                    )
                }
            }

            if (incomingRequests.isNotEmpty()) {
                item(key = "incoming_header") {
                    Text(
                        text = "Friend Requests (${incomingRequests.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(incomingRequests, key = { "req_${it.id}" }) { conn ->
                    val senderProfile = profileMap[conn.fromUid]
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = senderProfile != null) {
                                    senderProfile?.let(onProfileClick)
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MemberAvatarBadge(
                                name = conn.fromName,
                                official = senderProfile?.officialCreator == true
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = conn.fromName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${conn.fromHandle} wants to be friends",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDeclineRequest(conn.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("decline_friend_${conn.id}")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Decline request")
                            }
                            Button(
                                onClick = { onAcceptRequest(conn.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("accept_friend_${conn.id}")
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Accept")
                            }
                        }
                    }
                }
            }

            if (acceptedFriends.isNotEmpty()) {
                item(key = "my_friends_header") {
                    Text(
                        text = "Your Friends (${acceptedFriends.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                items(acceptedFriends, key = { "friend_${it.id}" }) { conn ->
                    val otherUid = conn.otherUid(currentUserId)
                    val friendProfile = profileMap[otherUid]
                    val displayName = friendProfile?.displayName ?: conn.otherName(currentUserId)
                    val handle = friendProfile?.handle ?: conn.otherHandle(currentUserId)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = friendProfile != null) {
                                    friendProfile?.let(onProfileClick)
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MemberAvatarBadge(
                                name = displayName,
                                official = friendProfile?.officialCreator == true
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (friendProfile?.officialCreator == true) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = "Verified TGFY Creator",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "@$handle",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    val target = friendProfile ?: UserProfile(
                                        id = otherUid,
                                        uid = otherUid,
                                        displayName = displayName,
                                        handle = handle
                                    )
                                    onMessageClick(target)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("message_friend_$otherUid")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = "Message $displayName",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Message")
                            }
                        }
                    }
                }
            }

            item(key = "discover_header") {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Discover Community",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (otherProfiles.isEmpty()) {
                item(key = "discover_empty") {
                    EmptyPassageState(
                        title = "No Other Members Found",
                        subtitle = "When others sign in to TGFY, they'll appear here so you can connect as friends."
                    )
                }
            } else {
                items(otherProfiles, key = { "person_${it.uid}" }) { profile ->
                    val existingConn = connectionByOtherUid[profile.uid]
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("discover_profile_${profile.uid}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onProfileClick(profile) }
                                .padding(14.dp),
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
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (profile.officialCreator) {
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = "Verified TGFY Creator",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (profile.isPrivateAccount()) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = "Private Account",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "@${profile.handle}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (profile.bio.isNotBlank()) {
                                    Text(
                                        text = profile.bio,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            when {
                                existingConn == null || (existingConn.statusEnum() == FriendStatus.DECLINED && existingConn.fromUid == currentUserId) -> {
                                    FilledTonalButton(
                                        onClick = { onSendRequest(profile) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("add_friend_${profile.uid}")
                                    ) {
                                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add")
                                    }
                                }
                                existingConn.statusEnum() == FriendStatus.PENDING && existingConn.fromUid == currentUserId -> {
                                    OutlinedButton(
                                        onClick = { onRemoveConnection(existingConn.id, false) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text("Requested")
                                    }
                                }
                                existingConn.statusEnum() == FriendStatus.PENDING && existingConn.toUid == currentUserId -> {
                                    Button(
                                        onClick = { onAcceptRequest(existingConn.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text("Accept")
                                    }
                                }
                                existingConn.statusEnum() == FriendStatus.ACCEPTED -> {
                                    OutlinedButton(
                                        onClick = { onRemoveConnection(existingConn.id, true) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text("Friends")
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
