package com.arrowjam.domain.model

import com.arrowjam.domain.difficulty.DifficultyConfig
import com.arrowjam.domain.difficulty.LevelMetadata

/**
 * Lifecycle status of an active puzzle session.
 */
enum class GameStatus {
    PLAYING,
    PAUSED,
    COMPLETED,
    GAME_OVER
}

/**
 * Immutable snapshot of an in-progress or finished puzzle level rendered by the UI.
 */
data class GameState(
    val levelId: Int,
    val levelName: String = "",
    val gridWidth: Int,
    val gridHeight: Int,
    val arrows: List<ArrowState>,
    val obstacles: List<Obstacle> = emptyList(),
    val moves: Int = 0,
    val livesRemaining: Int = 3,
    val hintsRemaining: Int = 3,
    val elapsedTimeSeconds: Long = 0L,
    val status: GameStatus = GameStatus.PLAYING,
    val activeHintArrowId: Int? = null,
    val threeStarMoves: Int = 0,
    val twoStarMoves: Int = 0,
    val metadata: LevelMetadata? = null
) {
    val remainingArrows: Int
        get() = arrows.count { it.status != ArrowStatus.REMOVED }

    val totalArrows: Int
        get() = arrows.size

    val isWon: Boolean
        get() = arrows.all { it.status == ArrowStatus.REMOVED }

    val isGameOver: Boolean
        get() = status == GameStatus.GAME_OVER

    /** Whether the board exceeds the viewport threshold and supports 2D panning. */
    val isScrollable: Boolean
        get() = gridWidth >= DifficultyConfig.SCROLLABLE_SIZE_THRESHOLD ||
                gridHeight >= DifficultyConfig.SCROLLABLE_SIZE_THRESHOLD

    /** Star rating (1–3) earned upon completion based on move count, or `0` before winning. */
    val calculatedStars: Int
        get() {
            if (!isWon) return 0
            return when {
                threeStarMoves > 0 && moves <= threeStarMoves -> 3
                twoStarMoves > 0 && moves <= twoStarMoves -> 2
                else -> 1
            }
        }
}
