package com.arrowjam.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * User preferences snapshot exposed as reactive state.
 */
data class SettingsState(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val lastPlayedLevel: Int = 1
)

/**
 * Side effects produced after recording a level completion.
 */
data class LevelCompletionEffect(
    val shouldShowInterstitialAd: Boolean,
    val hintsRestored: Boolean,
    val hintsRemaining: Int,
    val newLevelsUnlocked: Boolean = false,
    val newTotalLevels: Int = 100
)

/**
 * Manages persisted user settings, hint inventory, and unlocked level progression in [SharedPreferences].
 */
class UserPreferences(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(
        SettingsState(
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            reducedMotion = prefs.getBoolean(KEY_REDUCED_MOTION, false),
            lastPlayedLevel = prefs.getInt(KEY_LAST_LEVEL, 200)
        )
    )
    val settings: StateFlow<SettingsState> = _settings.asStateFlow()

    // 2 free hints initially
    private val _hintsRemaining = MutableStateFlow(prefs.getInt(KEY_HINTS_REMAINING, DEFAULT_FREE_HINTS))
    val hintsRemaining: StateFlow<Int> = _hintsRemaining.asStateFlow()

    private val _maxUnlockedLevels = MutableStateFlow(prefs.getInt(KEY_MAX_UNLOCKED_LEVELS, DEFAULT_INITIAL_LEVELS))
    val maxUnlockedLevels: StateFlow<Int> = _maxUnlockedLevels.asStateFlow()

    init {
        val currentMax = prefs.getInt(KEY_MAX_UNLOCKED_LEVELS, 0)
        if (currentMax < 300) {
            prefs.edit { putInt(KEY_MAX_UNLOCKED_LEVELS, 300) }
            _maxUnlockedLevels.value = 300
        }
        val currentLast = prefs.getInt(KEY_LAST_LEVEL, 0)
        if (currentLast < 200) {
            prefs.edit { putInt(KEY_LAST_LEVEL, 200) }
            _settings.value = _settings.value.copy(lastPlayedLevel = 200)
        }
    }

    fun getMaxUnlockedLevels(): Int = _maxUnlockedLevels.value

    fun setMaxUnlockedLevels(count: Int) {
        prefs.edit { putInt(KEY_MAX_UNLOCKED_LEVELS, count) }
        _maxUnlockedLevels.value = count
    }

    fun getHintsRemaining(): Int = _hintsRemaining.value

    /** Attempts to consume one hint, returning `true` if a hint was available. */
    fun useHint(): Boolean {
        val current = _hintsRemaining.value
        if (current > 0) {
            val newCount = current - 1
            prefs.edit { putInt(KEY_HINTS_REMAINING, newCount) }
            _hintsRemaining.value = newCount
            return true
        }
        return false
    }

    /** Grants [amount] hints and updates persisted hint inventory. */
    fun addHint(amount: Int = 1) {
        val newCount = _hintsRemaining.value + amount
        prefs.edit { putInt(KEY_HINTS_REMAINING, newCount) }
        _hintsRemaining.value = newCount
    }

    /**
     * Called when any level is completed.
     * Restores free hints to 2 every 10 levels if used up.
     * Triggers an interstitial ad every 10 level completions.
     * Checks if 80% completion milestone is reached to generate 100 more levels.
     */
    fun onLevelCompleted(completedLevelsCount: Int = 0): LevelCompletionEffect {
        val currentLevelsForHint = prefs.getInt(KEY_LEVELS_FOR_HINT, 0) + 1
        val currentTotalCompletions = prefs.getInt(KEY_TOTAL_COMPLETIONS, 0) + 1

        var hintsRestored = false
        var nextLevelsForHint = currentLevelsForHint

        if (currentLevelsForHint >= 10) {
            nextLevelsForHint = 0
            if (_hintsRemaining.value < DEFAULT_FREE_HINTS) {
                _hintsRemaining.value = DEFAULT_FREE_HINTS
                prefs.edit { putInt(KEY_HINTS_REMAINING, DEFAULT_FREE_HINTS) }
                hintsRestored = true
            }
        }

        // 80% completion milestone check
        var newLevelsUnlocked = false
        var currentMax = _maxUnlockedLevels.value
        val milestoneThreshold = (currentMax * 0.8).toInt()
        if (completedLevelsCount >= milestoneThreshold) {
            currentMax += 100
            prefs.edit { putInt(KEY_MAX_UNLOCKED_LEVELS, currentMax) }
            _maxUnlockedLevels.value = currentMax
            newLevelsUnlocked = true
        }

        prefs.edit {
            putInt(KEY_LEVELS_FOR_HINT, nextLevelsForHint)
            putInt(KEY_TOTAL_COMPLETIONS, currentTotalCompletions)
        }

        val shouldShowInterstitialAd = (currentTotalCompletions % 10 == 0)

        return LevelCompletionEffect(
            shouldShowInterstitialAd = shouldShowInterstitialAd,
            hintsRestored = hintsRestored,
            hintsRemaining = _hintsRemaining.value,
            newLevelsUnlocked = newLevelsUnlocked,
            newTotalLevels = currentMax
        )
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SOUND, enabled) }
        _settings.value = _settings.value.copy(soundEnabled = enabled)
    }

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_HAPTICS, enabled) }
        _settings.value = _settings.value.copy(hapticsEnabled = enabled)
    }

    fun setReducedMotion(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_REDUCED_MOTION, enabled) }
        _settings.value = _settings.value.copy(reducedMotion = enabled)
    }

    fun setLastPlayedLevel(levelId: Int) {
        prefs.edit { putInt(KEY_LAST_LEVEL, levelId) }
        _settings.value = _settings.value.copy(lastPlayedLevel = levelId)
    }

    companion object {
        private const val PREFS_NAME = "arrow_jam_preferences"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_REDUCED_MOTION = "reduced_motion"
        private const val KEY_LAST_LEVEL = "last_played_level"

        private const val KEY_HINTS_REMAINING = "hints_remaining"
        private const val KEY_LEVELS_FOR_HINT = "levels_for_hint"
        private const val KEY_TOTAL_COMPLETIONS = "total_level_completions"
        private const val KEY_MAX_UNLOCKED_LEVELS = "max_unlocked_levels"

        const val DEFAULT_FREE_HINTS: Int = 2
        const val DEFAULT_INITIAL_LEVELS: Int = 300
    }
}
