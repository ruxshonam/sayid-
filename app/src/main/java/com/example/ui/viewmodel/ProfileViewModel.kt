package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.LanguageManager
import com.example.data.StudioRepository
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val repository: StudioRepository,
    private val languageManager: LanguageManager,
    private val currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("ProfileVM", "Error observing user profile", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val isAdmin: StateFlow<Boolean> =
        repository.observeIsAdmin(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(false)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = false
            )

    fun syncProfileOnSignIn(user: FirebaseUser, currentLanguage: AppLanguage) {
        viewModelScope.launch {
            repository.ensureUserProfile(user, currentLanguage.code)
        }
    }

    fun selectLanguage(language: AppLanguage) {
        viewModelScope.launch {
            languageManager.setLanguage(language)
            repository.updatePreferredLanguage(currentUserId, language.code)
        }
    }
}
