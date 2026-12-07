package com.arrowjam.domain.difficulty

/**
 * Breakdown of difficulty budget allocation across puzzle dimensions.
 */
data class DifficultyBudget(
    val targetTotalScore: Float,
    val boardSizeTarget: Int,
    val targetArrowCount: Int,
    val maxCurvedArrows: Int,
    val maxObstacles: Int,
    val allowScroll: Boolean,
    val minDependencyDepth: Int,
    val boardSizeWeight: Float = 1.0f,
    val arrowDensityWeight: Float = 1.0f,
    val pathComplexityWeight: Float = 1.0f,
    val curvedArrowWeight: Float = 1.0f,
    val obstacleWeight: Float = 1.0f,
    val scrollWeight: Float = 1.0f,
    val dependencyWeight: Float = 1.0f,
    val spatialWeight: Float = 1.0f
)
