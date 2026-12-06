package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLanguage
import com.example.core.StudioLocalizedStrings
import com.example.data.ImageStorageHelper
import com.example.model.StudioCreation
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.StudioGlassCard
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RadiantMagenta
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StudioCardElevated
import com.example.ui.theme.StudioDeepObsidian
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AdminStats
import com.example.ui.viewmodel.AdminViewModel

@Composable
fun AdminDashboardScreen(
    viewModel: AdminViewModel,
    language: AppLanguage,
    strings: StudioLocalizedStrings,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val creationsState by viewModel.creationsState.collectAsStateWithLifecycle()
    val stats by viewModel.statsState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = NeonCyan)
                Column {
                    Text(
                        text = strings.adminTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = strings.adminSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val tabs = listOf(strings.adminTabStats, strings.adminTabUsers, strings.adminTabContent)
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = StudioDeepObsidian,
                contentColor = NeonCyan,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = NeonCyan
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("admin_tab_$index")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
        ) {
            when (selectedTab) {
                0 -> AdminStatsTab(stats = stats, language = language, strings = strings)
                1 -> AdminUsersTab(
                    usersState = usersState,
                    strings = strings,
                    onToggleSuspend = viewModel::toggleUserSuspension,
                    onToggleRole = viewModel::toggleUserRole
                )
                else -> AdminContentTab(
                    creationsState = creationsState,
                    language = language,
                    strings = strings,
                    onUpdateStatus = viewModel::updateCreationModeration,
                    onDelete = viewModel::deleteCreation
                )
            }
        }
    }
}

@Composable
private fun AdminStatsTab(
    stats: AdminStats,
    language: AppLanguage,
    strings: StudioLocalizedStrings
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    label = strings.adminTotalUsers,
                    value = stats.totalUsers.toString(),
                    accent = CyberBlue,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    label = strings.adminTotalCreations,
                    value = stats.totalCreations.toString(),
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    label = strings.adminActiveUsers,
                    value = stats.activeUsers.toString(),
                    accent = StatusSuccess,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    label = strings.adminFlaggedItems,
                    value = stats.flaggedOrHiddenCreations.toString(),
                    accent = StatusWarning,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.adminModeBreakdown,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                val total = stats.totalCreations.coerceAtLeast(1)
                if (stats.modeBreakdown.isEmpty()) {
                    Text("—", color = TextSecondary)
                } else {
                    stats.modeBreakdown.entries
                        .sortedByDescending { it.value }
                        .forEach { (mode, count) ->
                            val ratio = count.toFloat() / total
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = mode.localizedTitle(language),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NeonCyan
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = ElectricViolet,
                                    trackColor = StudioCardElevated,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }
                }
            }
        }
    }
}

@Composable
private fun AdminMetricCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    StudioGlassCard(
        modifier = modifier,
        glowAccent = false
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = accent
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun AdminUsersTab(
    usersState: UiState<List<UserProfile>>,
    strings: StudioLocalizedStrings,
    onToggleSuspend: (UserProfile) -> Unit,
    onToggleRole: (UserProfile) -> Unit
) {
    when (usersState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = NeonCyan)
        }
        is UiState.Error -> StudioGlassCard(Modifier.fillMaxWidth()) {
            Text(usersState.message, color = StatusError)
        }
        is UiState.Success -> {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(usersState.data, key = { it.userId }) { user ->
                    StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = user.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${strings.profileStatsCreations}: ${user.totalGenerations}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (user.isSuspended) StatusError.copy(alpha = 0.2f) else StatusSuccess.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = if (user.isSuspended) strings.adminStatusSuspended else strings.adminStatusActive,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (user.isSuspended) StatusError else StatusSuccess,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = user.isAdminRole,
                                onClick = { onToggleRole(user) },
                                label = {
                                    Text(if (user.isAdminRole) strings.adminRoleAdmin else strings.adminRoleUser)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                                    selectedLabelColor = NeonCyan
                                )
                            )
                            OutlinedButton(
                                onClick = { onToggleSuspend(user) },
                                border = BorderStroke(
                                    1.dp,
                                    if (user.isSuspended) StatusSuccess else StatusError
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (user.isSuspended) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                    contentDescription = null,
                                    tint = if (user.isSuspended) StatusSuccess else StatusError,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (user.isSuspended) strings.adminApprove else strings.adminStatusSuspended,
                                    color = if (user.isSuspended) StatusSuccess else StatusError
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminContentTab(
    creationsState: UiState<List<StudioCreation>>,
    language: AppLanguage,
    strings: StudioLocalizedStrings,
    onUpdateStatus: (String, String) -> Unit,
    onDelete: (String) -> Unit
) {
    when (creationsState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = NeonCyan)
        }
        is UiState.Error -> StudioGlassCard(Modifier.fillMaxWidth()) {
            Text(creationsState.message, color = StatusError)
        }
        is UiState.Success -> {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(creationsState.data, key = { it.id }) { item ->
                    val thumb by produceState<Bitmap?>(initialValue = null, item.id) {
                        value = ImageStorageHelper.base64ToBitmap(item.editedThumbnailBase64)
                    }
                    StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(StudioCardElevated)
                            ) {
                                val bmp = thumb
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = item.prompt,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.userDisplayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${item.creativeMode.localizedTitle(language)} • ${item.moderationStatus.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.prompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = item.moderationStatus == "approved",
                                onClick = { onUpdateStatus(item.id, "approved") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(strings.adminApprove) }
                            )
                            FilterChip(
                                selected = item.moderationStatus == "flagged",
                                onClick = { onUpdateStatus(item.id, "flagged") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Flag, null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(strings.adminFlag) }
                            )
                            FilterChip(
                                selected = item.moderationStatus == "hidden",
                                onClick = { onUpdateStatus(item.id, "hidden") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.VisibilityOff, null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(strings.adminHide) }
                            )
                            FilterChip(
                                selected = false,
                                onClick = { onDelete(item.id) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        null,
                                        tint = RadiantMagenta,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(strings.adminDelete, color = RadiantMagenta) }
                            )
                        }
                    }
                }
            }
        }
    }
}
