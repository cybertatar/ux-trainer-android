package design.tyncherov.uxtrainer

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import design.tyncherov.uxtrainer.ui.screens.*
import design.tyncherov.uxtrainer.ui.state.AppViewModel
import design.tyncherov.uxtrainer.ui.state.MainTab
import design.tyncherov.uxtrainer.ui.state.OverlayScreen
import design.tyncherov.uxtrainer.ui.theme.UXTrainerTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLink(intent)

        setContent {
            val ui by vm.state.collectAsStateWithLifecycle()
            UXTrainerTheme(
                appearance = ui.progress.appearance,
                dynamicColor = ui.progress.dynamicColor,
            ) {
                UXTrainerRoot(vm = vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        if (intent?.getBooleanExtra(design.tyncherov.uxtrainer.widget.WidgetUpdater.EXTRA_OPEN_CALENDAR, false) == true) {
            vm.openOverlay(OverlayScreen.Calendar)
            return
        }
        val data = intent?.data ?: return
        if (data.scheme == "uxtrainer" && data.host == "link") {
            data.getQueryParameter("code")?.let { vm.handleDeepLinkCode(it) }
        }
    }
}

@Composable
private fun UXTrainerRoot(vm: AppViewModel) {
    val ui by vm.state.collectAsStateWithLifecycle()

    if (ui.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (!ui.progress.hasCompletedOnboarding) {
        OnboardingScreen(ui = ui, vm = vm)
        return
    }

    val overlay = ui.overlay
    BackHandler(enabled = overlay !is OverlayScreen.None) {
        when (overlay) {
            is OverlayScreen.LessonDetail -> {
                if (overlay.backToTrack != null) vm.openOverlay(OverlayScreen.LearnTrack(overlay.backToTrack))
                else vm.closeOverlay()
            }
            else -> vm.closeOverlay()
        }
    }

    when (overlay) {
        OverlayScreen.Profile -> ProfileScreen(ui = ui, vm = vm)
        OverlayScreen.Settings -> SettingsScreen(ui = ui, vm = vm)
        OverlayScreen.Calendar -> CalendarScreen(ui = ui, vm = vm)
        is OverlayScreen.LearnTrack -> LearnTrackScreen(trackId = overlay.trackId, ui = ui, vm = vm)
        is OverlayScreen.LessonDetail -> LessonDetailScreen(lessonId = overlay.lessonId, backToTrack = overlay.backToTrack, ui = ui, vm = vm)
        is OverlayScreen.Quiz -> QuizScreen(session = overlay.session, ui = ui, vm = vm)
        OverlayScreen.None -> {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = ui.selectedTab == MainTab.PROGRESS,
                            onClick = { vm.selectTab(MainTab.PROGRESS) },
                            icon = { Icon(Icons.Rounded.BarChart, contentDescription = null) },
                            label = { Text(ui.tr("Прогресс", "Progress")) },
                        )
                        NavigationBarItem(
                            selected = ui.selectedTab == MainTab.TOPICS,
                            onClick = { vm.selectTab(MainTab.TOPICS) },
                            icon = { Icon(Icons.Rounded.GridView, contentDescription = null) },
                            label = { Text(ui.tr("Темы", "Topics")) },
                        )
                        NavigationBarItem(
                            selected = ui.selectedTab == MainTab.HANDBOOK,
                            onClick = { vm.selectTab(MainTab.HANDBOOK) },
                            icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null) },
                            label = { Text(ui.tr("Учебник", "Handbook")) },
                        )
                        NavigationBarItem(
                            selected = ui.selectedTab == MainTab.SEARCH,
                            onClick = { vm.selectTab(MainTab.SEARCH) },
                            icon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            label = { Text(ui.tr("Поиск", "Search")) },
                        )
                    }
                },
            ) { padding ->
                Crossfade(
                    targetState = ui.selectedTab,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    label = "main-tab",
                ) { tab ->
                    when (tab) {
                        MainTab.PROGRESS -> HomeTabScreen(ui = ui, vm = vm)
                        MainTab.TOPICS -> TopicsTabScreen(ui = ui, vm = vm)
                        MainTab.HANDBOOK -> HandbookTabScreen(ui = ui, vm = vm)
                        MainTab.SEARCH -> SearchTabScreen(ui = ui, vm = vm)
                    }
                }
            }
        }
    }
}
