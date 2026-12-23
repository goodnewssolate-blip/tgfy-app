package com.example.data

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

const val BOOTSTRAPPED_ADMIN_EMAIL = "goodnewssolate@gmail.com"

class TgfyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    storage: FirebaseStorage? = null,
    private val appContext: Context? = null
) {
    private val storage: FirebaseStorage by lazy { storage ?: Firebase.storage }
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        appContext = context.applicationContext
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isBootstrappedAdmin(email: String?, isEmailVerified: Boolean): Boolean {
        return isEmailVerified && email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
    }

    fun observeIsAdmin(uid: String, email: String?, isEmailVerified: Boolean): Flow<Boolean> {
        if (uid.isBlank()) return flowOf(false)
        if (isBootstrappedAdmin(email, isEmailVerified)) return flowOf(true)
        val path = "admins/$uid"
        return db.collection("admins").document(uid)
            .snapshots()
            .map { snapshot -> snapshot.exists() }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                }
                emit(false)
            }
    }

    suspend fun ensureUserProfile(
        uid: String,
        displayName: String,
        isOfficial: Boolean
    ): Result<Unit> {
        val path = "profiles/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Signed-in user mismatch." }
            val docRef = db.collection("profiles").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val cleanName = displayName.trim().ifBlank { "TGFY Member" }.take(60)
                val handle = sanitizeHandle(cleanName, uid)
                val payload = mapOf(
                    "uid" to uid,
                    "displayName" to cleanName,
                    "handle" to handle,
                    "bio" to "",
                    "websiteUrl" to "",
                    "accountPrivacy" to AccountPrivacy.PUBLIC.raw,
                    "searchable" to true,
                    "officialCreator" to isOfficial,
                    "suspended" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeMyProfile(uid: String): Flow<UserProfile?> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val path = "profiles/$uid"
        emitAll(
            db.collection("profiles").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeDiscoverableProfiles(): Flow<List<UserProfile>> = flow {
        requireUserId()
        val path = "profiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("searchable", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateProfile(
        uid: String,
        displayName: String,
        handle: String,
        bio: String,
        websiteUrl: String,
        privacy: AccountPrivacy,
        friendUids: Set<String>
    ): Result<Unit> {
        val path = "profiles/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val cleanName = displayName.trim()
            val cleanHandle = sanitizeHandle(handle, uid)
            val cleanBio = bio.trim()
            val cleanSite = websiteUrl.trim()

            require(cleanName.length in 1..60) { "Display name must be 1–60 characters." }
            require(cleanHandle.length in 2..32) { "Handle must be 2–32 characters." }
            require(cleanBio.length <= 300) { "Bio must be 300 characters or less." }
            require(cleanSite.length <= 300) { "Website URL must be 300 characters or less." }

            db.collection("profiles").document(uid)
                .update(
                    mapOf(
                        "displayName" to cleanName,
                        "handle" to cleanHandle,
                        "bio" to cleanBio,
                        "websiteUrl" to cleanSite,
                        "accountPrivacy" to privacy.raw,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            // Sync visibility on user's non-draft posts to honor Private vs Public account setting
            val myPostsSnap = db.collection("posts")
                .whereEqualTo("authorId", uid)
                .get()
                .await()

            val targetVisibility = if (privacy == AccountPrivacy.PRIVATE) {
                PostVisibility.FRIENDS.raw
            } else {
                PostVisibility.PUBLIC.raw
            }
            val viewers = (listOf(uid) + friendUids.toList()).distinct().take(100)

            val batch = db.batch()
            var hasBatchWrites = false
            for (doc in myPostsSnap.documents) {
                val currentVis = doc.getString("visibility")
                if (currentVis != PostVisibility.DRAFT.raw) {
                    batch.update(
                        doc.reference,
                        mapOf(
                            "authorName" to cleanName,
                            "authorHandle" to cleanHandle,
                            "visibility" to targetVisibility,
                            "allowedViewerIds" to viewers,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    hasBatchWrites = true
                }
            }
            if (hasBatchWrites) {
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observePublicPosts(): Flow<List<SocialPost>> = flow {
        requireUserId()
        val path = "posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", PostVisibility.PUBLIC.raw)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SocialPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<SocialPost> { it.featured }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFriendsAccessiblePosts(uid: String): Flow<List<SocialPost>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val path = "posts"
        emitAll(
            db.collection(path)
                .whereArrayContains("allowedViewerIds", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SocialPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyPosts(uid: String): Flow<List<SocialPost>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val path = "posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("authorId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SocialPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncFriendViewersOnMyPosts(uid: String, friendUids: Set<String>) {
        try {
            if (auth.currentUser?.uid != uid) return
            val targetViewers = (listOf(uid) + friendUids.toList()).distinct().take(100)
            val snap = db.collection("posts")
                .whereEqualTo("authorId", uid)
                .get()
                .await()
            val batch = db.batch()
            var needsCommit = false
            for (doc in snap.documents) {
                val vis = doc.getString("visibility")
                if (vis == PostVisibility.FRIENDS.raw) {
                    val existingViewers = (doc.get("allowedViewerIds") as? List<*>)
                        ?.filterIsInstance<String>()
                        ?.toSet()
                        ?: emptySet()
                    if (existingViewers != targetViewers.toSet()) {
                        batch.update(
                            doc.reference,
                            mapOf(
                                "allowedViewerIds" to targetViewers,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        needsCommit = true
                    }
                }
            }
            if (needsCommit) {
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "posts")
        }
    }

    private suspend fun uploadPhoneMedia(
        context: Context,
        uid: String,
        localUriString: String,
        fallbackKind: MediaKind,
        visibility: PostVisibility,
        allowedViewerIds: List<String>,
        onProgress: (Float) -> Unit
    ): Pair<String, String> {
        val uri = Uri.parse(localUriString)
        val resolver = context.contentResolver
        val detectedMime = withContext(Dispatchers.IO) {
            runCatching { resolver.getType(uri) }.getOrNull()
        } ?: when {
            fallbackKind == MediaKind.VIDEO || localUriString.endsWith(".mp4", ignoreCase = true) -> "video/mp4"
            else -> "image/jpeg"
        }

        val resolvedKind = when {
            fallbackKind != MediaKind.NONE -> fallbackKind
            detectedMime.startsWith("video/", ignoreCase = true) -> MediaKind.VIDEO
            detectedMime.startsWith("image/", ignoreCase = true) -> MediaKind.IMAGE
            else -> MediaKind.IMAGE
        }

        // Photos are compressed on-device and stored directly in Firestore so photo uploads
        // work reliably for all users without requiring manual Firebase Storage bucket activation.
        if (resolvedKind == MediaKind.IMAGE) {
            val compressedDataUrl = PhotoCompressionHelper.compressUriToDataUrl(
                context = context,
                uriString = localUriString,
                onProgress = onProgress
            )
            return compressedDataUrl to MediaKind.IMAGE.raw
        }

        val sizeBytes = withContext(Dispatchers.IO) {
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                java.io.File(uri.path!!).takeIf { it.exists() }?.length() ?: -1L
            } else {
                runCatching {
                    resolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
                }.getOrNull() ?: -1L
            }
        }
        val maxBytes = 100L * 1024L * 1024L
        if (sizeBytes > maxBytes) {
            error("Selected video exceeds the 100 MB upload limit.")
        }

        // Short video clips (<= 3.5 MB) upload directly in chunked Firestore documents
        // so short videos work reliably without requiring external Firebase Storage setup.
        if (sizeBytes in 1L..VideoClipHelper.MAX_VIDEO_CLIP_BYTES.toLong()) {
            val clipRef = VideoClipHelper.uploadVideoClip(
                context = context,
                db = db,
                uid = uid,
                localUriString = localUriString,
                mimeType = detectedMime,
                visibility = visibility,
                allowedViewerIds = allowedViewerIds,
                onProgress = onProgress
            )
            return clipRef to MediaKind.VIDEO.raw
        }

        val ext = MimeTypeMap.getSingleton()
            .getExtensionFromMimeType(detectedMime)
            ?.takeIf { it.isNotBlank() }
            ?: "mp4"

        storage.maxUploadRetryTimeMillis = 12_000L
        storage.maxOperationRetryTimeMillis = 12_000L
        val ref = storage.reference.child("posts/$uid/${UUID.randomUUID()}.$ext")
        val metadata = StorageMetadata.Builder()
            .setContentType(detectedMime)
            .build()

        val task = ref.putFile(uri, metadata)
        task.addOnProgressListener { snap ->
            if (snap.totalByteCount > 0) {
                onProgress((snap.bytesTransferred.toFloat() / snap.totalByteCount.toFloat()).coerceIn(0f, 1f))
            }
        }

        try {
            task.await()
            val downloadUrl = ref.downloadUrl.await().toString()
            return downloadUrl to MediaKind.VIDEO.raw
        } catch (e: CancellationException) {
            task.cancel()
            throw e
        } catch (e: StorageException) {
            val friendly = when (e.errorCode) {
                StorageException.ERROR_BUCKET_NOT_FOUND,
                StorageException.ERROR_PROJECT_NOT_FOUND,
                StorageException.ERROR_NOT_AUTHORIZED ->
                    "Videos up to 3.5 MB upload directly from phone storage. For larger files, paste a direct MP4 video link or enable Firebase Storage."
                else -> e.localizedMessage ?: "Failed to upload video from phone."
            }
            throw IllegalStateException(friendly, e)
        }
    }

    suspend fun savePost(
        input: PostDraftInput,
        authorProfile: UserProfile,
        friendUids: Set<String>,
        isAdmin: Boolean,
        onUploadProgress: (Float) -> Unit = {}
    ): Result<String> {
        var path = "posts"
        return try {
            val uid = requireUserId()
            check(uid == authorProfile.uid) { "Signed-in user mismatch." }
            if (authorProfile.suspended && !isAdmin) {
                error("Your account is currently suspended from posting.")
            }

            val viewers = if (input.visibility == PostVisibility.DRAFT) {
                listOf(uid)
            } else {
                (listOf(uid) + friendUids.toList()).distinct().take(100)
            }

            var resolvedMediaUrl = input.mediaUrl.trim()
            var resolvedMediaType = input.mediaType.trim()
            if (input.localMediaUri.isNotBlank()) {
                val ctx = checkNotNull(appContext) {
                    "Application context missing for phone storage media upload."
                }
                val (uploadedUrl, uploadedKind) = uploadPhoneMedia(
                    context = ctx,
                    uid = uid,
                    localUriString = input.localMediaUri,
                    fallbackKind = MediaKind.fromRaw(resolvedMediaType),
                    visibility = input.visibility,
                    allowedViewerIds = viewers,
                    onProgress = onUploadProgress
                )
                resolvedMediaUrl = uploadedUrl
                resolvedMediaType = uploadedKind
            }

            val cleanRef = input.reference.trim()
            val cleanTrans = input.translation.trim().ifBlank { "GROWTH" }
            val cleanVerse = input.verseText.trim()
            val cleanNote = input.devotionalNote.trim()
            val cleanSiteUrl = input.siteUrl.trim()
            val cleanSiteTitle = input.siteTitle.trim()
            val cleanSiteDesc = input.siteDescription.trim()
            val cleanSiteImg = input.siteImageUrl.trim()

            require(cleanRef.length <= 80) { "Reference must be 80 characters or less." }
            require(cleanTrans.length <= 20) { "Translation must be 20 characters or less." }
            require(cleanVerse.length <= 1200) { "Growth card text must be 1200 characters or less." }
            require(cleanNote.length <= 1200) { "Caption/note must be 1200 characters or less." }
            if (resolvedMediaType == MediaKind.IMAGE.raw) {
                require(resolvedMediaUrl.length <= 650_000) { "Compressed photo exceeds maximum size." }
            } else {
                require(resolvedMediaUrl.length <= 2000) { "Media URL must be 2000 characters or less." }
            }
            require(resolvedMediaType in listOf("", MediaKind.IMAGE.raw, MediaKind.VIDEO.raw)) {
                "Unsupported media type."
            }
            require(cleanSiteUrl.length <= 500) { "Site URL must be 500 characters or less." }
            require(cleanSiteTitle.length <= 160) { "Site title must be 160 characters or less." }
            require(cleanSiteDesc.length <= 400) { "Site description must be 400 characters or less." }
            require(cleanSiteImg.length <= 500) { "Site image URL must be 500 characters or less." }

            val allowFeatured = if (isAdmin) input.featured else false
            val authorName = authorProfile.displayName.ifBlank { "TGFY Member" }.take(80)
            val authorHandle = authorProfile.handle.ifBlank { sanitizeHandle(authorName, uid) }

            if (input.existingId.isNullOrBlank()) {
                val docRef = db.collection("posts").document()
                path = docRef.path
                val payload = mutableMapOf<String, Any>(
                    "authorId" to uid,
                    "authorName" to authorName,
                    "authorHandle" to authorHandle,
                    "authorOfficial" to (isAdmin && authorProfile.officialCreator),
                    "postType" to input.postType.raw,
                    "visibility" to input.visibility.raw,
                    "allowedViewerIds" to viewers,
                    "reference" to cleanRef,
                    "translation" to cleanTrans,
                    "verseText" to cleanVerse,
                    "devotionalNote" to cleanNote,
                    "category" to input.category.label,
                    "themeId" to input.theme.id,
                    "fontStyle" to input.fontStyle.raw,
                    "textAlign" to input.textAlign.raw,
                    "ornament" to input.ornament.raw,
                    "showBrandMark" to input.showBrandMark,
                    "featured" to allowFeatured,
                    "mediaUrl" to resolvedMediaUrl,
                    "mediaType" to resolvedMediaType,
                    "siteUrl" to cleanSiteUrl,
                    "siteTitle" to cleanSiteTitle,
                    "siteDescription" to cleanSiteDesc,
                    "siteImageUrl" to cleanSiteImg,
                    "amenCount" to 0L,
                    "commentCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(docRef.id)
            } else {
                val docRef = db.collection("posts").document(input.existingId)
                path = docRef.path
                val updatePayload = mutableMapOf<String, Any>(
                    "authorName" to authorName,
                    "authorHandle" to authorHandle,
                    "postType" to input.postType.raw,
                    "visibility" to input.visibility.raw,
                    "allowedViewerIds" to viewers,
                    "reference" to cleanRef,
                    "translation" to cleanTrans,
                    "verseText" to cleanVerse,
                    "devotionalNote" to cleanNote,
                    "category" to input.category.label,
                    "themeId" to input.theme.id,
                    "fontStyle" to input.fontStyle.raw,
                    "textAlign" to input.textAlign.raw,
                    "ornament" to input.ornament.raw,
                    "showBrandMark" to input.showBrandMark,
                    "mediaUrl" to resolvedMediaUrl,
                    "mediaType" to resolvedMediaType,
                    "siteUrl" to cleanSiteUrl,
                    "siteTitle" to cleanSiteTitle,
                    "siteDescription" to cleanSiteDesc,
                    "siteImageUrl" to cleanSiteImg,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (isAdmin) {
                    updatePayload["featured"] = input.featured
                }
                docRef.update(updatePayload).await()
                Result.success(docRef.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (input.existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
    }

    suspend fun updatePostVisibility(
        postId: String,
        visibility: PostVisibility,
        uid: String,
        friendUids: Set<String>
    ): Result<Unit> {
        val path = "posts/$postId"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val viewers = if (visibility == PostVisibility.DRAFT) {
                listOf(uid)
            } else {
                (listOf(uid) + friendUids.toList()).distinct().take(100)
            }
            db.collection("posts").document(postId)
                .update(
                    mapOf(
                        "visibility" to visibility.raw,
                        "allowedViewerIds" to viewers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setPostFeatured(postId: String, featured: Boolean): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            db.collection("posts").document(postId)
                .update(
                    mapOf(
                        "featured" to featured,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeComments(post: SocialPost, currentUid: String): Flow<List<PostComment>> = flow {
        requireUserId()
        val path = "posts/${post.id}/comments"
        val baseRef = db.collection("posts").document(post.id).collection("comments")
        val query = when {
            post.visibility == PostVisibility.PUBLIC.raw ->
                baseRef.whereEqualTo("postVisibility", PostVisibility.PUBLIC.raw)
            post.authorId == currentUid ->
                baseRef.whereEqualTo("postAuthorId", currentUid)
            else ->
                baseRef.whereArrayContains("allowedViewerIds", currentUid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PostComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addComment(
        post: SocialPost,
        authorProfile: UserProfile,
        text: String
    ): Result<Unit> {
        val path = "posts/${post.id}/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            require(cleanText.length in 1..500) { "Comment must be 1–500 characters." }

            val postRef = db.collection("posts").document(post.id)
            val commentRef = postRef.collection("comments").document()
            val commentId = commentRef.id

            val postVisibility = if (post.visibility == PostVisibility.FRIENDS.raw) {
                PostVisibility.FRIENDS.raw
            } else {
                PostVisibility.PUBLIC.raw
            }
            val viewers = (post.allowedViewerIds + post.authorId).distinct().take(100)

            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "postId" to post.id,
                    "postAuthorId" to post.authorId,
                    "postVisibility" to postVisibility,
                    "allowedViewerIds" to viewers,
                    "authorId" to uid,
                    "authorName" to authorProfile.displayName.ifBlank { "TGFY Member" }.take(80),
                    "authorHandle" to authorProfile.handle.ifBlank { sanitizeHandle(authorProfile.displayName, uid) },
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "commentCount" to FieldValue.increment(1L),
                    "lastCommentId" to commentId
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(postId: String, commentId: String): Result<Unit> {
        val path = "posts/$postId/comments/$commentId"
        return try {
            requireUserId()
            db.collection("posts").document(postId)
                .collection("comments").document(commentId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeFriendConnections(uid: String): Flow<List<FriendConnection>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val path = "friendRequests"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FriendConnection::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendFriendRequest(
        fromProfile: UserProfile,
        toProfile: UserProfile
    ): Result<Unit> {
        val pairId = listOf(fromProfile.uid, toProfile.uid).sorted().joinToString("_")
        val path = "friendRequests/$pairId"
        return try {
            val uid = requireUserId()
            check(uid == fromProfile.uid)
            require(fromProfile.uid != toProfile.uid) { "You cannot add yourself as a friend." }

            if (fromProfile.createdAt == null) {
                ensureUserProfile(
                    uid = uid,
                    displayName = fromProfile.displayName,
                    isOfficial = fromProfile.officialCreator
                )
            }

            val cleanFromName = fromProfile.displayName.trim().ifBlank { "Member" }.take(60)
            val cleanFromHandle = fromProfile.handle.trim()
                .takeIf { it.length >= 2 }
                ?.take(32)
                ?: sanitizeHandle(cleanFromName, fromProfile.uid)
            val cleanToName = toProfile.displayName.trim().ifBlank { "Member" }.take(60)
            val cleanToHandle = toProfile.handle.trim()
                .takeIf { it.length >= 2 }
                ?.take(32)
                ?: sanitizeHandle(cleanToName, toProfile.uid)

            val docRef = db.collection("friendRequests").document(pairId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val status = existing.getString("status")
                if (status == FriendStatus.ACCEPTED.raw) {
                    return Result.success(Unit)
                }
                if (status == FriendStatus.DECLINED.raw) {
                    if (existing.getString("fromUid") == uid) {
                        docRef.update(
                            mapOf(
                                "status" to FriendStatus.PENDING.raw,
                                "fromName" to cleanFromName,
                                "fromHandle" to cleanFromHandle,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        return Result.success(Unit)
                    } else {
                        docRef.delete().await()
                    }
                } else if (status == FriendStatus.PENDING.raw) {
                    return Result.success(Unit)
                }
            }

            docRef.set(
                mapOf(
                    "fromUid" to fromProfile.uid,
                    "fromName" to cleanFromName,
                    "fromHandle" to cleanFromHandle,
                    "toUid" to toProfile.uid,
                    "toName" to cleanToName,
                    "toHandle" to cleanToHandle,
                    "participantUids" to listOf(fromProfile.uid, toProfile.uid),
                    "status" to FriendStatus.PENDING.raw,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToFriendRequest(
        connectionId: String,
        accept: Boolean
    ): Result<Unit> {
        val path = "friendRequests/$connectionId"
        return try {
            requireUserId()
            val newStatus = if (accept) FriendStatus.ACCEPTED.raw else FriendStatus.DECLINED.raw
            db.collection("friendRequests").document(connectionId)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFriendConnection(connectionId: String): Result<Unit> {
        val path = "friendRequests/$connectionId"
        return try {
            requireUserId()
            db.collection("friendRequests").document(connectionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeBookmarkIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAmenIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/amens"
        emitAll(
            db.collection("users").document(uid).collection("amens")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun toggleBookmark(
        userId: String,
        postId: String,
        currentlyBookmarked: Boolean
    ): Result<Unit> {
        val path = "users/$userId/bookmarks/$postId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid)
                .collection("bookmarks").document(postId)
            if (currentlyBookmarked) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (currentlyBookmarked) OperationType.DELETE else OperationType.CREATE
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAmen(
        userId: String,
        postId: String,
        currentlyAmened: Boolean
    ): Result<Unit> {
        val path = "posts/$postId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val amenDocRef = db.collection("users").document(uid)
                .collection("amens").document(postId)
            val postDocRef = db.collection("posts").document(postId)

            val batch = db.batch()
            if (currentlyAmened) {
                batch.delete(amenDocRef)
                batch.update(postDocRef, "amenCount", FieldValue.increment(-1L))
            } else {
                batch.set(
                    amenDocRef,
                    mapOf(
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(postDocRef, "amenCount", FieldValue.increment(1L))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAdmins(): Flow<List<AdminMember>> = flow {
        requireUserId()
        val path = "admins"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdminMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addCoCreator(targetUid: String, email: String): Result<Unit> {
        val cleanUid = targetUid.trim()
        val cleanEmail = email.trim()
        val path = "admins/$cleanUid"
        return try {
            val uid = requireUserId()
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
                "UID must be 1–128 alphanumeric, dash, or underscore characters."
            }
            require(cleanEmail.length in 3..120) { "Email must be 3–120 characters." }
            db.collection("admins").document(cleanUid).set(
                mapOf(
                    "uid" to cleanUid,
                    "email" to cleanEmail,
                    "addedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeCoCreator(targetUid: String): Result<Unit> {
        val path = "admins/$targetUid"
        return try {
            requireUserId()
            db.collection("admins").document(targetUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeConversations(uid: String): Flow<List<ChatConversation>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val path = "conversations"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatConversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.lastMessageAt ?: it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(conversationId: String, uid: String): Flow<List<ChatMessage>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId)
                .collection("messages")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendDirectMessage(
        fromProfile: UserProfile,
        toProfile: UserProfile,
        text: String,
        localImageUri: String = ""
    ): Result<String> {
        val sortedProfiles = if (fromProfile.uid <= toProfile.uid) {
            fromProfile to toProfile
        } else {
            toProfile to fromProfile
        }
        val convId = "${sortedProfiles.first.uid}_${sortedProfiles.second.uid}"
        val path = "conversations/$convId/messages"
        return try {
            val uid = requireUserId()
            check(uid == fromProfile.uid) { "Signed-in user mismatch." }
            require(fromProfile.uid != toProfile.uid) { "You cannot message yourself." }

            if (fromProfile.createdAt == null) {
                ensureUserProfile(
                    uid = uid,
                    displayName = fromProfile.displayName,
                    isOfficial = fromProfile.officialCreator
                )
            }

            val cleanText = text.trim()
            var mediaUrl = ""
            var mediaType = ""
            if (localImageUri.isNotBlank()) {
                val ctx = checkNotNull(appContext) {
                    "Application context missing for photo attachment."
                }
                mediaUrl = PhotoCompressionHelper.compressUriToDataUrl(ctx, localImageUri)
                mediaType = MediaKind.IMAGE.raw
            }
            require(cleanText.isNotEmpty() || mediaUrl.isNotEmpty()) {
                "Enter a message or attach a photo."
            }
            require(cleanText.length <= 1000) { "Message must be 1000 characters or less." }

            val convRef = db.collection("conversations").document(convId)
            val msgRef = convRef.collection("messages").document()
            val existingConv = convRef.get().await()

            val user1Name = sortedProfiles.first.displayName.trim().ifBlank { "TGFY Member" }.take(60)
            val user1Handle = sortedProfiles.first.handle.trim()
                .takeIf { it.length >= 2 }
                ?.take(32)
                ?: sanitizeHandle(user1Name, sortedProfiles.first.uid)
            val user2Name = sortedProfiles.second.displayName.trim().ifBlank { "TGFY Member" }.take(60)
            val user2Handle = sortedProfiles.second.handle.trim()
                .takeIf { it.length >= 2 }
                ?.take(32)
                ?: sanitizeHandle(user2Name, sortedProfiles.second.uid)
            val senderName = fromProfile.displayName.trim().ifBlank { "TGFY Member" }.take(60)
            val senderHandle = fromProfile.handle.trim()
                .takeIf { it.length >= 2 }
                ?.take(32)
                ?: sanitizeHandle(senderName, uid)
            val participants = listOf(sortedProfiles.first.uid, sortedProfiles.second.uid)
            val previewText = when {
                cleanText.isNotEmpty() -> cleanText.take(500)
                mediaUrl.isNotEmpty() -> "Sent a photo"
                else -> ""
            }

            val batch = db.batch()
            if (!existingConv.exists()) {
                batch.set(
                    convRef,
                    mapOf(
                        "user1Uid" to sortedProfiles.first.uid,
                        "user1Name" to user1Name,
                        "user1Handle" to user1Handle,
                        "user2Uid" to sortedProfiles.second.uid,
                        "user2Name" to user2Name,
                        "user2Handle" to user2Handle,
                        "participantUids" to participants,
                        "lastMessageText" to previewText,
                        "lastMessageSenderId" to uid,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    convRef,
                    mapOf(
                        "user1Name" to user1Name,
                        "user1Handle" to user1Handle,
                        "user2Name" to user2Name,
                        "user2Handle" to user2Handle,
                        "lastMessageText" to previewText,
                        "lastMessageSenderId" to uid,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val msgPayload = mutableMapOf<String, Any>(
                "conversationId" to convId,
                "participantUids" to participants,
                "senderId" to uid,
                "senderName" to senderName,
                "senderHandle" to senderHandle,
                "text" to cleanText,
                "mediaUrl" to mediaUrl,
                "mediaType" to mediaType,
                "createdAt" to FieldValue.serverTimestamp()
            )
            batch.set(msgRef, msgPayload)
            batch.commit().await()
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDirectMessage(conversationId: String, messageId: String): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- LIVE STREAMING ---

    fun observePublicLiveRooms(): Flow<List<LiveRoom>> = flow {
        requireUserId()
        val path = "liveRooms"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", PostVisibility.PUBLIC.raw)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LiveRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.startedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAccessibleLiveRooms(uid: String): Flow<List<LiveRoom>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val path = "liveRooms"
        emitAll(
            db.collection(path)
                .whereArrayContains("allowedViewerIds", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LiveRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.startedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllLiveRoomsForAdmin(): Flow<List<LiveRoom>> = flow {
        requireUserId()
        val path = "liveRooms"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LiveRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.startedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLiveRoom(roomId: String): Flow<LiveRoom?> = flow {
        requireUserId()
        val path = "liveRooms/$roomId"
        emitAll(
            db.collection("liveRooms").document(roomId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        LiveRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun startLiveRoom(
        input: StartLiveInput,
        hostProfile: UserProfile,
        friendUids: Set<String>,
        isAdmin: Boolean
    ): Result<String> {
        var path = "liveRooms"
        return try {
            val uid = requireUserId()
            check(uid == hostProfile.uid) { "Signed-in user mismatch." }
            if (hostProfile.suspended && !isAdmin) {
                error("Your account is currently suspended from going live.")
            }
            val cleanTitle = input.title.trim()
            val cleanVerse = input.pinnedVerse.trim().take(500)
            val cleanStreamUrl = input.externalStreamUrl.trim().take(500)
            require(cleanTitle.length in 1..120) { "Live title must be 1–120 characters." }

            val vis = if (input.visibility == PostVisibility.FRIENDS) {
                PostVisibility.FRIENDS.raw
            } else {
                PostVisibility.PUBLIC.raw
            }
            val viewers = (listOf(uid) + friendUids.toList()).distinct().take(100)
            val docRef = db.collection("liveRooms").document()
            path = docRef.path

            docRef.set(
                mapOf(
                    "hostId" to uid,
                    "hostName" to hostProfile.displayName.ifBlank { "TGFY Member" }.take(80),
                    "hostHandle" to hostProfile.handle.ifBlank { sanitizeHandle(hostProfile.displayName, uid) },
                    "hostOfficial" to (isAdmin && hostProfile.officialCreator),
                    "title" to cleanTitle,
                    "category" to input.category.label,
                    "pinnedVerse" to cleanVerse,
                    "status" to LiveRoomStatus.LIVE.raw,
                    "visibility" to vis,
                    "allowedViewerIds" to viewers,
                    "viewerCount" to 0L,
                    "reactionCount" to 0L,
                    "liveFrameUrl" to "",
                    "externalStreamUrl" to cleanStreamUrl,
                    "isMuted" to false,
                    "startedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLiveFrame(roomId: String, frameDataUrl: String, isMuted: Boolean) {
        if (frameDataUrl.length > 250_000) return
        try {
            if (auth.currentUser == null) return
            db.collection("liveRooms").document(roomId)
                .update(
                    mapOf(
                        "liveFrameUrl" to frameDataUrl,
                        "isMuted" to isMuted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Frame drops are transient during live streaming; ignore single frame failures
        }
    }

    suspend fun updateLiveRoomControls(
        roomId: String,
        isMuted: Boolean? = null,
        pinnedVerse: String? = null
    ): Result<Unit> {
        val path = "liveRooms/$roomId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isMuted != null) updates["isMuted"] = isMuted
            if (pinnedVerse != null) updates["pinnedVerse"] = pinnedVerse.trim().take(500)
            db.collection("liveRooms").document(roomId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun endLiveRoom(roomId: String): Result<Unit> {
        val path = "liveRooms/$roomId"
        return try {
            requireUserId()
            db.collection("liveRooms").document(roomId)
                .update(
                    mapOf(
                        "status" to LiveRoomStatus.ENDED.raw,
                        "liveFrameUrl" to "",
                        "endedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustLiveViewerCount(roomId: String, delta: Long) {
        try {
            if (auth.currentUser == null) return
            db.collection("liveRooms").document(roomId)
                .update("viewerCount", FieldValue.increment(delta))
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    suspend fun sendLiveReaction(roomId: String): Result<Unit> {
        val path = "liveRooms/$roomId"
        return try {
            requireUserId()
            db.collection("liveRooms").document(roomId)
                .update("reactionCount", FieldValue.increment(1L))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeLiveMessages(roomId: String): Flow<List<LiveChatMessage>> = flow {
        requireUserId()
        val path = "liveRooms/$roomId/messages"
        emitAll(
            db.collection("liveRooms").document(roomId)
                .collection("messages")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LiveChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendLiveMessage(
        roomId: String,
        senderProfile: UserProfile,
        text: String
    ): Result<Unit> {
        val path = "liveRooms/$roomId/messages"
        return try {
            val uid = requireUserId()
            check(uid == senderProfile.uid)
            val cleanText = text.trim()
            require(cleanText.length in 1..300) { "Live chat message must be 1–300 characters." }

            db.collection("liveRooms").document(roomId)
                .collection("messages")
                .document()
                .set(
                    mapOf(
                        "roomId" to roomId,
                        "senderId" to uid,
                        "senderName" to senderProfile.displayName.ifBlank { "TGFY Member" }.take(80),
                        "senderHandle" to senderProfile.handle.ifBlank { sanitizeHandle(senderProfile.displayName, uid) },
                        "text" to cleanText,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- SOVEREIGN ADMIN MODERATION ---

    fun observeAllPostsForAdmin(): Flow<List<SocialPost>> = flow {
        requireUserId()
        val path = "posts"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SocialPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun setAccountSuspended(targetUid: String, suspended: Boolean): Result<Unit> {
        val path = "profiles/$targetUid"
        return try {
            requireUserId()
            db.collection("profiles").document(targetUid)
                .update(
                    mapOf(
                        "suspended" to suspended,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setAccountOfficialCreator(targetUid: String, official: Boolean): Result<Unit> {
        val path = "profiles/$targetUid"
        return try {
            requireUserId()
            db.collection("profiles").document(targetUid)
                .update(
                    mapOf(
                        "officialCreator" to official,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllPostsByAccount(targetUid: String): Result<Int> {
        val path = "posts"
        return try {
            requireUserId()
            val snap = db.collection("posts")
                .whereEqualTo("authorId", targetUid)
                .get()
                .await()
            val docs = snap.documents
            var deletedCount = 0
            // Firestore batches allow up to 500 writes per batch
            docs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.delete(doc.reference)
                    deletedCount++
                }
                batch.commit().await()
            }
            Result.success(deletedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAppUpdateConfig(): Flow<AppUpdateConfig?> = flow {
        requireUserId()
        val path = "appConfig/latest"
        emitAll(
            db.collection("appConfig").document("latest")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        AppUpdateConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    fun observeAppUpdates(): Flow<List<AppUpdateEntry>> = flow {
        requireUserId()
        val path = "appUpdates"
        emitAll(
            db.collection("appUpdates")
                .orderBy("publishedAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            AppUpdateEntry::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun publishAppUpdateConfig(
        versionCode: Long,
        versionName: String,
        title: String,
        releaseNotes: String,
        downloadUrl: String,
        publisherName: String = "TGFY Creator"
    ): Result<Unit> {
        val path = "appConfig/latest"
        return try {
            val uid = requireUserId()
            val cleanCode = versionCode.coerceIn(1L, 100000L)
            val cleanName = versionName.trim().ifBlank { "2.0" }.take(32)
            val cleanTitle = title.trim().ifBlank { "TGFY Update Available" }.take(100)
            val cleanNotes = releaseNotes.trim().take(1000)
            val cleanUrl = downloadUrl.trim().take(500)
            val cleanPublisher = publisherName.trim().ifBlank { "TGFY Creator" }.take(80)

            val batch = db.batch()
            val configRef = db.collection("appConfig").document("latest")
            batch.set(
                configRef,
                mapOf(
                    "versionCode" to cleanCode,
                    "versionName" to cleanName,
                    "title" to cleanTitle,
                    "releaseNotes" to cleanNotes,
                    "downloadUrl" to cleanUrl,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val entryRef = db.collection("appUpdates").document()
            batch.set(
                entryRef,
                mapOf(
                    "versionCode" to cleanCode,
                    "versionName" to cleanName,
                    "title" to cleanTitle,
                    "releaseNotes" to cleanNotes,
                    "downloadUrl" to cleanUrl,
                    "publishedBy" to uid,
                    "publishedByName" to cleanPublisher,
                    "publishedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAppUpdate(updateId: String): Result<Unit> {
        val path = "appUpdates/$updateId"
        return try {
            requireUserId()
            db.collection("appUpdates").document(updateId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
