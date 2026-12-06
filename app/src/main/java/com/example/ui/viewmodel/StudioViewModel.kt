package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiStudioEngine
import com.example.core.AppLanguage
import com.example.core.StudioLocalizedStrings
import com.example.data.ImageStorageHelper
import com.example.data.StudioRepository
import com.example.model.CreativeMode
import com.example.model.StudioCreation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AiGenUiState {
    data object Idle : AiGenUiState
    data object Loading : AiGenUiState
    data class Success(
        val editedBitmap: Bitmap,
        val originalBitmap: Bitmap?,
        val prompt: String,
        val mode: CreativeMode,
        val isSaved: Boolean = false
    ) : AiGenUiState
    data class Error(val message: String) : AiGenUiState
}

data class StudioEditorState(
    val sourceBitmap: Bitmap? = null,
    val selectedMode: CreativeMode = CreativeMode.MODE_PORTRAIT,
    val promptText: String = "",
    val preserveFace: Boolean = true,
    val isEnhancingPrompt: Boolean = false,
    val isSavingToGallery: Boolean = false,
    val isDownloading: Boolean = false,
    val aiGenState: AiGenUiState = AiGenUiState.Idle,
    val toastMessage: String? = null
)

class StudioViewModel(
    private val repository: StudioRepository,
    private val aiEngine: AiStudioEngine,
    private val currentUserId: String
) : ViewModel() {

    private val _state = MutableStateFlow(StudioEditorState())
    val state: StateFlow<StudioEditorState> = _state.asStateFlow()

    fun selectMode(mode: CreativeMode) {
        _state.update { it.copy(selectedMode = mode) }
    }

    fun updatePrompt(text: String) {
        _state.update { it.copy(promptText = text.take(1000)) }
    }

    fun applyPresetPrompt(prompt: String, mode: CreativeMode) {
        _state.update {
            it.copy(
                promptText = prompt.take(1000),
                selectedMode = mode
            )
        }
    }

    fun togglePreserveFace(enabled: Boolean) {
        _state.update { it.copy(preserveFace = enabled) }
    }

    fun clearSourcePhoto() {
        _state.update { it.copy(sourceBitmap = null) }
    }

    fun clearToast() {
        _state.update { it.copy(toastMessage = null) }
    }

    fun onPhotoPicked(context: Context, uri: Uri) {
        viewModelScope.launch {
            val decoded = ImageStorageHelper.decodeBitmapFromUri(context, uri)
            if (decoded != null) {
                _state.update { it.copy(sourceBitmap = decoded) }
            } else {
                _state.update {
                    it.copy(toastMessage = "Could not load selected image. Try JPG, PNG, or WEBP.")
                }
            }
        }
    }

    fun enhancePrompt(language: AppLanguage) {
        val currentPrompt = _state.value.promptText.trim()
        if (currentPrompt.isBlank() || _state.value.isEnhancingPrompt) return

        viewModelScope.launch {
            _state.update { it.copy(isEnhancingPrompt = true) }
            val result = aiEngine.enhancePrompt(
                rawPrompt = currentPrompt,
                mode = _state.value.selectedMode,
                languageCode = language.code
            )
            result.fold(
                onSuccess = { enhanced ->
                    _state.update {
                        it.copy(
                            promptText = enhanced,
                            isEnhancingPrompt = false
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isEnhancingPrompt = false,
                            toastMessage = err.localizedMessage ?: "Prompt enhancement failed."
                        )
                    }
                }
            )
        }
    }

    fun generate(isSuspended: Boolean, strings: StudioLocalizedStrings) {
        if (isSuspended) {
            _state.update { it.copy(aiGenState = AiGenUiState.Error(strings.suspendedNotice)) }
            return
        }

        val current = _state.value
        val prompt = current.promptText.trim()
        if (prompt.isBlank()) {
            _state.update { it.copy(toastMessage = strings.errorEmptyPrompt) }
            return
        }
        if (current.sourceBitmap == null && current.selectedMode.requiresInputPhoto) {
            _state.update { it.copy(toastMessage = strings.errorNeedPhotoOrArtMode) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(aiGenState = AiGenUiState.Loading) }
            val result = aiEngine.generateOrEditImage(
                inputBitmap = current.sourceBitmap,
                userPrompt = prompt,
                mode = current.selectedMode,
                preserveFace = current.preserveFace
            )
            result.fold(
                onSuccess = { generated ->
                    _state.update {
                        it.copy(
                            aiGenState = AiGenUiState.Success(
                                editedBitmap = generated,
                                originalBitmap = current.sourceBitmap,
                                prompt = prompt,
                                mode = current.selectedMode,
                                isSaved = false
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            aiGenState = AiGenUiState.Error(
                                err.localizedMessage ?: "AI image generation failed."
                            )
                        )
                    }
                }
            )
        }
    }

    fun saveResultToGallery(context: Context, strings: StudioLocalizedStrings) {
        val success = _state.value.aiGenState as? AiGenUiState.Success ?: return
        if (success.isSaved || _state.value.isSavingToGallery) return

        viewModelScope.launch {
            _state.update { it.copy(isSavingToGallery = true) }
            val localEditedPath = ImageStorageHelper.saveBitmapToAppGallery(
                context = context,
                bitmap = success.editedBitmap,
                prefix = "edited_${currentUserId.take(6)}"
            )
            val localOriginalPath = success.originalBitmap?.let { orig ->
                ImageStorageHelper.saveBitmapToAppGallery(
                    context = context,
                    bitmap = orig,
                    prefix = "orig_${currentUserId.take(6)}"
                )
            }
            val editedThumb = ImageStorageHelper.bitmapToThumbnailBase64(success.editedBitmap)
            val origThumb = success.originalBitmap?.let {
                ImageStorageHelper.bitmapToThumbnailBase64(it)
            }

            val saveResult = repository.saveCreation(
                mode = success.mode,
                prompt = success.prompt,
                preserveFace = _state.value.preserveFace,
                hasOriginalInput = success.originalBitmap != null,
                localOriginalPath = localOriginalPath,
                localEditedPath = localEditedPath,
                editedThumbnailBase64 = editedThumb,
                originalThumbnailBase64 = origThumb
            )

            saveResult.fold(
                onSuccess = {
                    _state.update { st ->
                        val updatedSuccess = (st.aiGenState as? AiGenUiState.Success)?.copy(isSaved = true)
                        st.copy(
                            isSavingToGallery = false,
                            aiGenState = updatedSuccess ?: st.aiGenState,
                            toastMessage = strings.savedGalleryMessage
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isSavingToGallery = false,
                            toastMessage = err.localizedMessage ?: "Failed to save to gallery."
                        )
                    }
                }
            )
        }
    }

    fun downloadResult(context: Context, strings: StudioLocalizedStrings) {
        val success = _state.value.aiGenState as? AiGenUiState.Success ?: return
        if (_state.value.isDownloading) return

        viewModelScope.launch {
            _state.update { it.copy(isDownloading = true) }
            val res = ImageStorageHelper.saveBitmapToDevicePictures(context, success.editedBitmap)
            _state.update {
                it.copy(
                    isDownloading = false,
                    toastMessage = res.fold(
                        onSuccess = { strings.downloadedMessage },
                        onFailure = { e -> e.localizedMessage ?: "Download failed." }
                    )
                )
            }
        }
    }

    fun shareResult(context: Context, title: String) {
        val success = _state.value.aiGenState as? AiGenUiState.Success ?: return
        viewModelScope.launch {
            ImageStorageHelper.shareBitmap(context, success.editedBitmap, title)
        }
    }

    fun editResultAgain() {
        val success = _state.value.aiGenState as? AiGenUiState.Success ?: return
        _state.update {
            it.copy(
                sourceBitmap = success.editedBitmap,
                aiGenState = AiGenUiState.Idle
            )
        }
    }

    fun loadCreationForEdit(creation: StudioCreation) {
        viewModelScope.launch {
            val bmp = ImageStorageHelper.loadBitmapFromPathOrBase64(
                localPath = creation.localEditedPath,
                fallbackBase64 = creation.editedThumbnailBase64
            )
            _state.update {
                it.copy(
                    sourceBitmap = bmp,
                    selectedMode = creation.creativeMode,
                    promptText = creation.prompt,
                    preserveFace = creation.preserveFace,
                    aiGenState = AiGenUiState.Idle
                )
            }
        }
    }
}
