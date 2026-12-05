package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlanData
import com.example.ui.PlannerUiState
import com.example.ui.components.BrandCheckerStrip
import com.example.ui.components.OffTaskProgressBar
import com.example.ui.components.brandStageBackground
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.OffTaskTheme
import com.example.ui.theme.PoppinsFontFamily

@Composable
fun HomeScreen(
    uiState: PlannerUiState,
    onOpenEpisode: (String) -> Unit,
    onAddEpisode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = OffTaskTheme.palette
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Hero Stage Banner with offset retro shadow
        HeroStageCard()

        // Up Next section
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.section_up_next),
                style = MaterialTheme.typography.titleLarge,
                color = palette.strongText,
            )
            val next = uiState.nextEpisode
            if (next != null) {
                Surface(
                    onClick = { onOpenEpisode(next.id) },
                    shape = RoundedCornerShape(18.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_up_next_card"),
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
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = next.status.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedText,
                            )
                            Text(
                                text = next.title.trim().ifEmpty { stringResource(R.string.untitled_episode) },
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.strongText,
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
            } else {
                Button(
                    onClick = onAddEpisode,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.brandPrimary,
                        contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("home_new_episode_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_new_episode),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        // Stats 2-column grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.stat_completion),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText,
                    )
                    Text(
                        text = "${uiState.progressPercent}%",
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = palette.strongText,
                        modifier = Modifier.testTag("stat_completion_value"),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    OffTaskProgressBar(progressPercent = uiState.progressPercent)
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.stat_tasks_done),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText,
                    )
                    Text(
                        text = "${uiState.completedTasks}/${uiState.totalTasks}",
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = palette.strongText,
                        modifier = Modifier.testTag("stat_tasks_done_value"),
                    )
                }
            }
        }

        // Hosts roster
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.section_hosts),
                style = MaterialTheme.typography.titleLarge,
                color = palette.strongText,
            )
            val hostColors = listOf(
                palette.electricTeal,
                palette.vibePink,
                palette.retroLime,
            )
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 480.dp
                if (wide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PlanData.HOSTS.forEachIndexed { index, name ->
                            HostBadgeCard(
                                name = name,
                                backgroundColor = hostColors[index % hostColors.size],
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlanData.HOSTS.forEachIndexed { index, name ->
                            HostBadgeCard(
                                name = name,
                                backgroundColor = hostColors[index % hostColors.size],
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStageCard() {
    val palette = OffTaskTheme.palette
    val cardShape = RoundedCornerShape(24.dp)
    val borderColor = if (palette.isDark) palette.brandAccent else palette.stageInk

    Box(modifier = Modifier.fillMaxWidth()) {
        // Hard retro offset shadow block
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(cardShape)
                .background(palette.brandAccent),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .border(2.dp, borderColor, cardShape)
                .brandStageBackground(
                    stageInk = palette.stageInk,
                    stageEnd = palette.stageEnd,
                    stageGlow = palette.stageGlow,
                    brand500 = palette.brandAccent,
                    vibePink = palette.vibePink,
                    tangie = palette.tangie,
                    electricTeal = palette.electricTeal,
                ),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
            ) {
                val isWide = maxWidth >= 440.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeroCopy(modifier = Modifier.weight(1f))
                        Image(
                            painter = painterResource(R.drawable.off_task_podcast_logo),
                            contentDescription = stringResource(R.string.cd_podcast_logo),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .weight(1.05f)
                                .heightIn(max = 200.dp),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.off_task_podcast_logo),
                            contentDescription = stringResource(R.string.cd_podcast_logo),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 230.dp)
                                .heightIn(max = 175.dp),
                        )
                        HeroCopy(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            BrandCheckerStrip()
        }
    }
}

@Composable
private fun HeroCopy(modifier: Modifier = Modifier) {
    val palette = OffTaskTheme.palette
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.hero_headline),
            fontFamily = BungeeFontFamily,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            color = palette.retroLime,
        )
        Text(
            text = stringResource(R.string.hero_tagline),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.stagePaper,
        )
    }
}

@Composable
private fun HostBadgeCard(
    name: String,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
) {
    val palette = OffTaskTheme.palette
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = backgroundColor,
        border = BorderStroke(2.dp, palette.stageInk),
        modifier = modifier,
    ) {
        Text(
            text = name,
            fontFamily = PoppinsFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = palette.stageInk,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
        )
    }
}
