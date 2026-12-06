package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ImageStorageHelper
import com.example.data.StudioRepository
import com.example.model.CreativeMode
import com.example.model.StudioCreation
import com.example.model.UiState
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

class GalleryViewModel(
    private val repository: StudioRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _selectedFilterMode = MutableStateFlow<CreativeMode?>(null)
    val selectedFilterMode: StateFlow<CreativeMode?> = _selectedFilterMode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val rawCreations: StateFlow<UiState<List<StudioCreation>>> =
        repository.observeUserCreations(currentUserId)
            .map<List<StudioCreation>, UiState<List<StudioCreation>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("GalleryVM", "Error observing creations", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load gallery"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val creationsState: StateFlow<UiState<List<StudioCreation>>> = combine(
        rawCreations,
        _selectedFilterMode,
        _searchQuery
    ) { state, filterMode, query ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val q = query.trim().lowercase()
                val filtered = state.data.filter { item ->
                    val modeMatches = filterMode == null || item.creativeMode == filterMode
                    val queryMatches = q.isEmpty() || item.prompt.lowercase().contains(q)
                    modeMatches && queryMatches
                }
                UiState.Success(filtered)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    fun setFilterMode(mode: CreativeMode?) {
        _selectedFilterMode.value = mode
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun deleteCreation(creationId: String, successMsg: String) {
        viewModelScope.launch {
            repository.deleteCreation(creationId).fold(
                onSuccess = { _feedbackMessage.value = successMsg },
                onFailure = { err -> _feedbackMessage.value = err.localizedMessage ?: "Delete failed" }
            )
        }
    }

    fun downloadCreation(context: Context, creation: StudioCreation, successMsg: String) {
        viewModelScope.launch {
            val bmp = ImageStorageHelper.loadBitmapFromPathOrBase64(
                localPath = creation.localEditedPath,
                fallbackBase64 = creation.editedThumbnailBase64
            )
            if (bmp != null) {
                ImageStorageHelper.saveBitmapToDevicePictures(context, bmp).fold(
                    onSuccess = { _feedbackMessage.value = successMsg },
                    onFailure = { e -> _feedbackMessage.value = e.localizedMessage ?: "Download failed" }
                )
            }
        }
    }

    fun shareCreation(context: Context, creation: StudioCreation, title: String) {
        viewModelScope.launch {
            val bmp = ImageStorageHelper.loadBitmapFromPathOrBase64(
                localPath = creation.localEditedPath,
                fallbackBase64 = creation.editedThumbnailBase64
            )
            if (bmp != null) {
                ImageStorageHelper.shareBitmap(context, bmp, title)
            }
        }
    }

    suspend fun loadOriginalAndEdited(creation: StudioCreation): Pair<Bitmap?, Bitmap?> {
        val edited = ImageStorageHelper.loadBitmapFromPathOrBase64(
            localPath = creation.localEditedPath,
            fallbackBase64 = creation.editedThumbnailBase64
        )
        val original = if (creation.hasOriginalInput) {
            ImageStorageHelper.loadBitmapFromPathOrBase64(
                localPath = creation.localOriginalPath,
                fallbackBase64 = creation.originalThumbnailBase64
            )
        } else null
        return original to edited
    }
}
