package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StudioRepository
import com.example.model.CreativeMode
import com.example.model.StudioCreation
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdminStats(
    val totalUsers: Int = 0,
    val activeUsers: Int = 0,
    val suspendedUsers: Int = 0,
    val totalCreations: Int = 0,
    val flaggedOrHiddenCreations: Int = 0,
    val modeBreakdown: Map<CreativeMode, Int> = emptyMap()
)

class AdminViewModel(
    private val repository: StudioRepository,
    @Suppress("unused") private val currentUserId: String
) : ViewModel() {

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    val usersState: StateFlow<UiState<List<UserProfile>>> =
        repository.observeAllUsers()
            .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("AdminVM", "Error observing users", rootError)
                emit(UiState.Error(rootError.message ?: "Unauthorized or failed to load users"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val creationsState: StateFlow<UiState<List<StudioCreation>>> =
        repository.observeAllCreations()
            .map<List<StudioCreation>, UiState<List<StudioCreation>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("AdminVM", "Error observing all creations", rootError)
                emit(UiState.Error(rootError.message ?: "Unauthorized or failed to load creations"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val statsState: StateFlow<AdminStats> = combine(usersState, creationsState) { usersUi, creationsUi ->
        val users = (usersUi as? UiState.Success)?.data.orEmpty()
        val creations = (creationsUi as? UiState.Success)?.data.orEmpty()
        val breakdown = creations.groupingBy { it.creativeMode }.eachCount()
        AdminStats(
            totalUsers = users.size,
            activeUsers = users.count { !it.isSuspended },
            suspendedUsers = users.count { it.isSuspended },
            totalCreations = creations.size,
            flaggedOrHiddenCreations = creations.count { it.moderationStatus != "approved" },
            modeBreakdown = breakdown
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AdminStats()
    )

    fun clearFeedback() {
        _feedback.value = null
    }

    fun toggleUserSuspension(user: UserProfile) {
        val nextStatus = if (user.isSuspended) "active" else "suspended"
        viewModelScope.launch {
            repository.adminUpdateUserRoleAndStatus(
                targetUserId = user.userId,
                role = user.role,
                status = nextStatus
            ).onFailure { err ->
                _feedback.value = err.localizedMessage ?: "Failed to update user status"
            }
        }
    }

    fun toggleUserRole(user: UserProfile) {
        val nextRole = if (user.isAdminRole) "user" else "admin"
        viewModelScope.launch {
            repository.adminUpdateUserRoleAndStatus(
                targetUserId = user.userId,
                role = nextRole,
                status = user.status
            ).onFailure { err ->
                _feedback.value = err.localizedMessage ?: "Failed to update user role"
            }
        }
    }

    fun updateCreationModeration(creationId: String, status: String) {
        viewModelScope.launch {
            repository.adminUpdateCreationModeration(creationId, status).onFailure { err ->
                _feedback.value = err.localizedMessage ?: "Failed to update moderation status"
            }
        }
    }

    fun deleteCreation(creationId: String) {
        viewModelScope.launch {
            repository.deleteCreation(creationId).onFailure { err ->
                _feedback.value = err.localizedMessage ?: "Failed to delete creation"
            }
        }
    }
}
