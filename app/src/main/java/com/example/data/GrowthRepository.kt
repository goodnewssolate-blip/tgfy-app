package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class GrowthRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeMyHabits(uid: String): Flow<List<GrowthHabit>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val path = "users/$uid/habits"
        emitAll(
            db.collection("users").document(uid).collection("habits")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            GrowthHabit::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { it.currentStreak }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun createHabit(
        title: String,
        category: PassageCategory,
        targetDays: Long
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val habitId = "hab_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val path = "users/$uid/habits/$habitId"
        return try {
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Habit title is required." }
            val cleanTarget = targetDays.coerceIn(1L, 365L)
            val payload = mapOf(
                "ownerId" to uid,
                "title" to cleanTitle,
                "category" to category.label,
                "targetDays" to cleanTarget,
                "currentStreak" to 0L,
                "bestStreak" to 0L,
                "totalCheckIns" to 0L,
                "lastCheckInDate" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("habits").document(habitId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun checkInHabitToday(habit: GrowthHabit): Result<Boolean> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/habits/${habit.id}"
        return try {
            val today = GrowthDateUtils.todayKey()
            if (habit.lastCheckInDate == today) {
                return Result.success(false)
            }
            val nextStreak = GrowthDateUtils.nextStreak(
                currentStreak = habit.currentStreak,
                lastCheckInDate = habit.lastCheckInDate,
                today = today
            )
            val nextBest = maxOf(habit.bestStreak, nextStreak)
            val nextTotal = habit.totalCheckIns + 1L
            db.collection("users").document(uid).collection("habits").document(habit.id)
                .update(
                    mapOf(
                        "currentStreak" to nextStreak,
                        "bestStreak" to nextBest,
                        "totalCheckIns" to nextTotal,
                        "lastCheckInDate" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHabit(habitId: String): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/habits/$habitId"
        return try {
            db.collection("users").document(uid).collection("habits").document(habitId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeChallenges(): Flow<List<GrowthChallenge>> = flow {
        requireUserId()
        val path = "challenges"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            GrowthChallenge::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedWith(
                        compareByDescending<GrowthChallenge> { it.isActive() }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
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
                    emit(emptyList())
                }
        )
    }

    fun observeJoinedChallenges(uid: String): Flow<List<JoinedChallengeMarker>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val path = "users/$uid/joinedChallenges"
        emitAll(
            db.collection("users").document(uid).collection("joinedChallenges")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            JoinedChallengeMarker::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeChallengeParticipants(challengeId: String): Flow<List<ChallengeParticipant>> = flow {
        requireUserId()
        val path = "challenges/$challengeId/participants"
        emitAll(
            db.collection("challenges").document(challengeId).collection("participants")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            ChallengeParticipant::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedWith(
                        compareByDescending<ChallengeParticipant> { it.checkInDays }
                            .thenByDescending { it.currentStreak }
                            .thenBy { it.displayName.lowercase() }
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
                    emit(emptyList())
                }
        )
    }

    suspend fun createChallenge(
        hostProfile: UserProfile,
        hostOfficial: Boolean,
        title: String,
        description: String,
        category: PassageCategory,
        durationDays: Long
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val challengeId = "ch_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val path = "challenges/$challengeId"
        return try {
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Challenge title is required." }
            val cleanDesc = description.trim().take(500)
            val cleanDuration = durationDays.coerceIn(1L, 365L)
            val cleanName = hostProfile.displayName.trim().ifBlank { "TGFY Member" }.take(80)
            val cleanHandle = sanitizeHandle(hostProfile.handle, uid)

            val batch = db.batch()
            val challengeRef = db.collection("challenges").document(challengeId)
            batch.set(
                challengeRef,
                mapOf(
                    "hostId" to uid,
                    "hostName" to cleanName,
                    "hostHandle" to cleanHandle,
                    "hostOfficial" to hostOfficial,
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "category" to category.label,
                    "durationDays" to cleanDuration,
                    "participantCount" to 1L,
                    "totalCheckIns" to 0L,
                    "status" to ChallengeStatus.ACTIVE.raw,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val participantRef = challengeRef.collection("participants").document(uid)
            batch.set(
                participantRef,
                mapOf(
                    "challengeId" to challengeId,
                    "uid" to uid,
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "checkInDays" to 0L,
                    "currentStreak" to 0L,
                    "lastCheckInDate" to "",
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val joinedRef = db.collection("users").document(uid)
                .collection("joinedChallenges").document(challengeId)
            batch.set(
                joinedRef,
                mapOf(
                    "challengeId" to challengeId,
                    "lastCheckInDate" to "",
                    "checkInDays" to 0L,
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(challengeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinChallenge(
        challengeId: String,
        profile: UserProfile
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "challenges/$challengeId/participants/$uid"
        return try {
            val challengeRef = db.collection("challenges").document(challengeId)
            val participantRef = challengeRef.collection("participants").document(uid)
            val existing = participantRef.get().await()
            if (existing.exists()) return Result.success(Unit)

            val cleanName = profile.displayName.trim().ifBlank { "TGFY Member" }.take(80)
            val cleanHandle = sanitizeHandle(profile.handle, uid)
            val joinedRef = db.collection("users").document(uid)
                .collection("joinedChallenges").document(challengeId)

            val batch = db.batch()
            batch.set(
                participantRef,
                mapOf(
                    "challengeId" to challengeId,
                    "uid" to uid,
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "checkInDays" to 0L,
                    "currentStreak" to 0L,
                    "lastCheckInDate" to "",
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                joinedRef,
                mapOf(
                    "challengeId" to challengeId,
                    "lastCheckInDate" to "",
                    "checkInDays" to 0L,
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(challengeRef, mapOf("participantCount" to FieldValue.increment(1L)))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun checkInChallengeToday(
        challengeId: String,
        profile: UserProfile
    ): Result<Boolean> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "challenges/$challengeId/participants/$uid"
        return try {
            val today = GrowthDateUtils.todayKey()
            val challengeRef = db.collection("challenges").document(challengeId)
            val participantRef = challengeRef.collection("participants").document(uid)
            val snapshot = participantRef.get().await()
            if (!snapshot.exists()) {
                return Result.failure(IllegalStateException("Join this challenge first before checking in."))
            }
            val currentLast = snapshot.getString("lastCheckInDate").orEmpty()
            if (currentLast == today) {
                return Result.success(false)
            }
            val prevDays = (snapshot.get("checkInDays") as? Number)?.toLong() ?: 0L
            val prevStreak = (snapshot.get("currentStreak") as? Number)?.toLong() ?: 0L
            val nextDays = prevDays + 1L
            val nextStreak = GrowthDateUtils.nextStreak(prevStreak, currentLast, today)
            val cleanName = profile.displayName.trim().ifBlank { "TGFY Member" }.take(80)
            val cleanHandle = sanitizeHandle(profile.handle, uid)
            val joinedRef = db.collection("users").document(uid)
                .collection("joinedChallenges").document(challengeId)

            val batch = db.batch()
            batch.update(
                participantRef,
                mapOf(
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "checkInDays" to nextDays,
                    "currentStreak" to nextStreak,
                    "lastCheckInDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                joinedRef,
                mapOf(
                    "lastCheckInDate" to today,
                    "checkInDays" to nextDays
                )
            )
            batch.update(challengeRef, mapOf("totalCheckIns" to FieldValue.increment(1L)))
            batch.commit().await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun endChallenge(challengeId: String): Result<Unit> {
        val path = "challenges/$challengeId"
        return try {
            requireUserId()
            db.collection("challenges").document(challengeId)
                .update(
                    mapOf(
                        "status" to ChallengeStatus.ENDED.raw,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChallenge(challengeId: String): Result<Unit> {
        val path = "challenges/$challengeId"
        return try {
            requireUserId()
            db.collection("challenges").document(challengeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAllBadges(): Flow<List<SovereignBadge>> = flow {
        requireUserId()
        val path = "userBadges"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            SovereignBadge::class.java,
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

    suspend fun awardBadge(
        recipient: UserProfile,
        badgeKey: String,
        title: String,
        reason: String,
        awardedByName: String
    ): Result<Unit> {
        val adminUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val badgeId = "bdg_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val path = "userBadges/$badgeId"
        return try {
            val cleanTitle = title.trim().take(40)
            require(cleanTitle.isNotEmpty()) { "Badge title is required." }
            val cleanKey = badgeKey.trim().ifBlank { "CUSTOM" }.take(40)
            val cleanReason = reason.trim().take(240)
            val cleanRecipientName = recipient.displayName.trim().ifBlank { "TGFY Member" }.take(80)
            val cleanRecipientHandle = sanitizeHandle(recipient.handle, recipient.uid)
            val cleanAwarder = awardedByName.trim().ifBlank { "TGFY Sovereign" }.take(80)

            db.collection("userBadges").document(badgeId)
                .set(
                    mapOf(
                        "recipientUid" to recipient.uid,
                        "recipientName" to cleanRecipientName,
                        "recipientHandle" to cleanRecipientHandle,
                        "badgeKey" to cleanKey,
                        "title" to cleanTitle,
                        "reason" to cleanReason,
                        "awardedByUid" to adminUid,
                        "awardedByName" to cleanAwarder,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeBadge(badgeId: String): Result<Unit> {
        val path = "userBadges/$badgeId"
        return try {
            requireUserId()
            db.collection("userBadges").document(badgeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
