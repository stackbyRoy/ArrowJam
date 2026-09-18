package com.arrowjam.domain.model

data class Arrow(
    val id: Int,
    val position: GridPosition, // tail anchor coordinate
    val length: Int,
    val direction: Direction
) {
    init {
        require(length >= 1) { "Arrow length must be at least 1, got $length" }
    }

    /**
     * All grid cells occupied by this arrow, ordered from tail to head.
     */
    val occupiedCells: List<GridPosition> by lazy {
        (0 until length).map { i ->
            GridPosition(
                row = position.row + direction.dy * i,
                column = position.column + direction.dx * i
            )
        }
    }

    /**
     * Coordinate of the arrowhead cell.
     */
    val headPosition: GridPosition
        get() = GridPosition(
            row = position.row + direction.dy * (length - 1),
            column = position.column + direction.dx * (length - 1)
        )
}
