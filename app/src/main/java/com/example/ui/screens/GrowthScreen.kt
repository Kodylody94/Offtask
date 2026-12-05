package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlanData
import com.example.ui.components.brandStageBackground
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.OffTaskTheme

@Composable
fun GrowthScreen(
    onCopySocialDraft: () -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.growth_title),
                style = MaterialTheme.typography.headlineMedium,
                color = palette.strongText,
            )
            Text(
                text = stringResource(R.string.growth_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.mutedText,
            )
        }

        // Shorts-First Strategy Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.card,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .brandStageBackground(
                            stageInk = palette.stageInk,
                            stageEnd = palette.stageEnd,
                            stageGlow = palette.stageGlow,
                            brand500 = palette.brandAccent,
                            vibePink = palette.vibePink,
                            tangie = palette.tangie,
                            electricTeal = palette.electricTeal,
                        )
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                ) {
                    Text(
                        text = stringResource(R.string.shorts_strategy_title),
                        fontFamily = BungeeFontFamily,
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        color = palette.retroLime,
                    )
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.shorts_strategy_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText,
                    )
                    Button(
                        onClick = onCopySocialDraft,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.brandPrimary,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("copy_social_draft_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.copy_social_draft),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }

        // Resource Vault
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.resource_vault_title),
                style = MaterialTheme.typography.titleLarge,
                color = palette.strongText,
            )

            PlanData.RESOURCE_VAULT.forEachIndexed { index, resource ->
                Surface(
                    onClick = { onOpenUrl(resource.url) },
                    shape = RoundedCornerShape(18.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resource_vault_item_$index"),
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
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = resource.category.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.brandOnTint,
                            )
                            Text(
                                text = resource.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.strongText,
                            )
                            Text(
                                text = resource.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedText,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_open_resource),
                            tint = palette.mutedText,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}
