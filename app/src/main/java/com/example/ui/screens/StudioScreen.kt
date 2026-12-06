package com.example.ui.screens

import android.content.ClipDescription
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraEnhance
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.AppLanguage
import com.example.core.StudioLocalizedStrings
import com.example.model.CreativeMode
import com.example.model.ReadyPromptsCatalog
import com.example.ui.components.BeforeAfterSlider
import com.example.ui.components.FuturisticAiLoader
import com.example.ui.components.LanguageSwitcherBar
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.SideBySideComparison
import com.example.ui.components.StudioGlassCard
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StudioCardElevated
import com.example.ui.theme.StudioDeepObsidian
import com.example.ui.theme.StudioVoidBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AiGenUiState
import com.example.ui.viewmodel.StudioViewModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StudioScreen(
    viewModel: StudioViewModel,
    language: AppLanguage,
    strings: StudioLocalizedStrings,
    isSuspended: Boolean,
    onLanguageSelected: (AppLanguage) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onPhotoPicked(context, uri)
        }
    }

    var isDragOver by remember { mutableStateOf(false) }
    val dragTarget = remember(context) {
        object : DragAndDropTarget {
            override fun onStarted(event: DragAndDropEvent) {
                isDragOver = true
            }

            override fun onEnded(event: DragAndDropEvent) {
                isDragOver = false
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                isDragOver = false
                val clipData = event.toAndroidDragEvent().clipData ?: return false
                if (clipData.itemCount > 0) {
                    val uri = clipData.getItemAt(0).uri
                    if (uri != null) {
                        viewModel.onPhotoPicked(context, uri)
                        return true
                    }
                }
                return false
            }
        }
    }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (msg != null) {
            onShowMessage(msg)
            viewModel.clearToast()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Top Bar + Language Switcher
        Row(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.brandTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = strings.brandSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )
            }
            LanguageSwitcherBar(
                currentLanguage = language,
                onLanguageSelected = onLanguageSelected
            )
        }

        // Suspended account alert if applicable
        if (isSuspended) {
            StudioGlassCard(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = strings.suspendedNotice,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusError
                )
            }
        }

        // 1. Photo Upload & Preview Zone
        StudioGlassCard(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .dragAndDropTarget(
                    shouldStartDragAndDrop = { event ->
                        event.mimeTypes().any { it.startsWith("image/") }
                    },
                    target = dragTarget
                ),
            glowAccent = isDragOver || state.sourceBitmap != null
        ) {
            val sourceBitmap = state.sourceBitmap
            if (sourceBitmap == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(185.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("upload_photo_zone")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_studio_1796547368513),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(StudioVoidBlack.copy(alpha = 0.72f))
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(listOf(NeonCyan, ElectricViolet)),
                                shape = RoundedCornerShape(18.dp)
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(ElectricViolet.copy(alpha = 0.25f))
                                .border(1.dp, NeonCyan.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = strings.uploadButton,
                                tint = NeonCyan,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = strings.uploadTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.uploadSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CyberBlue.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = strings.supportsFormats,
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            } else {
                val aspect = remember(sourceBitmap) {
                    (sourceBitmap.width.toFloat() / sourceBitmap.height.coerceAtLeast(1)).coerceIn(0.75f, 1.75f)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .aspectRatio(aspect)
                        .clip(RoundedCornerShape(18.dp))
                        .background(StudioDeepObsidian)
                ) {
                    Image(
                        bitmap = sourceBitmap.asImageBitmap(),
                        contentDescription = strings.photoLoadedBadge,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        shape = RoundedCornerShape(50),
                        color = StudioVoidBlack.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = strings.photoLoadedBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = StudioVoidBlack.copy(alpha = 0.82f),
                            modifier = Modifier
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("replace_photo_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = strings.replacePhoto,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = strings.replacePhoto,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = StudioVoidBlack.copy(alpha = 0.82f),
                            modifier = Modifier
                                .clickable { viewModel.clearSourcePhoto() }
                                .testTag("clear_photo_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.clearPhoto,
                                    tint = StatusError,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = strings.clearPhoto,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Creative AI Modes Carousel
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
        ) {
            Text(
                text = strings.modesTitle,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.padding(bottom = 10.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                items(CreativeMode.studioModes, key = { it.id }) { mode ->
                    val selected = state.selectedMode == mode
                    CreativeModeCard(
                        mode = mode,
                        title = mode.localizedTitle(language),
                        selected = selected,
                        onClick = { viewModel.selectMode(mode) }
                    )
                }
            }
        }

        // 3. AI Prompt System & Controls
        StudioGlassCard(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.promptSectionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                TextButton(
                    onClick = { viewModel.enhancePrompt(language) },
                    enabled = state.promptText.isNotBlank() && !state.isEnhancingPrompt,
                    modifier = Modifier.testTag("enhance_prompt_button")
                ) {
                    if (state.isEnhancingPrompt) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = NeonCyan
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.enhancingPrompt, color = NeonCyan)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = strings.enhancePrompt,
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.enhancePrompt, color = NeonCyan)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = state.promptText,
                onValueChange = viewModel::updatePrompt,
                placeholder = {
                    Text(
                        text = strings.promptPlaceholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = ElectricViolet.copy(alpha = 0.45f),
                    focusedContainerColor = StudioDeepObsidian.copy(alpha = 0.7f),
                    unfocusedContainerColor = StudioDeepObsidian.copy(alpha = 0.55f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = NeonCyan
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("prompt_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = strings.readyPromptsTitle,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ReadyPromptsCatalog.presets, key = { it.id }) { preset ->
                    AssistChip(
                        onClick = {
                            viewModel.applyPresetPrompt(preset.prompt(language), preset.mode)
                        },
                        label = {
                            Text(
                                text = preset.title(language),
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = StudioCardElevated,
                            labelColor = TextPrimary
                        ),
                        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.4f)),
                        modifier = Modifier.testTag("preset_${preset.id}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Preserve Facial Features Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioDeepObsidian.copy(alpha = 0.65f))
                    .clickable { viewModel.togglePreserveFace(!state.preserveFace) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FaceRetouchingNatural,
                        contentDescription = null,
                        tint = NeonCyan
                    )
                    Column {
                        Text(
                            text = strings.preserveFaceTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = strings.preserveFaceSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Switch(
                    checked = state.preserveFace,
                    onCheckedChange = viewModel::togglePreserveFace,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = StudioVoidBlack,
                        checkedTrackColor = NeonCyan,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = StudioCardElevated
                    ),
                    modifier = Modifier.testTag("preserve_face_switch")
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            val isGenerating = state.aiGenState is AiGenUiState.Loading
            NeonGradientButton(
                text = if (isGenerating) strings.generatingStatus else strings.generateButton,
                enabled = !isGenerating && !isSuspended,
                onClick = { viewModel.generate(isSuspended, strings) },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = TextPrimary
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("generate_button")
            )
        }

        // 4. AI Generation Loading / Result / Error Section
        AnimatedVisibility(
            visible = state.aiGenState !is AiGenUiState.Idle,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            when (val aiState = state.aiGenState) {
                is AiGenUiState.Idle -> Unit
                is AiGenUiState.Loading -> {
                    FuturisticAiLoader(
                        statusText = strings.generatingStatus,
                        hintText = strings.generatingHint,
                        modifier = Modifier.widthIn(max = 720.dp)
                    )
                }

                is AiGenUiState.Error -> {
                    StudioGlassCard(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = aiState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusError
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { viewModel.generate(isSuspended, strings) },
                            border = BorderStroke(1.dp, StatusError.copy(alpha = 0.7f)),
                            modifier = Modifier.testTag("retry_generate_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = StatusError)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.retryButton, color = StatusError)
                        }
                    }
                }

                is AiGenUiState.Success -> {
                    StudioResultCard(
                        result = aiState,
                        strings = strings,
                        isSaving = state.isSavingToGallery,
                        isDownloading = state.isDownloading,
                        onDownload = { viewModel.downloadResult(context, strings) },
                        onSaveToGallery = { viewModel.saveResultToGallery(context, strings) },
                        onEditAgain = { viewModel.editResultAgain() },
                        onShare = { viewModel.shareResult(context, strings.brandTitle) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun CreativeModeCard(
    mode: CreativeMode,
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val icon: ImageVector = when (mode) {
        CreativeMode.MODE_3D -> Icons.Rounded.ViewInAr
        CreativeMode.MODE_CARTOON -> Icons.Rounded.Brush
        CreativeMode.MODE_PORTRAIT -> Icons.Rounded.CameraEnhance
        CreativeMode.MODE_FASHION -> Icons.Rounded.Checkroom
        CreativeMode.MODE_FANTASY -> Icons.Rounded.Public
        CreativeMode.MODE_BACKGROUND -> Icons.Rounded.Landscape
        CreativeMode.MODE_AI_ART, CreativeMode.MODE_CUSTOM -> Icons.Rounded.Palette
    }

    val borderBrush = if (selected) {
        Brush.linearGradient(listOf(NeonCyan, ElectricViolet))
    } else {
        Brush.linearGradient(listOf(ElectricViolet.copy(alpha = 0.3f), Color.White.copy(alpha = 0.08f)))
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) ElectricViolet.copy(alpha = 0.24f) else StudioCardElevated.copy(alpha = 0.85f),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderBrush),
        modifier = Modifier
            .width(126.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("mode_card_${mode.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) NeonCyan.copy(alpha = 0.22f)
                        else StudioDeepObsidian
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) NeonCyan else TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StudioResultCard(
    result: AiGenUiState.Success,
    strings: StudioLocalizedStrings,
    isSaving: Boolean,
    isDownloading: Boolean,
    onDownload: () -> Unit,
    onSaveToGallery: () -> Unit,
    onEditAgain: () -> Unit,
    onShare: () -> Unit
) {
    var useSliderView by remember(result) { mutableStateOf(true) }

    StudioGlassCard(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth(),
        glowAccent = true
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.resultTitle,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            if (result.originalBitmap != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = useSliderView,
                        onClick = { useSliderView = true },
                        label = { Text(strings.viewSlider) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                            selectedLabelColor = NeonCyan
                        )
                    )
                    FilterChip(
                        selected = !useSliderView,
                        onClick = { useSliderView = false },
                        label = { Text(strings.viewSideBySide) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                            selectedLabelColor = NeonCyan
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (result.originalBitmap != null) {
            if (useSliderView) {
                BeforeAfterSlider(
                    beforeBitmap = result.originalBitmap,
                    afterBitmap = result.editedBitmap,
                    beforeLabel = strings.labelBefore,
                    afterLabel = strings.labelAfter
                )
            } else {
                SideBySideComparison(
                    beforeBitmap = result.originalBitmap,
                    afterBitmap = result.editedBitmap,
                    beforeLabel = strings.labelBefore,
                    afterLabel = strings.labelAfter
                )
            }
        } else {
            val aspect = (result.editedBitmap.width.toFloat() / result.editedBitmap.height.coerceAtLeast(1))
                .coerceIn(0.75f, 1.75f)
            Image(
                bitmap = result.editedBitmap.asImageBitmap(),
                contentDescription = strings.resultTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspect)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Action Buttons Row 1: Save to Gallery + Download
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeonGradientButton(
                text = if (result.isSaved) strings.actionSaved else strings.actionSaveGallery,
                enabled = !result.isSaved && !isSaving,
                onClick = onSaveToGallery,
                icon = {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = TextPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (result.isSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            tint = if (result.isSaved) StatusSuccess else TextPrimary
                        )
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_to_gallery_button")
            )

            OutlinedButton(
                onClick = onDownload,
                enabled = !isDownloading,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("download_image_button")
            ) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = NeonCyan,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = NeonCyan)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.actionDownload,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Action Buttons Row 2: Edit Again + Share
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onEditAgain,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.55f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("edit_again_button")
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, tint = ElectricViolet)
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.actionEditAgain, color = TextPrimary)
            }

            IconButton(
                onClick = onShare,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioCardElevated)
                    .border(1.dp, CyberBlue.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .testTag("share_image_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = strings.actionShare,
                    tint = CyberBlue
                )
            }
        }
    }
}
