package com.arrowjam.domain.engine

import com.arrowjam.domain.model.Arrow
import com.arrowjam.domain.model.ArrowState
import com.arrowjam.domain.model.ArrowStatus
import com.arrowjam.domain.model.GridPosition
import com.arrowjam.domain.model.Obstacle

/**
 * Computes arrow escape trajectories, checks arrow/obstacle collisions, and resolves grid hit-testing.
 */
class CollisionEngine {

    /**
     * Calculates the sequence of cells from the arrowhead cell
     * towards the board edge in the arrow's escape direction.
     * Supports straight and curved arrows with configurable turn offsets and directions.
     */
    fun calculateEscapePath(arrow: Arrow, boardWidth: Int, boardHeight: Int): List<GridPosition> {
        val path = mutableListOf<GridPosition>()
        val head = arrow.headPosition
        var currR = head.row
        var currC = head.column
        var stepIndex = arrow.length

        val maxSteps = (boardWidth + boardHeight) * 2
        var steps = 0

        while (steps < maxSteps) {
            val stepDir = if (arrow.curve != null) {
                if (stepIndex >= arrow.curve.turnOffset) {
                    arrow.direction.turn(arrow.curve.turnDirection)
                } else {
                    arrow.direction
                }
            } else {
                arrow.headFacingDirection
            }

            currR += stepDir.dy
            currC += stepDir.dx
            stepIndex++
            steps++

            if (currR !in 0 until boardHeight || currC !in 0 until boardWidth) {
                break
            }
            path.add(GridPosition(row = currR, column = currC))
        }
        return path
    }

    /**
     * Determines whether the given arrow has a clear, unobstructed path to escape,
     * verifying against both active arrows and immovable obstacles.
     */
    fun canEscape(
        target: ArrowState,
        allArrows: List<ArrowState>,
        boardWidth: Int,
        boardHeight: Int,
        obstacles: List<Obstacle> = emptyList()
    ): Boolean {
        if (target.status == ArrowStatus.REMOVED || target.status == ArrowStatus.ESCAPING) {
            return false
        }

        val escapePath = calculateEscapePath(target.arrow, boardWidth, boardHeight)
        if (escapePath.isEmpty()) {
            // Already at the border, head facing out: clear to escape!
            return true
        }

        val pathCellSet = escapePath.toHashSet()

        // 1. Check obstacle collision
        if (obstacles.isNotEmpty()) {
            for (obstacle in obstacles) {
                for (cell in obstacle.occupiedCells) {
                    if (pathCellSet.contains(cell)) {
                        return false
                    }
                }
            }
        }

        // 2. Check active arrow collision
        for (other in allArrows) {
            if (other.arrow.id == target.arrow.id) continue
            if (other.status == ArrowStatus.REMOVED || other.status == ArrowStatus.ESCAPING) continue

            for (occupied in other.arrow.occupiedCells) {
                if (pathCellSet.contains(occupied)) {
                    return false
                }
            }
        }

        return true
    }

    /**
     * Finds which active arrow occupies the given grid position, if any.
     */
    fun findArrowAt(
        position: GridPosition,
        arrows: List<ArrowState>
    ): ArrowState? {
        return arrows.firstOrNull { state ->
            state.status != ArrowStatus.REMOVED &&
            state.status != ArrowStatus.ESCAPING &&
            state.arrow.occupiedCells.contains(position)
        }
    }
}
