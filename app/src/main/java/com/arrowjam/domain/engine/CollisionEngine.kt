package com.arrowjam.domain.engine

import com.arrowjam.domain.model.Arrow
import com.arrowjam.domain.model.ArrowState
import com.arrowjam.domain.model.ArrowStatus
import com.arrowjam.domain.model.GridPosition

class CollisionEngine {

    /**
     * Calculates the linear sequence of cells from the arrowhead cell
     * towards the board edge in the arrow's escape direction.
     */
    fun calculateEscapePath(arrow: Arrow, boardWidth: Int, boardHeight: Int): List<GridPosition> {
        val head = arrow.headPosition
        val path = mutableListOf<GridPosition>()
        var r = head.row + arrow.direction.dy
        var c = head.column + arrow.direction.dx

        while (r in 0 until boardHeight && c in 0 until boardWidth) {
            path.add(GridPosition(row = r, column = c))
            r += arrow.direction.dy
            c += arrow.direction.dx
        }
        return path
    }

    /**
     * Determines whether the given arrow has a clear, unobstructed path to escape.
     */
    fun canEscape(
        target: ArrowState,
        allArrows: List<ArrowState>,
        boardWidth: Int,
        boardHeight: Int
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

        // Check if any other active arrow occupies any cell in the projected path
        // Note: Arrows already ESCAPING have cleared out / are flying out and do not block subsequent arrows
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
