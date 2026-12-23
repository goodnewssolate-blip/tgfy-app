package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AccountPrivacy(val raw: String, val label: String) {
    PUBLIC("public", "Public Account"),
    PRIVATE("private", "Private Account");

    companion object {
        fun fromRaw(raw: String?): AccountPrivacy =
            entries.firstOrNull { it.raw == raw } ?: PUBLIC
    }
}

enum class PostType(val raw: String, val label: String) {
    SCRIPTURE_CARD("SCRIPTURE_CARD", "Growth Card"),
    MEDIA("MEDIA", "Photo/Video"),
    SITE_SHARE("SITE_SHARE", "Resource"),
    THOUGHT("THOUGHT", "Reflection");

    companion object {
        fun fromRaw(raw: String?): PostType =
            entries.firstOrNull { it.raw == raw } ?: SCRIPTURE_CARD
    }
}

enum class MediaKind(val raw: String, val label: String) {
    NONE("", ""),
    IMAGE("image", "Photo"),
    VIDEO("video", "Video");

    companion object {
        fun fromRaw(raw: String?): MediaKind =
            entries.firstOrNull { it.raw == raw } ?: NONE
    }
}

enum class PostVisibility(val raw: String, val label: String) {
    PUBLIC("public", "Public"),
    FRIENDS("friends", "Friends Only"),
    DRAFT("draft", "Draft");

    companion object {
        fun fromRaw(raw: String?): PostVisibility =
            entries.firstOrNull { it.raw == raw } ?: PUBLIC
    }
}

enum class PassageCategory(val label: String, val displayLabel: String) {
    GRACE("Grace", "Mindset"),
    STRENGTH("Strength", "Discipline"),
    PEACE("Peace", "Clarity"),
    HOPE("Hope", "Purpose"),
    WISDOM("Wisdom", "Wisdom"),
    FAITH("Faith", "Resilience"),
    COMMUNITY("Community", "Community");

    companion object {
        fun fromRaw(raw: String?): PassageCategory =
            entries.firstOrNull {
                it.label.equals(raw, ignoreCase = true) ||
                    it.displayLabel.equals(raw, ignoreCase = true)
            } ?: GRACE
    }
}

enum class PassageTheme(
    val id: String,
    val displayName: String,
    val isDarkBackdrop: Boolean
) {
    DAWN_HILLS("dawn_hills", "Morning Horizon", false),
    OLIVE_LINEN("olive_linen", "Stone Linen", false),
    STARLIT_MIDNIGHT("starlit_midnight", "Midnight Focus", true),
    SANCTUARY_ARCH("sanctuary_arch", "Quiet Studio", true),
    NAVY_GOLD("navy_gold", "Deep Slate", true),
    WARM_PARCHMENT("warm_parchment", "Warm Paper", false),
    SAGE_CREAM("sage_cream", "Soft Charcoal", true),
    TERRACOTTA_DUSK("terracotta_dusk", "Dusk Tone", true);

    companion object {
        fun fromRaw(raw: String?): PassageTheme =
            entries.firstOrNull { it.id == raw } ?: SAGE_CREAM
    }
}

enum class PassageFontStyle(val raw: String, val label: String) {
    SERIF("SERIF", "Editorial Serif"),
    SANS("SANS", "Modern Sans"),
    ITALIC("ITALIC", "Classic Italic");

    companion object {
        fun fromRaw(raw: String?): PassageFontStyle =
            entries.firstOrNull { it.raw == raw } ?: SERIF
    }
}

enum class PassageTextAlign(val raw: String, val label: String) {
    CENTER("CENTER", "Centered"),
    LEFT("LEFT", "Left Aligned");

    companion object {
        fun fromRaw(raw: String?): PassageTextAlign =
            entries.firstOrNull { it.raw == raw } ?: CENTER
    }
}

enum class PassageOrnament(val raw: String, val label: String) {
    CROSS_RAYS("CROSS_RAYS", "Sunburst"),
    DIVIDER("DIVIDER", "Clean Rule"),
    QUOTES("QUOTES", "Quote Mark"),
    NONE("NONE", "Minimal");

    companion object {
        fun fromRaw(raw: String?): PassageOrnament =
            entries.firstOrNull { it.raw == raw } ?: CROSS_RAYS
    }
}

enum class FriendStatus(val raw: String) {
    PENDING("pending"),
    ACCEPTED("accepted"),
    DECLINED("declined");

    companion object {
        fun fromRaw(raw: String?): FriendStatus =
            entries.firstOrNull { it.raw == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val websiteUrl: String = "",
    val accountPrivacy: String = AccountPrivacy.PUBLIC.raw,
    val searchable: Boolean = true,
    val officialCreator: Boolean = false,
    val suspended: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun privacyEnum(): AccountPrivacy = AccountPrivacy.fromRaw(accountPrivacy)
    fun isPrivateAccount(): Boolean = privacyEnum() == AccountPrivacy.PRIVATE
}

@Keep
@IgnoreExtraProperties
data class SocialPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "TGFY Member",
    val authorHandle: String = "tgfy",
    val authorOfficial: Boolean = false,
    val postType: String = PostType.SCRIPTURE_CARD.raw,
    val visibility: String = PostVisibility.PUBLIC.raw,
    val allowedViewerIds: List<String> = emptyList(),
    val reference: String = "",
    val translation: String = "GROWTH",
    val verseText: String = "",
    val devotionalNote: String = "",
    val category: String = PassageCategory.GRACE.label,
    val themeId: String = PassageTheme.SAGE_CREAM.id,
    val fontStyle: String = PassageFontStyle.SERIF.raw,
    val textAlign: String = PassageTextAlign.CENTER.raw,
    val ornament: String = PassageOrnament.CROSS_RAYS.raw,
    val showBrandMark: Boolean = true,
    val featured: Boolean = false,
    val mediaUrl: String = "",
    val mediaType: String = "",
    val siteUrl: String = "",
    val siteTitle: String = "",
    val siteDescription: String = "",
    val siteImageUrl: String = "",
    val amenCount: Long = 0L,
    val commentCount: Long = 0L,
    val lastCommentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun postTypeEnum(): PostType = PostType.fromRaw(postType)
    fun visibilityEnum(): PostVisibility = PostVisibility.fromRaw(visibility)
    fun categoryEnum(): PassageCategory = PassageCategory.fromRaw(category)
    fun themeEnum(): PassageTheme = PassageTheme.fromRaw(themeId)
    fun fontStyleEnum(): PassageFontStyle = PassageFontStyle.fromRaw(fontStyle)
    fun textAlignEnum(): PassageTextAlign = PassageTextAlign.fromRaw(textAlign)
    fun ornamentEnum(): PassageOrnament = PassageOrnament.fromRaw(ornament)
    fun mediaKindEnum(): MediaKind = MediaKind.fromRaw(mediaType)
}

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val postAuthorId: String = "",
    val postVisibility: String = PostVisibility.PUBLIC.raw,
    val allowedViewerIds: List<String> = emptyList(),
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendConnection(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val fromHandle: String = "",
    val toUid: String = "",
    val toName: String = "",
    val toHandle: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = FriendStatus.PENDING.raw,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): FriendStatus = FriendStatus.fromRaw(status)

    fun otherUid(myUid: String): String =
        if (fromUid == myUid) toUid else fromUid

    fun otherName(myUid: String): String =
        if (fromUid == myUid) toName else fromName

    fun otherHandle(myUid: String): String =
        if (fromUid == myUid) toHandle else fromHandle
}

@Keep
@IgnoreExtraProperties
data class AdminMember(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val addedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatConversation(
    @DocumentId val id: String = "",
    val user1Uid: String = "",
    val user1Name: String = "",
    val user1Handle: String = "",
    val user2Uid: String = "",
    val user2Name: String = "",
    val user2Handle: String = "",
    val participantUids: List<String> = emptyList(),
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun otherUid(myUid: String): String =
        if (user1Uid == myUid) user2Uid else user1Uid

    fun otherName(myUid: String): String =
        if (user1Uid == myUid) user2Name else user1Name

    fun otherHandle(myUid: String): String =
        if (user1Uid == myUid) user2Handle else user1Handle
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val participantUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val senderHandle: String = "",
    val text: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class LiveRoomStatus(val raw: String, val label: String) {
    LIVE("live", "Live"),
    ENDED("ended", "Ended");

    companion object {
        fun fromRaw(raw: String?): LiveRoomStatus =
            entries.firstOrNull { it.raw == raw } ?: LIVE
    }
}

@Keep
@IgnoreExtraProperties
data class LiveRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "TGFY Member",
    val hostHandle: String = "tgfy",
    val hostOfficial: Boolean = false,
    val title: String = "",
    val category: String = PassageCategory.FAITH.label,
    val pinnedVerse: String = "",
    val status: String = LiveRoomStatus.LIVE.raw,
    val visibility: String = PostVisibility.PUBLIC.raw,
    val allowedViewerIds: List<String> = emptyList(),
    val viewerCount: Long = 0L,
    val reactionCount: Long = 0L,
    val liveFrameUrl: String = "",
    val externalStreamUrl: String = "",
    @get:com.google.firebase.firestore.PropertyName("isMuted")
    @set:com.google.firebase.firestore.PropertyName("isMuted")
    var isMuted: Boolean = false,
    @ServerTimestamp val startedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val endedAt: Timestamp? = null
) {
    fun statusEnum(): LiveRoomStatus = LiveRoomStatus.fromRaw(status)
    fun visibilityEnum(): PostVisibility = PostVisibility.fromRaw(visibility)
    fun categoryEnum(): PassageCategory = PassageCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class LiveChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderHandle: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class StartLiveInput(
    val title: String,
    val category: PassageCategory,
    val pinnedVerse: String,
    val visibility: PostVisibility,
    val externalStreamUrl: String = ""
)

const val OFFICIAL_APK_DOWNLOAD_URL =
    "https://github.com/goodnewssolate-blip/tgfy-app/releases/download/latest/tgfy-app.apk"

@Keep
@IgnoreExtraProperties
data class AppUpdateConfig(
    @DocumentId val id: String = "latest",
    val versionCode: Long = 1L,
    val versionName: String = "1.0",
    val title: String = "TGFY Update Available",
    val releaseNotes: String = "",
    val downloadUrl: String = OFFICIAL_APK_DOWNLOAD_URL,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppUpdateEntry(
    @DocumentId val id: String = "",
    val versionCode: Long = 1L,
    val versionName: String = "1.0",
    val title: String = "TGFY Update",
    val releaseNotes: String = "",
    val downloadUrl: String = "",
    val publishedBy: String = "",
    val publishedByName: String = "TGFY Creator",
    @ServerTimestamp val publishedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class PostDraftInput(
    val existingId: String? = null,
    val postType: PostType,
    val visibility: PostVisibility,
    val reference: String,
    val translation: String,
    val verseText: String,
    val devotionalNote: String,
    val category: PassageCategory,
    val theme: PassageTheme,
    val fontStyle: PassageFontStyle,
    val textAlign: PassageTextAlign,
    val ornament: PassageOrnament,
    val showBrandMark: Boolean,
    val featured: Boolean,
    val mediaUrl: String = "",
    val mediaType: String = "",
    val localMediaUri: String = "",
    val siteUrl: String,
    val siteTitle: String,
    val siteDescription: String,
    val siteImageUrl: String
)

data class PassageTemplate(
    val reference: String,
    val translation: String,
    val verseText: String,
    val devotionalNote: String,
    val category: PassageCategory,
    val theme: PassageTheme
)

val StudioQuickTemplates = listOf(
    PassageTemplate(
        reference = "Consistency Over Intensity",
        translation = "HABIT",
        verseText = "Small daily actions compound faster than rare bursts of motivation. Show up even when it feels ordinary.",
        devotionalNote = "Focus on the process today—momentum builds quietly behind the scenes.",
        category = PassageCategory.PEACE,
        theme = PassageTheme.OLIVE_LINEN
    ),
    PassageTemplate(
        reference = "Discipline Builds Freedom",
        translation = "FOCUS",
        verseText = "Motivation gets you started, but discipline keeps you moving long after the excitement fades.",
        devotionalNote = "Design your environment so the right habit is the easiest choice.",
        category = PassageCategory.STRENGTH,
        theme = PassageTheme.DAWN_HILLS
    ),
    PassageTemplate(
        reference = "Protect Your Attention",
        translation = "MINDSET",
        verseText = "What you give your attention to becomes the direction of your life. Clear out noise to make room for growth.",
        devotionalNote = "Finish one meaningful priority before checking distractions.",
        category = PassageCategory.GRACE,
        theme = PassageTheme.NAVY_GOLD
    ),
    PassageTemplate(
        reference = "Progress, Not Perfection",
        translation = "DAILY",
        verseText = "You do not need to see the entire staircase—only the next intentional step right in front of you.",
        devotionalNote = "Reflect on one win from this week and one habit to sharpen next.",
        category = PassageCategory.WISDOM,
        theme = PassageTheme.STARLIT_MIDNIGHT
    )
)

fun sanitizeHandle(raw: String, fallbackUid: String): String {
    val cleaned = raw.lowercase()
        .replace(Regex("[^a-z0-9_.]"), "_")
        .replace(Regex("_+"), "_")
        .trim('_', '.')
    return when {
        cleaned.length >= 2 -> cleaned.take(32)
        else -> "user_${fallbackUid.take(6).lowercase()}"
    }
}

fun conversationIdBetween(uidA: String, uidB: String): String =
    if (uidA <= uidB) "${uidA}_${uidB}" else "${uidB}_${uidA}"

