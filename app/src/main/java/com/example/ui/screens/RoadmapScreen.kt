package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Phase
import com.example.data.RoadmapTask
import com.example.ui.theme.OffTaskTheme

@Composable
fun RoadmapScreen(
    phases: List<Phase>,
    onToggleTask: (phaseId: String, taskId: String) -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = OffTaskTheme.palette
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.roadmap_title),
                style = MaterialTheme.typography.headlineMedium,
                color = palette.strongText,
            )
            Text(
                text = stringResource(R.string.roadmap_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.mutedText,
            )
        }

        phases.forEach { phase ->
            val doneCount = phase.tasks.count { it.completed }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = phase.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.strongText,
                    )
                    Text(
                        text = "$doneCount/${phase.tasks.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.mutedText,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    phase.tasks.forEach { task ->
                        RoadmapTaskCard(
                            task = task,
                            onToggle = { onToggleTask(phase.id, task.id) },
                            onOpenUrl = onOpenUrl,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoadmapTaskCard(
    task: RoadmapTask,
    onToggle: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val palette = OffTaskTheme.palette
    val cardColor = if (task.completed) palette.subtleSurface else palette.card

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(18.dp),
        color = cardColor,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (task.completed) 0.65f else 1f)
            .testTag("roadmap_task_${task.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = if (task.completed) "Completed ${task.text}" else "Mark ${task.text} complete",
                tint = if (task.completed) palette.brandAccent else palette.mutedText.copy(alpha = 0.6f),
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(22.dp),
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.text,
                    style = MaterialTheme.typography.titleSmall.copy(
                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = palette.strongText,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                )

                val url = task.resourceUrl
                val resName = task.resourceName
                if (!url.isNullOrBlank() && !resName.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { onOpenUrl(url) }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                            .testTag("roadmap_resource_${task.id}"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.cd_open_resource),
                            tint = palette.brandOnTint,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = resName.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                            ),
                            color = palette.brandOnTint,
                        )
                    }
                }
            }
        }
    }
}
