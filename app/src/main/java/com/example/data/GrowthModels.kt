package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class ChallengeStatus(val raw: String, val label: String) {
    ACTIVE("active", "Active"),
    ENDED("ended", "Ended");

    companion object {
        fun fromRaw(raw: String?): ChallengeStatus =
            entries.firstOrNull { it.raw == raw } ?: ACTIVE
    }
}

@Keep
@IgnoreExtraProperties
data class GrowthHabit(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val category: String = PassageCategory.STRENGTH.label,
    val targetDays: Long = 30L,
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    val totalCheckIns: Long = 0L,
    val lastCheckInDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): PassageCategory = PassageCategory.fromRaw(category)
    fun checkedInToday(today: String = GrowthDateUtils.todayKey()): Boolean =
        lastCheckInDate == today
}

@Keep
@IgnoreExtraProperties
data class GrowthChallenge(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "TGFY Member",
    val hostHandle: String = "tgfy",
    val hostOfficial: Boolean = false,
    val title: String = "",
    val description: String = "",
    val category: String = PassageCategory.STRENGTH.label,
    val durationDays: Long = 30L,
    val participantCount: Long = 1L,
    val totalCheckIns: Long = 0L,
    val status: String = ChallengeStatus.ACTIVE.raw,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): PassageCategory = PassageCategory.fromRaw(category)
    fun statusEnum(): ChallengeStatus = ChallengeStatus.fromRaw(status)
    fun isActive(): Boolean = statusEnum() == ChallengeStatus.ACTIVE
}

@Keep
@IgnoreExtraProperties
data class ChallengeParticipant(
    @DocumentId val id: String = "",
    val challengeId: String = "",
    val uid: String = "",
    val displayName: String = "TGFY Member",
    val handle: String = "tgfy",
    val checkInDays: Long = 0L,
    val currentStreak: Long = 0L,
    val lastCheckInDate: String = "",
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun checkedInToday(today: String = GrowthDateUtils.todayKey()): Boolean =
        lastCheckInDate == today
}

@Keep
@IgnoreExtraProperties
data class JoinedChallengeMarker(
    @DocumentId val id: String = "",
    val challengeId: String = "",
    val lastCheckInDate: String = "",
    val checkInDays: Long = 0L,
    @ServerTimestamp val joinedAt: Timestamp? = null
) {
    fun checkedInToday(today: String = GrowthDateUtils.todayKey()): Boolean =
        lastCheckInDate == today
}

@Keep
@IgnoreExtraProperties
data class SovereignBadge(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val recipientName: String = "",
    val recipientHandle: String = "",
    val badgeKey: String = "RISING_STAR",
    val title: String = "Rising Star",
    val reason: String = "",
    val awardedByUid: String = "",
    val awardedByName: String = "TGFY Sovereign",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class BadgePreset(
    val key: String,
    val title: String,
    val defaultReason: String
)

val SovereignBadgePresets = listOf(
    BadgePreset(
        key = "TOP_MENTOR",
        title = "Top Mentor",
        defaultReason = "Consistently guides and uplifts others in TGFY."
    ),
    BadgePreset(
        key = "STREAK_CHAMPION",
        title = "Streak Champion",
        defaultReason = "Outstanding daily discipline and streak consistency."
    ),
    BadgePreset(
        key = "CHALLENGE_HOST",
        title = "Challenge Host",
        defaultReason = "Hosted an inspiring community growth challenge."
    ),
    BadgePreset(
        key = "CONSISTENCY_LEGEND",
        title = "Consistency Legend",
        defaultReason = "Long-term commitment to daily growth habits."
    ),
    BadgePreset(
        key = "FOUNDING_LEADER",
        title = "Founding Leader",
        defaultReason = "Recognized pillar of the TGFY growth movement."
    ),
    BadgePreset(
        key = "RISING_STAR",
        title = "Rising Star",
        defaultReason = "Making remarkable progress and inspiring peers."
    )
)

enum class GrowthRank(
    val title: String,
    val minPoints: Int,
    val nextPoints: Int?
) {
    SEED("Seed", 0, 5),
    BUILDER("Builder", 5, 20),
    ACHIEVER("Achiever", 20, 50),
    CATALYST("Catalyst", 50, 100),
    TRAILBLAZER("Trailblazer", 100, 200),
    LEGEND("Legend", 200, null);

    companion object {
        fun computePoints(
            totalHabitCheckIns: Long,
            bestStreak: Long,
            challengeCheckIns: Long,
            challengesHosted: Int,
            sovereignBadgeCount: Int
        ): Int {
            return (
                totalHabitCheckIns.toInt() +
                    (bestStreak.toInt() * 2) +
                    (challengeCheckIns.toInt() * 2) +
                    (challengesHosted * 10) +
                    (sovereignBadgeCount * 15)
                ).coerceAtLeast(0)
        }

        fun fromPoints(points: Int): GrowthRank {
            return entries.lastOrNull { points >= it.minPoints } ?: SEED
        }
    }
}

object GrowthDateUtils {
    private fun formatter(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayKey(): String = formatter().format(Calendar.getInstance().time)

    fun yesterdayKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return formatter().format(cal.time)
    }

    fun nextStreak(currentStreak: Long, lastCheckInDate: String, today: String = todayKey()): Long {
        if (lastCheckInDate == today) return currentStreak
        return if (lastCheckInDate == yesterdayKey()) currentStreak + 1L else 1L
    }
}

data class GrowthRankSummary(
    val rank: GrowthRank,
    val points: Int,
    val progressToNext: Float,
    val pointsToNext: Int
)

fun buildGrowthRankSummary(
    totalHabitCheckIns: Long,
    bestStreak: Long,
    challengeCheckIns: Long,
    challengesHosted: Int,
    sovereignBadgeCount: Int
): GrowthRankSummary {
    val points = GrowthRank.computePoints(
        totalHabitCheckIns = totalHabitCheckIns,
        bestStreak = bestStreak,
        challengeCheckIns = challengeCheckIns,
        challengesHosted = challengesHosted,
        sovereignBadgeCount = sovereignBadgeCount
    )
    val rank = GrowthRank.fromPoints(points)
    val nextTarget = rank.nextPoints
    val progress = if (nextTarget == null) {
        1f
    } else {
        val span = (nextTarget - rank.minPoints).coerceAtLeast(1)
        ((points - rank.minPoints).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
    val remaining = if (nextTarget == null) 0 else (nextTarget - points).coerceAtLeast(0)
    return GrowthRankSummary(
        rank = rank,
        points = points,
        progressToNext = progress,
        pointsToNext = remaining
    )
}
