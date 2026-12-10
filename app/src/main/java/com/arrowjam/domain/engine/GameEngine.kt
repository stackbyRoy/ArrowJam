package com.arrowjam.domain.engine

import com.arrowjam.domain.model.ArrowState
import com.arrowjam.domain.model.ArrowStatus
import com.arrowjam.domain.model.GameState
import com.arrowjam.domain.model.GameStatus
import com.arrowjam.domain.model.GridPosition
import com.arrowjam.domain.model.Level

/**
 * Domain event produced by [GameEngine] after processing a tap or escape completion.
 */
sealed interface GameAction {
    data class ArrowEscaping(val arrowId: Int) : GameAction
    data class ArrowBlocked(val arrowId: Int) : GameAction
    data object LevelCompleted : GameAction
    data object GameOver : GameAction
    data object InvalidTap : GameAction
}

/**
 * Stateful puzzle engine governing level lifecycle, arrow taps, lives, and hints.
 */
class GameEngine(
    private val collisionEngine: CollisionEngine = CollisionEngine(),
    private val hintEngine: HintEngine = HintEngine(collisionEngine)
) {
    private var currentLevel: Level? = null

    /** Current immutable snapshot of the active puzzle state. */
    var state: GameState = GameState(
        levelId = 1,
        gridWidth = 5,
        gridHeight = 5,
        arrows = emptyList(),
        livesRemaining = 3,
        hintsRemaining = 2
    )
        private set

    /**
     * Loads [level] into the engine, resetting moves, elapsed time, and lives to 3.
     */
    fun loadLevel(level: Level, hintsRemaining: Int = 2): GameState {
        currentLevel = level
        val arrowStates = level.arrows.map { ArrowState(arrow = it, status = ArrowStatus.NORMAL) }
        state = GameState(
            levelId = level.id,
            levelName = level.name,
            gridWidth = level.width,
            gridHeight = level.height,
            arrows = arrowStates,
            obstacles = level.obstacles,
            moves = 0,
            livesRemaining = 3,
            hintsRemaining = hintsRemaining,
            elapsedTimeSeconds = 0L,
            status = GameStatus.PLAYING,
            activeHintArrowId = null,
            threeStarMoves = level.threeStarMoves,
            twoStarMoves = level.twoStarMoves,
            metadata = level.metadata
        )
        return state
    }

    /**
     * Handles a player tap at [position] while the game is [GameStatus.PLAYING].
     * Starts an arrow escape when unobstructed, or deducts a life when blocked.
     */
    fun tap(position: GridPosition): GameAction {
        if (state.status != GameStatus.PLAYING) return GameAction.InvalidTap

        val tapped = collisionEngine.findArrowAt(position, state.arrows) ?: return GameAction.InvalidTap

        if (tapped.status == ArrowStatus.ESCAPING || tapped.status == ArrowStatus.REMOVED) {
            return GameAction.InvalidTap
        }

        val canEscape = collisionEngine.canEscape(
            tapped,
            state.arrows,
            state.gridWidth,
            state.gridHeight,
            state.obstacles
        )

        return if (canEscape) {
            val updatedMoves = state.moves + 1
            val updatedArrows = state.arrows.map {
                if (it.arrow.id == tapped.arrow.id) {
                    it.copy(status = ArrowStatus.ESCAPING)
                } else {
                    it
                }
            }
            state = state.copy(
                arrows = updatedArrows,
                moves = updatedMoves,
                activeHintArrowId = if (state.activeHintArrowId == tapped.arrow.id) null else state.activeHintArrowId
            )
            GameAction.ArrowEscaping(tapped.arrow.id)
        } else {
            val newLives = state.livesRemaining - 1
            val updatedArrows = state.arrows.map {
                if (it.arrow.id == tapped.arrow.id) {
                    it.copy(status = ArrowStatus.BLOCKED)
                } else {
                    it
                }
            }
            if (newLives <= 0) {
                state = state.copy(
                    arrows = updatedArrows,
                    livesRemaining = 0,
                    status = GameStatus.GAME_OVER
                )
                GameAction.GameOver
            } else {
                state = state.copy(
                    arrows = updatedArrows,
                    livesRemaining = newLives
                )
                GameAction.ArrowBlocked(tapped.arrow.id)
            }
        }
    }

    /**
     * Marks an escaping arrow as [ArrowStatus.REMOVED] and completes the level if none remain.
     */
    fun completeEscape(arrowId: Int): GameAction {
        val updatedArrows = state.arrows.map {
            if (it.arrow.id == arrowId) {
                it.copy(status = ArrowStatus.REMOVED)
            } else {
                it
            }
        }

        val allRemoved = updatedArrows.all { it.status == ArrowStatus.REMOVED }
        state = state.copy(
            arrows = updatedArrows,
            status = if (allRemoved) GameStatus.COMPLETED else state.status
        )

        return if (allRemoved) GameAction.LevelCompleted else GameAction.ArrowEscaping(arrowId)
    }

    /**
     * Resets a [ArrowStatus.BLOCKED] arrow back to [ArrowStatus.NORMAL] after its shake animation.
     */
    fun clearShake(arrowId: Int) {
        val updatedArrows = state.arrows.map {
            if (it.arrow.id == arrowId && it.status == ArrowStatus.BLOCKED) {
                it.copy(status = ArrowStatus.NORMAL)
            } else {
                it
            }
        }
        state = state.copy(arrows = updatedArrows)
    }

    /**
     * Consumes one hint and highlights the best movable arrow, or returns `null` if unavailable.
     */
    fun useHint(): Int? {
        if (state.hintsRemaining <= 0 || state.status != GameStatus.PLAYING) return null

        val bestHint = hintEngine.getBestHint(state.arrows, state.gridWidth, state.gridHeight, state.obstacles)
            ?: return null

        val hintArrowId = bestHint.arrow.id
        state = state.copy(
            hintsRemaining = maxOf(0, state.hintsRemaining - 1),
            activeHintArrowId = hintArrowId
        )
        return hintArrowId
    }

    /**
     * Highlights the best movable arrow without decrementing [GameState.hintsRemaining].
     */
    fun triggerDirectHint(): Int? {
        if (state.status != GameStatus.PLAYING) return null
        val bestHint = hintEngine.getBestHint(state.arrows, state.gridWidth, state.gridHeight, state.obstacles)
            ?: return null

        val hintArrowId = bestHint.arrow.id
        state = state.copy(
            activeHintArrowId = hintArrowId
        )
        return hintArrowId
    }

    /** Synchronizes [GameState.hintsRemaining] with external hint count updates. */
    fun updateHints(count: Int) {
        state = state.copy(hintsRemaining = count)
    }

    /** Clears any currently highlighted hint arrow on the board. */
    fun clearActiveHint() {
        state = state.copy(activeHintArrowId = null)
    }

    /** Updates [GameState.elapsedTimeSeconds] while the game is [GameStatus.PLAYING]. */
    fun updateElapsedTime(seconds: Long) {
        if (state.status == GameStatus.PLAYING) {
            state = state.copy(elapsedTimeSeconds = seconds)
        }
    }

    /** Transitions an active game from [GameStatus.PLAYING] to [GameStatus.PAUSED]. */
    fun pause() {
        if (state.status == GameStatus.PLAYING) {
            state = state.copy(status = GameStatus.PAUSED)
        }
    }

    /** Resumes a paused game back to [GameStatus.PLAYING]. */
    fun resume() {
        if (state.status == GameStatus.PAUSED) {
            state = state.copy(status = GameStatus.PLAYING)
        }
    }

    /** Reloads the currently active level from its initial state. */
    fun restart(hintsRemaining: Int = 2): GameState {
        val level = currentLevel ?: return state
        return loadLevel(level, hintsRemaining)
    }

    /** Returns `true` when all arrows have been removed and the level is completed. */
    fun isComplete(): Boolean = state.status == GameStatus.COMPLETED
}

