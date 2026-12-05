package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Episode
import com.example.data.EpisodeStatus
import com.example.data.EpisodeUtils
import com.example.data.OutlineMethod
import com.example.ui.PlannerUiState
import com.example.ui.theme.OffTaskTheme
import com.example.ui.theme.PoppinsFontFamily

@Composable
fun EpisodesScreen(
    uiState: PlannerUiState,
    onOpenEpisode: (String) -> Unit,
    onCloseEpisode: () -> Unit,
    onAddEpisode: () -> Unit,
    onUpdateEpisode: (String, (Episode) -> Episode) -> Unit,
    onDeleteEpisode: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (EpisodeStatus?) -> Unit,
    onClearFilters: () -> Unit,
    onOutlineMethodChange: (OutlineMethod) -> Unit,
    onSaveApiKey: (OutlineMethod, String) -> Boolean,
    onRemoveApiKey: (OutlineMethod) -> Unit,
    onGenerateOutline: (Episode, OutlineMethod?) -> Unit,
    onClearOutlineError: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
    onShareNotes: (Episode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = uiState.selectedEpisode
    if (selected != null) {
        BackHandler(onBack = onCloseEpisode)
        EpisodeEditorContent(
            episode = selected,
            uiState = uiState,
            onBack = onCloseEpisode,
            onUpdate = { transform -> onUpdateEpisode(selected.id, transform) },
            onDelete = { onDeleteEpisode(selected.id) },
            onOutlineMethodChange = onOutlineMethodChange,
            onSaveApiKey = onSaveApiKey,
            onRemoveApiKey = onRemoveApiKey,
            onGenerateOutline = onGenerateOutline,
            onClearOutlineError = { onClearOutlineError(selected.id) },
            onCopyText = onCopyText,
            onShareNotes = { onShareNotes(selected) },
            modifier = modifier,
        )
    } else {
        EpisodeListContent(
            uiState = uiState,
            onOpenEpisode = onOpenEpisode,
            onAddEpisode = onAddEpisode,
            onSearchChange = onSearchChange,
            onStatusFilterChange = onStatusFilterChange,
            onClearFilters = onClearFilters,
            modifier = modifier,
        )
    }
}

@Composable
private fun EpisodeListContent(
    uiState: PlannerUiState,
    onOpenEpisode: (String) -> Unit,
    onAddEpisode: () -> Unit,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (EpisodeStatus?) -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = OffTaskTheme.palette
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.episodes_title),
                style = MaterialTheme.typography.headlineMedium,
                color = palette.strongText,
            )
            Button(
                onClick = onAddEpisode,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.brandPrimary,
                    contentColor = Color.White,
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("new_episode_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_new_episode),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        if (uiState.episodes.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.no_episodes_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.mutedText,
                    modifier = Modifier.padding(24.dp),
                )
            }
        } else {
            // Search & Filter controls
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = uiState.episodeSearch,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.mutedText,
                        )
                    },
                    label = { Text(stringResource(R.string.search_episodes_label)) },
                    placeholder = { Text(stringResource(R.string.search_episodes_placeholder)) },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.card,
                        unfocusedContainerColor = palette.card,
                        focusedBorderColor = palette.brandAccent,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.strongText,
                        unfocusedTextColor = palette.strongText,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("episode_search_input"),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusFilterPill(
                        label = stringResource(R.string.status_all),
                        selected = uiState.episodeStatusFilter == null,
                        onClick = { onStatusFilterChange(null) },
                        testTag = "filter_status_all",
                    )
                    EpisodeStatus.entries.forEach { status ->
                        StatusFilterPill(
                            label = status.label,
                            selected = uiState.episodeStatusFilter == status,
                            onClick = { onStatusFilterChange(status) },
                            testTag = "filter_status_${status.name.lowercase()}",
                        )
                    }
                }
            }

            val visible = uiState.visibleEpisodes
            if (visible.isEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.no_episodes_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedText,
                    )
                    TextButton(
                        onClick = onClearFilters,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("clear_filters_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.clear_filters),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.brandOnTint,
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    visible.forEach { item ->
                        Surface(
                            onClick = { onOpenEpisode(item.id) },
                            shape = RoundedCornerShape(18.dp),
                            color = palette.card,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("episode_item_${item.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = item.title.trim().ifEmpty { stringResource(R.string.untitled_episode) },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.strongText,
                                    )
                                    Text(
                                        text = item.status.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedText,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.cd_open_episode),
                                    tint = palette.brandPrimary,
                                    modifier = Modifier.size(22.dp),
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
private fun EpisodeEditorContent(
    episode: Episode,
    uiState: PlannerUiState,
    onBack: () -> Unit,
    onUpdate: ((Episode) -> Episode) -> Unit,
    onDelete: () -> Unit,
    onOutlineMethodChange: (OutlineMethod) -> Unit,
    onSaveApiKey: (OutlineMethod, String) -> Boolean,
    onRemoveApiKey: (OutlineMethod) -> Unit,
    onGenerateOutline: (Episode, OutlineMethod?) -> Unit,
    onClearOutlineError: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onShareNotes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = OffTaskTheme.palette
    val scrollState = rememberScrollState()
    val outlineMethod = uiState.outlineMethod
    val isGenerating = uiState.generatingEpisodeId == episode.id
    val anyGenerating = uiState.generatingEpisodeId != null
    val outlineError = uiState.outlineErrors[episode.id]
    val hasOutline = episode.scriptOutline.isNotBlank()
    val missingKey = uiState.isSelectedProviderMissingKey()
    var apiKeyDraft by rememberSaveable(outlineMethod.id) { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Back link + Heading
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onBack)
                    .padding(vertical = 6.dp, horizontal = 4.dp)
                    .testTag("all_episodes_back_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = palette.brandOnTint,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.all_episodes),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.brandOnTint,
                )
            }
            Text(
                text = stringResource(R.string.episodes_title),
                style = MaterialTheme.typography.headlineMedium,
                color = palette.strongText,
            )
        }

        // Main Editor Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.card,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Title + Action Icons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    OutlinedTextField(
                        value = episode.title,
                        onValueChange = { value -> onUpdate { it.copy(title = value) } },
                        placeholder = { Text(stringResource(R.string.episode_title_placeholder)) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            color = palette.strongText,
                            fontWeight = FontWeight.Bold,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.brandAccent,
                            unfocusedBorderColor = palette.border,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("episode_title_input"),
                    )

                    IconButton(
                        onClick = onShareNotes,
                        modifier = Modifier.testTag("share_episode_notes_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.cd_share_notes),
                            tint = palette.mutedText,
                        )
                    }
                    IconButton(
                        onClick = {
                            onCopyText(
                                EpisodeUtils.formatEpisodeExportNotes(episode),
                                "Episode notes copied.",
                            )
                        },
                        modifier = Modifier.testTag("copy_episode_notes_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_notes),
                            tint = palette.mutedText,
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_episode_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.cd_delete_episode),
                            tint = palette.errorText,
                        )
                    }
                }

                // Status Selector Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EpisodeStatus.entries.forEach { status ->
                        val active = episode.status == status
                        Surface(
                            onClick = { onUpdate { it.copy(status = status) } },
                            shape = CircleShape,
                            color = if (active) palette.activePillBg else palette.inactivePillBg,
                            modifier = Modifier.testTag("episode_status_${status.name.lowercase()}"),
                        ) {
                            Text(
                                text = status.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) palette.activePillText else palette.inactivePillText,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                // Description
                OutlinedTextField(
                    value = episode.description,
                    onValueChange = { value -> onUpdate { it.copy(description = value) } },
                    placeholder = { Text(stringResource(R.string.episode_description_placeholder)) },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.subtleSurface,
                        unfocusedContainerColor = palette.subtleSurface,
                        focusedBorderColor = palette.brandAccent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = palette.strongText,
                        unfocusedTextColor = palette.strongText,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("episode_description_input"),
                )

                // Discussion Hook
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = null,
                            tint = palette.brandOnTint,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.discussion_hook_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.brandOnTint,
                        )
                    }
                    OutlinedTextField(
                        value = episode.sociologyHooks,
                        onValueChange = { value -> onUpdate { it.copy(sociologyHooks = value) } },
                        placeholder = { Text(stringResource(R.string.discussion_hook_placeholder)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.brandAccent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.strongText,
                            unfocusedTextColor = palette.strongText,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("episode_hook_input"),
                    )
                }

                // Talking Points
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.talking_points_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedText,
                    )

                    episode.talkingPoints.forEachIndexed { index, point ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(palette.brandAccent),
                            )
                            OutlinedTextField(
                                value = point,
                                onValueChange = { newVal ->
                                    onUpdate { ep ->
                                        val nextPoints = ep.talkingPoints.toMutableList()
                                        if (index in nextPoints.indices) nextPoints[index] = newVal
                                        ep.copy(talkingPoints = nextPoints)
                                    }
                                },
                                placeholder = { Text(stringResource(R.string.talking_point_placeholder)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.brandAccent,
                                    unfocusedBorderColor = palette.border,
                                    focusedTextColor = palette.strongText,
                                    unfocusedTextColor = palette.strongText,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("talking_point_input_$index"),
                            )
                            IconButton(
                                onClick = {
                                    onUpdate { ep ->
                                        ep.copy(
                                            talkingPoints = ep.talkingPoints.filterIndexed { i, _ -> i != index },
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("remove_point_button_$index"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = stringResource(R.string.cd_remove_point),
                                    tint = palette.mutedText,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = {
                            onUpdate { ep -> ep.copy(talkingPoints = ep.talkingPoints + "") }
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("add_talking_point_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = palette.brandOnTint,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.add_point),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.brandOnTint,
                        )
                    }
                }

                HorizontalDivider(color = palette.border)

                // Script Outline Generator Section
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.outline_provider_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.strongText,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlineMethod.entries.forEach { method ->
                            val selected = outlineMethod == method
                            Surface(
                                onClick = { if (!anyGenerating) onOutlineMethodChange(method) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) palette.brandTint else palette.card,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) palette.brandAccent else palette.border,
                                ),
                                modifier = Modifier.testTag("outline_provider_${method.id}"),
                            ) {
                                Text(
                                    text = method.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.brandOnTint else palette.strongText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }

                    if (outlineMethod != OutlineMethod.TEMPLATE) {
                        val hasUserKey = uiState.hasSavedUserKey(outlineMethod)
                        val hasEffectiveKey = uiState.effectiveApiKey(outlineMethod).isNotBlank()

                        if (hasUserKey) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${outlineMethod.label} API key saved on this device.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedText,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = { onRemoveApiKey(outlineMethod) },
                                    modifier = Modifier.testTag("remove_api_key_button"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_remove_key),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.brandOnTint,
                                    )
                                }
                            }
                        } else if (hasEffectiveKey) {
                            Text(
                                text = "${outlineMethod.label} API key configured via app secrets.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedText,
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val keyLabel = if (outlineMethod == OutlineMethod.GEMINI) {
                                    "Gemini API key"
                                } else {
                                    "OpenAI API key"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = apiKeyDraft,
                                        onValueChange = { apiKeyDraft = it },
                                        label = { Text(keyLabel) },
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("outline_api_key_input"),
                                    )
                                    Button(
                                        onClick = {
                                            if (onSaveApiKey(outlineMethod, apiKeyDraft)) {
                                                apiKeyDraft = ""
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.brandPrimary,
                                            contentColor = Color.White,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                                        modifier = Modifier.testTag("save_api_key_button"),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_use_key),
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.api_key_help),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedText,
                                )
                            }
                        }
                    }

                    // Script Outline Header + Generate Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = palette.brandAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.script_outline_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.strongText,
                            )
                        }

                        val buttonLabel = when {
                            isGenerating -> stringResource(R.string.action_generating_outline)
                            hasOutline -> stringResource(R.string.action_replace_outline)
                            outlineMethod == OutlineMethod.TEMPLATE -> stringResource(R.string.action_build_outline)
                            else -> stringResource(R.string.action_generate_outline)
                        }

                        Button(
                            onClick = { onGenerateOutline(episode, null) },
                            enabled = !anyGenerating && !missingKey,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.brandPrimary,
                                contentColor = Color.White,
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("generate_outline_button"),
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else if (outlineMethod != OutlineMethod.TEMPLATE) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = buttonLabel,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    // Error Box
                    if (outlineError != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (outlineError.usageLimited) palette.brandTint else palette.errorBg,
                            border = BorderStroke(
                                1.dp,
                                if (outlineError.usageLimited) palette.brandAccent.copy(alpha = 0.45f) else palette.errorBorder,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (outlineError.usageLimited) palette.brandOnTint else palette.errorText,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = outlineError.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (outlineError.usageLimited) palette.brandOnTint else palette.errorText,
                                    )
                                }
                                if (outlineError.usageLimited) {
                                    Button(
                                        onClick = {
                                            onOutlineMethodChange(OutlineMethod.TEMPLATE)
                                            if (hasOutline) {
                                                onClearOutlineError()
                                            } else {
                                                onGenerateOutline(episode, OutlineMethod.TEMPLATE)
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.brandPrimary,
                                            contentColor = Color.White,
                                        ),
                                        modifier = Modifier.testTag("fallback_template_button"),
                                    ) {
                                        Text(
                                            text = stringResource(
                                                if (hasOutline) R.string.action_switch_free_template
                                                else R.string.action_build_free_outline,
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Monospace Outline Editor
                    OutlinedTextField(
                        value = episode.scriptOutline,
                        onValueChange = { value -> onUpdate { it.copy(scriptOutline = value) } },
                        placeholder = { Text(stringResource(R.string.script_outline_placeholder)) },
                        minLines = 8,
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = palette.strongText,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = palette.subtleSurface,
                            unfocusedContainerColor = palette.subtleSurface,
                            focusedBorderColor = palette.brandAccent,
                            unfocusedBorderColor = palette.border,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp)
                            .testTag("script_outline_input"),
                    )

                    if (hasOutline) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = {
                                    onCopyText(episode.scriptOutline, "Script outline copied!")
                                },
                                modifier = Modifier.testTag("copy_script_outline_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = null,
                                    tint = palette.brandOnTint,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_copy_outline),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.brandOnTint,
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
private fun StatusFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = OffTaskTheme.palette
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) palette.activePillBg else palette.card,
        border = BorderStroke(1.dp, if (selected) palette.activePillBg else palette.border),
        modifier = Modifier.testTag(testTag),
    ) {
        Text(
            text = label,
            fontFamily = PoppinsFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = if (selected) palette.activePillText else palette.strongText,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}
