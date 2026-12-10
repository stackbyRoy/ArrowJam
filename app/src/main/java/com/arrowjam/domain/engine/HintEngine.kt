package com.arrowjam.domain.engine

import com.arrowjam.domain.model.ArrowState
import com.arrowjam.domain.model.ArrowStatus
import com.arrowjam.domain.model.Obstacle

/**
 * Evaluates movable arrows on the board and selects hints that maximize follow-up clearances.
 */
class HintEngine(
    private val collisionEngine: CollisionEngine = CollisionEngine()
) {
    /**
     * Returns all arrows that currently have a clear path to escape.
     */
    fun findValidMoves(
        arrows: List<ArrowState>,
        boardWidth: Int,
        boardHeight: Int,
        obstacles: List<Obstacle> = emptyList()
    ): List<ArrowState> {
        return arrows.filter { arrowState ->
            arrowState.status == ArrowStatus.NORMAL &&
            collisionEngine.canEscape(arrowState, arrows, boardWidth, boardHeight, obstacles)
        }
    }

    /**
     * Chooses the optimal hint move among all valid candidates.
     * Evaluates which candidate's removal frees up subsequent arrows.
     */
    fun getBestHint(
        arrows: List<ArrowState>,
        boardWidth: Int,
        boardHeight: Int,
        obstacles: List<Obstacle> = emptyList()
    ): ArrowState? {
        val validMoves = findValidMoves(arrows, boardWidth, boardHeight, obstacles)
        if (validMoves.isEmpty()) return null

        // Pick the move whose removal unlocks the most subsequent moves
        return validMoves.maxByOrNull { candidate ->
            val simulated = arrows.map {
                if (it.arrow.id == candidate.arrow.id) {
                    it.copy(status = ArrowStatus.REMOVED)
                } else it
            }
            findValidMoves(simulated, boardWidth, boardHeight, obstacles).size
        } ?: validMoves.firstOrNull()
    }
}
