package com.arrowjam.domain.model

enum class ObstacleType {
    BLOCK,     // Standard solid cell block
    PILLAR,    // Circular pillar obstruction
    BARRIER    // Rectangular barrier wall
}

data class Obstacle(
    val id: Int,
    val position: GridPosition, // Top-left anchor coordinate
    val width: Int = 1,
    val height: Int = 1,
    val type: ObstacleType = ObstacleType.BLOCK
) {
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
