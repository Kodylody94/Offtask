package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppTab
import com.example.data.Episode
import com.example.data.EpisodeUtils
import com.example.data.PlanData
import com.example.ui.components.OffTaskToastBanner
import com.example.ui.components.OffTaskTopBar
import com.example.ui.screens.EpisodesScreen
import com.example.ui.screens.GrowthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RoadmapScreen
import com.example.ui.screens.SystemScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.OffTaskTheme

private data class NavItemSpec(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val NAV_ITEMS = listOf(
    NavItemSpec(AppTab.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    NavItemSpec(AppTab.ROADMAP, R.string.nav_roadmap, Icons.Rounded.Map, Icons.Outlined.Map),
    NavItemSpec(AppTab.EPISODES, R.string.nav_episodes, Icons.Rounded.Mic, Icons.Outlined.Mic),
    NavItemSpec(AppTab.STUDIO, R.string.nav_studio, Icons.Rounded.Movie, Icons.Outlined.Movie),
    NavItemSpec(
        AppTab.GROWTH,
        R.string.nav_growth,
        Icons.AutoMirrored.Rounded.TrendingUp,
        Icons.AutoMirrored.Rounded.TrendingUp,
    ),
    NavItemSpec(AppTab.SYSTEM, R.string.nav_system, Icons.Rounded.Settings, Icons.Outlined.Settings),
)

@Composable
fun OffTaskApp(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
) {
    val palette = OffTaskTheme.palette
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    val studioState = rememberSaveableStateHolder()
    var studioBusy by remember { mutableStateOf(false) }
    val selectTab: (AppTab) -> Unit = { tab ->
        if (uiState.activeTab == AppTab.STUDIO && studioBusy && tab != AppTab.STUDIO) {
            viewModel.showToast("Finish or cancel the Studio export before leaving.")
        } else viewModel.selectTab(tab)
    }

    // Return to Home tab on Back from secondary top-level tabs
    BackHandler(enabled = uiState.activeTab != AppTab.HOME && uiState.selectedEpisodeId == null) {
        selectTab(AppTab.HOME)
    }

    val copyToClipboard: (String, String) -> Unit = { text, label ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("Off Task Podcast", text))
            viewModel.showToast(label)
        } else {
            viewModel.showToast("Could not copy to clipboard.")
        }
    }

    val shareEpisodeNotes: (Episode) -> Unit = { episode ->
        val notes = EpisodeUtils.formatEpisodeExportNotes(episode)
        val subject = "${episode.title.trim().ifEmpty { "Untitled episode" }} - notes"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, notes)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Share episode notes"))
        }.onFailure {
            viewModel.showToast("No share target available.")
        }
    }

    val openExternalUrl: (String) -> Unit = { url ->
        runCatching { uriHandler.openUri(url) }
            .onFailure { viewModel.showToast("Unable to open link.") }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        val useNavigationRail = maxWidth >= 840.dp

        Scaffold(
            containerColor = palette.background,
            topBar = {
                OffTaskTopBar(
                    isDarkMode = uiState.isDarkMode,
                    onBrandClick = { selectTab(AppTab.HOME) },
                    onToggleTheme = { viewModel.toggleDarkMode() },
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    OffTaskBottomBar(
                        activeTab = uiState.activeTab,
                        onSelectTab = selectTab,
                    )
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = palette.card,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            NAV_ITEMS.forEach { item ->
                                val selected = uiState.activeTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(item.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = palette.navSelectedText,
                                        selectedTextColor = palette.navSelectedText,
                                        indicatorColor = palette.navSelectedBg,
                                        unselectedIconColor = palette.navUnselectedText,
                                        unselectedTextColor = palette.navUnselectedText,
                                    ),
                                    modifier = Modifier.testTag("nav_${item.tab.route}"),
                                )
                            }
                        }
                        VerticalDivider(color = palette.border)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Crossfade(
                            targetState = uiState.activeTab,
                            animationSpec = tween(durationMillis = 180),
                            label = "active_tab_transition",
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                        ) { tab ->
                            when (tab) {
                                AppTab.HOME -> HomeScreen(
                                    uiState = uiState,
                                    onOpenEpisode = viewModel::openEpisode,
                                    onAddEpisode = viewModel::addEpisode,
                                )
                                AppTab.ROADMAP -> RoadmapScreen(
                                    phases = uiState.plan,
                                    onToggleTask = viewModel::toggleTask,
                                    onOpenUrl = openExternalUrl,
                                )
                                AppTab.EPISODES -> EpisodesScreen(
                                    uiState = uiState,
                                    onOpenEpisode = viewModel::openEpisode,
                                    onCloseEpisode = viewModel::closeEpisode,
                                    onAddEpisode = viewModel::addEpisode,
                                    onUpdateEpisode = viewModel::updateEpisode,
                                    onDeleteEpisode = viewModel::deleteEpisode,
                                    onSearchChange = viewModel::setEpisodeSearch,
                                    onStatusFilterChange = viewModel::setEpisodeStatusFilter,
                                    onClearFilters = viewModel::clearEpisodeFilters,
                                    onOutlineMethodChange = viewModel::setOutlineMethod,
                                    onSaveApiKey = viewModel::saveApiKey,
                                    onRemoveApiKey = viewModel::removeApiKey,
                                    onGenerateOutline = viewModel::generateScriptOutline,
                                    onClearOutlineError = viewModel::clearOutlineError,
                                    onCopyText = copyToClipboard,
                                    onShareNotes = shareEpisodeNotes,
                                )
                                AppTab.STUDIO -> studioState.SaveableStateProvider("studio") {
                                    StudioScreen(episodes = uiState.episodes, onBusyChanged = { studioBusy = it })
                                }
                                AppTab.GROWTH -> GrowthScreen(
                                    onCopySocialDraft = {
                                        copyToClipboard(PlanData.SOCIAL_DRAFT, "Copied to clipboard!")
                                    },
                                    onOpenUrl = openExternalUrl,
                                )
                                AppTab.SYSTEM -> SystemScreen(
                                    isDarkMode = uiState.isDarkMode,
                                    onToggleDarkMode = viewModel::toggleDarkMode,
                                    onResetProgress = viewModel::resetAllProgress,
                                )
                            }
                        }
                    }
                }

                // Floating Toast notification
                OffTaskToastBanner(
                    message = uiState.toastMessage,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp, start = 16.dp, end = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun OffTaskBottomBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
) {
    val palette = OffTaskTheme.palette
    Surface(
        color = palette.card.copy(alpha = 0.96f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = palette.border)
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NAV_ITEMS.forEach { item ->
                        val selected = activeTab == item.tab
                        val bgColor = if (selected) palette.navSelectedBg else Color.Transparent
                        val fgColor = if (selected) palette.navSelectedText else palette.navUnselectedText

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(bgColor)
                                .clickable(role = Role.Tab) { onSelectTab(item.tab) }
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("nav_${item.tab.route}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = stringResource(item.labelRes),
                                tint = fgColor,
                                modifier = Modifier.size(21.dp),
                            )
                            Text(
                                text = stringResource(item.labelRes).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = fgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
