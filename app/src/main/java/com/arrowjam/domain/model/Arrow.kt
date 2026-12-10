package com.arrowjam.domain.model

/**
 * Represents a puzzle arrow anchored at its tail [position], extending [length] cells in [direction],
 * with an optional [curve] bend along its body or exit trajectory.
 */
data class Arrow(
    val id: Int,
    val position: GridPosition, // tail anchor coordinate
    val length: Int,
    val direction: Direction,
    val curve: CurveConfig? = null
) {
    init {
        require(length >= 1) { "Arrow length must be at least 1, got $length" }
    }

    /**
     * All grid cells occupied by this arrow, ordered from tail to head.
     * For curved arrows with a bend within their body, cells follow the turn.
     */
    val occupiedCells: List<GridPosition> by lazy {
        val cells = mutableListOf<GridPosition>()
        var curr = position
        cells.add(curr)
        var currentDir = direction

        for (i in 1 until length) {
            if (curve != null && i == curve.turnOffset) {
                currentDir = currentDir.turn(curve.turnDirection)
            }
            curr = GridPosition(
                row = curr.row + currentDir.dy,
                column = curr.column + currentDir.dx
            )
            cells.add(curr)
        }
        cells
    }

    /**
     * The facing direction of the arrowhead.
     */
    val headFacingDirection: Direction
        get() = if (curve != null && length > curve.turnOffset) {
            direction.turn(curve.turnDirection)
        } else {
            direction
        }

    /**
     * Coordinate of the arrowhead cell.
     */
    val headPosition: GridPosition
        get() = occupiedCells.last()
}
