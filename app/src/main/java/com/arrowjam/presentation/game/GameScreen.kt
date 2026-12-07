package com.arrowjam.presentation.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.arrowjam.domain.level.LevelCatalog
import com.arrowjam.domain.model.GameStatus
import com.arrowjam.presentation.settings.SettingsDialog
import com.arrowjam.ui.theme.BackgroundLight
import com.arrowjam.ui.theme.BoardBackground
import com.arrowjam.ui.theme.BorderSubtle
import com.arrowjam.ui.theme.CardSurface
import com.arrowjam.ui.theme.DeepBlue
import com.arrowjam.ui.theme.PrimaryBlue
import com.arrowjam.ui.theme.TextPrimary
import com.arrowjam.ui.theme.TextSecondary

private val HeartRed = Color(0xFFE53935)
private val HeartEmpty = Color(0xFFCCCCCC)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    levelId: Int,
    viewModel: GameViewModel,
    onNavigateBack: () -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = context as? android.app.Activity

    val gameState by viewModel.gameState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val showRewardedAdPrompt by viewModel.showRewardedAdPrompt.collectAsState()
    val showInterstitialAd by viewModel.showInterstitialAd.collectAsState()
    val hintsRestoredNotification by viewModel.hintsRestoredNotification.collectAsState()
    val newLevelsUnlockedNotification by viewModel.newLevelsUnlockedNotification.collectAsState()

    var showPauseDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(levelId) {
        viewModel.loadLevel(levelId)
    }

    // Interstitial ad trigger every 10 level completions
    LaunchedEffect(showInterstitialAd) {
        if (showInterstitialAd && activity != null) {
            com.arrowjam.ads.AdManager.instance.showInterstitial(activity) {
                viewModel.onInterstitialDismissed()
            }
        }
    }

    val currentLevel = remember(gameState.levelId) { LevelCatalog.getLevel(gameState.levelId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "LEVEL ${gameState.levelId}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        if (gameState.levelName.isNotBlank()) {
                            val metadata = gameState.metadata
                            val subtitle = if (metadata != null) {
                                "${gameState.levelName} • ${metadata.archetype.displayName}"
                            } else {
                                gameState.levelName
                            }
                            Text(
                                text = subtitle,
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Levels",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    // Lives display in top bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        for (i in 1..3) {
                            val isFilled = i <= gameState.livesRemaining
                            val scale by animateFloatAsState(
                                targetValue = if (isFilled) 1f else 0.8f,
                                animationSpec = tween(300),
                                label = "heartScale$i"
                            )
                            Icon(
                                imageVector = if (isFilled) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (isFilled) "Life $i" else "Lost life $i",
                                tint = if (isFilled) HeartRed else HeartEmpty,
                                modifier = Modifier
                                    .size(22.dp)
                                    .scale(scale)
                            )
                        }
                    }

                    IconButton(onClick = {
                        viewModel.pauseGame()
                        showPauseDialog = true
                    }) {
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = "Pause",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundLight
                )
            )
        },
        containerColor = BackgroundLight,
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Tutorial banner or progress indication
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                val tutorial = currentLevel?.tutorialText
                if (!tutorial.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PrimaryBlue.copy(alpha = 0.1f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = tutorial,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = PrimaryBlue,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    // Arrow counter pill
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CardSurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle)
                    ) {
                        val scrollHint = if (gameState.isScrollable) " • Pan to Explore" else ""
                        Text(
                            text = "${gameState.remainingArrows} of ${gameState.totalArrows} arrows left$scrollHint",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Canvas GameBoard
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                GameBoard(
                    gameState = gameState,
                    onTapCell = { pos -> viewModel.handleTap(pos) },
                    onEscapeComplete = { id -> viewModel.handleEscapeComplete(id) },
                    onShakeComplete = { id -> viewModel.handleShakeComplete(id) },
                    reducedMotion = settings.reducedMotion,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Bottom control bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = CardSurface,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Hint button with dynamic badge
                    val hasHints = gameState.hintsRemaining > 0
                    BadgedBox(
                        badge = {
                            Badge(
                                containerColor = if (hasHints) PrimaryBlue else Color(0xFFFF9800),
                                contentColor = Color.White
                            ) {
                                if (hasHints) {
                                    Text("${gameState.hintsRemaining}")
                                } else {
                                    Text("AD", fontSize = 9.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    ) {
                        FilledTonalIconButton(
                            onClick = { viewModel.onHintClicked() },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (hasHints) PrimaryBlue.copy(alpha = 0.12f) else Color(0xFFFF9800).copy(alpha = 0.15f),
                                contentColor = if (hasHints) PrimaryBlue else Color(0xFFFF9800)
                            ),
                            shape = CircleShape,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(Icons.Default.Lightbulb, contentDescription = "Hint")
                        }
                    }

                    // Move & Timer info
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${gameState.moves}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Moves",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${gameState.elapsedTimeSeconds}s",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Time",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }

                    // Restart button
                    FilledTonalIconButton(
                        onClick = { viewModel.restartLevel() },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = BorderSubtle,
                            contentColor = TextPrimary
                        ),
                        shape = CircleShape,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Restart")
                    }
                }
            }
        }
    }

    // Rewarded Ad Prompt Dialog
    if (showRewardedAdPrompt) {
        Dialog(onDismissRequest = { viewModel.dismissRewardedAdPrompt() }) {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFFF9800).copy(alpha = 0.15f),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = Color(0xFFFF9800),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Out of Hints!",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "You've used your 2 free hints.\nHints automatically restore every 10 levels.\n\nWatch a short ad to earn a free hint right now!",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 19.sp
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = {
                            if (activity != null) {
                                com.arrowjam.ads.AdManager.instance.showRewarded(
                                    activity = activity,
                                    onRewardEarned = { viewModel.onRewardedAdCompleted() },
                                    onDismiss = { viewModel.dismissRewardedAdPrompt() }
                                )
                            } else {
                                viewModel.onRewardedAdCompleted()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "Watch Ad for Hint 💡",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { viewModel.dismissRewardedAdPrompt() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = "Maybe Later",
                            color = TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    // Hints Restored Dialog
    if (hintsRestoredNotification) {
        Dialog(onDismissRequest = { viewModel.dismissHintsRestoredNotification() }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "🎉 Hints Restored!",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryBlue
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "You've completed 10 levels! 2 free hints have been restored.",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = { viewModel.dismissHintsRestoredNotification() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                    ) {
                        Text("Awesome!", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // New Levels Unlocked Dialog (80% Milestone)
    newLevelsUnlockedNotification?.let { newTotal ->
        Dialog(onDismissRequest = { viewModel.dismissNewLevelsUnlockedNotification() }) {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "🚀 MILESTONE REACHED!",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = PrimaryBlue,
                        letterSpacing = 1.5.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "100 New Levels Generated!",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "You've conquered 80% of available levels!\n\nThe engine has generated 100 brand new levels (up to Level $newTotal) with higher difficulty and new patterns.",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 19.sp
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = { viewModel.dismissNewLevelsUnlockedNotification() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Let's Play!", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Pause Dialog
    if (showPauseDialog) {
        PauseDialog(
            onResume = {
                viewModel.resumeGame()
                showPauseDialog = false
            },
            onRestart = {
                showPauseDialog = false
                viewModel.restartLevel()
            },
            onOpenSettings = {
                showSettingsDialog = true
            },
            onExit = {
                showPauseDialog = false
                onNavigateBack()
            },
            onDismiss = {
                viewModel.resumeGame()
                showPauseDialog = false
            }
        )
    }

    // Settings Dialog from pause menu
    if (showSettingsDialog) {
        SettingsDialog(
            settings = settings,
            onSoundChange = onSoundChange,
            onHapticsChange = onHapticsChange,
            onReducedMotionChange = onReducedMotionChange,
            onDismiss = { showSettingsDialog = false }
        )
    }

    // Game Over Dialog
    if (gameState.status == GameStatus.GAME_OVER) {
        GameOverDialog(
            levelId = gameState.levelId,
            onRetry = {
                viewModel.restartLevel()
            },
            onHome = onNavigateBack
        )
    }

    // Level Complete Dialog
    if (gameState.status == GameStatus.COMPLETED) {
        val hasNext = gameState.levelId < viewModel.totalCatalogLevels
        LevelCompleteDialog(
            levelId = gameState.levelId,
            levelName = gameState.levelName,
            starsEarned = gameState.calculatedStars,
            moves = gameState.moves,
            timeSeconds = gameState.elapsedTimeSeconds,
            hasNextLevel = hasNext,
            onNextLevel = {
                viewModel.loadLevel(gameState.levelId + 1)
            },
            onReplay = {
                viewModel.restartLevel()
            },
            onHome = onNavigateBack
        )
    }
}

@Composable
fun GameOverDialog(
    levelId: Int,
    onRetry: () -> Unit,
    onHome: () -> Unit
) {
    Dialog(onDismissRequest = { /* non-dismissible */ }) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Broken heart icon
                Row {
                    for (i in 1..3) {
                        Icon(
                            imageVector = Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = HeartEmpty,
                            modifier = Modifier.size(32.dp)
                        )
                        if (i < 3) Spacer(modifier = Modifier.width(4.dp))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "GAME OVER",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = HeartRed,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "You ran out of lives on Level $levelId.\nTry again!",
                    fontSize = 14.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Try Again",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onHome,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "Back to Levels",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

