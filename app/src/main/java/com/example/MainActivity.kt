package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.DailyReminderScheduler
import com.example.data.FriendStatus
import com.example.data.GrowthRepository
import com.example.data.LocalUpdateState
import com.example.data.PostType
import com.example.data.SocialPost
import com.example.data.TgfyNotificationHelper
import com.example.data.TgfyRepository
import com.example.data.UserProfile
import com.example.data.authStateFlow
import com.example.data.conversationIdBetween
import com.example.data.signOut
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.CardShareHelper
import com.example.ui.components.OfflineRollingTgfyOverlay
import com.example.ui.components.isCurrentlyOnline
import com.example.ui.components.observeIsOnline
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.GoLiveScreen
import com.example.ui.screens.GrowthHubScreen
import com.example.ui.screens.GrowthHubTab
import com.example.ui.screens.LiveRoomScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.PostComposerScreen
import com.example.ui.screens.PostDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.SovereignAdminScreen
import com.example.ui.screens.SovereignTab
import com.example.ui.screens.TgfyGuestShell
import com.example.ui.screens.TgfyIntroScreen
import com.example.ui.screens.UpdatesDashboardScreen
import com.example.ui.screens.UserProfileDialogScreen
import com.example.ui.screens.WatchScreen
import com.example.ui.theme.TgfyTheme
import com.example.viewmodel.GrowthViewModel
import com.example.viewmodel.TgfyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab {
    FEED,
    WATCH,
    FRIENDS,
    MESSAGES,
    PROFILE
}

data class DeepLinkTarget(
    val profileUid: String? = null,
    val postId: String? = null
)

private fun parseDeepLink(intent: Intent?): DeepLinkTarget? {
    if (intent?.action != Intent.ACTION_VIEW) return null
    val uri: Uri = intent.data ?: return null
    val host = uri.host?.lowercase().orEmpty()
    val segments = uri.pathSegments

    val inviteUid = uri.getQueryParameter("uid")
        ?: uri.getQueryParameter("invite")
        ?: if (host in listOf("invite", "profile")) segments.firstOrNull() else null
    val postId = uri.getQueryParameter("post")
        ?: uri.getQueryParameter("postId")
        ?: if (host == "post") segments.firstOrNull() else uri.getQueryParameter("id")?.takeIf { host == "post" }

    val cleanUid = inviteUid?.trim()?.takeIf { it.isNotEmpty() }
    val cleanPost = postId?.trim()?.takeIf { it.isNotEmpty() }
    return if (cleanUid != null || cleanPost != null) {
        DeepLinkTarget(profileUid = cleanUid, postId = cleanPost)
    } else if (uri.scheme.equals("tgfy", ignoreCase = true)) {
        DeepLinkTarget()
    } else {
        null
    }
}

class MainActivity : ComponentActivity() {
    private var pendingDeepLink by mutableStateOf<DeepLinkTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepLink = parseDeepLink(intent)
        lifecycleScope.launch(Dispatchers.IO) {
            TgfyNotificationHelper.ensureChannel(applicationContext)
            DailyReminderScheduler.rescheduleIfEnabled(applicationContext)
        }
        setContent {
            TgfyTheme {
                AppNavigation(
                    pendingDeepLink = pendingDeepLink,
                    onConsumeDeepLink = { pendingDeepLink = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseDeepLink(intent)?.let { target ->
            pendingDeepLink = target
        }
    }
}

@Composable
fun AppNavigation(
    authProvider: () -> FirebaseAuth = { Firebase.auth },
    pendingDeepLink: DeepLinkTarget? = null,
    onConsumeDeepLink: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appContext = context.applicationContext
    val credentialManager by remember(context) { lazy { CredentialManager.create(context) } }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(null) }
    var authInitialized by remember { mutableStateOf(false) }
    var showIntro by rememberSaveable { mutableStateOf(pendingDeepLink == null) }
    val networkOnline by remember(appContext) { observeIsOnline(appContext) }
        .collectAsStateWithLifecycle(initialValue = true)
    var manualOnlineCheck by remember { mutableStateOf(true) }
    var dismissedOfflineOverlay by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // Yield until Frame 0 completes so Firebase/Firestore warm-up never blocks SurfaceSyncGroup.
        withFrameNanos { }
        val resolvedAuth = withContext(Dispatchers.IO) {
            val a = authProvider()
            runCatching {
                val databaseId = appContext.getString(R.string.firestore_database_id)
                FirebaseFirestore.getInstance(databaseId)
            }
            a
        }
        currentUser = resolvedAuth.currentUser
        authInitialized = true
        resolvedAuth.authStateFlow().collect { user ->
            currentUser = user
        }
    }

    LaunchedEffect(networkOnline) {
        manualOnlineCheck = networkOnline
        if (networkOnline) {
            dismissedOfflineOverlay = false
        }
    }

    LaunchedEffect(pendingDeepLink) {
        if (pendingDeepLink != null) {
            showIntro = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (showIntro) {
            TgfyIntroScreen(
                onIntroFinished = { showIntro = false }
            )
        } else if (!authInitialized) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(com.example.ui.theme.TgfyRedDeep)
            )
        } else {
            val user = currentUser
            if (user == null) {
                TgfyGuestShell(
                    onAuthSuccess = {}
                )
            } else {
                key(user.uid) {
                    TgfyMainShell(
                        user = user,
                        pendingDeepLink = pendingDeepLink,
                        onConsumeDeepLink = onConsumeDeepLink,
                        onSignOut = {
                            signOut(
                                credentialManager = credentialManager,
                                scope = scope
                            )
                        }
                    )
                }
            }
        }

        val effectiveOnline = networkOnline && manualOnlineCheck
        if (!showIntro && !effectiveOnline && !dismissedOfflineOverlay) {
            OfflineRollingTgfyOverlay(
                onRetry = {
                    val nowOnline = isCurrentlyOnline(context)
                    manualOnlineCheck = nowOnline
                    if (nowOnline) {
                        dismissedOfflineOverlay = false
                    }
                },
                onContinueOffline = {
                    dismissedOfflineOverlay = true
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TgfyMainShell(
    user: FirebaseUser,
    pendingDeepLink: DeepLinkTarget? = null,
    onConsumeDeepLink: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uid = user.uid

    val viewModel: TgfyViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TgfyViewModel(
                    repository = TgfyRepository(
                        db = db,
                        appContext = app.applicationContext
                    ),
                    currentUserId = uid,
                    userEmail = user.email,
                    userDisplayName = user.displayName ?: "TGFY Member",
                    isEmailVerified = user.isEmailVerified
                )
            }
        }
    )

    val growthViewModel: GrowthViewModel = viewModel(
        key = "growth_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GrowthViewModel(
                    repository = GrowthRepository(
                        db = db,
                        auth = Firebase.auth
                    ),
                    currentUserId = uid
                )
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val myProfile by viewModel.myProfile.collectAsStateWithLifecycle()
    val discoverableProfiles by viewModel.discoverableProfiles.collectAsStateWithLifecycle()
    val friendConnections by viewModel.friendConnections.collectAsStateWithLifecycle()
    val acceptedFriendUids by viewModel.acceptedFriendUids.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val filteredFeedState by viewModel.filteredFeedState.collectAsStateWithLifecycle()
    val feedScope by viewModel.feedScope.collectAsStateWithLifecycle()
    val allVisiblePosts by viewModel.allVisiblePosts.collectAsStateWithLifecycle()
    val myPostsState by viewModel.myPostsState.collectAsStateWithLifecycle()
    val liveRooms by viewModel.liveRooms.collectAsStateWithLifecycle()
    val shortVideoPosts by viewModel.shortVideoPosts.collectAsStateWithLifecycle()
    val adminAllPosts by viewModel.adminAllPosts.collectAsStateWithLifecycle()
    val adminAllLiveRooms by viewModel.adminAllLiveRooms.collectAsStateWithLifecycle()
    val bookmarkIds by viewModel.bookmarkIds.collectAsStateWithLifecycle()
    val amenIds by viewModel.amenIds.collectAsStateWithLifecycle()
    val coCreators by viewModel.coCreators.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val uploadProgress by viewModel.uploadProgress.collectAsStateWithLifecycle()
    val isFetchingSite by viewModel.isFetchingSite.collectAsStateWithLifecycle()
    val appUpdateConfig by viewModel.appUpdateConfig.collectAsStateWithLifecycle()
    val appUpdates by viewModel.appUpdates.collectAsStateWithLifecycle()

    val habits by growthViewModel.habits.collectAsStateWithLifecycle()
    val challenges by growthViewModel.challenges.collectAsStateWithLifecycle()
    val joinedMarkers by growthViewModel.joinedMarkers.collectAsStateWithLifecycle()
    val allBadges by growthViewModel.allBadges.collectAsStateWithLifecycle()
    val badgesByUid by growthViewModel.badgesByUid.collectAsStateWithLifecycle()
    val rankSummary by growthViewModel.myRankSummary.collectAsStateWithLifecycle()
    val selectedChallengeParticipants by growthViewModel.selectedChallengeParticipants.collectAsStateWithLifecycle()
    val isSavingGrowth by growthViewModel.isSaving.collectAsStateWithLifecycle()

    val bestStreak = remember(habits) { habits.maxOfOrNull { it.bestStreak } ?: 0L }
    val activeChallengeCount = remember(challenges) { challenges.count { it.isActive() } }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.FEED) }
    var selectedPostId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedProfileUid by rememberSaveable { mutableStateOf<String?>(null) }
    var activeChatFallbackProfile by remember { mutableStateOf<UserProfile?>(null) }
    var activeLiveRoomId by rememberSaveable { mutableStateOf<String?>(null) }
    var showGoLiveScreen by rememberSaveable { mutableStateOf(false) }
    var showSovereignControl by rememberSaveable { mutableStateOf(false) }
    var sovereignInitialTab by rememberSaveable { mutableStateOf(SovereignTab.ACCOUNTS) }
    var showSavedOverlay by rememberSaveable { mutableStateOf(false) }
    var showComposer by rememberSaveable { mutableStateOf(false) }
    var showUpdatesDashboard by rememberSaveable { mutableStateOf(false) }
    var showGrowthHub by rememberSaveable { mutableStateOf(false) }
    var growthHubInitialTab by rememberSaveable { mutableStateOf(GrowthHubTab.HABITS) }
    var composerDefaultType by rememberSaveable { mutableStateOf(PostType.SCRIPTURE_CARD) }
    var editingPost by remember { mutableStateOf<SocialPost?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    var appliedVersionCode by remember(uid) { mutableStateOf(BuildConfig.VERSION_CODE) }
    var appliedVersionName by remember(uid) { mutableStateOf(BuildConfig.VERSION_NAME) }
    var localVersionLoaded by remember(uid) { mutableStateOf(false) }
    LaunchedEffect(uid) {
        val (savedCode, savedName) = withContext(Dispatchers.IO) {
            LocalUpdateState.getAppliedVersionCode(context, BuildConfig.VERSION_CODE) to
                LocalUpdateState.getAppliedVersionName(context, BuildConfig.VERSION_NAME)
        }
        appliedVersionCode = savedCode
        appliedVersionName = savedName
        localVersionLoaded = true
    }
    val hasNewAppUpdate = localVersionLoaded && appUpdateConfig != null && appUpdateConfig!!.versionCode > appliedVersionCode

    LaunchedEffect(pendingDeepLink, uid) {
        val target = pendingDeepLink ?: return@LaunchedEffect
        when {
            !target.postId.isNullOrBlank() -> {
                selectedProfileUid = null
                selectedPostId = target.postId
            }
            !target.profileUid.isNullOrBlank() -> {
                selectedPostId = null
                if (target.profileUid == uid) {
                    currentTab = AppTab.PROFILE
                } else {
                    selectedProfileUid = target.profileUid
                }
            }
        }
        onConsumeDeepLink()
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(growthViewModel) {
        growthViewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val incomingRequestCount = remember(friendConnections, uid) {
        friendConnections.count { it.statusEnum() == FriendStatus.PENDING && it.toUid == uid }
    }

    var lastNotifiedUpdateVersion by rememberSaveable { mutableStateOf(BuildConfig.VERSION_CODE.toLong()) }
    LaunchedEffect(appUpdateConfig?.versionCode, appliedVersionCode, localVersionLoaded) {
        if (!localVersionLoaded) return@LaunchedEffect
        val cfg = appUpdateConfig ?: return@LaunchedEffect
        if (cfg.versionCode > lastNotifiedUpdateVersion && cfg.versionCode > appliedVersionCode) {
            lastNotifiedUpdateVersion = cfg.versionCode
            TgfyNotificationHelper.postNotification(
                context = context,
                notificationId = 1001,
                title = cfg.title.ifBlank { "TGFY Update Available (v${cfg.versionName})" },
                body = cfg.releaseNotes.ifBlank { "Tap to view the latest TGFY update." }
            )
        }
    }

    var seenRequestBaseline by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(incomingRequestCount) {
        val baseline = seenRequestBaseline
        if (baseline != null && incomingRequestCount > baseline) {
            TgfyNotificationHelper.postNotification(
                context = context,
                notificationId = 1002,
                title = "New Friend Request",
                body = "You have $incomingRequestCount pending friend request${if (incomingRequestCount == 1) "" else "s"} on TGFY."
            )
        }
        seenRequestBaseline = incomingRequestCount
    }

    val seenMessageTimestamps = remember(uid) { mutableMapOf<String, Long>() }
    var messagesBaselineInitialized by remember(uid) { mutableStateOf(false) }
    LaunchedEffect(conversations) {
        if (!messagesBaselineInitialized) {
            if (conversations.isNotEmpty()) {
                conversations.forEach { conv ->
                    seenMessageTimestamps[conv.id] = conv.lastMessageAt?.toDate()?.time ?: 0L
                }
                messagesBaselineInitialized = true
            }
            return@LaunchedEffect
        }
        val openConvId = activeChatFallbackProfile?.let { conversationIdBetween(uid, it.uid) }
        conversations.forEach { conv ->
            val ts = conv.lastMessageAt?.toDate()?.time ?: 0L
            val prevTs = seenMessageTimestamps[conv.id] ?: 0L
            if (ts > prevTs && conv.lastMessageSenderId.isNotBlank() && conv.lastMessageSenderId != uid && conv.id != openConvId) {
                val sender = discoverableProfiles.firstOrNull { it.uid == conv.lastMessageSenderId }?.displayName
                    ?: "TGFY Member"
                TgfyNotificationHelper.postNotification(
                    context = context,
                    notificationId = 2000 + (conv.id.hashCode() and 0x0FFF),
                    title = "Message from $sender",
                    body = conv.lastMessageText.ifBlank { "Sent you a message on TGFY." }
                )
            }
            seenMessageTimestamps[conv.id] = ts
        }
    }

    val selectedPost = remember(selectedPostId, allVisiblePosts, adminAllPosts) {
        val id = selectedPostId ?: return@remember null
        allVisiblePosts.firstOrNull { it.id == id }
            ?: adminAllPosts.firstOrNull { it.id == id }
    }

    val selectedProfile = remember(selectedProfileUid, discoverableProfiles, allVisiblePosts) {
        val targetUid = selectedProfileUid ?: return@remember null
        discoverableProfiles.firstOrNull { it.uid == targetUid }
            ?: allVisiblePosts.firstOrNull { it.authorId == targetUid }?.let { post ->
                UserProfile(
                    id = post.authorId,
                    uid = post.authorId,
                    displayName = post.authorName,
                    handle = post.authorHandle,
                    officialCreator = post.authorOfficial
                )
            }
    }

    val activeChatRecipient = remember(activeChatFallbackProfile, discoverableProfiles) {
        val fallback = activeChatFallbackProfile ?: return@remember null
        discoverableProfiles.firstOrNull { it.uid == fallback.uid } ?: fallback
    }

    val shareAction: (SocialPost) -> Unit = { post ->
        scope.launch {
            runCatching {
                CardShareHelper.sharePost(context, post)
            }.onFailure {
                CardShareHelper.sharePostText(context, post)
            }
        }
    }

    val openAuthorProfile: (String) -> Unit = { authorUid ->
        if (authorUid == uid) {
            selectedPostId = null
            selectedProfileUid = null
            activeChatFallbackProfile = null
            activeLiveRoomId = null
            showSavedOverlay = false
            showSovereignControl = false
            showUpdatesDashboard = false
            showGrowthHub = false
            currentTab = AppTab.PROFILE
        } else {
            selectedProfileUid = authorUid
        }
    }

    if (showComposer) {
        PostComposerScreen(
            initialPost = editingPost,
            defaultPostType = composerDefaultType,
            myProfile = myProfile,
            isAdmin = isAdmin,
            isSaving = isSaving,
            uploadProgress = uploadProgress,
            isFetchingSite = isFetchingSite,
            onFetchSiteMetadata = viewModel::fetchSiteMetadata,
            onBack = {
                showComposer = false
                editingPost = null
            },
            onSave = { input ->
                viewModel.savePost(input) {
                    showComposer = false
                    editingPost = null
                }
            }
        )
        return
    }

    if (showGoLiveScreen) {
        GoLiveScreen(
            myProfile = myProfile,
            isAdmin = isAdmin,
            isSaving = isSaving,
            observeLiveRoom = viewModel::observeLiveRoom,
            observeLiveMessages = viewModel::observeLiveMessages,
            onStartLive = viewModel::startLiveRoom,
            onPushFrame = viewModel::pushLiveFrame,
            onUpdateControls = viewModel::updateLiveControls,
            onEndLive = viewModel::endLiveRoom,
            onSendLiveMessage = viewModel::sendLiveMessage,
            onBack = { showGoLiveScreen = false }
        )
        return
    }

    val liveRoomId = activeLiveRoomId
    if (liveRoomId != null) {
        val liveRoomFlow = remember(liveRoomId) { viewModel.observeLiveRoom(liveRoomId) }
        val liveMessagesFlow = remember(liveRoomId) { viewModel.observeLiveMessages(liveRoomId) }
        val room by liveRoomFlow.collectAsStateWithLifecycle(initialValue = null)
        val liveMessages by liveMessagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())

        LiveRoomScreen(
            room = room,
            messages = liveMessages,
            currentUserId = uid,
            isAdmin = isAdmin,
            isSuspended = myProfile.suspended,
            onEnterViewer = { viewModel.enterLiveRoomAsViewer(liveRoomId) },
            onLeaveViewer = { viewModel.leaveLiveRoomAsViewer(liveRoomId) },
            onSendReaction = { viewModel.sendLiveReaction(liveRoomId) },
            onSendMessage = { text, onSent -> viewModel.sendLiveMessage(liveRoomId, text, onSent) },
            onForceEndStream = { viewModel.endLiveRoom(liveRoomId) },
            onHostClick = { hostUid ->
                activeLiveRoomId = null
                openAuthorProfile(hostUid)
            },
            onBack = { activeLiveRoomId = null }
        )
        return
    }

    if (activeChatRecipient != null) {
        val convId = remember(uid, activeChatRecipient.uid) {
            conversationIdBetween(uid, activeChatRecipient.uid)
        }
        val chatMessagesFlow = remember(convId) {
            viewModel.observeMessagesFor(convId)
        }
        val chatMessages by chatMessagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())

        ChatScreen(
            currentUserId = uid,
            recipient = activeChatRecipient,
            messages = chatMessages,
            isSending = isSaving,
            onBack = { activeChatFallbackProfile = null },
            onProfileClick = { target ->
                activeChatFallbackProfile = null
                selectedProfileUid = target.uid
            },
            onSendMessage = { text, localImgUri, onDone ->
                viewModel.sendDirectMessage(
                    recipient = activeChatRecipient,
                    text = text,
                    localImageUri = localImgUri
                ) { onDone() }
            },
            onDeleteMessage = { msgId ->
                viewModel.deleteDirectMessage(convId, msgId)
            },
            snackbarHostState = snackbarHostState
        )
        return
    }

    if (selectedPost != null) {
        val commentsFlow = remember(selectedPost.id, selectedPost.visibility, selectedPost.allowedViewerIds) {
            viewModel.observeCommentsForPost(selectedPost)
        }
        val comments by commentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

        PostDetailScreen(
            post = selectedPost,
            currentUserId = uid,
            comments = comments,
            isBookmarked = selectedPost.id in bookmarkIds,
            isAmened = selectedPost.id in amenIds,
            isAdmin = isAdmin,
            onBack = { selectedPostId = null },
            onAuthorClick = openAuthorProfile,
            onToggleAmen = { viewModel.toggleAmen(selectedPost.id) },
            onToggleBookmark = { viewModel.toggleBookmark(selectedPost.id) },
            onSharePost = { shareAction(selectedPost) },
            onShareText = { CardShareHelper.sharePostText(context, selectedPost) },
            onEditClick = {
                editingPost = selectedPost
                showComposer = true
            },
            onDeletePost = { viewModel.deletePost(selectedPost.id) },
            onAddComment = { text, onSuccess ->
                viewModel.addComment(selectedPost, text, onSuccess)
            },
            onDeleteComment = { commentId ->
                viewModel.deleteComment(selectedPost.id, commentId)
            }
        )
        return
    }

    if (selectedProfile != null) {
        val connection = remember(selectedProfile.uid, friendConnections) {
            friendConnections.firstOrNull { it.otherUid(uid) == selectedProfile.uid }
        }
        val profileVisiblePosts = remember(isAdmin, allVisiblePosts, adminAllPosts) {
            if (isAdmin) (allVisiblePosts + adminAllPosts).distinctBy { it.id }
            else allVisiblePosts
        }
        UserProfileDialogScreen(
            currentUserId = uid,
            isAdmin = isAdmin,
            profile = selectedProfile,
            connection = connection,
            visiblePosts = profileVisiblePosts,
            bookmarkIds = bookmarkIds,
            amenIds = amenIds,
            onBack = { selectedProfileUid = null },
            onMessageClick = { target ->
                selectedProfileUid = null
                activeChatFallbackProfile = target
            },
            onSendRequest = { viewModel.sendFriendRequest(selectedProfile) },
            onAcceptRequest = viewModel::acceptFriendRequest,
            onRemoveConnection = viewModel::removeFriendConnection,
            onPostClick = { post ->
                selectedProfileUid = null
                selectedPostId = post.id
            },
            onToggleAmen = viewModel::toggleAmen,
            onToggleBookmark = viewModel::toggleBookmark,
            onSharePost = shareAction,
            onDeletePost = viewModel::deletePost,
            onDeleteAllPostsByAccount = viewModel::deleteAllPostsByAccount,
            onSetAccountSuspended = viewModel::setAccountSuspended,
            onSetAccountOfficial = viewModel::setAccountOfficialCreator,
            userBadges = badgesByUid[selectedProfile.uid].orEmpty(),
            isSavingGrowth = isSavingGrowth,
            onAwardBadge = { recipient, badgeKey, title, reason, onDone ->
                growthViewModel.awardBadge(
                    recipient = recipient,
                    badgeKey = badgeKey,
                    title = title,
                    reason = reason,
                    awardedByName = myProfile.displayName.ifBlank { "TGFY Sovereign" },
                    onDone = onDone
                )
            },
            onRevokeBadge = growthViewModel::revokeBadge,
            snackbarHostState = snackbarHostState
        )
        return
    }

    if (showSovereignControl && isAdmin) {
        SovereignAdminScreen(
            currentUserId = uid,
            isBootstrappedAdmin = viewModel.isBootstrappedAdmin,
            profiles = discoverableProfiles,
            allPosts = adminAllPosts,
            allLiveRooms = adminAllLiveRooms,
            coCreators = coCreators,
            onBack = {
                showSovereignControl = false
                sovereignInitialTab = SovereignTab.ACCOUNTS
            },
            onInspectProfile = { profile -> selectedProfileUid = profile.uid },
            onOpenPost = { post -> selectedPostId = post.id },
            onDeletePost = viewModel::deletePost,
            onToggleFeatured = viewModel::toggleFeatured,
            onDeleteAllPostsByAccount = viewModel::deleteAllPostsByAccount,
            onSetAccountSuspended = viewModel::setAccountSuspended,
            onSetAccountOfficial = viewModel::setAccountOfficialCreator,
            onForceEndLiveRoom = { id -> viewModel.endLiveRoom(id) },
            onAddCoCreator = viewModel::addCoCreator,
            onRemoveCoCreator = viewModel::removeCoCreator,
            appUpdateConfig = appUpdateConfig,
            appUpdates = appUpdates,
            initialTab = sovereignInitialTab,
            onOpenUpdatesDashboard = {
                showSovereignControl = false
                showUpdatesDashboard = true
            },
            onPublishAppUpdate = { code, name, title, notes, url, alsoPostToFeed ->
                viewModel.publishAppUpdate(
                    versionCode = code,
                    versionName = name,
                    title = title,
                    releaseNotes = notes,
                    downloadUrl = url,
                    alsoPostToFeed = alsoPostToFeed
                )
            },
            onDeleteAppUpdate = viewModel::deleteAppUpdate,
            allBadges = allBadges,
            badgesByUid = badgesByUid,
            isSavingGrowth = isSavingGrowth,
            onAwardBadge = { recipient, badgeKey, title, reason, onDone ->
                growthViewModel.awardBadge(
                    recipient = recipient,
                    badgeKey = badgeKey,
                    title = title,
                    reason = reason,
                    awardedByName = myProfile.displayName.ifBlank { "TGFY Sovereign" },
                    onDone = onDone
                )
            },
            onRevokeBadge = growthViewModel::revokeBadge
        )
        return
    }

    if (showUpdatesDashboard) {
        UpdatesDashboardScreen(
            currentVersionName = appliedVersionName,
            currentVersionCode = appliedVersionCode,
            latestConfig = appUpdateConfig,
            updateHistory = appUpdates,
            isAdmin = isAdmin,
            onBack = { showUpdatesDashboard = false },
            onApplyLocalUpdate = { newCode, newName ->
                val targetName = newName.ifBlank { appliedVersionName }
                LocalUpdateState.markUpdateApplied(context, newCode, targetName)
                appliedVersionCode = maxOf(appliedVersionCode, newCode.toInt())
                appliedVersionName = targetName
                scope.launch {
                    snackbarHostState.showSnackbar("Updated locally to v$targetName")
                }
            },
            onOpenSovereignUpdateTab = {
                showUpdatesDashboard = false
                sovereignInitialTab = SovereignTab.UPDATE
                showSovereignControl = true
            },
            onDeleteUpdate = viewModel::deleteAppUpdate,
            snackbarHostState = snackbarHostState
        )
        return
    }

    if (showGrowthHub) {
        GrowthHubScreen(
            myProfile = myProfile,
            isAdmin = isAdmin,
            habits = habits,
            challenges = challenges,
            joinedMarkers = joinedMarkers,
            badgesByUid = badgesByUid,
            rankSummary = rankSummary,
            selectedChallengeParticipants = selectedChallengeParticipants,
            isSaving = isSavingGrowth,
            initialTab = growthHubInitialTab,
            snackbarHostState = snackbarHostState,
            onBack = { showGrowthHub = false },
            onSelectChallengeDetails = growthViewModel::selectChallengeForDetails,
            onCreateHabit = growthViewModel::createHabit,
            onCheckInHabit = growthViewModel::checkInHabit,
            onDeleteHabit = growthViewModel::deleteHabit,
            onHostChallenge = { title, description, category, durationDays, onDone ->
                growthViewModel.createChallenge(
                    hostProfile = myProfile,
                    hostOfficial = myProfile.officialCreator || isAdmin,
                    title = title,
                    description = description,
                    category = category,
                    durationDays = durationDays,
                    onDone = onDone
                )
            },
            onJoinChallenge = { challengeId ->
                growthViewModel.joinChallenge(challengeId, myProfile)
            },
            onCheckInChallenge = { challengeId ->
                growthViewModel.checkInChallenge(challengeId, myProfile)
            },
            onEndChallenge = growthViewModel::endChallenge,
            onDeleteChallenge = growthViewModel::deleteChallenge,
            onAwardBadge = { recipient, badgeKey, title, reason, onDone ->
                growthViewModel.awardBadge(
                    recipient = recipient,
                    badgeKey = badgeKey,
                    title = title,
                    reason = reason,
                    awardedByName = myProfile.displayName.ifBlank { "TGFY Sovereign" },
                    onDone = onDone
                )
            }
        )
        return
    }

    if (showSavedOverlay) {
        SavedScreen(
            allVisiblePosts = allVisiblePosts,
            currentUserId = uid,
            isAdmin = isAdmin,
            bookmarkIds = bookmarkIds,
            amenIds = amenIds,
            onBack = { showSavedOverlay = false },
            onAuthorClick = openAuthorProfile,
            onPostClick = { selectedPostId = it.id },
            onToggleAmen = viewModel::toggleAmen,
            onToggleBookmark = viewModel::toggleBookmark,
            onSharePost = shareAction,
            onDeletePost = viewModel::deletePost
        )
        return
    }

    val visibleTabs = AppTab.entries
    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
    val railItemColors = NavigationRailItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    AsyncDrawableImage(
                        resId = R.drawable.tgfy_monogram_logo_bw,
                        contentDescription = "TGFY Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), CircleShape)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    visibleTabs.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            colors = railItemColors,
                            icon = {
                                TabIcon(
                                    tab = tab,
                                    selected = selected,
                                    badgeCount = when (tab) {
                                        AppTab.FRIENDS -> incomingRequestCount
                                        AppTab.WATCH -> liveRooms.size
                                        else -> 0
                                    }
                                )
                            },
                            label = { Text(tabLabel(tab)) },
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AsyncDrawableImage(
                                        resId = R.drawable.tgfy_monogram_logo_bw,
                                        contentDescription = "TGFY Brand Icon",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .border(
                                                BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                                CircleShape
                                            )
                                    )
                                    Column {
                                        Text(
                                            text = "TGFY",
                                            style = MaterialTheme.typography.titleLarge,
                                            letterSpacing = 2.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = if (isAdmin) "OFFICIAL CREATOR" else "@${myProfile.handle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isAdmin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = {
                                        growthHubInitialTab = GrowthHubTab.HABITS
                                        showGrowthHub = true
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("top_bar_growth_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = "Growth Hub",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (isAdmin) {
                                    IconButton(
                                        onClick = {
                                            sovereignInitialTab = SovereignTab.ACCOUNTS
                                            showSovereignControl = true
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("top_bar_sovereign_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AdminPanelSettings,
                                            contentDescription = "Sovereign App Control",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showUpdatesDashboard = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("top_bar_update_button")
                                ) {
                                    if (hasNewAppUpdate) {
                                        BadgedBox(
                                            badge = { Badge() }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.SystemUpdate,
                                                contentDescription = "App Update Available",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.SystemUpdate,
                                            contentDescription = "Check for App Update",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showSavedOverlay = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("top_bar_saved_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.BookmarkBorder,
                                        contentDescription = "Saved Posts",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (myProfile.isPrivateAccount()) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Private Account active",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .padding(end = 4.dp)
                                            .size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { currentTab = AppTab.PROFILE },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("profile_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AccountCircle,
                                        contentDescription = "Your Profile and Privacy",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    }
                },
                floatingActionButton = {
                    if ((currentTab == AppTab.FEED || currentTab == AppTab.PROFILE) && !(myProfile.suspended && !isAdmin)) {
                        FloatingActionButton(
                            onClick = {
                                editingPost = null
                                composerDefaultType = PostType.SCRIPTURE_CARD
                                showComposer = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_create_post")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Create new post"
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        Column {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            NavigationBar(
                                windowInsets = WindowInsets.navigationBars,
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                visibleTabs.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        colors = navItemColors,
                                        icon = {
                                            TabIcon(
                                                tab = tab,
                                                selected = selected,
                                                badgeCount = when (tab) {
                                                    AppTab.FRIENDS -> incomingRequestCount
                                                    AppTab.WATCH -> liveRooms.size
                                                    else -> 0
                                                }
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tabLabel(tab),
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentTab) {
                        AppTab.FEED -> FeedScreen(
                            feedState = filteredFeedState,
                            feedScope = feedScope,
                            currentUserId = uid,
                            isAdmin = isAdmin,
                            bookmarkIds = bookmarkIds,
                            amenIds = amenIds,
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            onFeedScopeSelected = viewModel::selectFeedScope,
                            onSearchChange = viewModel::updateSearchQuery,
                            onCategorySelected = viewModel::selectCategory,
                            onAuthorClick = openAuthorProfile,
                            onPostClick = { selectedPostId = it.id },
                            onToggleAmen = viewModel::toggleAmen,
                            onToggleBookmark = viewModel::toggleBookmark,
                            onSharePost = shareAction,
                            onDeletePost = viewModel::deletePost,
                            appUpdateConfig = appUpdateConfig,
                            currentVersionCode = appliedVersionCode,
                            onOpenAppUpdate = { showUpdatesDashboard = true },
                            rankSummary = rankSummary,
                            bestStreak = bestStreak,
                            activeChallengeCount = activeChallengeCount,
                            onOpenGrowthHub = { tab ->
                                growthHubInitialTab = tab
                                showGrowthHub = true
                            }
                        )

                        AppTab.WATCH -> WatchScreen(
                            shortVideoPosts = shortVideoPosts,
                            liveRooms = liveRooms,
                            currentUserId = uid,
                            isAdmin = isAdmin,
                            isSuspended = myProfile.suspended,
                            bookmarkIds = bookmarkIds,
                            amenIds = amenIds,
                            onGoLive = { showGoLiveScreen = true },
                            onUploadShortVideo = {
                                editingPost = null
                                composerDefaultType = PostType.MEDIA
                                showComposer = true
                            },
                            onJoinLiveRoom = { room -> activeLiveRoomId = room.id },
                            onForceEndLiveRoom = { id -> viewModel.endLiveRoom(id) },
                            onAuthorClick = openAuthorProfile,
                            onPostClick = { selectedPostId = it.id },
                            onToggleAmen = viewModel::toggleAmen,
                            onToggleBookmark = viewModel::toggleBookmark,
                            onSharePost = shareAction,
                            onDeletePost = viewModel::deletePost
                        )

                        AppTab.FRIENDS -> FriendsScreen(
                            currentUserId = uid,
                            profiles = discoverableProfiles,
                            connections = friendConnections,
                            onProfileClick = { profile -> selectedProfileUid = profile.uid },
                            onMessageClick = { target -> activeChatFallbackProfile = target },
                            onSendRequest = viewModel::sendFriendRequest,
                            onAcceptRequest = viewModel::acceptFriendRequest,
                            onDeclineRequest = viewModel::declineFriendRequest,
                            onRemoveConnection = viewModel::removeFriendConnection
                        )

                        AppTab.MESSAGES -> MessagesScreen(
                            currentUserId = uid,
                            conversations = conversations,
                            profiles = discoverableProfiles,
                            acceptedFriendUids = acceptedFriendUids,
                            onOpenChat = { target -> activeChatFallbackProfile = target }
                        )

                        AppTab.PROFILE -> ProfileScreen(
                            myProfile = myProfile,
                            friendCount = acceptedFriendUids.size,
                            myPostsState = myPostsState,
                            bookmarkIds = bookmarkIds,
                            amenIds = amenIds,
                            isAdmin = isAdmin,
                            isBootstrappedAdmin = viewModel.isBootstrappedAdmin,
                            coCreators = coCreators,
                            isSaving = isSaving,
                            onCreatePost = {
                                editingPost = null
                                composerDefaultType = PostType.SCRIPTURE_CARD
                                showComposer = true
                            },
                            onEditPost = { post ->
                                editingPost = post
                                showComposer = true
                            },
                            onOpenPost = { post -> selectedPostId = post.id },
                            onToggleVisibility = viewModel::togglePostVisibility,
                            onToggleFeatured = viewModel::toggleFeatured,
                            onDeletePost = viewModel::deletePost,
                            onToggleAmen = viewModel::toggleAmen,
                            onToggleBookmark = viewModel::toggleBookmark,
                            onSharePost = shareAction,
                            onSetPrivateAccount = viewModel::setPrivateAccount,
                            onUpdateProfile = viewModel::updateMyProfile,
                            onAddCoCreator = viewModel::addCoCreator,
                            onRemoveCoCreator = viewModel::removeCoCreator,
                            onOpenSavedPosts = { showSavedOverlay = true },
                            onOpenSovereignControl = {
                                sovereignInitialTab = SovereignTab.ACCOUNTS
                                showSovereignControl = true
                            },
                            onSignOut = onSignOut,
                            appUpdateConfig = appUpdateConfig,
                            currentVersionCode = appliedVersionCode,
                            onOpenAppUpdate = { showUpdatesDashboard = true },
                            rankSummary = rankSummary,
                            myBadges = badgesByUid[uid].orEmpty(),
                            onOpenGrowthHub = { tab ->
                                growthHubInitialTab = tab
                                showGrowthHub = true
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(tab: AppTab, selected: Boolean, badgeCount: Int = 0) {
    val icon = when (tab) {
        AppTab.FEED -> if (selected) Icons.Filled.AutoStories else Icons.Outlined.AutoStories
        AppTab.WATCH -> if (selected) Icons.Filled.PlayCircle else Icons.Outlined.PlayCircleOutline
        AppTab.FRIENDS -> if (selected) Icons.Filled.Group else Icons.Outlined.Group
        AppTab.MESSAGES -> if (selected) Icons.AutoMirrored.Filled.Chat else Icons.AutoMirrored.Outlined.Chat
        AppTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
    }
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text(badgeCount.toString()) }
            }
        ) {
            Icon(imageVector = icon, contentDescription = tabLabel(tab))
        }
    } else {
        Icon(imageVector = icon, contentDescription = tabLabel(tab))
    }
}

@Composable
private fun tabLabel(tab: AppTab): String = when (tab) {
    AppTab.FEED -> stringResource(R.string.tab_feed)
    AppTab.WATCH -> stringResource(R.string.tab_watch)
    AppTab.FRIENDS -> stringResource(R.string.tab_friends)
    AppTab.MESSAGES -> stringResource(R.string.tab_messages)
    AppTab.PROFILE -> stringResource(R.string.tab_profile)
}
