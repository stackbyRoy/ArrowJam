package com.arrowjam.presentation.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arrowjam.audio.HapticsHelper
import com.arrowjam.audio.SoundEffectsPlayer
import com.arrowjam.data.preferences.SettingsState
import com.arrowjam.data.repository.GameRepository
import com.arrowjam.domain.engine.GameAction
import com.arrowjam.domain.engine.GameEngine
import com.arrowjam.domain.model.GameState
import com.arrowjam.domain.model.GameStatus
import com.arrowjam.domain.model.GridPosition
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Coordinates puzzle gameplay state, timers, hint prompts, and level completion side effects.
 */
class GameViewModel(
    private val repository: GameRepository,
    private val soundPlayer: SoundEffectsPlayer,
    private val hapticsHelper: HapticsHelper
) : ViewModel() {

    private val engine = GameEngine()

    private val _gameState = MutableStateFlow(engine.state)
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    val settings: StateFlow<SettingsState> = repository.settings
    val hintsRemaining: StateFlow<Int> = repository.hintsRemaining

    private val _showRewardedAdPrompt = MutableStateFlow(false)
    val showRewardedAdPrompt: StateFlow<Boolean> = _showRewardedAdPrompt.asStateFlow()

    private val _showInterstitialAd = MutableStateFlow(false)
    val showInterstitialAd: StateFlow<Boolean> = _showInterstitialAd.asStateFlow()

    private val _hintsRestoredNotification = MutableStateFlow(false)
    val hintsRestoredNotification: StateFlow<Boolean> = _hintsRestoredNotification.asStateFlow()

    private val _newLevelsUnlockedNotification = MutableStateFlow<Int?>(null)
    val newLevelsUnlockedNotification: StateFlow<Int?> = _newLevelsUnlockedNotification.asStateFlow()

    private var timerJob: Job? = null
    private var hintTimeoutJob: Job? = null

    init {
        val initialLevel = repository.getLevel(1)
        if (initialLevel != null) {
            engine.loadLevel(initialLevel, repository.getHintsRemaining())
            _gameState.value = engine.state
        }

        viewModelScope.launch {
            repository.hintsRemaining.collect { hints ->
                engine.updateHints(hints)
                _gameState.value = engine.state
            }
        }
    }

    /** Loads [levelId] into [GameEngine] and restarts the elapsed timer unless already playing it. */
    fun loadLevel(levelId: Int) {
        if (_gameState.value.levelId == levelId && _gameState.value.arrows.isNotEmpty() && _gameState.value.status == GameStatus.PLAYING) {
            return
        }
        val level = repository.getLevel(levelId) ?: return
        timerJob?.cancel()
        val initialState = engine.loadLevel(level, repository.getHintsRemaining())
        _gameState.value = initialState
        startTimer()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var seconds = 0L
            while (isActive && _gameState.value.status == GameStatus.PLAYING) {
                delay(1000)
                if (_gameState.value.status == GameStatus.PLAYING) {
                    seconds++
                    engine.updateElapsedTime(seconds)
                    _gameState.value = engine.state
                }
            }
        }
    }

    /** Dispatches a board cell tap to [GameEngine] and plays feedback audio/haptics. */
    fun handleTap(position: GridPosition) {
        if (_gameState.value.status != GameStatus.PLAYING) return

        val action = engine.tap(position)
        _gameState.value = engine.state

        when (action) {
            is GameAction.ArrowEscaping -> {
                soundPlayer.playEscape(settings.value.soundEnabled)
                hapticsHelper.tap(settings.value.hapticsEnabled)
            }
            is GameAction.ArrowBlocked -> {
                soundPlayer.playBlocked(settings.value.soundEnabled)
                hapticsHelper.blocked(settings.value.hapticsEnabled)
            }
            GameAction.LevelCompleted -> {
                onLevelWon()
            }
            GameAction.GameOver -> {
                timerJob?.cancel()
                soundPlayer.playBlocked(settings.value.soundEnabled)
                hapticsHelper.blocked(settings.value.hapticsEnabled)
            }
            GameAction.InvalidTap -> {
                // Ignore empty cell taps
            }
        }
    }

    /** Marks an escaping arrow animation as finished and triggers level win handling if cleared. */
    fun handleEscapeComplete(arrowId: Int) {
        val action = engine.completeEscape(arrowId)
        _gameState.value = engine.state

        if (action is GameAction.LevelCompleted || engine.isComplete()) {
            onLevelWon()
        }
    }

    /** Clears blocked-arrow shake status after its collision animation completes. */
    fun handleShakeComplete(arrowId: Int) {
        engine.clearShake(arrowId)
        _gameState.value = engine.state
    }

    /** Consumes an available hint or opens the rewarded-ad prompt when hints are exhausted. */
    fun onHintClicked() {
        if (repository.getHintsRemaining() > 0) {
            val used = repository.useHint()
            if (used) {
                engine.useHint() ?: return
                activateHintHighlight()
            }
        } else {
            // Out of hints, prompt user to watch ad
            _showRewardedAdPrompt.value = true
        }
    }

    fun dismissRewardedAdPrompt() {
        _showRewardedAdPrompt.value = false
    }

    /** Grants one rewarded hint and highlights the best move after ad completion. */
    fun onRewardedAdCompleted() {
        _showRewardedAdPrompt.value = false
        // Award 1 hint and immediately trigger it on the board
        repository.addHint(1)
        engine.triggerDirectHint()
        activateHintHighlight()
    }

    private fun activateHintHighlight() {
        _gameState.value = engine.state
        soundPlayer.playTap(settings.value.soundEnabled)

        hintTimeoutJob?.cancel()
        hintTimeoutJob = viewModelScope.launch {
            delay(2800)
            engine.clearActiveHint()
            _gameState.value = engine.state
        }
    }

    fun onInterstitialDismissed() {
        _showInterstitialAd.value = false
    }

    fun dismissHintsRestoredNotification() {
        _hintsRestoredNotification.value = false
    }

    fun dismissNewLevelsUnlockedNotification() {
        _newLevelsUnlockedNotification.value = null
    }

    /** Restarts the active level from scratch and resets the session timer. */
    fun restartLevel() {
        timerJob?.cancel()
        val newState = engine.restart(repository.getHintsRemaining())
        _gameState.value = newState
        soundPlayer.playTap(settings.value.soundEnabled)
        startTimer()
    }

    /** Pauses the active puzzle session. */
    fun pauseGame() {
        engine.pause()
        _gameState.value = engine.state
    }

    /** Resumes a paused puzzle session. */
    fun resumeGame() {
        engine.resume()
        _gameState.value = engine.state
    }

    private fun onLevelWon() {
        timerJob?.cancel()
        val state = _gameState.value
        val stars = state.calculatedStars

        val effect = repository.recordLevelCompletion(
            levelId = state.levelId,
            stars = stars,
            moves = state.moves,
            timeSeconds = state.elapsedTimeSeconds
        )

        if (effect.shouldShowInterstitialAd) {
            _showInterstitialAd.value = true
        }
        if (effect.hintsRestored) {
            _hintsRestoredNotification.value = true
        }
        if (effect.newLevelsUnlocked) {
            _newLevelsUnlockedNotification.value = effect.newTotalLevels
        }

        soundPlayer.playWin(settings.value.soundEnabled)
        hapticsHelper.success(settings.value.hapticsEnabled)
    }

    val totalCatalogLevels: Int
        get() = repository.getMaxUnlockedLevels()
}
