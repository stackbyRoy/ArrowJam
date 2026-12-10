package com.arrowjam.domain.difficulty

import java.util.Random
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Central configuration system for post-200 procedural difficulty and mechanics progression.
 * All progression curves, feature flags, and archetype tunings reside here.
 */
object DifficultyConfig {

    // Milestone thresholds
    /** Highest level ID handled by the baseline generator before switching to [com.arrowjam.domain.engine.Post200LevelGenerator]. */
    const val POST_200_THRESHOLD: Int = 200
    /** First level ID where curved arrow trajectories may be generated. */
    const val CURVED_ARROWS_START_LEVEL: Int = 201
    /** First level ID where immovable board obstacles may be placed. */
    const val OBSTACLES_START_LEVEL: Int = 205
    /** Progression milestone marking when scrollable board sizes begin appearing. */
    const val SCROLLABLE_BOARDS_START_LEVEL: Int = 220

    // Board size limits
    /** Minimum grid width/height for generated post-200 boards. */
    const val MIN_POST_200_BOARD_SIZE: Int = 11
    /** Maximum grid width/height for generated post-200 boards. */
    const val MAX_BOARD_SIZE: Int = 18
    /** Minimum grid dimension at which the board enables 2D panning and mini-map navigation. */
    const val SCROLLABLE_SIZE_THRESHOLD: Int = 13 // boards >= 13x13 are scrollable on standard viewports

    /**
     * Target difficulty score scale:
     * Levels 1-100: ~1.0 to 3.0
     * Levels 101-200: ~3.0 to 4.5
     * Level 201: ~4.6
     * Level 250: ~6.0
     * Level 300: ~7.5
     * Level 400+: ~9.0 - 10.0+
     */
    fun calculateTargetDifficulty(levelId: Int): Float {
        if (levelId <= POST_200_THRESHOLD) {
            return (1.0f + (levelId / 200.0f) * 3.5f)
        }
        val post200Offset = levelId - POST_200_THRESHOLD
        // Logarithmic-polynomial curve for smooth, non-punishing progression
        val progression = 4.5f + (ln(1.0 + post200Offset / 25.0) * 1.8f).toFloat() + (post200Offset * 0.008f)
        return min(12.0f, progression)
    }

    /**
     * Deterministically selects a LevelArchetype based on levelId and seed,
     * ensuring varied pacing and archetypal rotation.
     */
    fun selectArchetype(levelId: Int, seed: Long): LevelArchetype {
        if (levelId <= POST_200_THRESHOLD) {
            return LevelArchetype.ORDERING
        }

        val rng = Random(seed xor (levelId * 2654435761L))
        val archetypes = LevelArchetype.entries.toTypedArray()

        // Pacing pattern: introduce mechanics intentionally in early 200s
        return when {
            levelId in 201..204 -> {
                // First post-200 levels focus on curved routing on familiar boards
                LevelArchetype.ROUTING
            }
            levelId in 205..215 -> {
                // Introduce obstacles with spatial/blocking archetypes
                val earlyList = listOf(LevelArchetype.ROUTING, LevelArchetype.BLOCKING, LevelArchetype.SPATIAL)
                earlyList[rng.nextInt(earlyList.size)]
            }
            levelId in 216..229 -> {
                // Introduce dependency chains & ordering before huge boards
                val midList = listOf(LevelArchetype.ORDERING, LevelArchetype.DEPENDENCY, LevelArchetype.ROUTING)
                midList[rng.nextInt(midList.size)]
            }
            levelId in 230..249 -> {
                // Introduce navigation archetype on scrollable boards
                val navList = listOf(LevelArchetype.NAVIGATION, LevelArchetype.SPATIAL, LevelArchetype.ROUTING, LevelArchetype.DEPENDENCY)
                navList[rng.nextInt(navList.size)]
            }
            else -> {
                // Full rotation across all 7 archetypes from 250 onwards
                archetypes[rng.nextInt(archetypes.size)]
            }
        }
    }

    /**
     * Allocates the difficulty budget according to the selected archetype and level progression.
     */
    fun createBudget(levelId: Int, archetype: LevelArchetype, seed: Long): DifficultyBudget {
        val targetDifficulty = calculateTargetDifficulty(levelId)
        val rng = Random(seed + levelId * 7919L)

        // 1. Board Size
        val baseBoardSize = when {
            levelId < 220 -> 11 + rng.nextInt(2) // 11-12
            levelId < 250 -> 12 + rng.nextInt(3) // 12-14
            levelId < 280 -> 13 + rng.nextInt(3) // 13-15
            levelId < 320 -> 14 + rng.nextInt(4) // 14-17
            else -> 15 + rng.nextInt(4)          // 15-18
        }

        val boardSize = when (archetype) {
            LevelArchetype.NAVIGATION -> (baseBoardSize + 2).coerceAtMost(MAX_BOARD_SIZE)
            LevelArchetype.SPATIAL -> (baseBoardSize + 1).coerceAtMost(MAX_BOARD_SIZE)
            LevelArchetype.BLOCKING -> (baseBoardSize - 1).coerceAtLeast(MIN_POST_200_BOARD_SIZE) // Tighter board for blocking
            else -> baseBoardSize
        }

        val isScrollable = boardSize >= SCROLLABLE_SIZE_THRESHOLD

        // 2. Arrow Count (scales meaningfully, not linearly explodes)
        // Keep density between 26% and 42% so board remains readable and solvable
        val maxCells = boardSize * boardSize
        val targetDensity = when (archetype) {
            LevelArchetype.BLOCKING -> 0.38f + (rng.nextFloat() * 0.04f)
            LevelArchetype.ORDERING -> 0.35f + (rng.nextFloat() * 0.03f)
            LevelArchetype.NAVIGATION -> 0.28f + (rng.nextFloat() * 0.04f)
            LevelArchetype.SPATIAL -> 0.26f + (rng.nextFloat() * 0.04f)
            LevelArchetype.ROUTING -> 0.30f + (rng.nextFloat() * 0.04f)
            LevelArchetype.DEPENDENCY -> 0.34f + (rng.nextFloat() * 0.04f)
            LevelArchetype.MULTI_STAGE -> 0.32f + (rng.nextFloat() * 0.04f)
        }
        val targetArrowCells = (maxCells * targetDensity).toInt()
        val averageArrowLength = 2.4f
        val targetArrowCount = (targetArrowCells / averageArrowLength).roundToInt().coerceIn(30, 95)

        // 3. Curved Arrows
        val maxCurvedArrows = if (levelId >= CURVED_ARROWS_START_LEVEL) {
            val ratio = when (archetype) {
                LevelArchetype.ROUTING -> 0.35f
                LevelArchetype.MULTI_STAGE -> 0.28f
                LevelArchetype.SPATIAL -> 0.20f
                LevelArchetype.NAVIGATION -> 0.18f
                else -> 0.12f
            }
            // Gradual ramp-up: scale by post-200 progress
            val ramp = ((levelId - 200) / 40.0f).coerceIn(0.25f, 1.0f)
            (targetArrowCount * ratio * ramp).roundToInt().coerceAtLeast(1)
        } else {
            0
        }

        // 4. Obstacles
        val maxObstacles = if (levelId >= OBSTACLES_START_LEVEL) {
            val baseObstacles = when (archetype) {
                LevelArchetype.ROUTING -> 4 + rng.nextInt(4)
                LevelArchetype.SPATIAL -> 5 + rng.nextInt(5)
                LevelArchetype.MULTI_STAGE -> 3 + rng.nextInt(4)
                LevelArchetype.NAVIGATION -> 4 + rng.nextInt(4)
                LevelArchetype.BLOCKING -> 2 + rng.nextInt(3)
                else -> 1 + rng.nextInt(3)
            }
            val ramp = ((levelId - 204) / 40.0f).coerceIn(0.25f, 1.0f)
            (baseObstacles * ramp).roundToInt().coerceAtLeast(1)
        } else {
            0
        }

        // 5. Dependency Depth
        val minDependencyDepth = when (archetype) {
            LevelArchetype.ORDERING, LevelArchetype.DEPENDENCY -> 6 + (levelId - 200) / 25
            LevelArchetype.MULTI_STAGE -> 5 + (levelId - 200) / 30
            else -> 3 + (levelId - 200) / 40
        }

        return DifficultyBudget(
            targetTotalScore = targetDifficulty,
            boardSizeTarget = boardSize,
            targetArrowCount = targetArrowCount,
            maxCurvedArrows = maxCurvedArrows,
            maxObstacles = maxObstacles,
            allowScroll = isScrollable,
            minDependencyDepth = minDependencyDepth,
            boardSizeWeight = if (isScrollable) 1.4f else 1.0f,
            arrowDensityWeight = if (archetype == LevelArchetype.BLOCKING) 1.5f else 1.0f,
            pathComplexityWeight = if (archetype == LevelArchetype.ROUTING) 1.5f else 1.0f,
            curvedArrowWeight = if (maxCurvedArrows > 0) 1.3f else 0.5f,
            obstacleWeight = if (maxObstacles > 0) 1.3f else 0.5f,
            scrollWeight = if (isScrollable) 1.3f else 0.0f,
            dependencyWeight = if (archetype == LevelArchetype.DEPENDENCY) 1.5f else 1.0f,
            spatialWeight = if (archetype == LevelArchetype.SPATIAL) 1.4f else 1.0f
        )
    }
}
