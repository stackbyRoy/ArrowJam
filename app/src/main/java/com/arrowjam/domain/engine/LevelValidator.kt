package com.arrowjam.domain.engine

import com.arrowjam.domain.model.Arrow
import com.arrowjam.domain.model.ArrowState
import com.arrowjam.domain.model.ArrowStatus
import com.arrowjam.domain.model.Level

data class ValidationResult(
    val isValid: Boolean,
    val solutionOrder: List<Int> = emptyList(),
    val errorMessage: String? = null
)

class LevelValidator(
    private val collisionEngine: CollisionEngine = CollisionEngine()
) {

    fun validate(level: Level): ValidationResult {
        // 1. Check bounds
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

        // 2. Check overlap
        val occupied = mutableMapOf<Pair<Int, Int>, Int>()
        for (arrow in level.arrows) {
            for (cell in arrow.occupiedCells) {
                val key = Pair(cell.row, cell.column)
                if (occupied.containsKey(key)) {
                    return ValidationResult(
                        isValid = false,
                        errorMessage = "Arrow ${arrow.id} overlaps with Arrow ${occupied[key]} at cell ($key)"
                    )
                }
                occupied[key] = arrow.id
            }
        }

        // 3. Solve simulation
        val initialStates = level.arrows.map { ArrowState(arrow = it, status = ArrowStatus.NORMAL) }
        val solution = solve(initialStates, level.width, level.height)

        return if (solution != null) {
            ValidationResult(
                isValid = true,
                solutionOrder = solution
            )
        } else {
            ValidationResult(
                isValid = false,
                errorMessage = "Level '${level.name}' (id=${level.id}) has no valid solution (deadlock detected)."
            )
        }
    }

    private fun solve(
        initialArrows: List<ArrowState>,
        width: Int,
        height: Int
    ): List<Int>? {
        var current = initialArrows
        val sequence = mutableListOf<Int>()
        while (true) {
            val remaining = current.filter { it.status != ArrowStatus.REMOVED }
            if (remaining.isEmpty()) {
                return sequence
            }

            val escapable = remaining.filter { candidate ->
                collisionEngine.canEscape(candidate, current, width, height)
            }

            if (escapable.isEmpty()) {
                return null // Deadlock detected
            }

            // In Arrow Jam, removing an unblocked arrow never blocks another arrow.
            // Therefore, greedy selection of any escapable arrow is guaranteed to find a solution if one exists.
            val candidate = escapable.first()
            sequence.add(candidate.arrow.id)
            current = current.map {
                if (it.arrow.id == candidate.arrow.id) {
                    it.copy(status = ArrowStatus.REMOVED)
                } else it
            }
        }
    }
}
