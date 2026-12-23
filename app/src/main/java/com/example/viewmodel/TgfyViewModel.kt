package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountPrivacy
import com.example.data.AdminMember
import com.example.data.AppUpdateConfig
import com.example.data.AppUpdateEntry
import com.example.data.ChatConversation
import com.example.data.ChatMessage
import com.example.data.FetchedSiteMetadata
import com.example.data.FriendConnection
import com.example.data.FriendStatus
import com.example.data.LiveChatMessage
import com.example.data.LiveRoom
import com.example.data.LiveRoomStatus
import com.example.data.MediaKind
import com.example.data.PassageCategory
import com.example.data.PassageFontStyle
import com.example.data.PassageOrnament
import com.example.data.PassageTextAlign
import com.example.data.PassageTheme
import com.example.data.PostComment
import com.example.data.PostDraftInput
import com.example.data.PostType
import com.example.data.PostVisibility
import com.example.data.SiteMetadataFetcher
import com.example.data.SocialPost
import com.example.data.StartLiveInput
import com.example.data.TgfyRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.sanitizeHandle
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FeedScope(val label: String) {
    FOR_YOU("For You"),
    FRIENDS("Friends")
}

@OptIn(ExperimentalCoroutinesApi::class)
class TgfyViewModel(
    private val repository: TgfyRepository,
    val currentUserId: String,
    private val userEmail: String?,
    private val userDisplayName: String,
    private val isEmailVerified: Boolean
) : ViewModel() {

    val isBootstrappedAdmin: Boolean = repository.isBootstrappedAdmin(userEmail, isEmailVerified)

    val isAdmin: StateFlow<Boolean> = repository.observeIsAdmin(
        uid = currentUserId,
        email = userEmail,
        isEmailVerified = isEmailVerified
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = isBootstrappedAdmin
    )

    val myProfile: StateFlow<UserProfile> = repository.observeMyProfile(currentUserId)
        .map { profile ->
            profile ?: UserProfile(
                id = currentUserId,
                uid = currentUserId,
                displayName = userDisplayName.ifBlank { "TGFY Member" },
                handle = sanitizeHandle(userDisplayName, currentUserId),
                accountPrivacy = AccountPrivacy.PUBLIC.raw,
                officialCreator = isBootstrappedAdmin
            )
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(
                UserProfile(
                    id = currentUserId,
                    uid = currentUserId,
                    displayName = userDisplayName.ifBlank { "TGFY Member" },
                    handle = sanitizeHandle(userDisplayName, currentUserId)
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserProfile(
                id = currentUserId,
                uid = currentUserId,
                displayName = userDisplayName.ifBlank { "TGFY Member" },
                handle = sanitizeHandle(userDisplayName, currentUserId),
                officialCreator = isBootstrappedAdmin
            )
        )

    val discoverableProfiles: StateFlow<List<UserProfile>> = repository.observeDiscoverableProfiles()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val friendConnections: StateFlow<List<FriendConnection>> = repository.observeFriendConnections(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val acceptedFriendUids: StateFlow<Set<String>> = friendConnections
        .map { list ->
            list.filter { it.statusEnum() == FriendStatus.ACCEPTED }
                .map { it.otherUid(currentUserId) }
                .toSet()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet()
        )

    val publicPostsState: StateFlow<UiState<List<SocialPost>>> = repository.observePublicPosts()
        .map<List<SocialPost>, UiState<List<SocialPost>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing public posts", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load community feed"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val friendsAccessiblePosts: StateFlow<List<SocialPost>> = repository.observeFriendsAccessiblePosts(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val myPostsState: StateFlow<UiState<List<SocialPost>>> = repository.observeMyPosts(currentUserId)
        .map<List<SocialPost>, UiState<List<SocialPost>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Failed to load your posts"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val allVisiblePosts: StateFlow<List<SocialPost>> = combine(
        publicPostsState,
        friendsAccessiblePosts,
        myPostsState
    ) { pubState, friendList, myState ->
        val pubList = (pubState as? UiState.Success)?.data ?: emptyList()
        val myList = (myState as? UiState.Success)?.data ?: emptyList()
        (pubList + friendList + myList)
            .filter { it.visibilityEnum() != PostVisibility.DRAFT || it.authorId == currentUserId }
            .distinctBy { it.id }
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val bookmarkIds: StateFlow<Set<String>> = repository.observeBookmarkIds(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet()
        )

    val amenIds: StateFlow<Set<String>> = repository.observeAmenIds(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet()
        )

    val coCreators: StateFlow<List<AdminMember>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else repository.observeAdmins().catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val conversations: StateFlow<List<ChatConversation>> = repository.observeConversations(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    private val publicLiveRoomsFlow: Flow<List<LiveRoom>> = repository.observePublicLiveRooms()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }

    private val accessibleLiveRoomsFlow: Flow<List<LiveRoom>> = repository.observeAccessibleLiveRooms(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }

    val liveRooms: StateFlow<List<LiveRoom>> = combine(
        publicLiveRoomsFlow,
        accessibleLiveRoomsFlow
    ) { pubRooms, friendRooms ->
        (pubRooms + friendRooms)
            .distinctBy { it.id }
            .filter { it.statusEnum() == LiveRoomStatus.LIVE }
            .sortedByDescending { it.startedAt ?: Timestamp(0, 0) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val adminAllPosts: StateFlow<List<SocialPost>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else repository.observeAllPostsForAdmin().catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val adminAllLiveRooms: StateFlow<List<LiveRoom>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else repository.observeAllLiveRoomsForAdmin().catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val shortVideoPosts: StateFlow<List<SocialPost>> = allVisiblePosts
        .map { posts ->
            posts.filter { post ->
                post.visibilityEnum() != PostVisibility.DRAFT &&
                    post.postTypeEnum() == PostType.MEDIA &&
                    post.mediaKindEnum() == MediaKind.VIDEO &&
                    post.mediaUrl.isNotBlank()
            }.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    private val _feedScope = MutableStateFlow(FeedScope.FOR_YOU)
    val feedScope: StateFlow<FeedScope> = _feedScope.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<PassageCategory?>(null)
    val selectedCategory: StateFlow<PassageCategory?> = _selectedCategory.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _uploadProgress = MutableStateFlow<Float?>(null)
    val uploadProgress: StateFlow<Float?> = _uploadProgress.asStateFlow()

    private val _isFetchingSite = MutableStateFlow(false)
    val isFetchingSite: StateFlow<Boolean> = _isFetchingSite.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val messages = _messages.asSharedFlow()

    val filteredFeedState: StateFlow<UiState<List<SocialPost>>> = combine(
        publicPostsState,
        friendsAccessiblePosts,
        acceptedFriendUids,
        _feedScope,
        combine(_searchQuery, _selectedCategory) { q, c -> q to c }
    ) { pubState, friendPosts, friendUids, scope, filterPair ->
        val (query, category) = filterPair
        if (pubState is UiState.Loading && friendPosts.isEmpty()) {
            return@combine UiState.Loading
        }
        if (pubState is UiState.Error && scope == FeedScope.FOR_YOU) {
            return@combine pubState
        }
        val pubPosts = (pubState as? UiState.Success)?.data ?: emptyList()

        val baseList = when (scope) {
            FeedScope.FOR_YOU -> {
                // Public posts + friends-only posts you're allowed to see
                (pubPosts + friendPosts.filter { it.visibilityEnum() == PostVisibility.FRIENDS })
                    .distinctBy { it.id }
                    .sortedWith(
                        compareByDescending<SocialPost> { it.featured }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
            }
            FeedScope.FRIENDS -> {
                (pubPosts + friendPosts)
                    .distinctBy { it.id }
                    .filter {
                        it.visibilityEnum() != PostVisibility.DRAFT &&
                            (it.authorId in friendUids || it.authorId == currentUserId)
                    }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
        }

        val trimmed = query.trim()
        val filtered = baseList.filter { post ->
            val matchesCategory = category == null || post.categoryEnum() == category
            val matchesQuery = trimmed.isEmpty() ||
                post.reference.contains(trimmed, ignoreCase = true) ||
                post.verseText.contains(trimmed, ignoreCase = true) ||
                post.devotionalNote.contains(trimmed, ignoreCase = true) ||
                post.authorName.contains(trimmed, ignoreCase = true) ||
                post.authorHandle.contains(trimmed, ignoreCase = true) ||
                post.siteTitle.contains(trimmed, ignoreCase = true) ||
                post.siteUrl.contains(trimmed, ignoreCase = true)
            matchesCategory && matchesQuery
        }
        UiState.Success(filtered)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                uid = currentUserId,
                displayName = userDisplayName,
                isOfficial = isBootstrappedAdmin
            )
        }
        // Automatically keep private-account posts' allowedViewerIds synced with accepted friends
        viewModelScope.launch {
            acceptedFriendUids
                .collect { friendUids ->
                    repository.syncFriendViewersOnMyPosts(currentUserId, friendUids)
                }
        }
    }

    fun selectFeedScope(scope: FeedScope) {
        _feedScope.value = scope
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: PassageCategory?) {
        _selectedCategory.value = category
    }

    fun observeCommentsForPost(post: SocialPost): Flow<List<PostComment>> =
        repository.observeComments(post, currentUserId).catch { emit(emptyList()) }

    fun fetchSiteMetadata(url: String, onResult: (FetchedSiteMetadata) -> Unit) {
        if (_isFetchingSite.value) return
        viewModelScope.launch {
            _isFetchingSite.value = true
            val result = SiteMetadataFetcher.fetchFromSite(url)
            _isFetchingSite.value = false
            result.onSuccess { meta ->
                onResult(meta)
                _messages.tryEmit("Imported preview from site")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Couldn't read site preview; enter details below")
            }
        }
    }

    fun savePost(input: PostDraftInput, onComplete: () -> Unit) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            _uploadProgress.value = if (input.localMediaUri.isNotBlank()) 0f else null
            val result = repository.savePost(
                input = input,
                authorProfile = myProfile.value,
                friendUids = acceptedFriendUids.value,
                isAdmin = isAdmin.value,
                onUploadProgress = { progress -> _uploadProgress.value = progress }
            )
            _isSaving.value = false
            _uploadProgress.value = null
            result.onSuccess {
                val msg = when (input.visibility) {
                    PostVisibility.DRAFT -> "Saved as draft"
                    PostVisibility.FRIENDS -> "Shared with your friends"
                    PostVisibility.PUBLIC -> "Posted to TGFY community!"
                }
                _messages.tryEmit(msg)
                onComplete()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to publish post")
            }
        }
    }

    fun togglePostVisibility(post: SocialPost) {
        val nextVisibility = when (post.visibilityEnum()) {
            PostVisibility.DRAFT -> if (myProfile.value.isPrivateAccount()) PostVisibility.FRIENDS else PostVisibility.PUBLIC
            PostVisibility.PUBLIC, PostVisibility.FRIENDS -> PostVisibility.DRAFT
        }
        viewModelScope.launch {
            repository.updatePostVisibility(
                postId = post.id,
                visibility = nextVisibility,
                uid = currentUserId,
                friendUids = acceptedFriendUids.value
            ).onSuccess {
                _messages.tryEmit(
                    if (nextVisibility == PostVisibility.DRAFT) "Moved to drafts"
                    else "Published!"
                )
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Unable to update post visibility")
            }
        }
    }

    fun toggleFeatured(post: SocialPost) {
        viewModelScope.launch {
            repository.setPostFeatured(post.id, !post.featured)
                .onSuccess {
                    _messages.tryEmit(if (!post.featured) "Pinned as Featured" else "Unfeatured")
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Failed to update featured status")
                }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId)
                .onSuccess { _messages.tryEmit("Post deleted") }
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Failed to delete post") }
        }
    }

    fun toggleBookmark(postId: String) {
        val currentlyBookmarked = postId in bookmarkIds.value
        viewModelScope.launch {
            repository.toggleBookmark(currentUserId, postId, currentlyBookmarked)
                .onSuccess {
                    _messages.tryEmit(if (currentlyBookmarked) "Removed from Saved" else "Saved to your collection")
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Unable to update bookmark")
                }
        }
    }

    fun toggleAmen(postId: String) {
        val currentlyAmened = postId in amenIds.value
        viewModelScope.launch {
            repository.toggleAmen(currentUserId, postId, currentlyAmened)
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Unable to record reaction")
                }
        }
    }

    fun addComment(post: SocialPost, text: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.addComment(post, myProfile.value, text)
                .onSuccess {
                    onSuccess()
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Unable to post comment")
                }
        }
    }

    fun deleteComment(postId: String, commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(postId, commentId)
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Unable to delete comment") }
        }
    }

    fun updateMyProfile(
        displayName: String,
        handle: String,
        bio: String,
        websiteUrl: String,
        privacy: AccountPrivacy,
        onSuccess: () -> Unit = {}
    ) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateProfile(
                uid = currentUserId,
                displayName = displayName,
                handle = handle,
                bio = bio,
                websiteUrl = websiteUrl,
                privacy = privacy,
                friendUids = acceptedFriendUids.value
            )
            _isSaving.value = false
            result.onSuccess {
                _messages.tryEmit(
                    if (privacy == AccountPrivacy.PRIVATE) "Account set to Private (Friends Only)"
                    else "Profile updated"
                )
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to update profile")
            }
        }
    }

    fun setPrivateAccount(privateEnabled: Boolean) {
        val profile = myProfile.value
        val nextPrivacy = if (privateEnabled) AccountPrivacy.PRIVATE else AccountPrivacy.PUBLIC
        if (profile.privacyEnum() == nextPrivacy) return
        updateMyProfile(
            displayName = profile.displayName,
            handle = profile.handle,
            bio = profile.bio,
            websiteUrl = profile.websiteUrl,
            privacy = nextPrivacy
        )
    }

    fun sendFriendRequest(target: UserProfile) {
        viewModelScope.launch {
            repository.sendFriendRequest(myProfile.value, target)
                .onSuccess { _messages.tryEmit("Friend request sent to ${target.displayName}") }
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Could not send request") }
        }
    }

    fun acceptFriendRequest(connectionId: String) {
        viewModelScope.launch {
            repository.respondToFriendRequest(connectionId, accept = true)
                .onSuccess { _messages.tryEmit("You are now friends!") }
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Failed to accept request") }
        }
    }

    fun declineFriendRequest(connectionId: String) {
        viewModelScope.launch {
            repository.respondToFriendRequest(connectionId, accept = false)
                .onSuccess { _messages.tryEmit("Request declined") }
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Failed to decline request") }
        }
    }

    fun removeFriendConnection(connectionId: String, wasFriend: Boolean) {
        viewModelScope.launch {
            repository.removeFriendConnection(connectionId)
                .onSuccess {
                    _messages.tryEmit(if (wasFriend) "Removed from friends" else "Request cancelled")
                }
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Action failed") }
        }
    }

    fun addCoCreator(uid: String, email: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.addCoCreator(uid, email)
                .onSuccess {
                    _messages.tryEmit("Co-creator added")
                    onSuccess()
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Unable to add co-creator")
                }
        }
    }

    fun removeCoCreator(uid: String) {
        viewModelScope.launch {
            repository.removeCoCreator(uid)
                .onSuccess { _messages.tryEmit("Co-creator removed") }
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Unable to remove co-creator") }
        }
    }

    fun observeMessagesFor(conversationId: String): Flow<List<ChatMessage>> =
        repository.observeMessages(conversationId, currentUserId).catch { emit(emptyList()) }

    fun sendDirectMessage(
        recipient: UserProfile,
        text: String,
        localImageUri: String = "",
        onSuccess: (String) -> Unit = {}
    ) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.sendDirectMessage(
                fromProfile = myProfile.value,
                toProfile = recipient,
                text = text,
                localImageUri = localImageUri
            )
            _isSaving.value = false
            result.onSuccess { convId ->
                onSuccess(convId)
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Unable to send message")
            }
        }
    }

    fun deleteDirectMessage(conversationId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteDirectMessage(conversationId, messageId)
                .onFailure { err -> _messages.tryEmit(err.localizedMessage ?: "Unable to delete message") }
        }
    }

    // --- LIVE STREAMING ---

    fun observeLiveRoom(roomId: String): Flow<LiveRoom?> =
        repository.observeLiveRoom(roomId).catch { emit(null) }

    fun observeLiveMessages(roomId: String): Flow<List<LiveChatMessage>> =
        repository.observeLiveMessages(roomId).catch { emit(emptyList()) }

    fun startLiveRoom(input: StartLiveInput, onStarted: (String) -> Unit) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.startLiveRoom(
                input = input,
                hostProfile = myProfile.value,
                friendUids = acceptedFriendUids.value,
                isAdmin = isAdmin.value
            )
            _isSaving.value = false
            result.onSuccess { roomId ->
                _messages.tryEmit("You are now LIVE on TGFY!")
                onStarted(roomId)
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Unable to start live stream")
            }
        }
    }

    fun pushLiveFrame(roomId: String, frameDataUrl: String, isMuted: Boolean) {
        viewModelScope.launch {
            repository.updateLiveFrame(roomId, frameDataUrl, isMuted)
        }
    }

    fun updateLiveControls(roomId: String, isMuted: Boolean? = null, pinnedVerse: String? = null) {
        viewModelScope.launch {
            repository.updateLiveRoomControls(roomId, isMuted = isMuted, pinnedVerse = pinnedVerse)
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Unable to update broadcast settings")
                }
        }
    }

    fun endLiveRoom(roomId: String, onEnded: () -> Unit = {}) {
        viewModelScope.launch {
            repository.endLiveRoom(roomId)
                .onSuccess {
                    _messages.tryEmit("Live broadcast ended")
                    onEnded()
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Unable to end live stream")
                }
        }
    }

    fun enterLiveRoomAsViewer(roomId: String) {
        viewModelScope.launch {
            repository.adjustLiveViewerCount(roomId, +1L)
        }
    }

    fun leaveLiveRoomAsViewer(roomId: String) {
        viewModelScope.launch {
            repository.adjustLiveViewerCount(roomId, -1L)
        }
    }

    fun sendLiveReaction(roomId: String) {
        viewModelScope.launch {
            repository.sendLiveReaction(roomId)
        }
    }

    fun sendLiveMessage(roomId: String, text: String, onSent: () -> Unit) {
        viewModelScope.launch {
            repository.sendLiveMessage(roomId, myProfile.value, text)
                .onSuccess { onSent() }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Unable to send live chat")
                }
        }
    }

    // --- SOVEREIGN ADMIN MODERATION ---

    fun setAccountSuspended(targetProfile: UserProfile, suspended: Boolean) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            repository.setAccountSuspended(targetProfile.uid, suspended)
                .onSuccess {
                    _messages.tryEmit(
                        if (suspended) "@${targetProfile.handle} suspended"
                        else "@${targetProfile.handle} restored"
                    )
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Unable to update account status")
                }
        }
    }

    fun setAccountOfficialCreator(targetProfile: UserProfile, official: Boolean) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            repository.setAccountOfficialCreator(targetProfile.uid, official)
                .onSuccess {
                    _messages.tryEmit(
                        if (official) "@${targetProfile.handle} verified as TGFY Creator"
                        else "Verified badge removed from @${targetProfile.handle}"
                    )
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Unable to update verification badge")
                }
        }
    }

    fun deleteAllPostsByAccount(targetProfile: UserProfile) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            repository.deleteAllPostsByAccount(targetProfile.uid)
                .onSuccess { count ->
                    _messages.tryEmit("Deleted $count post${if (count == 1) "" else "s"} from @${targetProfile.handle}")
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Failed to remove account posts")
                }
        }
    }

    val appUpdateConfig: StateFlow<AppUpdateConfig?> = repository.observeAppUpdateConfig()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val appUpdates: StateFlow<List<AppUpdateEntry>> = repository.observeAppUpdates()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    fun publishAppUpdate(
        versionCode: Long,
        versionName: String,
        title: String,
        releaseNotes: String,
        downloadUrl: String,
        alsoPostToFeed: Boolean = false,
        onPublished: () -> Unit = {}
    ) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            val cleanName = versionName.trim().ifBlank { "2.0" }
            val cleanTitle = title.trim().ifBlank { "TGFY Update Available" }
            val cleanNotes = releaseNotes.trim()
            val cleanUrl = downloadUrl.trim()
            val publisherName = myProfile.value.displayName.ifBlank { userDisplayName }

            repository.publishAppUpdateConfig(
                versionCode = versionCode,
                versionName = cleanName,
                title = cleanTitle,
                releaseNotes = cleanNotes,
                downloadUrl = cleanUrl,
                publisherName = publisherName
            ).onSuccess {
                if (alsoPostToFeed) {
                    val announcementBody = buildString {
                        append("TGFY v$cleanName — $cleanTitle")
                        if (cleanNotes.isNotBlank()) {
                            append("\n\n")
                            append(cleanNotes)
                        }
                        if (cleanUrl.isNotBlank()) {
                            append("\n\nDownload: ")
                            append(cleanUrl)
                        }
                    }
                    repository.savePost(
                        input = PostDraftInput(
                            postType = if (cleanUrl.isNotBlank()) PostType.SITE_SHARE else PostType.THOUGHT,
                            visibility = PostVisibility.PUBLIC,
                            reference = "Official Update v$cleanName",
                            translation = "TGFY",
                            verseText = "",
                            devotionalNote = announcementBody,
                            category = PassageCategory.COMMUNITY,
                            theme = PassageTheme.STARLIT_MIDNIGHT,
                            fontStyle = PassageFontStyle.SANS,
                            textAlign = PassageTextAlign.LEFT,
                            ornament = PassageOrnament.DIVIDER,
                            showBrandMark = true,
                            featured = true,
                            siteUrl = cleanUrl,
                            siteTitle = cleanTitle,
                            siteDescription = cleanNotes.take(220),
                            siteImageUrl = ""
                        ),
                        authorProfile = myProfile.value,
                        friendUids = acceptedFriendUids.value,
                        isAdmin = true
                    )
                }
                _messages.tryEmit(
                    if (alsoPostToFeed) "Update v$cleanName pushed to Updates Dashboard & Feed"
                    else "Update v$cleanName pushed to Updates Dashboard"
                )
                onPublished()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to publish app update")
            }
        }
    }

    fun deleteAppUpdate(updateId: String) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            repository.deleteAppUpdate(updateId)
                .onSuccess {
                    _messages.tryEmit("Update entry removed")
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Failed to remove update entry")
                }
        }
    }

    private companion object {
        const val TAG = "TgfyViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
