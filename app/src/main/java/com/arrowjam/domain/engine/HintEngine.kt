package com.arrowjam.domain.engine

import com.arrowjam.domain.model.ArrowState
import com.arrowjam.domain.model.ArrowStatus

class HintEngine(
    private val collisionEngine: CollisionEngine = CollisionEngine()
) {
    /**
     * Returns all arrows that currently have a clear path to escape.
     */
    fun findValidMoves(
        arrows: List<ArrowState>,
        boardWidth: Int,
        boardHeight: Int
    ): List<ArrowState> {
        return arrows.filter { arrowState ->
            arrowState.status == ArrowStatus.NORMAL &&
            collisionEngine.canEscape(arrowState, arrows, boardWidth, boardHeight)
        }
    }

    /**
     * Chooses the optimal hint move among all valid candidates.
     * Evaluates which candidate's removal frees up subsequent arrows.
     */
    fun getBestHint(
        arrows: List<ArrowState>,
        boardWidth: Int,
        boardHeight: Int
    ): ArrowState? {
        val validMoves = findValidMoves(arrows, boardWidth, boardHeight)
        if (validMoves.isEmpty()) return null

        // Pick the move whose removal unlocks the most subsequent moves
        return validMoves.maxByOrNull { candidate ->
            val simulated = arrows.map {
                if (it.arrow.id == candidate.arrow.id) {
                    it.copy(status = ArrowStatus.REMOVED)
                } else it
            }
            findValidMoves(simulated, boardWidth, boardHeight).size
        } ?: validMoves.firstOrNull()
    }
}
