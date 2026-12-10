package com.arrowjam.domain.engine

import com.arrowjam.domain.model.ArrowState
import com.arrowjam.domain.model.ArrowStatus
import com.arrowjam.domain.model.Level
import com.arrowjam.domain.model.Obstacle

/**
 * Outcome of validating a [Level], including the discovered [solutionOrder] and wave [dependencyDepth].
 */
data class ValidationResult(
    val isValid: Boolean,
    val solutionOrder: List<Int> = emptyList(),
    val dependencyDepth: Int = 0,
    val errorMessage: String? = null
)

/**
 * Validates level geometry and verifies full solvability via wave-based forward simulation.
 */
class LevelValidator(
    private val collisionEngine: CollisionEngine = CollisionEngine()
) {

    /**
     * Verifies arrow/obstacle board bounds, checks for cell overlaps, and ensures the level can be solved without deadlock.
     */
    fun validate(level: Level): ValidationResult {
        // 1. Check arrow bounds
        for (arrow in level.arrows) {
            for (cell in arrow.occupiedCells) {
                if (cell.row !in 0 until level.height || cell.column !in 0 until level.width) {
                    return ValidationResult(
                        isValid = false,
                        errorMessage = "Arrow ${arrow.id} out of board bounds ($cell for size ${level.width}x${level.height})"
                    )
                }
            }
        }

        // 2. Check obstacle bounds
        for (obstacle in level.obstacles) {
            for (cell in obstacle.occupiedCells) {
                if (cell.row !in 0 until level.height || cell.column !in 0 until level.width) {
                    return ValidationResult(
                        isValid = false,
                        errorMessage = "Obstacle ${obstacle.id} out of board bounds ($cell for size ${level.width}x${level.height})"
                    )
                }
            }
        }

        // 3. Check overlaps (arrow-arrow, obstacle-obstacle, arrow-obstacle)
        val occupied = mutableMapOf<Pair<Int, Int>, String>()
        for (obstacle in level.obstacles) {
            for (cell in obstacle.occupiedCells) {
                val key = Pair(cell.row, cell.column)
                if (occupied.containsKey(key)) {
                    return ValidationResult(
                        isValid = false,
                        errorMessage = "Obstacle ${obstacle.id} overlaps with ${occupied[key]} at cell ($key)"
                    )
                }
                occupied[key] = "Obstacle ${obstacle.id}"
            }
        }

        for (arrow in level.arrows) {
            for (cell in arrow.occupiedCells) {
                val key = Pair(cell.row, cell.column)
                if (occupied.containsKey(key)) {
                    return ValidationResult(
                        isValid = false,
                        errorMessage = "Arrow ${arrow.id} overlaps with ${occupied[key]} at cell ($key)"
                    )
                }
                occupied[key] = "Arrow ${arrow.id}"
            }
        }

        // 4. Solve simulation with curved paths & obstacles
        val initialStates = level.arrows.map { ArrowState(arrow = it, status = ArrowStatus.NORMAL) }
        val (solution, depth) = solveWithDepth(initialStates, level.width, level.height, level.obstacles)

        return if (solution != null) {
            ValidationResult(
                isValid = true,
                solutionOrder = solution,
                dependencyDepth = depth
            )
        } else {
            ValidationResult(
                isValid = false,
                errorMessage = "Level '${level.name}' (id=${level.id}) has no valid solution (deadlock detected)."
            )
        }
    }

    private fun solveWithDepth(
        initialArrows: List<ArrowState>,
        width: Int,
        height: Int,
        obstacles: List<Obstacle>
    ): Pair<List<Int>?, Int> {
        var current = initialArrows
        val sequence = mutableListOf<Int>()
        var depth = 0

        while (true) {
            val remaining = current.filter { it.status != ArrowStatus.REMOVED }
            if (remaining.isEmpty()) {
                return Pair(sequence, depth)
            }

            // Find all currently unblocked arrows (this wave)
            val escapable = remaining.filter { candidate ->
                collisionEngine.canEscape(candidate, current, width, height, obstacles)
            }

            if (escapable.isEmpty()) {
                return Pair(null, depth) // Deadlock detected
            }

            // Count this wave as 1 step of dependency depth
            depth++

            // Add all escapable arrows in this wave to the solution order
            for (candidate in escapable) {
                sequence.add(candidate.arrow.id)
            }

            val escapableIds = escapable.map { it.arrow.id }.toSet()
            current = current.map {
                if (escapableIds.contains(it.arrow.id)) {
                    it.copy(status = ArrowStatus.REMOVED)
                } else it
            }
        }
    }
}
