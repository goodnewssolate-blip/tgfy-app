package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChallengeParticipant
import com.example.data.GrowthChallenge
import com.example.data.GrowthHabit
import com.example.data.GrowthRankSummary
import com.example.data.GrowthRepository
import com.example.data.JoinedChallengeMarker
import com.example.data.PassageCategory
import com.example.data.SovereignBadge
import com.example.data.UserProfile
import com.example.data.buildGrowthRankSummary
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class GrowthViewModel(
    private val repository: GrowthRepository,
    val currentUserId: String
) : ViewModel() {

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    val habits: StateFlow<List<GrowthHabit>> = repository.observeMyHabits(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val challenges: StateFlow<List<GrowthChallenge>> = repository.observeChallenges()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val joinedMarkers: StateFlow<Map<String, JoinedChallengeMarker>> =
        repository.observeJoinedChallenges(currentUserId)
            .map { list -> list.associateBy { it.challengeId } }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyMap())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyMap()
            )

    val allBadges: StateFlow<List<SovereignBadge>> = repository.observeAllBadges()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val badgesByUid: StateFlow<Map<String, List<SovereignBadge>>> = allBadges
        .map { list -> list.groupBy { it.recipientUid } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    private val _selectedChallengeId = MutableStateFlow<String?>(null)
    val selectedChallengeParticipants: StateFlow<List<ChallengeParticipant>> = _selectedChallengeId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList())
            else repository.observeChallengeParticipants(id)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val myRankSummary: StateFlow<GrowthRankSummary> = combine(
        habits,
        joinedMarkers,
        challenges,
        badgesByUid
    ) { myHabits, joinedMap, allChallenges, badgeMap ->
        val totalHabitCheckIns = myHabits.sumOf { it.totalCheckIns }
        val bestHabitStreak = myHabits.maxOfOrNull { it.bestStreak } ?: 0L
        val challengeCheckIns = joinedMap.values.sumOf { it.checkInDays }
        val hostedCount = allChallenges.count { it.hostId == currentUserId }
        val badgeCount = badgeMap[currentUserId]?.size ?: 0
        buildGrowthRankSummary(
            totalHabitCheckIns = totalHabitCheckIns,
            bestStreak = bestHabitStreak,
            challengeCheckIns = challengeCheckIns,
            challengesHosted = hostedCount,
            sovereignBadgeCount = badgeCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = buildGrowthRankSummary(0, 0, 0, 0, 0)
    )

    fun selectChallengeForDetails(challengeId: String?) {
        _selectedChallengeId.value = challengeId
    }

    fun createHabit(title: String, category: PassageCategory, targetDays: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.createHabit(title, category, targetDays)
                .onSuccess {
                    _events.tryEmit("Habit added! Check in daily to build your streak.")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.message ?: "Could not add habit.") }
            _isSaving.value = false
        }
    }

    fun checkInHabit(habit: GrowthHabit) {
        viewModelScope.launch {
            repository.checkInHabitToday(habit)
                .onSuccess { updated ->
                    if (updated) {
                        _events.tryEmit("Checked in! Streak growing.")
                    } else {
                        _events.tryEmit("Already checked in today.")
                    }
                }
                .onFailure { _events.tryEmit(it.message ?: "Could not check in.") }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            repository.deleteHabit(habitId)
                .onSuccess { _events.tryEmit("Habit removed.") }
                .onFailure { _events.tryEmit(it.message ?: "Could not remove habit.") }
        }
    }

    fun createChallenge(
        hostProfile: UserProfile,
        hostOfficial: Boolean,
        title: String,
        description: String,
        category: PassageCategory,
        durationDays: Long,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.createChallenge(
                hostProfile = hostProfile,
                hostOfficial = hostOfficial,
                title = title,
                description = description,
                category = category,
                durationDays = durationDays
            )
                .onSuccess {
                    _events.tryEmit("Challenge launched! Others can now join and follow up.")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.message ?: "Could not launch challenge.") }
            _isSaving.value = false
        }
    }

    fun joinChallenge(challengeId: String, profile: UserProfile) {
        viewModelScope.launch {
            repository.joinChallenge(challengeId, profile)
                .onSuccess { _events.tryEmit("You joined the challenge!") }
                .onFailure { _events.tryEmit(it.message ?: "Could not join challenge.") }
        }
    }

    fun checkInChallenge(challengeId: String, profile: UserProfile) {
        viewModelScope.launch {
            repository.checkInChallengeToday(challengeId, profile)
                .onSuccess { updated ->
                    if (updated) {
                        _events.tryEmit("Challenge check-in logged!")
                    } else {
                        _events.tryEmit("Already checked in to this challenge today.")
                    }
                }
                .onFailure { _events.tryEmit(it.message ?: "Could not log check-in.") }
        }
    }

    fun endChallenge(challengeId: String) {
        viewModelScope.launch {
            repository.endChallenge(challengeId)
                .onSuccess { _events.tryEmit("Challenge marked as ended.") }
                .onFailure { _events.tryEmit(it.message ?: "Could not end challenge.") }
        }
    }

    fun deleteChallenge(challengeId: String) {
        viewModelScope.launch {
            repository.deleteChallenge(challengeId)
                .onSuccess { _events.tryEmit("Challenge deleted.") }
                .onFailure { _events.tryEmit(it.message ?: "Could not delete challenge.") }
        }
    }

    fun awardBadge(
        recipient: UserProfile,
        badgeKey: String,
        title: String,
        reason: String,
        awardedByName: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.awardBadge(
                recipient = recipient,
                badgeKey = badgeKey,
                title = title,
                reason = reason,
                awardedByName = awardedByName
            )
                .onSuccess {
                    _events.tryEmit("Awarded \"$title\" badge to @${recipient.handle}!")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.message ?: "Could not award badge.") }
            _isSaving.value = false
        }
    }

    fun revokeBadge(badgeId: String) {
        viewModelScope.launch {
            repository.revokeBadge(badgeId)
                .onSuccess { _events.tryEmit("Badge removed.") }
                .onFailure { _events.tryEmit(it.message ?: "Could not remove badge.") }
        }
    }
}
