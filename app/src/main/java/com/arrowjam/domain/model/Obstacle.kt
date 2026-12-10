package com.arrowjam.domain.model

/**
 * Visual and geometric variant of an immovable board obstacle.
 */
enum class ObstacleType {
    BLOCK,     // Standard solid cell block
    PILLAR,    // Circular pillar obstruction
    BARRIER    // Rectangular barrier wall
}

/**
 * Immovable obstacle anchored at top-left [position] spanning [width] by [height] grid cells.
 */
data class Obstacle(
    val id: Int,
    val position: GridPosition, // Top-left anchor coordinate
    val width: Int = 1,
    val height: Int = 1,
    val type: ObstacleType = ObstacleType.BLOCK
) {
    /** All grid cells occupied by this obstacle. */
    val occupiedCells: List<GridPosition> by lazy {
        val cells = mutableListOf<GridPosition>()
        for (r in 0 until height) {
            for (c in 0 until width) {
                cells.add(GridPosition(position.row + r, position.column + c))
            }
        }
        cells
    }
}
