package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.AppLanguage
import com.example.core.StudioLocalizedStrings
import com.example.data.ImageStorageHelper
import com.example.model.CreativeMode
import com.example.model.StudioCreation
import com.example.model.UiState
import com.example.ui.components.BeforeAfterSlider
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.SideBySideComparison
import com.example.ui.components.StudioGlassCard
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusError
import com.example.ui.theme.StudioCardElevated
import com.example.ui.theme.StudioDeepObsidian
import com.example.ui.theme.StudioVoidBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.GalleryViewModel

@Composable
fun GalleryScreen(
    viewModel: GalleryViewModel,
    language: AppLanguage,
    strings: StudioLocalizedStrings,
    onEditCreation: (StudioCreation) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val creationsState by viewModel.creationsState.collectAsStateWithLifecycle()
    val filterMode by viewModel.selectedFilterMode.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var selectedCreation by remember { mutableStateOf<StudioCreation?>(null) }

    LaunchedEffect(feedback) {
        val msg = feedback
        if (msg != null) {
            onShowMessage(msg)
            viewModel.clearFeedback()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth()
        ) {
            Text(
                text = strings.galleryTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = strings.gallerySubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = NeonCyan
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = viewModel::setSearchQuery,
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan)
                },
                placeholder = {
                    Text(strings.gallerySearchPlaceholder, color = TextMuted)
                },
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = ElectricViolet.copy(alpha = 0.4f),
                    focusedContainerColor = StudioDeepObsidian,
                    unfocusedContainerColor = StudioDeepObsidian.copy(alpha = 0.7f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gallery_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filterMode == null,
                        onClick = { viewModel.setFilterMode(null) },
                        label = { Text(strings.galleryFilterAll) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                            selectedLabelColor = NeonCyan
                        )
                    )
                }
                items(CreativeMode.studioModes, key = { it.id }) { mode ->
                    FilterChip(
                        selected = filterMode == mode,
                        onClick = { viewModel.setFilterMode(mode) },
                        label = { Text(mode.localizedTitle(language)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                            selectedLabelColor = NeonCyan
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (val state = creationsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NeonCyan)
                }
            }

            is UiState.Error -> {
                StudioGlassCard(modifier = Modifier.widthIn(max = 560.dp)) {
                    Text(text = state.message, color = StatusError)
                }
            }

            is UiState.Success -> {
                val items = state.data
                if (items.isEmpty()) {
                    StudioGlassCard(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_gallery_1796547369557),
                                contentDescription = strings.galleryEmptyTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(18.dp))
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = strings.galleryEmptyTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.galleryEmptySubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxSize()
                    ) {
                        items(items, key = { it.id }) { creation ->
                            GalleryCreationTile(
                                creation = creation,
                                language = language,
                                onClick = { selectedCreation = creation }
                            )
                        }
                    }
                }
            }
        }
    }

    selectedCreation?.let { creation ->
        CreationDetailDialog(
            creation = creation,
            viewModel = viewModel,
            language = language,
            strings = strings,
            onDismiss = { selectedCreation = null },
            onDownload = {
                viewModel.downloadCreation(context, creation, strings.downloadedMessage)
            },
            onShare = {
                viewModel.shareCreation(context, creation, strings.brandTitle)
            },
            onEditAgain = {
                selectedCreation = null
                onEditCreation(creation)
            },
            onDelete = {
                selectedCreation = null
                viewModel.deleteCreation(creation.id, strings.galleryDeleted)
            }
        )
    }
}

@Composable
private fun GalleryCreationTile(
    creation: StudioCreation,
    language: AppLanguage,
    onClick: () -> Unit
) {
    val thumbBitmap by produceState<Bitmap?>(initialValue = null, creation.id, creation.localEditedPath) {
        value = ImageStorageHelper.loadBitmapFromPathOrBase64(
            localPath = creation.localEditedPath,
            fallbackBase64 = creation.editedThumbnailBase64
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.85f)
            .clip(RoundedCornerShape(20.dp))
            .background(StudioCardElevated)
            .border(1.dp, ElectricViolet.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("gallery_item_${creation.id}")
    ) {
        val bmp = thumbBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = creation.prompt,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = NeonCyan)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, StudioVoidBlack.copy(alpha = 0.9f))
                    )
                )
        )

        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            shape = RoundedCornerShape(50),
            color = StudioVoidBlack.copy(alpha = 0.78f)
        ) {
            Text(
                text = creation.creativeMode.localizedTitle(language),
                style = MaterialTheme.typography.labelSmall,
                color = NeonCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        Text(
            text = creation.prompt,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        )
    }
}

@Composable
private fun CreationDetailDialog(
    creation: StudioCreation,
    viewModel: GalleryViewModel,
    language: AppLanguage,
    strings: StudioLocalizedStrings,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onEditAgain: () -> Unit,
    onDelete: () -> Unit
) {
    val pairState by produceState<Pair<Bitmap?, Bitmap?>?>(initialValue = null, creation.id) {
        value = viewModel.loadOriginalAndEdited(creation)
    }
    var useSlider by remember { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        StudioGlassCard(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 620.dp)
                .fillMaxWidth(),
            glowAccent = true
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ElectricViolet.copy(alpha = 0.3f)
                    ) {
                        Text(
                            text = creation.creativeMode.localizedTitle(language),
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.closeButton,
                            tint = TextPrimary
                        )
                    }
                }

                val pair = pairState
                if (pair == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = NeonCyan)
                    }
                } else {
                    val (original, edited) = pair
                    if (original != null && edited != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = useSlider,
                                onClick = { useSlider = true },
                                label = { Text(strings.viewSlider) }
                            )
                            FilterChip(
                                selected = !useSlider,
                                onClick = { useSlider = false },
                                label = { Text(strings.viewSideBySide) }
                            )
                        }
                        if (useSlider) {
                            BeforeAfterSlider(
                                beforeBitmap = original,
                                afterBitmap = edited,
                                beforeLabel = strings.labelBefore,
                                afterLabel = strings.labelAfter
                            )
                        } else {
                            SideBySideComparison(
                                beforeBitmap = original,
                                afterBitmap = edited,
                                beforeLabel = strings.labelBefore,
                                afterLabel = strings.labelAfter
                            )
                        }
                    } else if (edited != null) {
                        val aspect = (edited.width.toFloat() / edited.height.coerceAtLeast(1))
                            .coerceIn(0.75f, 1.75f)
                        Image(
                            bitmap = edited.asImageBitmap(),
                            contentDescription = creation.prompt,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(aspect)
                                .clip(RoundedCornerShape(18.dp))
                        )
                    }
                }

                Text(
                    text = creation.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeonGradientButton(
                        text = strings.actionEditAgain,
                        onClick = onEditAgain,
                        icon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onDownload,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = NeonCyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.actionDownload, color = TextPrimary)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onShare,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CyberBlue.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = CyberBlue)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.actionShare, color = TextPrimary)
                    }
                    Button(
                        onClick = onDelete,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusError.copy(alpha = 0.2f),
                            contentColor = StatusError
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.galleryDelete)
                    }
                }
            }
        }
    }
}
