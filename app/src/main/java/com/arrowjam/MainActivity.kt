package com.arrowjam

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.arrowjam.ads.AdManager
import com.arrowjam.ads.FallbackAdType
import com.arrowjam.audio.HapticsHelper
import com.arrowjam.audio.SoundEffectsPlayer
import com.arrowjam.core.network.NetworkMonitor
import com.arrowjam.data.local.ArrowJamDbHelper
import com.arrowjam.data.preferences.UserPreferences
import com.arrowjam.data.repository.GameRepository
import com.arrowjam.presentation.ads.AdDialog
import com.arrowjam.presentation.game.GameScreen
import com.arrowjam.presentation.game.GameViewModel
import com.arrowjam.presentation.home.HomeScreen
import com.arrowjam.presentation.levels.LevelSelectScreen
import com.arrowjam.presentation.network.NoInternetScreen
import com.arrowjam.presentation.settings.SettingsDialog
import com.arrowjam.presentation.splash.SplashScreen
import com.arrowjam.ui.theme.ArrowJamTheme

/**
 * Top-level navigation destinations within the Arrow Jam UI.
 */
sealed interface Screen {
    data object Splash : Screen
    data object Home : Screen
    data object Levels : Screen
    data class Game(val levelId: Int) : Screen
}

/**
 * Single-activity entry point wiring persistence, audio/haptics, connectivity checks, and Compose UI.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize AdManager (preloads ads in background)
        AdManager.instance.initialize(applicationContext)

        val dbHelper = ArrowJamDbHelper(applicationContext)
        val userPreferences = UserPreferences(applicationContext)
        val repository = GameRepository(dbHelper, userPreferences)
        val soundPlayer = SoundEffectsPlayer()
        val hapticsHelper = HapticsHelper(applicationContext)
        val networkMonitor = NetworkMonitor(applicationContext)

        setContent {
            ArrowJamTheme {
                ArrowJamApp(
                    repository = repository,
                    soundPlayer = soundPlayer,
                    hapticsHelper = hapticsHelper,
                    networkMonitor = networkMonitor
                )
            }
        }
    }
}

/**
 * Root composable hosting connectivity gating, screen crossfade transitions, settings, and fallback ad overlays.
 */
@Composable
fun ArrowJamApp(
    repository: GameRepository,
    soundPlayer: SoundEffectsPlayer,
    hapticsHelper: HapticsHelper,
    networkMonitor: NetworkMonitor
) {
    val isOnline by networkMonitor.isOnline.collectAsState()
    val fallbackAdType by AdManager.instance.fallbackAdType.collectAsState()

    var currentScreen by remember { mutableStateOf<Screen>(Screen.Splash) }
    val settings by repository.settings.collectAsState()
    var showHomeSettings by remember { mutableStateOf(false) }

    val gameViewModel = remember {
        GameViewModel(
            repository = repository,
            soundPlayer = soundPlayer,
            hapticsHelper = hapticsHelper
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!isOnline) {
            NoInternetScreen(
                onRetry = {
                    networkMonitor.refresh()
                    networkMonitor.checkIsOnline()
                }
            )
        } else {
            Crossfade(targetState = currentScreen, label = "ScreenCrossfade") { screen ->
                when (screen) {
                    is Screen.Splash -> {
                        SplashScreen(
                            soundPlayer = soundPlayer,
                            hapticsHelper = hapticsHelper,
                            soundEnabled = settings.soundEnabled,
                            hapticsEnabled = settings.hapticsEnabled,
                            onSplashComplete = {
                                currentScreen = Screen.Home
                            }
                        )
                    }

                    is Screen.Home -> {
                        HomeScreen(
                            lastPlayedLevel = settings.lastPlayedLevel,
                            onContinueGame = { levelId ->
                                gameViewModel.loadLevel(levelId)
                                currentScreen = Screen.Game(levelId)
                            },
                            onOpenLevels = {
                                currentScreen = Screen.Levels
                            },
                            onOpenSettings = {
                                showHomeSettings = true
                            }
                        )
                    }

                    is Screen.Levels -> {
                        LevelSelectScreen(
                            repository = repository,
                            onSelectLevel = { levelId ->
                                gameViewModel.loadLevel(levelId)
                                currentScreen = Screen.Game(levelId)
                            },
                            onNavigateBack = {
                                currentScreen = Screen.Home
                            }
                        )
                    }

                    is Screen.Game -> {
                        GameScreen(
                            levelId = screen.levelId,
                            viewModel = gameViewModel,
                            onNavigateBack = {
                                currentScreen = Screen.Levels
                            },
                            onSoundChange = { repository.updateSound(it) },
                            onHapticsChange = { repository.updateHaptics(it) },
                            onReducedMotionChange = { repository.updateReducedMotion(it) }
                        )
                    }
                }
            }

            if (showHomeSettings) {
                SettingsDialog(
                    settings = settings,
                    onSoundChange = { repository.updateSound(it) },
                    onHapticsChange = { repository.updateHaptics(it) },
                    onReducedMotionChange = { repository.updateReducedMotion(it) },
                    onDismiss = { showHomeSettings = false }
                )
            }
        }

        // Global fallback ad dialog overlay
        if (fallbackAdType != FallbackAdType.NONE) {
            AdDialog(
                adType = fallbackAdType,
                onDismiss = { rewardEarned ->
                    AdManager.instance.dismissFallbackAd(rewardEarned)
                }
            )
        }
    }
}
