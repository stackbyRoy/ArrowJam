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
        var currentSeed = seed

        for (attemptSeed in 0 until 10) {
            val random = Random(currentSeed + attemptSeed * 10007L)
            val placedArrows = mutableListOf<Arrow>()
            val occupied = mutableSetOf<GridPosition>()

            val maxAttempts = if (targetCount > 35) 5000 else 2500
            var attempts = 0
            while (placedArrows.size < targetCount && attempts < maxAttempts) {
                attempts++
                val dir = directions[random.nextInt(directions.size)]

                // Adaptive arrow length based on board size and fill progress
                val maxLen = when {
                    width >= 10 && placedArrows.size < targetCount / 3 -> 3
                    width >= 7 && placedArrows.size < targetCount / 2 -> 3
                    else -> 2
                }
                val minLen = 2
                val len = if (maxLen > minLen) minLen + random.nextInt(maxLen - minLen + 1) else minLen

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

                // Ensure no overlapping cells with existing arrows
                if (arrow.occupiedCells.any { it in occupied }) continue

                // Ensure clear path to border over already placed arrows
                val head = arrow.headPosition
                var pr = head.row + dir.dy
                var pc = head.column + dir.dx
                var pathBlocked = false
                while (pr in 0 until height && pc in 0 until width) {
                    if (GridPosition(pr, pc) in occupied) {
                        pathBlocked = true
                        break
                    }
                    pr += dir.dy
                    pc += dir.dx
                }

                if (!pathBlocked) {
                    placedArrows.add(arrow)
                    occupied.addAll(arrow.occupiedCells)
                }
            }

            if (placedArrows.size >= targetCount) {
                val finalArrows = placedArrows.take(targetCount).mapIndexed { idx, it ->
                    it.copy(id = idx + 1)
                }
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

        // Fallback: Return best effort if extreme density reached
        val fallbackRandom = Random(seed)
        val placedArrows = mutableListOf<Arrow>()
        val occupied = mutableSetOf<GridPosition>()
        var attempts = 0
        while (placedArrows.size < targetCount && attempts < 2500) {
            attempts++
            val dir = directions[fallbackRandom.nextInt(directions.size)]
            val len = 2
            val minR = if (dir == Direction.UP) 1 else 0
            val maxR = if (dir == Direction.DOWN) height - 2 else height - 1
            val minC = if (dir == Direction.LEFT) 1 else 0
            val maxC = if (dir == Direction.RIGHT) width - 2 else width - 1
            if (minR > maxR || minC > maxC) continue
            val row = minR + fallbackRandom.nextInt(maxR - minR + 1)
            val col = minC + fallbackRandom.nextInt(maxC - minC + 1)
            val arrow = Arrow(placedArrows.size + 1, GridPosition(row, col), len, dir)
            if (arrow.occupiedCells.any { it in occupied }) continue
            val head = arrow.headPosition
            var pr = head.row + dir.dy
            var pc = head.column + dir.dx
            var pathBlocked = false
            while (pr in 0 until height && pc in 0 until width) {
                if (GridPosition(pr, pc) in occupied) { pathBlocked = true; break }
                pr += dir.dy
                pc += dir.dx
            }
            if (!pathBlocked) {
                placedArrows.add(arrow)
                occupied.addAll(arrow.occupiedCells)
            }
        }

        val finalArrows = placedArrows.mapIndexed { idx, it -> it.copy(id = idx + 1) }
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
