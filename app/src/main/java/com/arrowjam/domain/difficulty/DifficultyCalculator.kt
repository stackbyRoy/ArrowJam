package com.arrowjam.domain.difficulty

import com.arrowjam.domain.model.Level
import kotlin.math.ln
import kotlin.math.min

/**
 * Calculates concrete difficulty metrics and total actual difficulty score for a Level.
 */
object DifficultyCalculator {

    /**
     * Breakdown of measured complexity metrics and capped total score for a generated level.
     */
    data class LevelDifficultyMetrics(
        val totalDifficultyScore: Float,
        val boardScore: Float,
        val arrowDensityScore: Float,
        val curvedArrowScore: Float,
        val obstacleScore: Float,
        val dependencyDepthScore: Float,
        val scrollScore: Float,
        val measuredDependencyDepth: Int
    )

    /**
     * Computes component difficulty scores and total difficulty (capped at `12.0f`) for [level]
     * from its geometry, curved-arrow ratio, obstacle count, and measured [dependencyDepth].
     */
    fun calculateDifficulty(
        level: Level,
        solutionOrder: List<Int>,
        dependencyDepth: Int
    ): LevelDifficultyMetrics {
        val totalCells = (level.width * level.height).toFloat()
        val arrowOccupiedCells = level.arrows.sumOf { it.occupiedCells.size }.toFloat()
        val obstacleOccupiedCells = level.obstacles.sumOf { it.occupiedCells.size }.toFloat()

        // 1. Board scale factor (normalized around 10x10 = 1.0)
        val boardFactor = totalCells / 100.0f

        // 2. Density factor
        val density = (arrowOccupiedCells + obstacleOccupiedCells) / totalCells

        // 3. Curved arrow factor
        val curvedCount = level.arrows.count { it.curve != null }
        val curvedRatio = if (level.arrows.isNotEmpty()) curvedCount.toFloat() / level.arrows.size else 0f

        // 4. Obstacle factor
        val obstacleCount = level.obstacles.size

        // 5. Dependency depth factor (length of interlocking unlocks)
        val depthRatio = min(1.0f, dependencyDepth / 15.0f)

        // 6. Scroll factor
        val isScrollable = level.width >= DifficultyConfig.SCROLLABLE_SIZE_THRESHOLD ||
                level.height >= DifficultyConfig.SCROLLABLE_SIZE_THRESHOLD
        val scrollFactor = if (isScrollable) 1.25f else 0.0f

        // Component scores
        val boardScore = (boardFactor - 1.0f).coerceAtLeast(0f) * 2.2f
        val densityScore = (density * 3.5f)
        val curvedArrowScore = curvedRatio * 3.0f
        val obstacleScore = (obstacleCount * 0.45f).coerceAtMost(3.0f)
        val dependencyScore = depthRatio * 3.0f
        val scrollScore = scrollFactor

        // Combined actual difficulty
        val baseScore = 2.5f + boardScore + densityScore + curvedArrowScore + obstacleScore + dependencyScore + scrollScore
        val totalScore = min(12.0f, baseScore)

        return LevelDifficultyMetrics(
            totalDifficultyScore = totalScore,
            boardScore = boardScore,
            arrowDensityScore = densityScore,
            curvedArrowScore = curvedArrowScore,
            obstacleScore = obstacleScore,
            dependencyDepthScore = dependencyScore,
            scrollScore = scrollScore,
            measuredDependencyDepth = dependencyDepth
        )
    }
}
