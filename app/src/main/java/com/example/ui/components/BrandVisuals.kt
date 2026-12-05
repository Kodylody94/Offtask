package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.OffTaskTheme
import com.example.ui.theme.PoppinsFontFamily
import kotlin.math.ceil

@Composable
fun BrandSmileyAvatar(
    modifier: Modifier = Modifier,
) {
    val palette = OffTaskTheme.palette
    Canvas(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .border(2.dp, palette.stagePaper, CircleShape),
    ) {
        val tile = 4.5.dp.toPx()
        val cols = ceil(size.width / tile).toInt()
        val rows = ceil(size.height / tile).toInt()
        drawRect(color = palette.stagePaper)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if ((r + c) % 2 == 0) {
                    drawRect(
                        color = palette.stageInk,
                        topLeft = Offset(c * tile, r * tile),
                        size = Size(tile, tile),
                    )
                }
            }
        }

        val smileyRadius = size.minDimension * 0.30f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            color = palette.smileyYellow,
            radius = smileyRadius,
            center = center,
        )
        drawCircle(
            color = palette.stageInk,
            radius = smileyRadius,
            center = center,
            style = Stroke(width = 1.5.dp.toPx()),
        )

        // Eyes
        val eyeW = 2.5.dp.toPx()
        val eyeH = 5.dp.toPx()
        val eyeOffsetX = 3.8.dp.toPx()
        val eyeTopY = center.y - 4.8.dp.toPx()
        drawOval(
            color = palette.stageInk,
            topLeft = Offset(center.x - eyeOffsetX - eyeW / 2f, eyeTopY),
            size = Size(eyeW, eyeH),
        )
        drawOval(
            color = palette.stageInk,
            topLeft = Offset(center.x + eyeOffsetX - eyeW / 2f, eyeTopY),
            size = Size(eyeW, eyeH),
        )

        // Smile arc
        val smileSize = smileyRadius * 1.1f
        drawArc(
            color = palette.stageInk,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(center.x - smileSize / 2f, center.y - smileSize * 0.36f),
            size = Size(smileSize, smileSize * 0.85f),
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Composable
fun BrandCheckerStrip(
    modifier: Modifier = Modifier,
) {
    val palette = OffTaskTheme.palette
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(palette.vibePink),
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp),
        ) {
            val tile = 8.dp.toPx()
            val cols = ceil(size.width / tile).toInt()
            val rows = ceil(size.height / tile).toInt()
            drawRect(color = palette.stagePaper)
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if ((r + c) % 2 == 0) {
                        drawRect(
                            color = palette.stageInk,
                            topLeft = Offset(c * tile, r * tile),
                            size = Size(tile, tile),
                        )
                    }
                }
            }
        }
    }
}

fun Modifier.brandStageBackground(
    stageInk: Color,
    stageEnd: Color,
    stageGlow: Color,
    brand500: Color,
    vibePink: Color,
    tangie: Color,
    electricTeal: Color,
): Modifier = this.drawBehind {
    // Diagonal dark purple stage gradient
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(stageInk, stageEnd),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
    )
    // Radial violet spotlight glow
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(stageGlow.copy(alpha = 0.85f), Color.Transparent),
            center = Offset(size.width * 0.83f, size.height * 0.28f),
            radius = size.maxDimension * 0.65f,
        ),
    )

    // Psychedelic concentric wave bands anchored bottom-right
    val clipRect = Path().apply {
        addRect(androidx.compose.ui.geometry.Rect(Offset.Zero, size))
    }
    clipPath(clipRect) {
        val origin = Offset(size.width * 1.02f, size.height * 1.05f)
        val bandColors = listOf(
            brand500.copy(alpha = 0.35f),
            vibePink.copy(alpha = 0.32f),
            tangie.copy(alpha = 0.30f),
            electricTeal.copy(alpha = 0.28f),
            stageInk.copy(alpha = 0.35f),
        )
        val bandStep = 14.dp.toPx()
        val maxR = size.maxDimension * 0.82f
        var radius = bandStep
        var index = 0
        while (radius < maxR) {
            drawCircle(
                color = bandColors[index % bandColors.size],
                radius = radius,
                center = origin,
                style = Stroke(width = 6.dp.toPx()),
            )
            radius += bandStep
            index++
        }
    }
}

@Composable
fun OffTaskTopBar(
    isDarkMode: Boolean,
    onBrandClick: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = OffTaskTheme.palette
    Surface(
        color = palette.stageInk,
        contentColor = palette.stagePaper,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button, onClick = onBrandClick)
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                            .testTag("brand_home_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BrandSmileyAvatar()
                        Column {
                            Text(
                                text = stringResource(R.string.brand_title),
                                fontFamily = BungeeFontFamily,
                                fontSize = 16.sp,
                                lineHeight = 18.sp,
                                color = palette.stagePaper,
                            )
                            Text(
                                text = stringResource(R.string.brand_subtitle),
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 2.4.sp,
                                color = palette.electricTeal,
                            )
                        }
                    }

                    Surface(
                        onClick = onToggleTheme,
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("theme_toggle_button"),
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = stringResource(
                                    if (isDarkMode) R.string.cd_toggle_light_mode else R.string.cd_toggle_dark_mode,
                                ),
                                tint = palette.stagePaper,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.stageEnd),
            )
        }
    }
}

@Composable
fun OffTaskProgressBar(
    progressPercent: Int,
    modifier: Modifier = Modifier,
) {
    val palette = OffTaskTheme.palette
    val animatedFraction by animateFloatAsState(
        targetValue = (progressPercent.coerceIn(0, 100)) / 100f,
        animationSpec = tween(durationMillis = 350),
        label = "roadmap_progress",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(palette.progressTrack),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedFraction)
                .clip(CircleShape)
                .background(palette.brandAccent),
        )
    }
}

@Composable
fun OffTaskToastBanner(
    message: String?,
    modifier: Modifier = Modifier,
) {
    val palette = OffTaskTheme.palette
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { -it },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it },
        modifier = modifier,
    ) {
        if (message != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.activePillBg,
                contentColor = palette.activePillText,
                shadowElevation = 6.dp,
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
    }
}
