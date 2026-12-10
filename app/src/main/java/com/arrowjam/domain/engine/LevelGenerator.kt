package com.arrowjam.domain.engine

import com.arrowjam.domain.difficulty.DifficultyConfig
import com.arrowjam.domain.model.Arrow
import com.arrowjam.domain.model.Direction
import com.arrowjam.domain.model.GridPosition
import com.arrowjam.domain.model.Level
import java.util.Random

/**
 * Procedural level generator using backward-simulation.
 *
 * For levels <= 200, uses the baseline reverse placement engine.
 * For levels > 200, delegates to Post200LevelGenerator featuring procedural difficulty
 * budgeting, archetypes, curved arrows, obstacles, and scrollable boards.
 */
class LevelGenerator {

    private val post200Generator = Post200LevelGenerator()

    /**
     * Deterministically generates a solvable [Level] for [id], delegating levels above
     * [DifficultyConfig.POST_200_THRESHOLD] to [Post200LevelGenerator].
     */
    fun generateLevel(
        id: Int,
        name: String,
        difficulty: String,
        width: Int,
        height: Int,
        targetCount: Int,
        seed: Long = id * 314159L
    ): Level {
        if (id > DifficultyConfig.POST_200_THRESHOLD) {
            return post200Generator.generateLevel(id, name, difficulty, seed)
        }

        val directions = Direction.entries.toTypedArray()

        for (attemptSeed in 0 until 10) {
            val random = Random(seed + attemptSeed * 10007L)
            val maxAttempts = if (targetCount > 35) 5000 else 2500
            val placedArrows = placeArrows(
                random = random,
                width = width,
                height = height,
                targetCount = targetCount,
                maxAttempts = maxAttempts,
                directions = directions
            ) { placedCount ->
                // Adaptive arrow length based on board size and fill progress
                val maxLen = when {
                    width >= 10 && placedCount < targetCount / 3 -> 3
                    width >= 7 && placedCount < targetCount / 2 -> 3
                    else -> 2
                }
                val minLen = 2
                if (maxLen > minLen) minLen + random.nextInt(maxLen - minLen + 1) else minLen
            }

            if (placedArrows.size >= targetCount) {
                return buildLevel(
                    id = id,
                    name = name,
                    difficulty = difficulty,
                    width = width,
                    height = height,
                    arrows = placedArrows.take(targetCount)
                )
            }
        }

        // Fallback: Return best effort if extreme density reached
        val fallbackArrows = placeArrows(
            random = Random(seed),
            width = width,
            height = height,
            targetCount = targetCount,
            maxAttempts = 2500,
            directions = directions
        ) { 2 }

        return buildLevel(
            id = id,
            name = name,
            difficulty = difficulty,
            width = width,
            height = height,
            arrows = fallbackArrows
        )
    }

    private fun placeArrows(
        random: Random,
        width: Int,
        height: Int,
        targetCount: Int,
        maxAttempts: Int,
        directions: Array<Direction>,
        lengthSelector: (placedCount: Int) -> Int
    ): List<Arrow> {
        val placedArrows = mutableListOf<Arrow>()
        val occupied = mutableSetOf<GridPosition>()
        var attempts = 0

        while (placedArrows.size < targetCount && attempts < maxAttempts) {
            attempts++
            val dir = directions[random.nextInt(directions.size)]
            val len = lengthSelector(placedArrows.size)

            val minR = if (dir == Direction.UP) len - 1 else 0
            val maxR = if (dir == Direction.DOWN) height - len else height - 1
            val minC = if (dir == Direction.LEFT) len - 1 else 0
            val maxC = if (dir == Direction.RIGHT) width - len else width - 1

            if (minR > maxR || minC > maxC) continue

            val row = minR + random.nextInt(maxR - minR + 1)
            val col = minC + random.nextInt(maxC - minC + 1)

            val arrow = Arrow(
                id = placedArrows.size + 1,
                position = GridPosition(row, col),
                length = len,
                direction = dir
            )

            if (canPlaceArrow(arrow, width, height, occupied)) {
                placedArrows.add(arrow)
                occupied.addAll(arrow.occupiedCells)
            }
        }

        return placedArrows
    }

    private fun canPlaceArrow(
        arrow: Arrow,
        width: Int,
        height: Int,
        occupied: Set<GridPosition>
    ): Boolean {
        // Ensure no overlapping cells with existing arrows
        if (arrow.occupiedCells.any { it in occupied }) return false

        // Ensure clear path to border over already placed arrows
        val head = arrow.headPosition
        var pr = head.row + arrow.direction.dy
        var pc = head.column + arrow.direction.dx
        while (pr in 0 until height && pc in 0 until width) {
            if (GridPosition(pr, pc) in occupied) {
                return false
            }
            pr += arrow.direction.dy
            pc += arrow.direction.dx
        }
        return true
    }

    private fun buildLevel(
        id: Int,
        name: String,
        difficulty: String,
        width: Int,
        height: Int,
        arrows: List<Arrow>
    ): Level {
        val finalArrows = arrows.mapIndexed { idx, arrow -> arrow.copy(id = idx + 1) }
        return Level(
            id = id,
            name = name,
            difficulty = difficulty,
            width = width,
            height = height,
            arrows = finalArrows,
            threeStarMoves = finalArrows.size,
            twoStarMoves = finalArrows.size + (finalArrows.size / 4).coerceAtLeast(2)
        )
    }
}
