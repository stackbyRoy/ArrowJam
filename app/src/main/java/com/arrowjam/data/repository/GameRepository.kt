package com.arrowjam.data.repository

import com.arrowjam.data.local.LevelDao
import com.arrowjam.data.local.LevelProgressEntity
import com.arrowjam.data.preferences.LevelCompletionEffect
import com.arrowjam.data.preferences.SettingsState
import com.arrowjam.data.preferences.UserPreferences
import com.arrowjam.domain.level.LevelCatalog
import com.arrowjam.domain.model.Level
import kotlinx.coroutines.flow.StateFlow

/**
 * UI projection combining a level's catalog metadata with its unlock and completion status.
 */
data class LevelItemUiModel(
    val levelId: Int,
    val levelName: String,
    val difficulty: String,
    val isUnlocked: Boolean,
    val isCompleted: Boolean,
    val stars: Int,
    val bestMoves: Int?,
    val bestTimeSeconds: Long?
)

/**
 * Coordinates level definitions, player progress persistence, and user preferences.
 */
class GameRepository(
    private val levelDao: LevelDao,
    private val userPreferences: UserPreferences
) {
    val settings: StateFlow<SettingsState> = userPreferences.settings
    val hintsRemaining: StateFlow<Int> = userPreferences.hintsRemaining
    val maxUnlockedLevels: StateFlow<Int> = userPreferences.maxUnlockedLevels

    fun getHintsRemaining(): Int = userPreferences.getHintsRemaining()

    fun useHint(): Boolean = userPreferences.useHint()

    fun addHint(amount: Int = 1) = userPreferences.addHint(amount)

    fun getMaxUnlockedLevels(): Int = userPreferences.getMaxUnlockedLevels()

    fun getCompletedLevelCount(): Int = levelDao.getCompletedCount()

    /**
     * Combines unlocked level summaries with stored progress; levels 1–300 are playable immediately,
     * and higher levels unlock sequentially after the previous level is completed.
     */
    fun getAllLevelsWithProgress(): List<LevelItemUiModel> {
        val allProgress = levelDao.getAllProgress().associateBy { it.levelId }
        val maxLevels = userPreferences.getMaxUnlockedLevels()
        val summaries = LevelCatalog.getAllLevelSummaries(maxLevels)

        return summaries.mapIndexed { index, summary ->
            val progress = allProgress[summary.id]
            val prevLevelCompleted = if (index == 0) true else (allProgress[summaries[index - 1].id]?.completed == true)
            // Levels up to 300 are unlocked so level 200 and post-200 levels are immediately playable
            val isUnlocked = index == 0 || prevLevelCompleted || summary.id <= 300

            LevelItemUiModel(
                levelId = summary.id,
                levelName = summary.name,
                difficulty = summary.difficulty,
                isUnlocked = isUnlocked,
                isCompleted = progress?.completed == true,
                stars = progress?.stars ?: 0,
                bestMoves = progress?.bestMoves,
                bestTimeSeconds = progress?.bestTimeSeconds
            )
        }
    }

    fun getLevel(id: Int): Level? {
        return LevelCatalog.getLevel(id)
    }

    /**
     * Persists completion stats for [levelId], updates last-played level, and returns milestone/ad effects.
     */
    fun recordLevelCompletion(
        levelId: Int,
        stars: Int,
        moves: Int,
        timeSeconds: Long
    ): LevelCompletionEffect {
        levelDao.saveProgress(
            LevelProgressEntity(
                levelId = levelId,
                completed = true,
                stars = stars,
                bestTimeSeconds = timeSeconds,
                bestMoves = moves
            )
        )
        userPreferences.setLastPlayedLevel(levelId)
        val totalCompleted = levelDao.getCompletedCount()
        return userPreferences.onLevelCompleted(totalCompleted)
    }

    fun getTotalStars(): Int = levelDao.getTotalStars()

    fun updateSound(enabled: Boolean) = userPreferences.setSoundEnabled(enabled)
    fun updateHaptics(enabled: Boolean) = userPreferences.setHapticsEnabled(enabled)
    fun updateReducedMotion(enabled: Boolean) = userPreferences.setReducedMotion(enabled)
    fun updateLastPlayedLevel(levelId: Int) = userPreferences.setLastPlayedLevel(levelId)
}
